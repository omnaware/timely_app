package com.lonecode.timetablecard.readonly

import com.example.timetable.TimeSlot
import com.lonecode.home.WeekdayTab
import com.lonecode.timetablecard.TimetableOverlayMessage
import com.lonecode.utils.DateUtils

data class ReadOnlyTimetableUiState(
    val isLoading: Boolean = true,
    val timeSlots: List<TimeSlot> = emptyList(),
    val selectedSemester: String = "Sem 4",
    val selectedDay: WeekdayTab = DateUtils.getCurrentWeekdayTab(), // Default or load
    val semesters: List<String> = listOf("Sem 1", "Sem 2", "Sem 3", "Sem 4", "Sem 5", "Sem 6", "Sem 7", "Sem 8"), // Or fetch dynamically if needed
    val availableDays: List<WeekdayTab> = WeekdayTab.values().toList(), // Default days
    val selectedSemesterIndex: Int = 3, // Index corresponding to default semester
    val overlayMessage: TimetableOverlayMessage? = null, // For loading errors etc.

    // --- Fields NOT needed from original TimetableUiState ---
    // val isLoadingDropdownData: Boolean = false,
    // val subjects: List<Subject> = emptyList(),
    // val professors: List<ProfessorModel> = emptyList(),
    // val lectureTypes: List<String> = listOf("Theory", "Practical"),
    // val showAddEditDialog: Boolean = false,
    // val dialogMode: DialogMode = DialogMode.ADD,
    // val dialogTargetSlot: TimeSlot? = null,
    // val dialogInitialData: DialogInputData? = null,
    // val showDeleteConfirmationDialog: Boolean = false,
    // val slotToDelete: TimeSlot? = null,
    // val isSavingSlot: Boolean = false,
    // val isDeletingSlot: Boolean = false,
) {
    // Helper to get semester number (might still be useful for display)
    val selectedSemesterNumber: Int
        get() = selectedSemester.filter { it.isDigit() }.toIntOrNull() ?: 4


}

// Keep TimetableOverlayMessage if used for loading errors
// data class TimetableOverlayMessage(
//     val id: String = UUID.randomUUID().toString(),
//     val text: String,
//     val backgroundColor: Color,
//     val textColor: Color
// )