package com.lonecode.alert

import com.lonecode.timetablecard.dialogs.DropdownInput

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.timetable.TimeSlot // Your UI TimeSlot
import com.lonecode.data.models.ProfessorModel // Your Backend Professor model
import com.lonecode.data.models.Subject // Your Backend Subject model

// Define modes for clarity
enum class DialogMode { ADD, EDIT }

// Data class to hold the selections made in the dialog


@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AddEditClassDialog(
    showDialog: Boolean,
    mode: DialogMode,
    targetTimeSlot: TimeSlot?, // Slot being added to or edited
    semester: String, // Displayed semester string e.g., "1", "2"
    // --- Data for Dropdowns ---
    lectureTypes: List<String>, // Simple list: ["Theory", "Practical"]
    subjects: List<Subject>, // List from backend (needs id, name, code)
    professors: List<ProfessorModel>, // List from backend (needs id, name)
    // --- Initial Data for Edit Mode ---
    initialData: DialogInputData?, // Pre-filled data for edit
    // --- State & Callbacks ---
    isSaving: Boolean,
    onSave: (DialogInputData) -> Unit,
    onDismiss: () -> Unit
) {
    // Internal state for user selections within the dialog
    var selectedLectureType by rememberSaveable(mode, showDialog) { mutableStateOf<String?>(null) }
    var selectedSubject1 by rememberSaveable(mode, showDialog) { mutableStateOf<Subject?>(null) }
    var selectedProfessor1 by rememberSaveable(mode, showDialog) { mutableStateOf<ProfessorModel?>(null) }
    var selectedSubject2 by rememberSaveable(mode, showDialog) { mutableStateOf<Subject?>(null) } // Only for Practical
    var selectedProfessor2 by rememberSaveable(mode, showDialog) { mutableStateOf<ProfessorModel?>(null) } // Only for Practical

    // Effect to populate state when dialog opens in EDIT mode
    LaunchedEffect(showDialog, mode, initialData) {
        if (showDialog && mode == DialogMode.EDIT && initialData != null) {
            selectedLectureType = initialData.lectureType
            selectedSubject1 = subjects.find { it.id == initialData.subject1Id }
            selectedProfessor1 = professors.find { it.id == initialData.professor1Id }
            // Only set lab fields if type is Practical
            if (initialData.lectureType.equals("Practical", ignoreCase = true)) {
                selectedSubject2 = subjects.find { it.id == initialData.subject2Id }
                selectedProfessor2 = professors.find { it.id == initialData.professor2Id }
            } else {
                selectedSubject2 = null
                selectedProfessor2 = null
            }
        } else if (showDialog && mode == DialogMode.ADD) {
            // Reset fields when opening for Add
            selectedLectureType = null
            selectedSubject1 = null
            selectedProfessor1 = null
            selectedSubject2 = null
            selectedProfessor2 = null
        }
    }

    // Determine if the save button should be enabled
    val isSaveEnabled = remember(
        selectedLectureType, selectedSubject1, selectedProfessor1, selectedSubject2, selectedProfessor2, isSaving
    ) {
        if (isSaving) return@remember false // Disabled while saving
        when {
            selectedLectureType == null -> false
            selectedLectureType.equals("Theory", ignoreCase = true) ->
                selectedSubject1 != null && selectedProfessor1 != null
            selectedLectureType.equals("Practical", ignoreCase = true) ->
                selectedSubject1 != null && selectedProfessor1 != null && selectedSubject2 != null && selectedProfessor2 != null
            else -> false // Unknown type
        }
    }

    if (showDialog && targetTimeSlot != null) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mode == DialogMode.EDIT) "Edit Class" else "Add Class",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close Dialog")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (mode == DialogMode.EDIT) "Update the scheduled class" else "Schedule a new class",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Time Slot Info Section
                    Text(
                        text = "Time Slot",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary // Or secondary
                    )
                    Text(
                        text = "${targetTimeSlot.day.name}, ${targetTimeSlot.startTime} - ${targetTimeSlot.endTime} (Semester $semester)", // Adapt semester formatting
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // --- Input Fields ---

                    // 1. Lecture Type Dropdown
                    DropdownInput(
                        label = "Select Lecture Type",
                        options = lectureTypes,
                        selectedOption = selectedLectureType,
                        onOptionSelected = {
                            selectedLectureType = it
                            // Reset Batch 2 fields if switching away from Practical
                            if (!it.equals("Practical", ignoreCase = true)) {
                                selectedSubject2 = null
                                selectedProfessor2 = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // --- Conditional Fields based on Lecture Type ---
                    AnimatedVisibility(visible = selectedLectureType != null) {
                        Column {
                            // 2. Subject 1 Dropdown
                            DropdownInput(
                                label = if (selectedLectureType.equals("Practical", ignoreCase = true)) "Select Subject (Batch 1)" else "Select Course",
                                options = subjects,
                                selectedOption = selectedSubject1,
                                onOptionSelected = { selectedSubject1 = it },
                                // Display format: "Subject Name (Code)"
                                optionToString = { "${it.name} (${it.code})" },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = selectedLectureType != null
                            )

                            // 3. Professor 1 Dropdown
                            DropdownInput(
                                label = if (selectedLectureType.equals("Practical", ignoreCase = true)) "Select Professor (Batch 1)" else "Select Professor",
                                options = professors,
                                selectedOption = selectedProfessor1,
                                onOptionSelected = { selectedProfessor1 = it },
                                // Display format: "Prof Name" (Assuming ProfessorModel has 'name')
                                optionToString = { it.name },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = selectedLectureType != null
                            )

                            // --- Fields ONLY for Practical ---
                            AnimatedVisibility(
                                visible = selectedLectureType.equals("Practical", ignoreCase = true),
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column {
                                    // 4. Subject 2 Dropdown
                                    DropdownInput(
                                        label = "Select Subject (Batch 2)",
                                        options = subjects,
                                        selectedOption = selectedSubject2,
                                        onOptionSelected = { selectedSubject2 = it },
                                        optionToString = { "${it.name} (${it.code})" },
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = selectedLectureType.equals("Practical", ignoreCase = true)
                                    )

                                    // 5. Professor 2 Dropdown
                                    DropdownInput(
                                        label = "Select Professor (Batch 2)",
                                        options = professors,
                                        selectedOption = selectedProfessor2,
                                        onOptionSelected = { selectedProfessor2 = it },
                                        optionToString = { it.name },
                                        modifier = Modifier.fillMaxWidth(),
                                        enabled = selectedLectureType.equals("Practical", ignoreCase = true)
                                    )
                                }
                            }
                        }
                    }


                    Spacer(modifier = Modifier.height(24.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                // Construct the data object to send back
                                val dataToSend = DialogInputData(
                                    lectureType = selectedLectureType!!, // Should be non-null if button is enabled
                                    subject1Id = selectedSubject1?.id,
                                    professor1Id = selectedProfessor1?.id,
                                    subject2Id = if (selectedLectureType.equals("Practical", ignoreCase = true)) selectedSubject2?.id else null,
                                    professor2Id = if (selectedLectureType.equals("Practical", ignoreCase = true)) selectedProfessor2?.id else null
                                )
                                onSave(dataToSend)
                            },
                            enabled = isSaveEnabled // Enable based on selections & saving state
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(if (mode == DialogMode.EDIT) "Save Changes" else "Add Class")
                        }
                    }
                }
            }
        }
    }
}