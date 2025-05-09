package com.lonecode.timetablecard


import androidx.lifecycle.viewModelScope
import com.example.timetable.Course
import com.example.timetable.TimeSlot
import com.google.gson.Gson
import com.lonecode.alert.DialogInputData
// Assuming DialogInputData is defined in the same package or imported correctly
// Use the correct import for DialogInputData if it's different
import com.lonecode.alert.DialogMode// Import your DialogMode
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.ProfessorModel
import com.lonecode.data.models.Subject
import com.lonecode.data.models.SubjectApiResponse
import com.lonecode.data.models.timetable.Slot
import com.lonecode.data.models.timetable.SwapRequest
import com.lonecode.data.models.timetable.SwapResponse
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.home.WeekdayTab
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID
import kotlin.math.abs

class TimetableViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TimetableUiState())
    val uiState: StateFlow<TimetableUiState> = _uiState.asStateFlow()

    private val timetableDataCache = mutableMapOf<Pair<String, WeekdayTab>, List<TimeSlot>>()
    private val timetableApi = RetrofitInstance.api
    private var overlayDismissJob: Job? = null

    companion object {
        const val RECESS_START_TIME = "13:30"
        const val RECESS_END_TIME = "14:00"
        const val RECESS_SLOT_ID = -1
        const val EMPTY_SLOT_ID_PREFIX = -10 // Start negative IDs for empty slots from here

        // Define the standard time slots for a day (excluding Recess)
        // Adjust these times based on your actual schedule structure
        val STANDARD_SLOT_TIMES = listOf(
            "10:30" to "11:30",
            "11:30" to "12:30",
            "12:30" to "13:30",
            // Recess (13:30 - 14:00) is handled separately
            "14:00" to "15:00",
            "15:00" to "16:00",
            "16:00" to "17:00"
            // Add more slots if needed (e.g., earlier or later)
        )
    }

    init {
        Log.d("ViewModel", "Initializing TimetableViewModel")
        // Set initial semester from shared prefs if available, otherwise use default
        // val initialSemester = sharedPrefsManager.getSem() ?: _uiState.value.selectedSemester // Example
        // _uiState.update { it.copy(selectedSemester = initialSemester) } // Update state if needed before loading
        loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay)
        loadDropdownDataIfNeeded()
    }

    // --- Core Data Loading Function (MODIFIED) ---
    private fun loadTimetableData(uiSemester: String, uiDay: WeekdayTab) {
        val cacheKey = Pair(uiSemester, uiDay)
        Log.d("TimetableViewModel", "loadTimetableData called for $cacheKey")
        loadDropdownDataIfNeeded(selectedSemesterForLoad = uiSemester) // Ensure dropdowns load for the *target* semester

        // 1. Check Cache
        timetableDataCache[cacheKey]?.let { cachedData ->
            Log.d("TimetableViewModel", "Cache hit for $cacheKey.")
            // Recess is already handled in cached data from previous merge/ensure steps
            val targetSemesterIndex = _uiState.value.semesters.indexOf(uiSemester).coerceAtLeast(0)
            _uiState.update { currentState ->
                currentState.copy(
                    isLoading = false,
                    timeSlots = cachedData, // Use cached data directly
                    selectedSemesterIndex = targetSemesterIndex,
                    selectedDay = uiDay,
                    showAddEditDialog = false, // Close dialogs
                    showDeleteConfirmationDialog = false
                )
            }
            Log.d("TimetableViewModel", "Loaded ${cachedData.size} slots from cache for $cacheKey.")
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

                // Map API response to UI slots (only creates slots for existing data)
                val mappedApiTimeSlots = mapApiResponseToUiTimeSlots(apiSlots, uiSemester, uiDay)
                Log.d("TimetableViewModel", "Mapped ${mappedApiTimeSlots.size} slots from API.")

                // Merge API slots with standard empty slots
                val mergedTimeSlots = mergeWithStandardSlots(mappedApiTimeSlots, uiDay)
                Log.d("TimetableViewModel", "Merged with standard slots, total: ${mergedTimeSlots.size}")

                // Ensure Recess slot is present and correct, then sort
                val finalTimeSlots = ensureFixedRecessSlot(mergedTimeSlots.toMutableList(), uiSemester, uiDay)
                Log.d("TimetableViewModel", "Ensured Recess slot, final count: ${finalTimeSlots.size}")


                // Update cache with the complete list (including empty slots)
                timetableDataCache[cacheKey] = finalTimeSlots
                Log.d("TimetableViewModel", "Updated cache for $cacheKey with ${finalTimeSlots.size} items.")

                // Update UI state
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        timeSlots = finalTimeSlots,
                        selectedSemesterIndex = targetSemesterIndex,
                        selectedDay = uiDay
                    )
                }
                Log.d("TimetableViewModel", "UI updated for $cacheKey.")

            } catch (e: Exception) {
                // ... (error handling remains the same) ...
                val errorMsg = when (e) { is IOException -> "Network Error"; is HttpException -> "Server Error ${e.code()}"; is IllegalStateException -> e.message ?: "Data Error"; else -> "Unknown Error" }
                Log.e("TimetableViewModel", "Error fetching timetable for $cacheKey: ${e.localizedMessage}", e)
                // Even on error, show empty slots for the day
                val emptySlots = mergeWithStandardSlots(emptyList(), uiDay)
                val finalEmptySlots = ensureFixedRecessSlot(emptySlots.toMutableList(), uiSemester, uiDay)
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        timeSlots = finalEmptySlots // Show empty structure
                    )
                }
                showOverlayMessage(errorMsg, Color.Red, Color.White)
            }
        }
    }

    // --- NEW Helper: Merge API data with standard slots ---
    private fun mergeWithStandardSlots(
        apiMappedSlots: List<TimeSlot>,
        day: WeekdayTab
    ): List<TimeSlot> {
        val finalSlots = mutableListOf<TimeSlot>()
        val apiSlotsMap = apiMappedSlots.associateBy { it.startTime } // Map by start time for quick lookup

        STANDARD_SLOT_TIMES.forEachIndexed { index, (start, end) ->
            val occupiedSlot = apiSlotsMap[start]
            if (occupiedSlot != null) {
                // Found a matching slot from API data
                finalSlots.add(occupiedSlot)
                Log.v("MergeSlots", "Using occupied slot for $start")
            } else {
                // No API data for this time, create an empty slot
                // Generate a unique negative ID
                val emptySlotId = EMPTY_SLOT_ID_PREFIX - index
                finalSlots.add(
                    TimeSlot(
                        id = emptySlotId, // Assign unique negative ID
                        startTime = start,
                        endTime = end,
                        course = null, // Mark as empty
                        day = day
                    )
                )
                Log.v("MergeSlots", "Created empty slot for $start with ID $emptySlotId")
            }
        }
        return finalSlots // Return the merged list (still needs recess + sorting)
    }


    // --- API to UI Mapping (Keep your corrected version) ---
    private fun mapApiResponseToUiTimeSlots(apiSlots: List<Slot>, uiSemester: String, uiDay: WeekdayTab): List<TimeSlot> {
        // ... (Your existing, corrected mapping logic) ...
        if (apiSlots.isNullOrEmpty()) return emptyList()
        val validApiSlots = apiSlots.filter {
            !it.timeSlotString.isNullOrBlank() && !it.lectureType.equals("Recess", ignoreCase = true)
        }
        val groupedByTime = validApiSlots.groupBy { it.timeSlotString!! }
        val resultTimeSlots = mutableListOf<TimeSlot>()
        Log.d("mapApi", "Processing ${groupedByTime.size} time groups for $uiDay")
        for ((timeSlotString, slotsInGroup) in groupedByTime) {
            val (startTime, endTime) = parseTimeSlotString(timeSlotString)
            if (startTime == null || endTime == null) { Log.w("mapApi", "Skipping group due to invalid time string: $timeSlotString"); continue }
            val representativeSlot = slotsInGroup.first(); val backendSlotId = representativeSlot.id
            try { /* ... your existing when block for Theory/Practical mapping ... */
                var courseForSlot: Course? = null
                when {
                    representativeSlot.lectureType.equals("Theory", ignoreCase = true) -> { /* ... theory mapping ... */
                        if (slotsInGroup.size > 1) { Log.w("mapApi", "Warning: Multiple slots for Theory: $timeSlotString") }
                        val uiLocation = representativeSlot.professorCode ?: "Classroom"
                        courseForSlot = Course.Theory( id = "C-${representativeSlot.subjectCode ?: "NA"}-$startTime-${UUID.randomUUID()}", name = representativeSlot.subject ?: "Unknown Theory", code = representativeSlot.subjectCode ?: "N/A", professor = representativeSlot.professorCode ?: "N/A", location = uiLocation, color = generateColorFromText(representativeSlot.subjectCode ?: representativeSlot.subject) )
                        Log.d("mapApi", "Mapped Theory: ${courseForSlot.name} at $startTime")
                    }
                    representativeSlot.lectureType.equals("Practical", ignoreCase = true) -> { /* ... practical mapping ... */
                        val batch1Slot = slotsInGroup.find { it.batch.equals("Batch1", ignoreCase = true) }
                        val batch2Slot = slotsInGroup.find { it.batch.equals("Batch2", ignoreCase = true) }
                        if (batch1Slot != null && batch2Slot != null) {
                            val b1SubName = batch1Slot.subject ?: "B1 Subject?"; val b1ProfCode = batch1Slot.professorCode; val b1SubCode = batch1Slot.subjectCode; val b1BatchId = batch1Slot.batch
                            val b2SubName = batch2Slot.subject ?: "B2 Subject?"; val b2ProfCode = batch2Slot.professorCode; val b2SubCode = batch2Slot.subjectCode; val b2BatchId = batch2Slot.batch
                            val uiLocation = b1ProfCode ?: b2ProfCode ?: "Lab"
                            courseForSlot = Course.Lab( id = "L-${b1SubCode ?: "NA"}-${b2SubCode ?: "NA"}-$startTime-${UUID.randomUUID()}", batch1Subject = b1SubName, batch1Professor = b1ProfCode ?: "NA", batch1SubjectCode = b1SubCode, batch1BatchIdentifier = b1BatchId ?: "Batch1", batch2Subject = b2SubName, batch2Professor = b2ProfCode ?: "NA", batch2SubjectCode = b2SubCode, batch2BatchIdentifier = b2BatchId ?: "Batch2", location = uiLocation, color = generateColorFromText("$b1SubName/$b2SubName") )
                            Log.d("mapApi", "Mapped Lab (B1/B2 distinct): ${b1SubName}/${b2SubName} at $startTime")
                        } else {
                            val subName = representativeSlot.subject ?: "Practical?"; val profCode = representativeSlot.professorCode; val subCode = representativeSlot.subjectCode; val batchId = representativeSlot.batch ?: "All"; val uiLocation = profCode ?: "Lab"
                            courseForSlot = Course.Lab( id = "L-${subCode ?: "NA"}-SINGLE-$startTime-${UUID.randomUUID()}", batch1Subject = subName, batch1Professor = profCode ?: "NA", batch1SubjectCode = subCode, batch1BatchIdentifier = batchId, batch2Subject = subName, batch2Professor = profCode ?: "NA", batch2SubjectCode = subCode, batch2BatchIdentifier = batchId, location = uiLocation, color = generateColorFromText(subName) )
                            Log.d("mapApi", "Mapped Lab (Single/All Batch): $subName at $startTime, Batch: $batchId")
                        }
                    }
                    else -> { Log.w("mapApi", "Unhandled lecture type '${representativeSlot.lectureType}' for time slot $timeSlotString") }
                }
                if (courseForSlot != null) { resultTimeSlots.add( TimeSlot(id = backendSlotId, startTime = startTime, endTime = endTime, course = courseForSlot, day = uiDay) ) }
            } catch (mapE: Exception) { Log.e("mapApi", "Error mapping group for time $timeSlotString: ${mapE.message}", mapE) }
        }
        Log.d("mapApi", "Finished mapping. ${resultTimeSlots.size} UI TimeSlots created.")
        return resultTimeSlots
    }


    // --- Recess Handling & Helpers (Keep as is - ensureFixedRecessSlot also sorts) ---
    private fun ensureFixedRecessSlot(slots: MutableList<TimeSlot>, uiSemester: String, uiDay: WeekdayTab): List<TimeSlot> {
        // ... (Your existing logic to add/correct Recess slot) ...
        val recessIndex = slots.indexOfFirst { it.startTime == RECESS_START_TIME };
        if (recessIndex != -1) { /* ... Correct existing ... */
            val existingRecess = slots[recessIndex]
            if (existingRecess.course != null || existingRecess.id != RECESS_SLOT_ID) { // Also check ID just in case
                slots[recessIndex] = TimeSlot( id = RECESS_SLOT_ID, startTime = RECESS_START_TIME, endTime = RECESS_END_TIME, course = null, day = uiDay )
                Log.d("RecessCheck", "Corrected existing Recess slot.")
            }
        } else { /* ... Add new ... */
            slots.add( TimeSlot( id = RECESS_SLOT_ID, startTime = RECESS_START_TIME, endTime = RECESS_END_TIME, course = null, day = uiDay ) )
            Log.d("RecessCheck", "Added new Recess slot.")
        }
        // Always sort by start time *after* ensuring Recess is present
        return slots.sortedBy { it.startTime }
    }
    private fun parseTimeSlotString(timeSlotString: String?): Pair<String?, String?> { /* ... same ... */
        if (timeSlotString.isNullOrBlank()) return Pair(null, null); return try { val p = timeSlotString.split("-").map { it.trim() }; if (p.size == 2) Pair(p[0].split(":").take(2).joinToString(":"), p[1].split(":").take(2).joinToString(":")) else Pair(null, null) } catch (e: Exception) { Pair(null, null) }
    }
    private fun generateColorFromText(text: String?): Color { /* ... same ... */
        val vt = text ?: "def"; val h = vt.hashCode(); val r = (h*13 and 0xFF0000 shr 16).coerceIn(50,210); val g = (h*29 and 0x00FF00 shr 8).coerceIn(50,210); val b = (h*41 and 0x0000FF).coerceIn(50,210); return Color(r,g,b)
    }

    // --- Semester/Day Selection (Keep as is) ---
    fun selectSemester(semester: String) { /* ... same ... */
        if (semester != _uiState.value.selectedSemester && _uiState.value.semesters.contains(semester)) {
            Log.d("VM", "Semester selected - $semester")
            clearCacheForSemesterChange()
            loadTimetableData(semester, _uiState.value.selectedDay)
            loadDropdownDataIfNeeded(forceReload = true, selectedSemesterForLoad = semester)
        }
    }
    fun selectPreviousSemester() { /* ... same ... */ val i = _uiState.value.selectedSemesterIndex; if (i > 0) selectSemester(_uiState.value.semesters[i - 1]) }
    fun selectNextSemester() { /* ... same ... */ val i = _uiState.value.selectedSemesterIndex; val s = _uiState.value.semesters; if (i < s.lastIndex) selectSemester(s[i + 1]) }
    fun selectDay(day: WeekdayTab) { /* ... same ... */ if (day != _uiState.value.selectedDay) loadTimetableData(_uiState.value.selectedSemester, day) }
    private fun clearCacheForSemesterChange() { /* ... same ... */ timetableDataCache.clear(); Log.d("VM", "Cache cleared for semester change.") }


    // --- Dialog Management (Keep as is) ---
    fun onAddSlotClicked(slot: TimeSlot) { /* ... same ... */
        Log.d("ViewModel", "Add requested for slot: ${slot.startTime} on ${slot.day} (ID: ${slot.id})") // Log ID
        _uiState.update { it.copy(showAddEditDialog = true, dialogMode = DialogMode.ADD, dialogTargetSlot = slot, dialogInitialData = null, isSavingSlot = false) }
        loadDropdownDataIfNeeded()
    }
    fun onEditSlotClicked(course: Course, slot: TimeSlot) { /* ... same ... */
        Log.d("ViewModel", "Edit requested for course: ${course.id} in slot ${slot.startTime} (ID: ${slot.id})")
        // ... rest of the function ...
        val initialData = createInitialDataForEdit(course)
        if (initialData == null && _uiState.value.subjects.isNotEmpty() && _uiState.value.professors.isNotEmpty()) { /* ... error ... */ return }
        if (initialData == null) { Log.w("ViewModel", "Dropdowns not loaded/lookup failed. Opening edit dialog potentially empty.") }
        else { Log.d("ViewModel", "Successfully created initial data for edit: $initialData") }
        _uiState.update { it.copy(showAddEditDialog = true, dialogMode = DialogMode.EDIT, dialogTargetSlot = slot, dialogInitialData = initialData, isSavingSlot = false) }
        loadDropdownDataIfNeeded()
    }
    fun onDeleteSlotClicked(course: Course, slot: TimeSlot) { /* ... same ... */
        if (slot.id == RECESS_SLOT_ID || slot.startTime == RECESS_START_TIME) { /* ... prevent delete ... */ return }; Log.d("VM", "Delete requested for course: ${course.id}"); _uiState.update { it.copy(showDeleteConfirmationDialog = true, slotToDelete = slot, isDeletingSlot = false) }
    }
    fun dismissAddEditDialog() { /* ... same ... */ _uiState.update { it.copy(showAddEditDialog = false, dialogTargetSlot = null, dialogInitialData = null, isSavingSlot = false) }; Log.d("VM", "Add/Edit dialog dismissed.") }
    fun dismissDeleteDialog() { /* ... same ... */ _uiState.update { it.copy(showDeleteConfirmationDialog = false, slotToDelete = null, isDeletingSlot = false) }; Log.d("VM", "Delete dialog dismissed.") }
    private fun createInitialDataForEdit(course: Course): DialogInputData? { /* ... same ... */ return try { when (course) { is Course.Theory -> { val subj = _uiState.value.subjects.find { it.name == course.name && it.code == course.code }; val prof = _uiState.value.professors.find { it.code == course.professor }; DialogInputData("Theory", subj?.id, prof?.id) } is Course.Lab -> { val s1 = _uiState.value.subjects.find { it.name == course.batch1Subject }; val p1 = _uiState.value.professors.find { it.code == course.batch1Professor }; val s2 = _uiState.value.subjects.find { it.name == course.batch2Subject }; val p2 = _uiState.value.professors.find { it.code == course.batch2Professor }; DialogInputData("Practical", s1?.id, p1?.id, s2?.id, p2?.id) } } } catch (e: Exception) { Log.e("createInitialData", "Exception: ${e.message}", e); null } }

    // --- API Interactions ---
    fun confirmDeleteSlot() { /* ... same ... */
        val slotToDelete = _uiState.value.slotToDelete ?: return
        if (slotToDelete.id < 0) { // Cannot delete non-backend slots (empty/recess)
            showOverlayMessage("Cannot delete this slot.", Color.Yellow, Color.Black)
            dismissDeleteDialog()
            return
        }
        // ... rest of existing delete logic ...
        val courseToDelete = slotToDelete.course ?: return; Log.d("ViewModel", "Confirming delete for UI Course: ${courseToDelete.id}")
        val batchIdentifiersToDelete = mutableListOf<String>(); if (courseToDelete is Course.Theory) { batchIdentifiersToDelete.add("All") } else if (courseToDelete is Course.Lab) { batchIdentifiersToDelete.add(courseToDelete.batch1BatchIdentifier); if (courseToDelete.batch2BatchIdentifier != courseToDelete.batch1BatchIdentifier) { batchIdentifiersToDelete.add(courseToDelete.batch2BatchIdentifier) } }
        var error: String? = ""
        if (batchIdentifiersToDelete.isEmpty()) { Log.e("VM", "Delete aborted: Could not determine batch identifiers."); showOverlayMessage("Error identifying item type", Color.Red, Color.White); dismissDeleteDialog(); return }
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingSlot = true) }; var success = true; var firstErrorMsg = "Failed to remove class"
            try {
                Log.d("VM", "Delete coroutine started for batches: $batchIdentifiersToDelete")
                withContext(Dispatchers.IO) {
                    batchIdentifiersToDelete.forEach { batchId ->
                        val slotObjectToSend = createBackendSlotObjectForDelete( slotToDelete, courseToDelete, _uiState.value.selectedSemester, batchId )
                        if (slotObjectToSend == null) { firstErrorMsg = "Error preparing delete for batch $batchId"; success = false; return@withContext }
                        Log.d("VM", "IO: Calling deleteSlot(@HTTP) for Batch '$batchId'")
                        try {
                            val response = timetableApi.deleteSlot(slotObjectToSend)
                            if (!response.isSuccessful) { if (success) { error = "Error removing class (Code: ${response.code()}) on batch $batchId" }; success = false; Log.e("VM", "$error - Resp: ${response.errorBody()?.string()}"); return@withContext }
                            else { Log.i("VM", "Delete API OK for Batch '$batchId' (Code: ${response.code()})") }
                        } catch (apiError: Exception) { if (success) { error = when(apiError) { is IOException -> "Network error"; else -> "Delete error on batch $batchId" } }; success = false; throw apiError }
                    }
                }
            } catch (e: Exception) { Log.e("VM", "!!! Exception during delete process: ${e.message}", e); if (success) { error = when(e) { is IOException -> "Network error"; is IllegalStateException -> e.message ?: "Data error"; else -> "Delete process error" } }; success = false }
            finally {
                Log.d("VM", "Delete finally block. Success: $success.")
                _uiState.update { it.copy(isDeletingSlot = false) }
                if (success) { showOverlayMessage("Class removed", Color.Green, Color.Black); clearCacheForSlot(slotToDelete); loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay) }
                else { if (!error.isNullOrEmpty()) { showOverlayMessage(error!!, Color.Red, Color.White) } else { showOverlayMessage(firstErrorMsg, Color.Red, Color.White) } }
                dismissDeleteDialog()
            }
        }
    }
    private fun createBackendSlotObjectForDelete( /* ... same ... */ uiTimeSlot: TimeSlot, uiCourse: Course, semesterName: String, batchIdentifier: String ): Slot? {
        val semesterApi = mapUiSemesterToApiString(semesterName) ?: return null; val dayApi = mapWeekdayTabToApiString(uiTimeSlot.day); val timeSlotApi = "${uiTimeSlot.startTime}:00 - ${uiTimeSlot.endTime}:00"
        return try { when (uiCourse) {
            is Course.Theory -> Slot( id = uiTimeSlot.id, semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi, lectureType = "Theory", subject = uiCourse.name, subjectCode = uiCourse.code.takeIf { it != "N/A" }, professorCode = uiCourse.professor.takeIf { it != "N/A" }, batch = batchIdentifier, professorName = findProfessorName(uiCourse.professor) )
            is Course.Lab -> { /* ... logic to find correct subject/prof based on batchIdentifier ... */
                val subjectName: String; val subjectCode: String?; val professorCode: String?; val professorName: String?
                if (batchIdentifier.equals(uiCourse.batch1BatchIdentifier, ignoreCase = true)) { subjectName = uiCourse.batch1Subject; subjectCode = uiCourse.batch1SubjectCode?.takeIf { it != "N/A" } ?: findSubjectCode(subjectName)?.takeIf { it != "N/A" }; professorCode = uiCourse.batch1Professor.takeIf { it != "N/A" }; professorName = findProfessorName(uiCourse.batch1Professor) }
                else if (batchIdentifier.equals(uiCourse.batch2BatchIdentifier, ignoreCase = true)) { subjectName = uiCourse.batch2Subject; subjectCode = uiCourse.batch2SubjectCode?.takeIf { it != "N/A" } ?: findSubjectCode(subjectName)?.takeIf { it != "N/A" }; professorCode = uiCourse.batch2Professor.takeIf { it != "N/A" }; professorName = findProfessorName(uiCourse.batch2Professor) }
                else { Log.w("VM", "Delete object creation: BatchIdentifier '$batchIdentifier' didn't match B1/B2. Using B1 details."); subjectName = uiCourse.batch1Subject; subjectCode = uiCourse.batch1SubjectCode?.takeIf { it != "N/A" } ?: findSubjectCode(subjectName)?.takeIf { it != "N/A" }; professorCode = uiCourse.batch1Professor.takeIf { it != "N/A" }; professorName = findProfessorName(uiCourse.batch1Professor) }
                Slot( id = uiTimeSlot.id, semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi, lectureType = "Practical", subject = subjectName, subjectCode = subjectCode, professorCode = professorCode, batch = batchIdentifier, professorName = professorName )
            } } } catch (e: Exception) { Log.e("VM", "Err createBackendSlotForDelete: ${e.message}"); null }
    }

    // --- Save Slot (MODIFIED for ADD mode ID handling) ---
    fun saveSlot(inputData: DialogInputData) {
        val targetSlot = _uiState.value.dialogTargetSlot ?: return
        val mode = _uiState.value.dialogMode
        val semesterName = _uiState.value.selectedSemester
        Log.d("ViewModel", "Attempting to ${mode.name.lowercase()} slot at ${targetSlot.startTime} (Target ID: ${targetSlot.id})") // Log target ID

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingSlot = true) }; var success = false; val op = mode.name.lowercase(); var errorMsg = "Failed to $op class"
            try {
                // --- Step 1: Prepare NEW slot data (Pass mode to helper) ---
                val newBackendSlots = createBackendSlotsForSave(inputData, targetSlot, semesterName, mode) // Pass mode
                if (newBackendSlots.isEmpty()) throw IllegalStateException("Could not prepare data for saving.")

                // --- Step 2: Perform API Operations ---
                withContext(Dispatchers.IO) {
                    // --- EDIT Mode: Delete Original Slot(s) First ---
                    if (mode == DialogMode.EDIT) {
                        val originalCourse = targetSlot.course ?: throw IllegalStateException("Original course missing.")
                        // Ensure we only try to delete if the original slot has a valid backend ID
                        if (targetSlot.id < 0) throw IllegalStateException("Cannot edit a slot without a valid backend ID.")

                        // ... (existing delete logic within EDIT mode remains the same) ...
                        val slotsToDelete = mutableListOf<Slot?>()
                        if (originalCourse is Course.Theory) { slotsToDelete.add(createBackendSlotObjectForDelete(targetSlot, originalCourse, semesterName, "All")) }
                        else if (originalCourse is Course.Lab) { slotsToDelete.add(createBackendSlotObjectForDelete(targetSlot, originalCourse, semesterName, originalCourse.batch1BatchIdentifier)); if (originalCourse.batch1BatchIdentifier != originalCourse.batch2BatchIdentifier) { slotsToDelete.add(createBackendSlotObjectForDelete(targetSlot, originalCourse, semesterName, originalCourse.batch2BatchIdentifier)) } }
                        val validSlotsToDelete = slotsToDelete.filterNotNull(); if (validSlotsToDelete.isEmpty() && slotsToDelete.isNotEmpty()){ throw IllegalStateException("Could not prepare original slot object(s) for delete.") }
                        Log.d("VM", "Update Step 1: Deleting original slots: $validSlotsToDelete")
                        validSlotsToDelete.forEach { slotToDeleteObject -> /* ... delete API call ... */ Log.d("VM", "Deleting: $slotToDeleteObject"); val delResp = timetableApi.deleteSlot(slotToDelete = slotToDeleteObject); if (!delResp.isSuccessful) { errorMsg = "Update Error: Removing old failed for batch ${slotToDeleteObject.batch} (Code: ${delResp.code()})"; Log.e("VM", errorMsg); throw HttpException(delResp) }; Log.i("VM", "Delete successful for batch ${slotToDeleteObject.batch}") }
                        Log.i("VM", "Update Step 1: All Deletes successful.")
                    } // --- End EDIT Mode Delete Step ---

                    // --- ADD Operation (Common to ADD and Step 2 of EDIT) ---
                    // The newBackendSlots created by createBackendSlotsForSave
                    // will have id=null if mode was ADD.
                    Log.d("VM", "${if (mode == DialogMode.EDIT) "Update Step 2" else "Add Step 1"}: Adding slots $newBackendSlots")
                    var addCount = 0
                    newBackendSlots.forEach { slotToAdd ->
                        Log.d("VM", "Attempting add: $slotToAdd") // Slot ID should be null here if mode was ADD
                        val addResp = timetableApi.addSlot(slotToAdd) // API call for adding
                        if (!addResp.isSuccessful) { errorMsg = "Error ${if (mode == DialogMode.EDIT) "adding updated" else "adding new"} class (Code: ${addResp.code()})"; Log.e("VM", "$errorMsg - Body: ${slotToAdd}"); throw HttpException(addResp) }
                        Log.i("VM", "Add successful for $slotToAdd"); addCount++
                    }
                    success = addCount == newBackendSlots.size

                } // End withContext(Dispatchers.IO)

            } catch (e: Exception) { /* ... (Exception handling as before) ... */ Log.e("VM", "Exception during $op slot: ${e.message}", e); if (e is IllegalStateException) errorMsg = e.message ?: "Data error" else if (e !is HttpException) errorMsg = if (e is IOException) "Network error" else "Unexpected error"; success = false }
            finally { /* ... (Finally block as before) ... */ _uiState.update { it.copy(isSavingSlot = false) }; if (success) { showOverlayMessage("Class ${op}ed", Color.Green, Color.Black); dismissAddEditDialog(); clearCacheForSlot(targetSlot); loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay) } else { showOverlayMessage(errorMsg, Color.Red, Color.White) } }
        } // End viewModelScope.launch
    }

    // --- Helper: Create Backend Slot(s) for SAVE (MODIFIED) ---
    // Now accepts DialogMode to handle ID correctly for ADD vs EDIT
    // --- Helper: Create Backend Slot(s) for SAVE (CORRECTED ID Handling) ---
    private fun createBackendSlotsForSave(
        inputData: DialogInputData,
        targetSlot: TimeSlot, // UI slot (might have negative ID if empty)
        semesterName: String,
        mode: DialogMode // Keep parameter
    ): List<Slot> {
        val semesterApi = mapUiSemesterToApiString(semesterName) ?: return emptyListLog("Semester map failed")
        val dayApi = mapWeekdayTabToApiString(targetSlot.day)
        val timeSlotApi = "${targetSlot.startTime}:00 - ${targetSlot.endTime}:00" // Ensure format matches backend

        // Lookup subject and professor details
        val sub1 = _uiState.value.subjects.find { it.id == inputData.subject1Id }
        val prof1 = _uiState.value.professors.find { it.id == inputData.professor1Id }
        if (sub1 == null || prof1 == null) return emptyListLog("S1/P1 lookup failed (IDs: ${inputData.subject1Id}/${inputData.professor1Id})")

        val slots = mutableListOf<Slot>()
        try {
            // --- Determine the ID to use (MUST be Int) ---
            val idForApiCall: Int // Now declared as non-nullable Int

            if (mode == DialogMode.ADD) {
                // For ADD mode, send 0 (or the value your backend expects for a NEW record).
                // Assuming 0 signifies "create new" to the backend.
                idForApiCall = 0 // <<< SET ID TO 0 (or backend default) FOR ADD
                Log.d("SaveHelper", "Mode is ADD, setting ID to $idForApiCall for API call.")
            } else { // mode == DialogMode.EDIT

                if (targetSlot.id <= 0) { // Check against 0 as well, since 0 might mean "new"
                    Log.e("SaveHelper", "Mode is EDIT, but targetSlot ID is invalid (${targetSlot.id}). Cannot proceed.")
                    return emptyListLog("Invalid target ID for edit")
                }
                idForApiCall = targetSlot.id
                Log.d("SaveHelper", "Mode is EDIT, using target ID $idForApiCall for API call.")
            }

            // --- Construct Slot objects using the non-nullable idForApiCall ---
            if (inputData.lectureType.equals("Theory", ignoreCase = true)) {
                slots.add(
                    Slot(
                        id = idForApiCall, // Use the Int ID
                        semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi,
                        lectureType = "Theory",
                        subject = sub1.name, subjectCode = sub1.code,
                        professorCode = prof1.code, batch = "All",
                        professorName = prof1.name
                        // Add other required Slot fields...
                    )
                )
                Log.d("SaveHelper", "Prepared Theory slot: ${slots.last()}")
            } else if (inputData.lectureType.equals("Practical", ignoreCase = true)) {
                val sub2 = _uiState.value.subjects.find { it.id == inputData.subject2Id }
                val prof2 = _uiState.value.professors.find { it.id == inputData.professor2Id }
                if (sub2 == null || prof2 == null) return emptyListLog("S2/P2 lookup failed (IDs: ${inputData.subject2Id}/${inputData.professor2Id})")

                // Batch 1 (Use the same determined Int ID)
                slots.add(
                    Slot(
                        id = idForApiCall, // Use the Int ID
                        semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi,
                        lectureType = "Practical",
                        subject = sub1.name, subjectCode = sub1.code,
                        professorCode = prof1.code, batch = "Batch1",
                        professorName = prof1.name
                        // Add other fields...
                    )
                )
                // Batch 2 (Use the same determined Int ID)
                // Note: Backend needs to handle this - either it ignores the ID on the second
                // object during an ADD, or it uses the ID for an UPDATE on both.
                slots.add(
                    Slot(
                        id = idForApiCall, // Use the Int ID
                        semester = semesterApi, day = dayApi, timeSlotString = timeSlotApi,
                        lectureType = "Practical",
                        subject = sub2.name, subjectCode = sub2.code,
                        professorCode = prof2.code, batch = "Batch2",
                        professorName = prof2.name
                        // Add other fields...
                    )
                )
                Log.d("SaveHelper", "Prepared Practical slots: $slots")
            } else {
                return emptyListLog("Unknown lecture type: ${inputData.lectureType}")
            }
        } catch (e: Exception) {
            Log.e("VM", "Err createBackendSlotsForSave: ${e.message}", e)
            return emptyList()
        }
        return slots
    }

    private fun emptyListLog(message: String): List<Slot> { Log.e("VM", "createBackendSlotsForSave failed: $message"); return emptyList() }


    // --- Mapping Helpers & Dropdown Loader (Keep as is) ---
    private fun mapUiSemesterToApiString(uiSemester: String): String? { /* ... same ... */ return when (uiSemester) { "Sem 1"->"First"; "Sem 2"->"Second"; "Sem 3"->"Third"; "Sem 4"->"Fourth"; "Sem 5"->"Fifth"; "Sem 6"->"Sixth"; "Sem 7"->"Seventh"; "Sem 8"->"Eighth"; else -> null } }
    private fun mapWeekdayTabToApiString(day: WeekdayTab): String { /* ... same ... */ return when (day) { WeekdayTab.MON -> "Monday"; WeekdayTab.TUE -> "Tuesday"; WeekdayTab.WED -> "Wednesday"; WeekdayTab.THU -> "Thursday"; WeekdayTab.FRI -> "Friday"; WeekdayTab.SAT -> "Saturday" } }
    private fun findSubjectCode(subjectName: String?): String? { /* ... same ... */ return _uiState.value.subjects.find { it.name == subjectName }?.code } // Removed ?: "NA" - let null be null
    private fun findProfessorName(professorCode: String?): String? { /* ... same ... */ return _uiState.value.professors.find { it.code == professorCode }?.name }
    private fun loadDropdownDataIfNeeded(forceReload: Boolean = false, selectedSemesterForLoad: String = _uiState.value.selectedSemester) { /* ... same ... */
        if (!forceReload && (_uiState.value.subjects.isNotEmpty() && _uiState.value.professors.isNotEmpty()) || _uiState.value.isLoadingDropdownData) { Log.v("Dropdown", "Skipping load."); return }
        if (forceReload) { Log.d("VM", "Force reload dropdowns."); _uiState.update { it.copy(subjects = emptyList(), professors = emptyList()) } } // Clear both on force reload
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDropdownData = true) }
            Log.d("ViewModel", "Loading dropdown data for semester: $selectedSemesterForLoad")
            try {
                val profsDeferred = async(Dispatchers.IO) { if (_uiState.value.professors.isEmpty() || forceReload) timetableApi.getProfessors() else _uiState.value.professors }
                val semApiString = mapUiSemesterToApiString(selectedSemesterForLoad) ?: throw IllegalStateException("Invalid semester: $selectedSemesterForLoad")
                val semInt = when(semApiString){ "First"->1; "Second"->2; "Third"->3; "Fourth"->4; "Fifth"->5; "Sixth"->6; "Seventh"->7; "Eighth"->8; else -> throw IllegalStateException("Cannot map API sem string '$semApiString'") }
                Log.d("ViewModel", "Dropdown Fetch Params -> UI Sem: $selectedSemesterForLoad, API String: $semApiString, INT Param: $semInt")
                val subsDeferred = async(Dispatchers.IO) { timetableApi.getSubjectsForSemester(semInt) }

                val profs = profsDeferred.await(); val subsResponse = subsDeferred.await()

                // Check if the response structure is SubjectApiResponse
                if (subsResponse is SubjectApiResponse) {
                    _uiState.update {
                        it.copy(
                            subjects = subsResponse.subjects.sortedBy(Subject::name), // Access subjects list
                            professors = profs.sortedBy(ProfessorModel::name),
                            isLoadingDropdownData = false
                        )
                    }
                    Log.d("ViewModel", "Dropdown data loaded successfully for $selectedSemesterForLoad. Subs: ${subsResponse.subjects.size}, Profs: ${profs.size}")
                } else {
                    Log.e("ViewModel", "Unexpected response type for subjects: ${subsResponse::class.java.name}")
                    throw IllegalStateException("Incorrect data structure for subjects")
                }
            } catch (e: Exception) { Log.e("ViewModel", "Error loading dropdown data: ${e.message}", e); _uiState.update { it.copy(isLoadingDropdownData = false) }; showOverlayMessage("Failed to load subjects/professors", Color.Red, Color.White)}
        }
    }
    private fun clearCacheForSlot(slot: TimeSlot) { timetableDataCache.remove(Pair(_uiState.value.selectedSemester, slot.day)); Log.d("VM", "Cache cleared for ${_uiState.value.selectedSemester}/${slot.day}") }

    // --- Overlay Message Management (Keep as is) ---
    private fun showOverlayMessage(text: String, backgroundColor: Color, textColor: Color) { /* ... same ... */ overlayDismissJob?.cancel(); val nm = TimetableOverlayMessage(text=text, backgroundColor=backgroundColor, textColor=textColor); _uiState.update { it.copy(overlayMessage = nm) }; overlayDismissJob = viewModelScope.launch { delay(3000L); if (_uiState.value.overlayMessage?.id == nm.id) _uiState.update { it.copy(overlayMessage = null) } } }
    fun dismissOverlayMessage() { /* ... same ... */ overlayDismissJob?.cancel(); _uiState.update { it.copy(overlayMessage = null) } }

    // --- Drag/Drop (Keep your existing swap logic) ---
    fun moveOrSwapSlotItem(draggedIndex: Int, targetIndex: Int, bgColor: Color, textColor: Color, errorBg: Color, errorText: Color) { /* ... your existing swap logic ... */
        val currentSemester = _uiState.value.selectedSemester; val currentDay = _uiState.value.selectedDay; Log.i("ViewModel", "Attempting SWAP: $draggedIndex <-> $targetIndex for $currentSemester / $currentDay")
        val originalSlots = _uiState.value.timeSlots
        if (draggedIndex == targetIndex || draggedIndex !in originalSlots.indices || targetIndex !in originalSlots.indices) { Log.w("ViewModel", "Invalid indices."); if (draggedIndex != targetIndex) showOverlayMessage("Invalid drop position", errorBg, errorText); return }
        val draggedSlot = originalSlots[draggedIndex]; val targetSlot = originalSlots[targetIndex]
        // Allow swapping empty slots, but not Recess
        if (draggedSlot.id == RECESS_SLOT_ID || targetSlot.id == RECESS_SLOT_ID) { Log.w("ViewModel", "Attempted swap involving Recess."); showOverlayMessage("Cannot swap with Recess Break", errorBg, errorText); return }
        // Need valid backend IDs to perform API swap
        if (draggedSlot.id < 0 || targetSlot.id < 0) { Log.w("ViewModel", "Attempted swap involving an empty slot without a backend ID."); showOverlayMessage("Cannot swap empty slots yet", errorBg, errorText); return } // Prevent API call for now if empty slots involved

        Log.d("ViewModel", "Validation passed for swap.")
        val idDragged = draggedSlot.id; val idTarget = targetSlot.id
        // Optimistic UI Update
        val locallySwappedSlots = originalSlots.toMutableList().apply { val tempCourse = this[draggedIndex].course; this[draggedIndex] = this[draggedIndex].copy(course = this[targetIndex].course); this[targetIndex] = this[targetIndex].copy(course = tempCourse) }.toList()
        val cacheKey = Pair(currentSemester, currentDay); timetableDataCache[cacheKey] = locallySwappedSlots
        _uiState.update { it.copy(timeSlots = locallySwappedSlots, isSavingSlot = true) }; Log.d("ViewModel", "Local UI updated optimistically.")
        // API Call
        viewModelScope.launch {
            var success = false; var messageFromServer = "Slots swapped"; var errorMsg = "Failed to swap slots on server"
            try {
                Log.d("ViewModel", "Starting API sync for swap...")
                val payload = SwapRequest(slot1Id = idDragged, slot2Id = idTarget)
                Log.d("ViewModel", "Prepared API Payload: $payload")
                withContext(Dispatchers.IO) {
                    Log.i("ViewModel", "Calling swapTimetableSlots API...")
                    val response = timetableApi.swapTimetableSlots(payload)
                    Log.i("ViewModel", "API call finished.")
                    if (response.isSuccessful && response.body() != null) {
                        success = true; messageFromServer = response.body()?.message ?: "Slots swapped successfully"; Log.i("ViewModel", "Swap successful: ${response.body()?.message}")
                    } else {
                        val errorBody = response.errorBody()?.string(); val parsedError = try { Gson().fromJson(errorBody, SwapResponse::class.java)?.error } catch (e: Exception) { null }; errorMsg = parsedError ?: errorBody ?: "Unknown swap error (Code: ${response.code()})"; Log.e("ViewModel", "Swap failed: $errorMsg"); throw HttpException(response)
                    }
                }
            } catch (e: Exception) { Log.e("ViewModel", "Exception during swap sync: ${e.message}", e); success = false; if (e !is HttpException) { errorMsg = if (e is IOException) "Network error" else "Unexpected swap error" } }
            finally {
                Log.d("ViewModel", "Swap sync finally block. Success: $success.")
                _uiState.update { it.copy(isSavingSlot = false) }
                if (success) { showOverlayMessage(messageFromServer, bgColor, textColor); clearCacheForSlot(draggedSlot); loadTimetableData(currentSemester, currentDay) }
                else { showOverlayMessage(errorMsg, errorBg, errorText); Log.w("ViewModel", "Swap sync failed. Reloading data to revert."); clearCacheForSlot(draggedSlot); loadTimetableData(currentSemester, currentDay) }
            }
        }
    }

} // End ViewModel