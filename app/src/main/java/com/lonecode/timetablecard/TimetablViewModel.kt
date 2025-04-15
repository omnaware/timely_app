package com.lonecode.timetablecard

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timetable.Course
import com.example.timetable.TimeSlot
import com.lonecode.alert.DialogInputData
// Assuming DialogInputData is defined in the same package or imported correctly
// Use the correct import for DialogInputData if it's different
import com.lonecode.alert.DialogMode// Import your DialogMode
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.ProfessorModel
import com.lonecode.data.models.Subject
import com.lonecode.data.models.SubjectApiResponse
import com.lonecode.data.models.timetable.Slot
import com.lonecode.home.WeekdayTab
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

class TimetableViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TimetableUiState())
    val uiState: StateFlow<TimetableUiState> = _uiState.asStateFlow()

    private val timetableDataCache = mutableMapOf<Pair<String, WeekdayTab>, List<TimeSlot>>()
    private val timetableApi = RetrofitInstance.api
    private var overlayDismissJob: Job? = null

    companion object {
        const val RECESS_START_TIME = "13:30"
        const val RECESS_END_TIME = "14:00"
        const val RECESS_ID_SUFFIX = "-RECESS"
    }

    init {
        Log.d("ViewModel", "Initializing TimetableViewModel")
        loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay)
        loadDropdownDataIfNeeded()
    }

    // --- Core Data Loading Function ---
    private fun loadTimetableData(uiSemester: String, uiDay: WeekdayTab) {
        val cacheKey = Pair(uiSemester, uiDay)
        Log.d("TimetableViewModel", "loadTimetableData called for $cacheKey")
        loadDropdownDataIfNeeded()
        // 1. Check Cache
        timetableDataCache[cacheKey]?.let { cachedData ->
            Log.d("TimetableViewModel", "Cache hit for $cacheKey.")
            val finalCachedData = ensureFixedRecessSlot(cachedData.toMutableList(), uiSemester, uiDay)
            val targetSemesterIndex = _uiState.value.semesters.indexOf(uiSemester).coerceAtLeast(0)
            _uiState.update { currentState ->
                currentState.copy(
                    isLoading = false, timeSlots = finalCachedData,
                    selectedSemesterIndex = targetSemesterIndex, selectedDay = uiDay,
                    showAddEditDialog = false, showDeleteConfirmationDialog = false // Close dialogs
                )
            }
            return
        }

        // 2. Fetch from API if Cache Miss
        viewModelScope.launch {
            Log.d("TimetableViewModel", "Cache miss for $cacheKey. Fetching from API...")
            val targetSemesterIndex = _uiState.value.semesters.indexOf(uiSemester).coerceAtLeast(0)
            _uiState.update { it.copy(isLoading = true, timeSlots = emptyList(), showAddEditDialog = false, showDeleteConfirmationDialog = false) }

            try {
                val apiSemesterString = mapUiSemesterToApiString(uiSemester)
                val apiDayString = mapWeekdayTabToApiString(uiDay)

                if (apiSemesterString == null) { throw IllegalStateException("Cannot fetch data: Invalid semester ($uiSemester)") }

                Log.d("TimetableViewModel", "Calling API with semester='$apiSemesterString', day='$apiDayString'")
                val apiSlots: List<Slot> = timetableApi.getTimetableForDay(apiSemesterString, apiDayString)
                Log.d("TimetableViewModel", "API Success for $cacheKey. Received ${apiSlots.size} slots.")

                val mappedTimeSlots = mapApiResponseToUiTimeSlots(apiSlots, uiSemester, uiDay)
                val finalTimeSlots = ensureFixedRecessSlot(mappedTimeSlots.toMutableList(), uiSemester, uiDay)

                timetableDataCache[cacheKey] = finalTimeSlots
                Log.d("TimetableViewModel", "Updated cache for $cacheKey with ${finalTimeSlots.size} items.")

                _uiState.update { currentState -> currentState.copy(isLoading = false, timeSlots = finalTimeSlots, selectedSemesterIndex = targetSemesterIndex, selectedDay = uiDay) }
                Log.d("TimetableViewModel", "Data mapped, recess ensured, and UI updated for $cacheKey.")

            } catch (e: Exception) {
                val errorMsg = when (e) { is IOException -> "Network Error"; is HttpException -> "Server Error ${e.code()}"; is IllegalStateException -> e.message ?: "Data Error"; else -> "Unknown Error" }
                Log.e("TimetableViewModel", "Error fetching timetable for $cacheKey: ${e.localizedMessage}", e)
                _uiState.update { currentState -> currentState.copy(isLoading = false, timeSlots = emptyList()) }
                showOverlayMessage(errorMsg, Color.Red, Color.White)
            }
        }
    }

    // --- API to UI Mapping ---
    private fun mapApiResponseToUiTimeSlots(apiSlots: List<Slot>, uiSemester: String, uiDay: WeekdayTab): List<TimeSlot> {
        if (apiSlots.isNullOrEmpty()) return emptyList()
        val validApiSlots = apiSlots.filter { !it.timeSlotString.isNullOrBlank() }
        val groupedByTime = validApiSlots.groupBy { it.timeSlotString!! }
        val resultTimeSlots = mutableListOf<TimeSlot>()

        for ((timeSlotString, slotsInGroup) in groupedByTime) {
            val (startTime, endTime) = parseTimeSlotString(timeSlotString)
            if (startTime == null || endTime == null || startTime == RECESS_START_TIME) continue

            try {
                var courseForSlot: Course? = null
                val isPractical = slotsInGroup.any { it.lectureType.equals("Practical", ignoreCase = true) }
                // Check if we have distinct Batch1/Batch2 entries *at the same time*
                val batch1Slot = slotsInGroup.find { it.batch.equals("Batch1", ignoreCase = true) }
                val batch2Slot = slotsInGroup.find { it.batch.equals("Batch2", ignoreCase = true) }

                if (isPractical && batch1Slot != null && batch2Slot != null && slotsInGroup.size >= 2) {
                    // --- Scenario: Found distinct Batch1 and Batch2 entries ---
                    val b1SubName = batch1Slot.subject ?: "B1 Subject?"
                    val b1ProfCode = batch1Slot.professorCode
                    val b1SubCode = batch1Slot.subjectCode // Store potentially specific code
                    val b1BatchId = batch1Slot.batch ?: "Batch1" // Store the exact batch string

                    val b2SubName = batch2Slot.subject ?: "B2 Subject?"
                    val b2ProfCode = batch2Slot.professorCode
                    val b2SubCode = batch2Slot.subjectCode // Store potentially specific code
                    val b2BatchId = batch2Slot.batch ?: "Batch2" // Store the exact batch string

                    val uiLocation = b1ProfCode ?: b2ProfCode ?: "Lab"

                    courseForSlot = Course.Lab(
                        id = "L-${b1SubCode ?: "NA"}-${b2SubCode ?: "NA"}-$startTime-${UUID.randomUUID()}",
                        batch1Subject = b1SubName, batch1Professor = b1ProfCode ?: "NA", batch1SubjectCode = b1SubCode, batch1BatchIdentifier = b1BatchId,
                        batch2Subject = b2SubName, batch2Professor = b2ProfCode ?: "NA", batch2SubjectCode = b2SubCode, batch2BatchIdentifier = b2BatchId,
                        location = uiLocation,
                        color = generateColorFromText("$b1SubName/$b2SubName"),
                    )
                    Log.d("mapApi", "Mapped Lab (B1/B2 distinct): ${b1SubName}/${b2SubName} at $startTime")

                } else if (isPractical || slotsInGroup.size >= 1) {
                    // --- Scenario: Practical, but maybe only one record or "All" batch ---
                    // Handle cases like CD-Lab which appeared twice but with batch="All" in your example
                    // Or a single practical entry. Treat B1 and B2 as potentially the same here.
                    val representativeSlot = slotsInGroup.first() // Take the first one
                    val subName = representativeSlot.subject ?: "Practical?"
                    val profCode = representativeSlot.professorCode
                    val subCode = representativeSlot.subjectCode
                    // *** Important: Use the actual batch string from the API if it's consistently "All" for these cases ***
                    val batchId = representativeSlot.batch ?: "All" // Default to "All" if missing, but use API value if present
                    val uiLocation = profCode ?: "Lab"

                    // If backend uses B1/B2 even for "All" batch practicals, this needs adjustment.
                    // Assuming for now it's okay to represent B1/B2 identically for UI in this case.
                    courseForSlot = Course.Lab(
                        id = "L-${subCode ?: "NA"}-SINGLE-$startTime-${UUID.randomUUID()}",
                        batch1Subject = subName, batch1Professor = profCode ?: "NA", batch1SubjectCode = subCode, batch1BatchIdentifier = batchId, // Use determined batchId
                        batch2Subject = subName, batch2Professor = profCode ?: "NA", batch2SubjectCode = subCode, batch2BatchIdentifier = batchId, // Use same batchId
                        location = uiLocation,
                        color = generateColorFromText(subName),
                    )
                    Log.d("mapApi", "Mapped Lab (Single/All Batch): $subName at $startTime, Batch: $batchId")


                } else { // --- Scenario: Theory ---
                    val theorySlot = slotsInGroup.first()
                    val uiLocation = theorySlot.professorCode ?: "Classroom"
                    courseForSlot = Course.Theory(
                        id = "C-${theorySlot.subjectCode ?: "NA"}-$startTime-${UUID.randomUUID()}",
                        name = theorySlot.subject ?: "Unknown", code = theorySlot.subjectCode ?: "N/A",
                        professor = theorySlot.professorCode ?: "N/A", location = uiLocation,
                        color = generateColorFromText(theorySlot.subjectCode),
                    )
                    Log.d("mapApi", "Mapped Theory: ${theorySlot.subject} at $startTime")
                }
                resultTimeSlots.add(TimeSlot(id = "$uiSemester-$uiDay-$startTime-${UUID.randomUUID()}", startTime = startTime, endTime = endTime, course = courseForSlot, day = uiDay))
            } catch (mapE: Exception) { /* ... error handling ... */ }
        }
        return resultTimeSlots
    }
    // --- Recess Handling & Helpers ---
    private fun ensureFixedRecessSlot(slots: MutableList<TimeSlot>, uiSemester: String, uiDay: WeekdayTab): List<TimeSlot> {
        val recessIndex = slots.indexOfFirst { it.startTime == RECESS_START_TIME }; if (recessIndex != -1) { val es = slots[recessIndex]; if (es.course != null || !es.id.endsWith(RECESS_ID_SUFFIX)) slots[recessIndex] = es.copy(id = "$uiSemester-$uiDay${RECESS_ID_SUFFIX}", course = null) } else slots.add(TimeSlot(id = "$uiSemester-$uiDay${RECESS_ID_SUFFIX}", startTime = RECESS_START_TIME, endTime = RECESS_END_TIME, course = null, day = uiDay)); return slots.sortedBy { it.startTime }
    }
    private fun parseTimeSlotString(timeSlotString: String?): Pair<String?, String?> {
        if (timeSlotString.isNullOrBlank())
            return Pair(null, null);
        return try {
            val p = timeSlotString.split("-").map { it.trim() }; if (p.size == 2) Pair(p[0].split(":").take(2).joinToString(":"), p[1].split(":").take(2).joinToString(":"))
            else Pair(null, null) }
        catch (e: Exception) { Pair(null, null) }
    }
    private fun generateColorFromText(text: String?): Color {
        val vt = text ?: "def"; val h = vt.hashCode(); val r = (h*13 and 0xFF0000 shr 16).coerceIn(50,210); val g = (h*29 and 0x00FF00 shr 8).coerceIn(50,210); val b = (h*41 and 0x0000FF).coerceIn(50,210); return Color(r,g,b)
    }

    // --- Semester/Day Selection ---
    fun selectSemester(semester: String) { // 'semester' here is the NEW value, e.g., "Sem 6"
        if (semester != _uiState.value.selectedSemester && _uiState.value.semesters.contains(semester)) {
            Log.d("VM", "Semester selected - $semester")
            clearCacheForSemesterChange()
            // Load timetable first
            loadTimetableData(semester, _uiState.value.selectedDay)
            // *** Pass the NEW semester string directly ***
            loadDropdownDataIfNeeded(forceReload = true, selectedSemesterForLoad = semester)
        }
    }
    fun selectPreviousSemester() { val i = _uiState.value.selectedSemesterIndex; if (i > 0) selectSemester(_uiState.value.semesters[i - 1]) }
    fun selectNextSemester() { val i = _uiState.value.selectedSemesterIndex; val s = _uiState.value.semesters; if (i < s.lastIndex) selectSemester(s[i + 1]) }
    fun selectDay(day: WeekdayTab) { if (day != _uiState.value.selectedDay) loadTimetableData(_uiState.value.selectedSemester, day) }
    private fun clearCacheForSemesterChange() { timetableDataCache.clear(); Log.d("VM", "Cache cleared for semester change.") }


    // --- Dialog Management ---
    // ** CORRECTED DialogMode usage **
    fun onAddSlotClicked(slot: TimeSlot) {
        Log.d("ViewModel", "Add requested for slot: ${slot.startTime} on ${slot.day}")
        _uiState.update { it.copy(showAddEditDialog = true, dialogMode = DialogMode.ADD, dialogTargetSlot = slot, dialogInitialData = null, isSavingSlot = false) }
        loadDropdownDataIfNeeded()
    }
    // ** CORRECTED DialogMode usage **
    fun onEditSlotClicked(course: Course, slot: TimeSlot) {
        Log.d("ViewModel", "Edit requested for course: ${course.id} in slot ${slot.startTime}")
        val initialData = createInitialDataForEdit(course) // Use the UPDATED permissive helper

        // ** Only fail if initialData is null AND dropdowns ARE loaded (indicates true lookup failure) **
        // If dropdowns aren't loaded, initialData being null is expected, allow opening dialog.
        if (initialData == null && _uiState.value.subjects.isNotEmpty() && _uiState.value.professors.isNotEmpty()) {
            Log.e("ViewModel", "Failed to create initial data for edit dialog despite dropdowns being loaded. Aborting edit.")
            showOverlayMessage("Error preparing edit data. Data mismatch?", Color.Red, Color.White)
            return
        }
        // If initialData is null because dropdowns aren't loaded, we still show the dialog
        if (initialData == null) {
            Log.w("ViewModel", "Dropdowns not loaded yet or lookup failed for some fields. Opening edit dialog with potentially empty selections.")
        } else {
            Log.d("ViewModel", "Successfully created initial data for edit: $initialData")
        }

        _uiState.update { it.copy(showAddEditDialog = true, dialogMode = DialogMode.EDIT, dialogTargetSlot = slot, dialogInitialData = initialData, isSavingSlot = false) } // Pass potentially null initialData
        loadDropdownDataIfNeeded() // Ensure dropdowns load if they haven't
    }
    fun onDeleteSlotClicked(course: Course, slot: TimeSlot) { /* ... (Keep as is) ... */
        if (slot.startTime == RECESS_START_TIME) { showOverlayMessage("Cannot delete Recess Break", Color.Yellow, Color.Black); return }; Log.d("VM", "Delete requested for course: ${course.id}"); _uiState.update { it.copy(showDeleteConfirmationDialog = true, slotToDelete = slot, isDeletingSlot = false) }
    }
    fun dismissAddEditDialog() { _uiState.update { it.copy(showAddEditDialog = false, dialogTargetSlot = null, dialogInitialData = null, isSavingSlot = false) }; Log.d("VM", "Add/Edit dialog dismissed.") }
    fun dismissDeleteDialog() { _uiState.update { it.copy(showDeleteConfirmationDialog = false, slotToDelete = null, isDeletingSlot = false) }; Log.d("VM", "Delete dialog dismissed.") }

    // ** UPDATED ** Helper: Create Initial Data for Edit - More Permissive
    private fun createInitialDataForEdit(course: Course): DialogInputData? {
        val subjects = _uiState.value.subjects
        val professors = _uiState.value.professors
        Log.d("createInitialData", "Attempting prep. Subjects loaded: ${subjects.size}, Professors loaded: ${professors.size}")
        // Don't require dropdowns to be loaded to proceed, just attempt lookups

        return try {
            when (course) {
                is Course.Theory -> {
                    Log.d("createInitialData", "Theory: N='${course.name}', C='${course.code}', P='${course.professor}'")
                    val subj = subjects.find { it.name == course.name && it.code == course.code }
                    val prof = professors.find { it.code == course.professor }
                    if (subj == null) Log.w("createInitialData", "Theory Subj lookup FAILED") else Log.d("createInitialData", "Theory Subj lookup OK: ID=${subj.id}")
                    if (prof == null) Log.w("createInitialData", "Theory Prof lookup FAILED") else Log.d("createInitialData", "Theory Prof lookup OK: ID=${prof.id}")
                    // Create object even if lookups fail, using null for IDs
                    DialogInputData("Theory", subj?.id, prof?.id)
                }
                is Course.Lab -> {
                    Log.d("createInitialData", "Lab: S1='${course.batch1Subject}', P1='${course.batch1Professor}', S2='${course.batch2Subject}', P2='${course.batch2Professor}'")
                    val s1 = subjects.find { it.name == course.batch1Subject }
                    val p1 = professors.find { it.code == course.batch1Professor }
                    val s2 = subjects.find { it.name == course.batch2Subject }
                    val p2 = professors.find { it.code == course.batch2Professor }
                    if (s1 == null) Log.w("createInitialData", "Lab S1 lookup FAILED") else Log.d("createInitialData", "Lab S1 lookup OK: ID=${s1.id}")
                    if (p1 == null) Log.w("createInitialData", "Lab P1 lookup FAILED") else Log.d("createInitialData", "Lab P1 lookup OK: ID=${p1.id}")
                    if (s2 == null) Log.w("createInitialData", "Lab S2 lookup FAILED") else Log.d("createInitialData", "Lab S2 lookup OK: ID=${s2.id}")
                    if (p2 == null) Log.w("createInitialData", "Lab P2 lookup FAILED") else Log.d("createInitialData", "Lab P2 lookup OK: ID=${p2.id}")
                    // Create object even if lookups fail, using null for IDs
                    DialogInputData("Practical", s1?.id, p1?.id, s2?.id, p2?.id)
                }
            }
        } catch (e: Exception) { Log.e("createInitialData", "Exception: ${e.message}", e); null }
    }

    // --- API Interactions ---
    // ** confirmDeleteSlot using @HTTP workaround, with corrected finally block **
    // ** REVISED ** confirmDeleteSlot (Using @HTTP workaround)
    // Passes correct Batch Identifier to helper function
    fun confirmDeleteSlot() {
        val slotToDelete = _uiState.value.slotToDelete ?: return
        val courseToDelete = slotToDelete.course ?: return
        Log.d("ViewModel", "Confirming delete for UI Course: ${courseToDelete.id}")

        // --- Determine the correct Batch Identifier(s) to delete ---
        val batchIdentifiersToDelete = mutableListOf<String>()
        if (courseToDelete is Course.Theory) {
            batchIdentifiersToDelete.add("All") // Theory uses "All"
        } else if (courseToDelete is Course.Lab) {
            // For labs, we need to potentially delete both batches
            // Use the identifiers stored in the Course.Lab object
            batchIdentifiersToDelete.add(courseToDelete.batch1BatchIdentifier)
            // Only add second batch if its identifier is different from the first
            if (courseToDelete.batch2BatchIdentifier != courseToDelete.batch1BatchIdentifier) {
                batchIdentifiersToDelete.add(courseToDelete.batch2BatchIdentifier)
            }
        }
        val error: String? = ""
        if (batchIdentifiersToDelete.isEmpty()) {
            Log.e("VM", "Delete aborted: Could not determine batch identifiers for course type.")
            showOverlayMessage("Error identifying item type", Color.Red, Color.White); dismissDeleteDialog(); return
        }
        // --- End Batch Identifier Determination ---


        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingSlot = true) }
            var success = true // Assume success initially, set to false on any failure
            var firstErrorMsg = "Failed to remove class" // Store the first error encountered

            try {
                Log.d("VM", "Coroutine launched for delete (@HTTP). Will attempt delete for batches: $batchIdentifiersToDelete")

                // --- Loop through Batch Identifiers and call DELETE for each ---
                withContext(Dispatchers.IO) {
                    batchIdentifiersToDelete.forEach { batchId ->
                        // 1. Create the Slot object for the specific batch
                        val slotObjectToSend = createBackendSlotObjectForDelete(
                            slotToDelete,
                            courseToDelete,
                            _uiState.value.selectedSemester,
                            batchId // Pass the specific batch identifier
                        )

                        if (slotObjectToSend == null) {
                            // Log specific batch failure
                            Log.e("VM", "Delete object creation failed for batch: $batchId")
                            // Set error message and mark failure, but continue trying other batches if any?
                            // For simplicity, let's make the whole operation fail if prep fails
                            firstErrorMsg = "Error preparing delete for batch $batchId"
                            success = false
                            return@withContext // Exit IO context if prep fails
                        }

                        Log.d("VM", "IO: Calling deleteSlot(@HTTP) for Batch '$batchId' with Body: $slotObjectToSend")
                        try {
                            Log.i("VM", ">>> Calling timetableApi.deleteSlot (@HTTP) for Batch '$batchId' NOW...")
                            val response = timetableApi.deleteSlot(slotObjectToSend) // Assumes @HTTP signature
                            Log.i("VM", "<<< timetableApi.deleteSlot call finished for Batch '$batchId'.")

                            if (!response.isSuccessful) {
                                // Capture the first error encountered
                                if (success) { // Only capture the first error message
                                   val errorMsg = "Error removing class (Code: ${response.code()}) on batch $batchId"
                                }
                                success = false // Mark overall success as false
                                Log.e("VM", "$error - Resp: ${response.errorBody()?.string()}")
                                // Decide whether to continue deleting other batches or stop on first error
                                // For simplicity, let's stop on first error by returning from withContext
                                return@withContext
                            } else {
                                Log.i("VM", "Delete API OK for Batch '$batchId' (Code: ${response.code()})")
                            }
                        } catch (apiError: Exception) {
                            Log.e("VM", "!!! ERROR DURING deleteSlot CALL for Batch '$batchId' !!!", apiError)
                            if (success) { // Only capture first error
                                val errorMsg = when(apiError) { is IOException -> "Network error"; else -> "Delete error on batch $batchId" }
                            }
                            success = false
                            throw apiError // Rethrow to be caught by outer catch block
                        }
                    } // End forEach batchIdentifier
                } // End withContext

            } catch (e: Exception) {
                Log.e("VM", "!!! Exception during overall delete process: ${e.message}", e)
                // If error wasn't already set by HTTP failure, set a generic one
                if (success) { // Check if an error message wasn't already set by HttpException
                     // errorMsg = when(e) { is IOException -> "Network error"; is IllegalStateException -> e.message ?: "Data error"; else -> "Delete process error" }
                }
                success = false
            } finally {
                Log.d("VM", "Delete finally block. Overall Success: $success. Updating UI.")
                _uiState.update { it.copy(isDeletingSlot = false) } // Stop loading
                if (success) {
                    showOverlayMessage("Class removed", Color.Green, Color.Black)
                    clearCacheForSlot(slotToDelete)
                    loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay)
                } else {
                    if (error != null) {
                        showOverlayMessage(error, Color.Red, Color.White)
                    } // Show the first or generic error
                }
                dismissDeleteDialog() // Always dismiss
            }
        } // End viewModelScope.launch
    }
    // Helper: Create Backend Slot Object for DELETE Request Body
    // ** REVISED ** Helper: Create Backend Slot Object for DELETE Request Body
    // Added batchIdentifier parameter
    private fun createBackendSlotObjectForDelete(
        uiTimeSlot: TimeSlot,
        uiCourse: Course,
        semesterName: String,
        batchIdentifier: String // <<< ADDED parameter (e.g., "Batch1", "Batch2", "All")
    ): Slot? {
        val semesterApi = mapUiSemesterToApiString(semesterName) ?: return null
        val dayApi = mapWeekdayTabToApiString(uiTimeSlot.day)
        val timeSlotApi = "${uiTimeSlot.startTime}:00 - ${uiTimeSlot.endTime}:00"

        return try {
            when (uiCourse) {
                is Course.Theory -> Slot(
                    semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi,
                    lectureType = "Theory", subject = uiCourse.name,
                    subjectCode = uiCourse.code.takeIf { it != "N/A" },
                    professorCode = uiCourse.professor.takeIf { it != "N/A" },
                    batch = batchIdentifier, // Should be "All" for Theory
                    professorName = findProfessorName(uiCourse.professor)
                    // Add other required Slot fields...
                )
                is Course.Lab -> {
                    // Determine which batch's details to use based on the identifier passed in
                    val subjectName: String
                    val subjectCode: String?
                    val professorCode: String?
                    val professorName: String?

                    if (batchIdentifier.equals(uiCourse.batch1BatchIdentifier, ignoreCase = true)) {
                        subjectName = uiCourse.batch1Subject
                        subjectCode = uiCourse.batch1SubjectCode?.takeIf { it != "N/A" } ?: findSubjectCode(subjectName)?.takeIf { it != "N/A" } // Try lookup if needed
                        professorCode = uiCourse.batch1Professor.takeIf { it != "N/A" }
                        professorName = findProfessorName(uiCourse.batch1Professor)
                    } else if (batchIdentifier.equals(uiCourse.batch2BatchIdentifier, ignoreCase = true)) {
                        subjectName = uiCourse.batch2Subject
                        subjectCode = uiCourse.batch2SubjectCode?.takeIf { it != "N/A" } ?: findSubjectCode(subjectName)?.takeIf { it != "N/A" }
                        professorCode = uiCourse.batch2Professor.takeIf { it != "N/A" }
                        professorName = findProfessorName(uiCourse.batch2Professor)
                    } else {
                        // Fallback if batchIdentifier doesn't match B1 or B2 (e.g., "All")
                        // Use B1 details as the representative? Needs care.
                        Log.w("VM", "Delete object creation: BatchIdentifier '$batchIdentifier' didn't match B1/B2 identifiers ('${uiCourse.batch1BatchIdentifier}', '${uiCourse.batch2BatchIdentifier}'). Using B1 details.")
                        subjectName = uiCourse.batch1Subject
                        subjectCode = uiCourse.batch1SubjectCode?.takeIf { it != "N/A" } ?: findSubjectCode(subjectName)?.takeIf { it != "N/A" }
                        professorCode = uiCourse.batch1Professor.takeIf { it != "N/A" }
                        professorName = findProfessorName(uiCourse.batch1Professor)
                    }

                    Slot(
                        semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi,
                        lectureType = "Practical", subject = subjectName, subjectCode = subjectCode,
                        professorCode = professorCode,
                        batch = batchIdentifier, // Use the specific batch passed in
                        professorName = professorName
                        // Add other required Slot fields...
                    )
                }
            }
        } catch (e: Exception) { Log.e("VM", "Err createBackendSlotForDelete: ${e.message}"); null }
    }
    // ** REVISED ** Save Slot (Handles ADD and EDIT using DELETE+ADD with Body)
    // ** CORRECTED DialogMode Usage **
    // ** REVISED ** Save Slot (Handles ADD and EDIT using DELETE+ADD with Body)
    // ** Handles specific Batches for Practicals **
    fun saveSlot(inputData: DialogInputData) {
        val targetSlot = _uiState.value.dialogTargetSlot ?: return
        val mode = _uiState.value.dialogMode
        val semesterName = _uiState.value.selectedSemester
        Log.d("ViewModel", "Attempting to ${mode.name.lowercase()} slot at ${targetSlot.startTime}")

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSlot = true) }; var success = false; val op = mode.name.lowercase(); var errorMsg = "Failed to $op class"
            try {
                // --- Step 1: Prepare NEW slot data ---
                val newBackendSlots = createBackendSlotsForSave(inputData, targetSlot, semesterName)
                if (newBackendSlots.isEmpty()) throw IllegalStateException("Could not prepare data for saving.")

                // --- Step 2: Perform API Operations (within IO context) ---
                withContext(Dispatchers.IO) {
                    // --- EDIT Mode: Delete Original Slot(s) First ---
                    if (mode == DialogMode.EDIT) {
                        val originalCourse = targetSlot.course ?: throw IllegalStateException("Original course missing.")

                        val slotsToDelete = mutableListOf<Slot?>()
                        if (originalCourse is Course.Theory) {
                            // Theory: Delete one record with "All" batch
                            slotsToDelete.add(createBackendSlotObjectForDelete(targetSlot, originalCourse, semesterName, "All"))
                        } else if (originalCourse is Course.Lab) {
                            // Lab: Delete potentially two records, one for each specific batch stored
                            Log.d("VM", "Edit Lab: Preparing delete for B1 (${originalCourse.batch1BatchIdentifier}) and B2 (${originalCourse.batch2BatchIdentifier})")
                            slotsToDelete.add(createBackendSlotObjectForDelete(targetSlot, originalCourse, semesterName, originalCourse.batch1BatchIdentifier))
                            // Only add B2 delete if identifiers are different (handles "All" batch labs mapped earlier)
                            if (originalCourse.batch1BatchIdentifier != originalCourse.batch2BatchIdentifier) {
                                slotsToDelete.add(createBackendSlotObjectForDelete(targetSlot, originalCourse, semesterName, originalCourse.batch2BatchIdentifier))
                            }
                        }

                        // Filter out nulls (if object creation failed) and check if any delete is needed
                        val validSlotsToDelete = slotsToDelete.filterNotNull()
                        if (validSlotsToDelete.isEmpty() && slotsToDelete.isNotEmpty()){
                            throw IllegalStateException("Could not prepare original slot object(s) for delete.")
                        }

                        Log.d("VM", "Update Step 1: Deleting original slots: $validSlotsToDelete")
                        validSlotsToDelete.forEach { slotToDeleteObject ->
                            Log.d("VM", "Deleting: $slotToDeleteObject")
                            val delResp = timetableApi.deleteSlot(slotToDelete = slotToDeleteObject) // Assumes @HTTP
                            if (!delResp.isSuccessful) {
                                // If even one delete fails, stop the whole edit operation
                                errorMsg = "Update Error: Removing old failed for batch ${slotToDeleteObject.batch} (Code: ${delResp.code()})"
                                Log.e("VM", errorMsg)
                                throw HttpException(delResp)
                            }
                            Log.i("VM", "Delete successful for batch ${slotToDeleteObject.batch}")
                        }
                        Log.i("VM", "Update Step 1: All Deletes successful.")
                    } // --- End EDIT Mode Delete Step ---

                    // --- ADD Operation (Common to ADD mode and Step 2 of EDIT mode) ---
                    Log.d("VM", "${if (mode == DialogMode.EDIT) "Update Step 2" else "Add Step 1"}: Adding slots $newBackendSlots")
                    var addCount = 0
                    newBackendSlots.forEach { slotToAdd ->
                        Log.d("VM", "Attempting add: $slotToAdd")
                        val addResp = timetableApi.addSlot(slotToAdd)
                        if (!addResp.isSuccessful) { errorMsg = "Error ${if (mode == DialogMode.EDIT) "adding updated" else "adding new"} class (Code: ${addResp.code()})"; Log.e("VM", "$errorMsg - Body: ${slotToAdd}"); throw HttpException(addResp) }
                        Log.i("VM", "Add successful for $slotToAdd"); addCount++
                    }
                    // Consider success only if the number of adds matches expected (1 for Theory, 2 for Lab)
                    success = addCount == newBackendSlots.size

                } // End withContext(Dispatchers.IO)

            } catch (e: Exception) { /* ... (Exception handling as before) ... */ Log.e("VM", "Exception during $op slot: ${e.message}", e); if (e is IllegalStateException) errorMsg = e.message ?: "Data error" else if (e !is HttpException) errorMsg = if (e is IOException) "Network error" else "Unexpected error"; success = false }
            finally { /* ... (Finally block as before) ... */ _uiState.update { it.copy(isSavingSlot = false) }; if (success) { showOverlayMessage("Class ${op}ed", Color.Green, Color.Black); dismissAddEditDialog(); clearCacheForSlot(targetSlot); loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay) } else { showOverlayMessage(errorMsg, Color.Red, Color.White) } }
        } // End viewModelScope.launch
    }

    // Helper: Create Backend Slot(s) for SAVE (Add) Request Body
    // Helper: Create Backend Slot(s) for SAVE (Add) Request Body
    // ** No location, Sets correct Batch for Practicals **
    private fun createBackendSlotsForSave(inputData: DialogInputData, targetSlot: TimeSlot, semesterName: String): List<Slot> {
        val semesterApi = mapUiSemesterToApiString(semesterName) ?: return emptyListLog("Semester map failed"); val dayApi = mapWeekdayTabToApiString(targetSlot.day); val timeSlotApi = "${targetSlot.startTime}:00 - ${targetSlot.endTime}:00"
        val sub1 = _uiState.value.subjects.find { it.id == inputData.subject1Id }; val prof1 = _uiState.value.professors.find { it.id == inputData.professor1Id }; if (sub1 == null || prof1 == null) return emptyListLog("S1/P1 lookup failed")
        val slots = mutableListOf<Slot>(); try { if (inputData.lectureType.equals("Theory", ignoreCase = true)) { slots.add(Slot(semester=semesterApi, day=dayApi, timeSlotString=timeSlotApi, lectureType="Theory", subject=sub1.name, subjectCode=sub1.code, professorCode=prof1.code, batch="All", professorName=prof1.name /* Add other required Slot fields */)) } else if (inputData.lectureType.equals("Practical", ignoreCase = true)) { val sub2 = _uiState.value.subjects.find { it.id == inputData.subject2Id }; val prof2 = _uiState.value.professors.find { it.id == inputData.professor2Id }; if (sub2 == null || prof2 == null) return emptyListLog("S2/P2 lookup failed");
            // Batch 1
            slots.add(Slot(semester=semesterApi, day=dayApi, timeSlotString=timeSlotApi, lectureType="Practical", subject=sub1.name, subjectCode=sub1.code, professorCode=prof1.code, batch="Batch1", professorName=prof1.name /* Add other fields */)); // Use "Batch1"
            // Batch 2
            slots.add(Slot(semester=semesterApi, day=dayApi, timeSlotString=timeSlotApi, lectureType="Practical", subject=sub2.name, subjectCode=sub2.code, professorCode=prof2.code, batch="Batch2", professorName=prof2.name /* Add other fields */)) // Use "Batch2"
            Log.d("createBackendSlotsForSave", "Created Practical slots: $slots")
        } else { return emptyListLog("Unknown lecture type") } } catch (e: Exception) { Log.e("VM", "Err createBackendSlotsForSave: ${e.message}"); return emptyList() }; return slots
    }

    private fun emptyListLog(message: String): List<Slot> { Log.e("VM", "createBackendSlotsForSave failed: $message"); return emptyList() }


    // --- Mapping Helpers & Dropdown Loader ---
    private fun mapUiSemesterToApiString(uiSemester: String): String? { return when (uiSemester) { "Sem 1"->"First"; "Sem 2"->"Second"; "Sem 3"->"Third"; "Sem 4"->"Fourth"; "Sem 5"->"Fifth"; "Sem 6"->"Sixth"; "Sem 7"->"Seventh"; "Sem 8"->"Eighth"; else -> null } }
    private fun mapWeekdayTabToApiString(day: WeekdayTab): String { return when (day) { WeekdayTab.MON -> "Monday"; WeekdayTab.TUE -> "Tuesday"; WeekdayTab.WED -> "Wednesday"; WeekdayTab.THU -> "Thursday"; WeekdayTab.FRI -> "Friday"; WeekdayTab.SAT -> "Saturday" } }
    private fun findSubjectCode(subjectName: String?): String? { return _uiState.value.subjects.find { it.name == subjectName }?.code ?: "NA" }
    private fun findBatchName(subjectName: String?): String? { return "All" } // TODO: Needs logic if labs aren't always "All"
    private fun findLocation(subjectId: Int?, professorId: Int?): String? { return "Room TBD" } // TODO: Needs logic
    private fun findProfessorName(professorCode: String?): String? { return _uiState.value.professors.find { it.code == professorCode }?.name }
    // ** loadDropdownDataIfNeeded using STRING semester param **
    private fun loadDropdownDataIfNeeded(
        forceReload: Boolean = false,
        // Add parameter to receive the semester explicitly
        selectedSemesterForLoad: String = _uiState.value.selectedSemester
    ) {
        // ... (Keep the initial checks using forceReload and isLoadingDropdownData) ...
        if (!forceReload && (_uiState.value.subjects.isNotEmpty() && _uiState.value.professors.isNotEmpty()) || _uiState.value.isLoadingDropdownData) { /* ... skip logic ... */ return }
        if (forceReload) { Log.d("VM", "Force reload dropdowns."); _uiState.update { it.copy(subjects = emptyList()) } }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDropdownData = true) }
            // *** Use the PASSED parameter for logging and mapping ***
            Log.d("ViewModel", "Loading dropdown data for specified semester: $selectedSemesterForLoad")
            try {
                val profsDeferred = async(Dispatchers.IO) { /* ... fetch professors logic ... */ if (_uiState.value.professors.isEmpty() || forceReload) timetableApi.getProfessors() else _uiState.value.professors }

                // *** Use the PASSED parameter to map to API string ***
                val semApiString = mapUiSemesterToApiString(selectedSemesterForLoad)
                    ?: throw IllegalStateException("Invalid semester for dropdown load: $selectedSemesterForLoad")

                // *** Use the result of that mapping to get the Int param ***
                val sem = when(semApiString){ "First"->1; "Second"->2; "Third"->3; "Fourth"->4; "Fifth"->5; "Sixth"->6; "Seventh"->7; "Eighth"->8; else -> throw IllegalStateException("Cannot map API sem string '$semApiString'") }

                // *** Use the PASSED parameter in logging ***
                Log.d("ViewModel", "Dropdown Fetch Params -> UI Sem Passed: $selectedSemesterForLoad, API String: $semApiString, INT Param Sent: $sem")

                // Call API with the correctly derived Integer parameter
                val subsDeferred = async(Dispatchers.IO) { timetableApi.getSubjectsForSemester(sem) }

                val profs = profsDeferred.await(); val subs = subsDeferred.await()
                _uiState.update {
                    it.copy(
                        subjects = subs.subjects.sortedBy(Subject::name),
                        professors = profs.sortedBy(ProfessorModel::name),
                        isLoadingDropdownData = false
                    )
                }
                Log.d("ViewModel", "Dropdown data loaded successfully for $selectedSemesterForLoad.") // Log correct semester
            } catch (e: Exception) { /* ... (Error handling as before) ... */ }
        }
    }
    private fun clearCacheForSlot(slot: TimeSlot) { timetableDataCache.remove(Pair(_uiState.value.selectedSemester, slot.day)); Log.d("VM", "Cache cleared for ${_uiState.value.selectedSemester}/${slot.day}") }

    // --- Overlay Message Management ---
    private fun showOverlayMessage(text: String, backgroundColor: Color, textColor: Color) { overlayDismissJob?.cancel(); val nm = TimetableOverlayMessage(text=text, backgroundColor=backgroundColor, textColor=textColor); _uiState.update { it.copy(overlayMessage = nm) }; overlayDismissJob = viewModelScope.launch { delay(3000L); if (_uiState.value.overlayMessage?.id == nm.id) _uiState.update { it.copy(overlayMessage = null) } } }
    fun dismissOverlayMessage() { overlayDismissJob?.cancel(); _uiState.update { it.copy(overlayMessage = null) } }

    // --- Drag/Drop (Local Only) ---
    // --- Drag/Drop (Local Only) ---
    fun moveOrSwapSlotItem(
        draggedIndex: Int,
        targetIndex: Int,
        bgColor: Color, // Colors for overlay message
        textColor: Color,
        errorBg: Color,
        errorText: Color
    ) {
        val currentSemester = _uiState.value.selectedSemester
        val currentDay = _uiState.value.selectedDay
        Log.i("ViewModel", "Attempting local move/swap: $draggedIndex -> $targetIndex for $currentSemester / $currentDay")

        // Get a mutable copy of the *current* state's list
        val originalSlots = _uiState.value.timeSlots
        val workingSlots = originalSlots.toMutableList()

        // --- Validations ---
        if (draggedIndex == targetIndex || draggedIndex !in workingSlots.indices || targetIndex !in workingSlots.indices) {
            Log.w("ViewModel", "Invalid indices for move/swap.")
            if (draggedIndex != targetIndex) showOverlayMessage("Invalid drop position", errorBg, errorText)
            return
        }
        val draggedSlot = workingSlots[draggedIndex]
        val targetSlot = workingSlots[targetIndex]
        if (draggedSlot.startTime == RECESS_START_TIME || targetSlot.startTime == RECESS_START_TIME) {
            Log.w("ViewModel", "Attempted move/swap involving Recess slot.")
            showOverlayMessage("Cannot move or drop onto Recess Break", errorBg, errorText)
            return
        }
        if (draggedSlot.course == null) {
            Log.w("ViewModel", "Attempted to drag an empty slot.")
            showOverlayMessage("Cannot move empty slot", errorBg, errorText)
            return
        }
        // --- End Validations ---


        Log.d("ViewModel", "Performing local swap/move operation...")
        val draggedCourse = draggedSlot.course!! // Already checked not null
        val targetCourse = targetSlot.course

        // --- Perform the swap/move on the 'workingSlots' list ---
        if (targetCourse != null) { // SWAP
            workingSlots[draggedIndex] = draggedSlot.copy(course = targetCourse)
            workingSlots[targetIndex] = targetSlot.copy(course = draggedCourse)
            Log.d("ViewModel", "Local SWAP performed.")
            showOverlayMessage("Swapped items (Locally)", bgColor, textColor)
        } else { // MOVE
            workingSlots[targetIndex] = targetSlot.copy(course = draggedCourse)
            workingSlots[draggedIndex] = draggedSlot.copy(course = null) // Make original slot empty
            Log.d("ViewModel", "Local MOVE performed.")
            showOverlayMessage("Moved item to ${targetSlot.startTime} (Locally)", bgColor, textColor)
        }

        // --- Post-Operation Handling (Recess check and Sorting) ---
        // Pass the MODIFIED workingSlots list to ensureRecessSlot
        // This function also sorts the list by time, which is expected.
        val finalSlotsAfterMove = ensureFixedRecessSlot(workingSlots, currentSemester, currentDay)
        Log.d("ViewModel", "Recess ensured and list sorted after move/swap.")

        // --- Update Cache ---
        val cacheKey = Pair(currentSemester, currentDay)
        timetableDataCache[cacheKey] = finalSlotsAfterMove
        Log.d("ViewModel", "Cache updated for $cacheKey after move/swap.")

        // --- Update UI State ---
        // Log the list state just before updating the UI state
        Log.d("ViewModel", "Updating UI state with swapped/moved list. Final count: ${finalSlotsAfterMove.size}")
        // finalSlotsAfterMove.forEachIndexed { index, slot -> Log.v("ViewModel", " Final List [$index]: ${slot.startTime} - ${slot.course?.let { c -> if (c is Course.Theory) c.name else (c as Course.Lab).batch1Subject } ?: "EMPTY"}") } // Verbose logging if needed

        _uiState.update {
            // Ensure we create a new state object with the updated list
            it.copy(timeSlots = finalSlotsAfterMove)
        }
        Log.i("ViewModel", "Local move/swap UI update complete.")
        // NOTE: No API call here. Persistence would require separate logic.
    }

} // End ViewModel