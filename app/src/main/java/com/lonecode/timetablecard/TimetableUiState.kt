package com.lonecode.timetablecard

import androidx.compose.ui.graphics.Color
import com.example.timetable.TimeSlot
import com.lonecode.alert.DialogInputData
import com.lonecode.alert.DialogMode
import com.lonecode.data.models.ProfessorModel // Assuming you have this model
import com.lonecode.data.models.Subject // Assuming you have this model
import com.lonecode.home.WeekdayTab
import com.lonecode.utils.DateUtils



sealed class TimetableUiEvent {
    data class OpenUrl(val url: String) : TimetableUiEvent()
    // Add other events here if needed, e.g., ShowToast, ShowSnackbar
}

// --- Data class to hold information about the target slot for the dialog ---
data class DialogTargetInfo(
    val timeSlot: TimeSlot, // The original UI TimeSlot (contains time, day etc.)
    val semester: String // Ensure semester context is passed
)

// --- Data class to hold the data collected FROM the dialog ---
// Use IDs for saving, but could also hold selected names for display logic if needed
data class SlotFormData(
    val lectureTypeId: String, // Or Int if your ID is numeric
    val subject1Id: String,
    val professor1Id: String,
    // Optional fields for Lab
    val subject2Id: String? = null,
    val professor2Id: String? = null
)

// --- Enum for Dialog Mode ---
enum class DialogMode { ADD, EDIT }

data class TimetableOverlayMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val backgroundColor: Color,
    val textColor: Color
)

// --- Updated UI State ---
data class TimetableUiState(
    // ... (existing states: isLoading, semesters, selectedSemesterIndex, etc.) ...
    val isLoading: Boolean = true,
    val semesters: List<String> = listOf(
        "Sem 1", "Sem 2", "Sem 3", "Sem 4", "Sem 5", "Sem 6", "Sem 7", "Sem 8"
    ),
    val selectedSemesterIndex: Int = 3,
    val availableDays: List<WeekdayTab> = WeekdayTab.values().toList(),
    val selectedDay: WeekdayTab = DateUtils.getCurrentWeekdayTab(),
    val timeSlots: List<TimeSlot> = emptyList(),
    val overlayMessage: TimetableOverlayMessage? = null,
    val hasPendingChanges: Boolean = false,

    // --- Dropdown Data State ---
    val isLoadingDropdownData: Boolean = false,
    // Keep LectureTypes as String list if that's simpler for the dialog
    val lectureTypes: List<String> = listOf("Theory", "Practical"), // Example static list
    val subjects: List<Subject> = emptyList(), // This should be List<Subject> from backend
    val professors: List<ProfessorModel> = emptyList(), // This should be List<ProfessorModel>

    // --- Dialog States ---
    val showAddEditDialog: Boolean = false,
    val dialogMode: DialogMode = DialogMode.ADD, // Current mode for the AddEdit dialog
    val dialogTargetSlot: TimeSlot? = null, // Slot being added to / edited
    val dialogInitialData: DialogInputData? = null, // Pre-filled data for Edit mode
    val isSavingSlot: Boolean = false, // Loading indicator for save button

    val showDeleteConfirmationDialog: Boolean = false,
    val slotToDelete: TimeSlot? = null, // Slot marked for potential deletion
    val isDeletingSlot: Boolean = false, // Loading indicator for delete action (optional)

    val showDownloadSemesterDialog: Boolean = false,
    val isDownloadingFile: Boolean = false // Indicates if file download is in progress

) {
    val selectedSemester: String
        get() = semesters.getOrElse(selectedSemesterIndex) { semesters.firstOrNull() ?: "" }

    // Helper to get the numeric semester string ("1", "2", etc.) for display in dialogs
    val selectedSemesterNumber: String
        get() = selectedSemester.filter { it.isDigit() } // Basic extraction
}