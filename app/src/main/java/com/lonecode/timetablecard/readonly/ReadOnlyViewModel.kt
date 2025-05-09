package com.lonecode.timetablecard.readonly

import android.util.Log
import androidx.compose.ui.graphics.Color // Keep Color import
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.timetable.Course // Keep Course/TimeSlot imports
import com.example.timetable.TimeSlot
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.timetable.Slot
import com.lonecode.home.WeekdayTab // Keep WeekdayTab import

import com.lonecode.timetablecard.TimetableOverlayMessage // Keep if using overlay
import com.lonecode.timetablecard.TimetableViewModel // For Companion object constants
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.io.IOException
import java.util.*

class ReadOnlyTimetableViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ReadOnlyTimetableUiState())
    val uiState: StateFlow<ReadOnlyTimetableUiState> = _uiState.asStateFlow()

    // Use the same cache structure, but this VM instance manages its own cache
    private val timetableDataCache = mutableMapOf<Pair<String, WeekdayTab>, List<TimeSlot>>()
    private val timetableApi = RetrofitInstance.api
    private var overlayDismissJob: Job? = null

    // Re-use constants from the original ViewModel for consistency
    companion object {
        const val RECESS_START_TIME = TimetableViewModel.RECESS_START_TIME
        const val RECESS_END_TIME = TimetableViewModel.RECESS_END_TIME
        const val RECESS_SLOT_ID = TimetableViewModel.RECESS_SLOT_ID
    }

    init {
        Log.d("ReadOnlyViewModel", "Initializing ReadOnlyTimetableViewModel")
        // Load initial data based on default state
        loadTimetableData(_uiState.value.selectedSemester, _uiState.value.selectedDay)
    }

    // --- Core Data Loading Function (Copied & Adapted) ---
    private fun loadTimetableData(uiSemester: String, uiDay: WeekdayTab) {
        val cacheKey = Pair(uiSemester, uiDay)
        Log.d("ReadOnlyViewModel", "loadTimetableData called for $cacheKey")

        // 1. Check Cache
        timetableDataCache[cacheKey]?.let { cachedData ->
            Log.d("ReadOnlyViewModel", "Cache hit for $cacheKey.")
            // Ensure recess is handled correctly even in cache
            val finalCachedData = ensureFixedRecessSlot(cachedData.toMutableList(), uiSemester, uiDay)
                       // val targetSemesterIndex = _uiState.value.semesters.indexOf(uiSemester).coerceAtLeast(0) // Not needed here anymore
            _uiState.update { currentState ->
                currentState.copy(
                    isLoading = false,
                    timeSlots = finalCachedData,
                                    // selectedSemester, selectedSemesterIndex, selectedDay are set by the calling action (selectSemester/Day) or init
                )
            }
            return
        }

        // 2. Fetch from API if Cache Miss
        viewModelScope.launch {
            Log.d("ReadOnlyViewModel", "Cache miss for $cacheKey. Fetching from API...")
            val targetSemesterIndex = _uiState.value.semesters.indexOf(uiSemester).coerceAtLeast(0) // Not needed here anymore
            // Update state to show loading // <-- Removing this update from loadData start
            _uiState.update { it.copy(isLoading = true, timeSlots = emptyList()) }

            try {
                val apiSemesterString = mapUiSemesterToApiString(uiSemester)
                val apiDayString = mapWeekdayTabToApiString(uiDay)

                if (apiSemesterString == null) {
                    throw IllegalStateException("Cannot fetch data: Invalid semester ($uiSemester)")
                }

                Log.d("ReadOnlyViewModel", "Calling API with semester='$apiSemesterString', day='$apiDayString'")
                val apiSlots: List<Slot> = timetableApi.getTimetableForDay(apiSemesterString, apiDayString)
                Log.d("ReadOnlyViewModel", "API Success for $cacheKey. Received ${apiSlots.size} slots.")

                // Use the SAME mapping logic
                val mappedTimeSlots = mapApiResponseToUiTimeSlots(apiSlots, uiSemester, uiDay)
                val finalTimeSlots = ensureFixedRecessSlot(mappedTimeSlots.toMutableList(), uiSemester, uiDay)

                timetableDataCache[cacheKey] = finalTimeSlots // Update local cache
                Log.d("ReadOnlyViewModel", "Updated cache for $cacheKey with ${finalTimeSlots.size} items.")

                // Update UI with fetched data
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        timeSlots = finalTimeSlots,
                                                // selectedSemester, selectedSemesterIndex, selectedDay are set by the calling action (selectSemester/Day) or init
                    )
                }
                Log.d("ReadOnlyViewModel", "Data mapped, recess ensured, and UI updated for $cacheKey.")

            } catch (e: Exception) {
                val errorMsg = when (e) {
                    is IOException -> "Network Error"; is HttpException -> "Server Error ${e.code()}"; is IllegalStateException -> e.message ?: "Data Error"; else -> "Unknown Error"
                }
                Log.e("ReadOnlyViewModel", "Error fetching timetable for $cacheKey: ${e.localizedMessage}", e)
                // Update state on error - set isLoading=false and potentially clear data
                _uiState.update { currentState -> currentState.copy(isLoading = false, timeSlots = emptyList()) } // Keep clearing timeSlots on error
                // Show error message using the overlay
                showOverlayMessage(errorMsg, Color.Red, Color.White)
            }
        }
    }
    // --- API to UI Mapping (Copied Directly - Assumed Correct from previous step) ---
    private fun mapApiResponseToUiTimeSlots(apiSlots: List<Slot>, uiSemester: String, uiDay: WeekdayTab): List<TimeSlot> {
        if (apiSlots.isNullOrEmpty()) return emptyList()
        val validApiSlots = apiSlots.filter {
            !it.timeSlotString.isNullOrBlank() && !it.lectureType.equals("Recess", ignoreCase = true)
        }
        val groupedByTime = validApiSlots.groupBy { it.timeSlotString!! }
        val resultTimeSlots = mutableListOf<TimeSlot>()
        // Log.d("mapApiRO", "Processing ${groupedByTime.size} time groups for $uiDay") // Optional: Diff log prefix
        for ((timeSlotString, slotsInGroup) in groupedByTime) {
            val (startTime, endTime) = parseTimeSlotString(timeSlotString)
            if (startTime == null || endTime == null) { /* Log.w("mapApiRO", "Skipping group due to invalid time string: $timeSlotString");*/ continue }
            val representativeSlot = slotsInGroup.first()
            val backendSlotId = representativeSlot.id
            try {
                var courseForSlot: Course? = null
                when {
                    representativeSlot.lectureType.equals("Theory", ignoreCase = true) -> {
                        if (slotsInGroup.size > 1) { /* Log.w("mapApiRO", "Warning: Multiple slots for Theory: $timeSlotString") */ }
                        val uiLocation = representativeSlot.professorCode ?: "Classroom"
                        courseForSlot = Course.Theory(
                            id = "C-${representativeSlot.subjectCode ?: "NA"}-$startTime-${UUID.randomUUID()}",
                            name = representativeSlot.subject ?: "Unknown Theory", code = representativeSlot.subjectCode ?: "N/A",
                            professor = representativeSlot.professorCode ?: "N/A", location = uiLocation,
                            color = generateColorFromText(representativeSlot.subjectCode ?: representativeSlot.subject),
                        )
                        // Log.d("mapApiRO", "Mapped Theory: ${courseForSlot.name} at $startTime")
                    }
                    representativeSlot.lectureType.equals("Practical", ignoreCase = true) -> {
                        val batch1Slot = slotsInGroup.find { it.batch.equals("Batch1", ignoreCase = true) }
                        val batch2Slot = slotsInGroup.find { it.batch.equals("Batch2", ignoreCase = true) }
                        if (batch1Slot != null && batch2Slot != null) {
                            val b1SubName = batch1Slot.subject ?: "B1 Subject?"; val b1ProfCode = batch1Slot.professorCode; val b1SubCode = batch1Slot.subjectCode; val b1BatchId = batch1Slot.batch
                            val b2SubName = batch2Slot.subject ?: "B2 Subject?"; val b2ProfCode = batch2Slot.professorCode; val b2SubCode = batch2Slot.subjectCode; val b2BatchId = batch2Slot.batch
                            val uiLocation = b1ProfCode ?: b2ProfCode ?: "Lab"
                            courseForSlot = Course.Lab(
                                id = "L-${b1SubCode ?: "NA"}-${b2SubCode ?: "NA"}-$startTime-${UUID.randomUUID()}",
                                batch1Subject = b1SubName, batch1Professor = b1ProfCode ?: "NA", batch1SubjectCode = b1SubCode, batch1BatchIdentifier = b1BatchId ?: "Batch1",
                                batch2Subject = b2SubName, batch2Professor = b2ProfCode ?: "NA", batch2SubjectCode = b2SubCode, batch2BatchIdentifier = b2BatchId ?: "Batch2",
                                location = uiLocation, color = generateColorFromText("$b1SubName/$b2SubName"),
                            )
                            // Log.d("mapApiRO", "Mapped Lab (B1/B2 distinct): ${b1SubName}/${b2SubName} at $startTime")
                        } else {
                            val subName = representativeSlot.subject ?: "Practical?"; val profCode = representativeSlot.professorCode; val subCode = representativeSlot.subjectCode; val batchId = representativeSlot.batch ?: "All"; val uiLocation = profCode ?: "Lab"
                            courseForSlot = Course.Lab(
                                id = "L-${subCode ?: "NA"}-SINGLE-$startTime-${UUID.randomUUID()}",
                                batch1Subject = subName, batch1Professor = profCode ?: "NA", batch1SubjectCode = subCode, batch1BatchIdentifier = batchId,
                                batch2Subject = subName, batch2Professor = profCode ?: "NA", batch2SubjectCode = subCode, batch2BatchIdentifier = batchId,
                                location = uiLocation, color = generateColorFromText(subName),
                            )
                            // Log.d("mapApiRO", "Mapped Lab (Single/All Batch): $subName at $startTime, Batch: $batchId")
                        }
                    }
                    else -> { /* Log.w("mapApiRO", "Unhandled lecture type '${representativeSlot.lectureType}' for time slot $timeSlotString") */ }
                }
                if (courseForSlot != null) {
                    resultTimeSlots.add(TimeSlot(id = backendSlotId, startTime = startTime!!, endTime = endTime!!, course = courseForSlot, day = uiDay))
                }
            } catch (mapE: Exception) { /* Log.e("mapApiRO", "Error mapping group for time $timeSlotString: ${mapE.message}", mapE) */ }
        }
        // Log.d("mapApiRO", "Finished mapping. ${resultTimeSlots.size} UI TimeSlots created.")
        return resultTimeSlots
    }


    // --- Recess Handling & Helpers (Copied Directly) ---
    private fun ensureFixedRecessSlot(slots: MutableList<TimeSlot>, uiSemester: String, uiDay: WeekdayTab): List<TimeSlot> {
        val recessIndex = slots.indexOfFirst { it.startTime == RECESS_START_TIME }
        if (recessIndex != -1) {
            val existingRecess = slots[recessIndex]
            if (existingRecess.course != null || existingRecess.startTime != RECESS_START_TIME || existingRecess.endTime != RECESS_END_TIME) {
                slots[recessIndex] = TimeSlot(id = RECESS_SLOT_ID, startTime = RECESS_START_TIME, endTime = RECESS_END_TIME, course = null, day = uiDay)
                // Log.d("RecessCheckRO", "Corrected existing Recess slot.")
            }
        } else {
            slots.add(TimeSlot(id = RECESS_SLOT_ID, startTime = RECESS_START_TIME, endTime = RECESS_END_TIME, course = null, day = uiDay))
            // Log.d("RecessCheckRO", "Added new Recess slot.")
        }
        return slots.sortedBy { it.startTime }
    }
    private fun parseTimeSlotString(timeSlotString: String?): Pair<String?, String?> { /* ... same as original ... */
        if (timeSlotString.isNullOrBlank()) return Pair(null, null); return try { val p = timeSlotString.split("-").map { it.trim() }; if (p.size == 2) Pair(p[0].split(":").take(2).joinToString(":"), p[1].split(":").take(2).joinToString(":")) else Pair(null, null) } catch (e: Exception) { Pair(null, null) }
    }
    private fun generateColorFromText(text: String?): Color { /* ... same as original ... */
        val vt = text ?: "def"; val h = vt.hashCode(); val r = (h*13 and 0xFF0000 shr 16).coerceIn(50,210); val g = (h*29 and 0x00FF00 shr 8).coerceIn(50,210); val b = (h*41 and 0x0000FF).coerceIn(50,210); return Color(r,g,b)
    }

    // --- Semester/Day Selection (Modified selectSemester and selectDay) ---
    fun selectSemester(semester: String) {
        if (semester != _uiState.value.selectedSemester && _uiState.value.semesters.contains(semester)) {
            Log.d("ReadOnlyViewModel", "Semester selected - $semester")

            // --- IMMEDIATE State Update ---
            // Update selectedSemester and set isLoading=true immediately
            _uiState.update { currentState ->
                currentState.copy(
                    selectedSemester = semester,
                    selectedSemesterIndex = currentState.semesters.indexOf(semester).coerceAtLeast(0),
                    isLoading = true, // Show loading indicator right away
                    timeSlots = emptyList() // Optional: Clear old data while loading
                )
            }
            // --- End IMMEDIATE State Update ---

            clearCacheForSemesterChange() // Clear cache *after* updating the state

            // Now load the data asynchronously
            loadTimetableData(semester, _uiState.value.selectedDay)
        }
    }

    // Modify selectDay similarly for consistency, although Pager handles most day sync
    fun selectDay(day: WeekdayTab) {
        if (day != _uiState.value.selectedDay) {
            Log.d("ReadOnlyViewModel", "Day selected - $day")

            // --- IMMEDIATE State Update ---
            _uiState.update { currentState ->
                currentState.copy(
                    selectedDay = day,
                    isLoading = true, // Show loading indicator right away
                    timeSlots = emptyList() // Optional: Clear old data while loading
                )
            }
            // --- End IMMEDIATE State Update ---

            loadTimetableData(_uiState.value.selectedSemester, day)
        }
    }

    private fun clearCacheForSemesterChange() { timetableDataCache.clear(); Log.d("ReadOnlyViewModel", "Cache cleared for semester change.") }


    // --- Mapping Helpers (Copied Directly) ---
    private fun mapUiSemesterToApiString(uiSemester: String): String? { return when (uiSemester) { "Sem 1"->"First"; "Sem 2"->"Second"; "Sem 3"->"Third"; "Sem 4"->"Fourth"; "Sem 5"->"Fifth"; "Sem 6"->"Sixth"; "Sem 7"->"Seventh"; "Sem 8"->"Eighth"; else -> null } }
    private fun mapWeekdayTabToApiString(day: WeekdayTab): String { return when (day) { WeekdayTab.MON -> "Monday"; WeekdayTab.TUE -> "Tuesday"; WeekdayTab.WED -> "Wednesday"; WeekdayTab.THU -> "Thursday"; WeekdayTab.FRI -> "Friday"; WeekdayTab.SAT -> "Saturday" } }

    // --- Cache Clearing Helper (Only needed if data changes externally) ---
    // Keep if you might need to invalidate cache for other reasons
    // private fun clearCacheForSlot(slot: TimeSlot) { timetableDataCache.remove(Pair(_uiState.value.selectedSemester, slot.day)); Log.d("ReadOnlyViewModel", "Cache cleared for ${_uiState.value.selectedSemester}/${slot.day}") }

    // --- Overlay Message Management (Copied Directly - for loading errors) ---
    private fun showOverlayMessage(text: String, backgroundColor: Color, textColor: Color) { overlayDismissJob?.cancel(); val nm = TimetableOverlayMessage(text=text, backgroundColor=backgroundColor, textColor=textColor); _uiState.update { it.copy(overlayMessage = nm) }; overlayDismissJob = viewModelScope.launch { delay(3000L); if (_uiState.value.overlayMessage?.id == nm.id) _uiState.update { it.copy(overlayMessage = null) } } }
    fun dismissOverlayMessage() { overlayDismissJob?.cancel(); _uiState.update { it.copy(overlayMessage = null) } }

    // --- OMITTED Functions from TimetableViewModel ---
    // - onAddSlotClicked, onEditSlotClicked, onDeleteSlotClicked
    // - dismissAddEditDialog, dismissDeleteDialog
    // - createInitialDataForEdit
    // - confirmDeleteSlot, createBackendSlotObjectForDelete
    // - saveSlot, createBackendSlotsForSave
    // - findSubjectCode, findBatchName, findLocation, findProfessorName (not needed without editing)
    // - loadDropdownDataIfNeeded
    // - moveOrSwapSlotItem
    // - emptyListLog (specific to save helper)

}