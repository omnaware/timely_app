package com.lonecode.timetablecard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lonecode.timetablecard.CustomDropdownMenu
import com.lonecode.ui.theme.TimelyTheme
import java.time.LocalTime // Preferred for time manipulation
import java.time.format.DateTimeFormatter

// Assume CustomDropdownMenu composable from the previous step is available here

// Data classes (optional but good practice)
data class Subject(val id: String, val name: String)
data class Professor(val id: String, val name: String)

// Helper function to calculate end time (Using java.time for robustness)
private fun calculateEndTime(startTime: LocalTime, lectureType: String?): LocalTime {
    val durationHours = if (lectureType == "Lab") 2L else 1L
    return startTime.plusHours(durationHours)
}

// Formatter for displaying time
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("H:mm") // Use H for 24-hour format without leading zero if single digit

@Composable
fun TimeSlotCard(
    modifier: Modifier = Modifier,
    startTime: LocalTime, // Use LocalTime for easier calculations
    initialLectureType: String? = null,
    initialSubject1: Subject? = null, // Subject for Lecture/Seminar or Batch 1 for Lab
    initialSubject2: Subject? = null, // Subject for Batch 2 for Lab
    initialProfessor: Professor? = null,
    availableLectureTypes: List<String>,
    availableSubjects: List<Subject>,
    availableProfessors: List<Professor>,
    onDelete: () -> Unit,
    // Optional: Callback when any data inside the card changes
    onDataChanged: (lectureType: String?, subject1: Subject?, subject2: Subject?, professor: Professor?) -> Unit = { _, _, _, _ -> }
) {
    var selectedLectureType by remember { mutableStateOf(initialLectureType) }
    var selectedSubject1 by remember { mutableStateOf(initialSubject1) }
    var selectedSubject2 by remember { mutableStateOf(initialSubject2) } // Only used for Lab
    var selectedProfessor by remember { mutableStateOf(initialProfessor) }

    // Recalculate end time whenever startTime or selectedLectureType changes
    val endTime = remember(startTime, selectedLectureType) {
        calculateEndTime(startTime, selectedLectureType)
    }

    // Effect to call onDataChanged whenever a selection is modified
    LaunchedEffect(selectedLectureType, selectedSubject1, selectedSubject2, selectedProfessor) {
        // We only report subject2 if the type is Lab, otherwise it's irrelevant
        val reportedSubject2 = if (selectedLectureType == "Lab") selectedSubject2 else null
        onDataChanged(selectedLectureType, selectedSubject1, reportedSubject2, selectedProfessor)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp), // Slightly more rounded card
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
        ) {
            // Top Row: Time and Delete Button
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${startTime.format(timeFormatter)} – ${endTime.format(timeFormatter)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary // Example color
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(24.dp) // Slightly larger touch target
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer) // Background color for delete button
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        modifier = Modifier.size(20.dp),
                        contentDescription = "Delete Time Slot",
                        tint = MaterialTheme.colorScheme.onErrorContainer // Icon color contrasting background
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp)) // Space before dropdowns

            // --- Lecture Type ---
            Text(
                text = "Lecture Type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            CustomDropdownMenu(
                items = availableLectureTypes,
                selectedItem = selectedLectureType,
                onItemSelected = {
                    selectedLectureType = it
                    // If switching away from Lab, clear the second subject
                    if (it != "Lab") {
                        selectedSubject2 = null
                    }
                },
                placeholder = "Select lecture type",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // --- Subject(s) ---
            if (selectedLectureType == "Lab") {
                // Show Two Subject Dropdowns for Lab
                Column (
                    modifier = Modifier.fillMaxWidth(),
                     verticalArrangement =  Arrangement.spacedBy(8.dp) // Space between batch dropdowns
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Subject (Batch 1)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        CustomDropdownMenu(
                            items = availableSubjects,
                            selectedItem = selectedSubject1,
                            onItemSelected = { selectedSubject1 = it },
                            placeholder = "Select subject",
                            itemToString = { it.name }, // Specify how to display Subject object
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Subject (Batch 2)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        CustomDropdownMenu(
                            items = availableSubjects,
                            selectedItem = selectedSubject2,
                            onItemSelected = { selectedSubject2 = it },
                            placeholder = "Select subject",
                            itemToString = { it.name }, // Specify how to display Subject object
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Professor",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        CustomDropdownMenu(
                            items = availableProfessors,
                            selectedItem = selectedProfessor,
                            onItemSelected = { selectedProfessor = it },
                            placeholder = "Select professor",
                            itemToString = { it.name }, // Specify how to display Professor object
                            modifier = Modifier.fillMaxWidth()
                        )

                    }
                }
            } else {
                // Show One Subject Dropdown for Lecture/Seminar etc.
                Text(
                    text = "Subject",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                CustomDropdownMenu(
                    items = availableSubjects,
                    selectedItem = selectedSubject1,
                    onItemSelected = { selectedSubject1 = it },
                    placeholder = "Select subject",
                    itemToString = { it.name }, // Specify how to display Subject object
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Professor",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            CustomDropdownMenu(
                items = availableProfessors,
                selectedItem = selectedProfessor,
                onItemSelected = { selectedProfessor = it },
                placeholder = "Select professor",
                itemToString = { it.name }, // Specify how to display Professor object
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


// --- Preview ---

@Preview(showBackground = true)
@Composable
fun TimeSlotCardPreview() {
    val sampleLectureTypes = listOf("Lecture", "Lab", "Seminar")
    val sampleSubjects = listOf(
        Subject("CS101", "Intro to CS"),
        Subject("MA201", "Calculus II"),
        Subject("PY101", "Physics I"),
        Subject("CH102", "Chemistry Lab"),
        Subject("CS101", "Intro to CS"),
        Subject("MA201", "Calculus II"),
        Subject("PY101", "Physics I"),
        Subject("CH102", "Chemistry Lab")

    )
    val sampleProfessors = listOf(
        Professor("DRJ", "Dr. Jones"),
        Professor("DRS", "Dr. Smith"),
        Professor("DRA", "Dr. Adams"),
        Professor("DRJ", "Dr. Jones"),
        Professor("DRS", "Dr. Smith"),
        Professor("DRA", "Dr. Adams"),
        Professor("DRJ", "Dr. Jones"),
        Professor("DRS", "Dr. Smith"),
        Professor("DRA", "Dr. Adams")
    )

    TimelyTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Default state (Lecture type not selected yet)
            TimeSlotCard(
                startTime = LocalTime.of(9, 30),
                availableLectureTypes = sampleLectureTypes,
                availableSubjects = sampleSubjects,
                availableProfessors = sampleProfessors,
                onDelete = { /* Handle delete */ }
            )

            // Lab type selected
            TimeSlotCard(
                startTime = LocalTime.of(14, 0),
                initialLectureType = "Lab", // Pre-select Lab
                initialSubject1 = sampleSubjects[3], // Pre-select Chem Lab for batch 1
                initialSubject2 = sampleSubjects[3], // Pre-select Chem Lab for batch 2
                initialProfessor = sampleProfessors[1], // Pre-select Dr. Smith
                availableLectureTypes = sampleLectureTypes,
                availableSubjects = sampleSubjects,
                availableProfessors = sampleProfessors,
                onDelete = { /* Handle delete */ },
                onDataChanged = { type, sub1, sub2, prof ->
                    println("Card 2 Changed: Type=$type, Sub1=${sub1?.name}, Sub2=${sub2?.name}, Prof=${prof?.name}")
                }
            )

            // Lecture type selected
            TimeSlotCard(
                startTime = LocalTime.of(11, 0),
                initialLectureType = "Lecture", // Pre-select Lecture
                initialSubject1 = sampleSubjects[0], // Pre-select Intro CS
                initialProfessor = sampleProfessors[0], // Pre-select Dr. Jones
                availableLectureTypes = sampleLectureTypes,
                availableSubjects = sampleSubjects,
                availableProfessors = sampleProfessors,
                onDelete = { /* Handle delete */ }
            )
        }
    }
}