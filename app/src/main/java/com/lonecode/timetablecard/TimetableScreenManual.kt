package com.lonecode.timetablecard

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext // For potential future use (e.g., Toast)
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lonecode.data.SupabaseClient.auth
import com.lonecode.home.WeekdayTab // Assuming these exist
import com.lonecode.home.WeekdayTabBar // Assuming these exist
import java.time.LocalTime

//// Assuming these data classes exist (can be defined here or imported)
//data class Subject(val id: String, val name: String)
//data class Professor(val id: String, val name: String)

// Data class to hold the state for a single time slot
data class TimetableSlotData(
    var lectureType: String? = null,
    var subject1: Subject? = null,
    var subject2: Subject? = null, // Only relevant for Lab type
    var professor: Professor? = null
)

// Define the fixed start times for the slots
val fixedStartTimes: List<LocalTime> = listOf(
    LocalTime.of(10, 30),
    LocalTime.of(11, 30),
    LocalTime.of(12, 30),
    // Assuming 1:30 - 2:00 is break or handled differently
    LocalTime.of(14, 0), // 2:00 PM
    LocalTime.of(15, 0), // 3:00 PM
    LocalTime.of(16, 0), // 4:00 PM
    LocalTime.of(17, 0)
)

@Composable
@Stable
fun TimetableScreenManual(
    // These parameters might be used differently now,
    // e.g., to load initial data or define available options
    // availableLectureTypes: List<String>,
    // availableSubjects: List<Subject>,
    // availableProfessors: List<Professor>,
    // onSave: (day: WeekdayTab, slots: Map<LocalTime, TimetableSlotData>) -> Unit
) {
    // --- Mock Data (Keep inside composable or provide via ViewModel) ---
    val sampleLectureTypes = remember { listOf("Lecture", "Lab", "Seminar") }
    val sampleSubjects = remember {
        listOf(
            Subject("CS101", "Intro to CS"), Subject("MA201", "Calculus II"),
            Subject("PY101", "Physics I"), Subject("CH102", "Chemistry Lab"),
            Subject("CS205", "Data Structures"), Subject("EE201", "Circuit Theory")
        )
    }
    val sampleProfessors = remember {
        listOf(
            Professor("DRJ", "Dr. Jones"), Professor("DRS", "Dr. Smith"),
            Professor("DRA", "Dr. Adams"), Professor("DRP", "Dr. Patel")
        )
    }
    // --- End Mock Data ---

    var selectedDay by remember { mutableStateOf(WeekdayTab.MON) }

    // State to hold the data for each fixed time slot FOR THE CURRENTLY SELECTED DAY
    // Using remember with selectedDay as key to reset when day changes
    val timetableDataMap = remember(selectedDay) {
        // Initialize map with default empty data for each fixed slot
        mutableStateMapOf<LocalTime, TimetableSlotData>().apply {
            fixedStartTimes.forEach { time ->
                put(time, TimetableSlotData())
                // In a real app, you'd load saved data for 'selectedDay' here
            }
        }
    }

    val context = LocalContext.current // Get context for potential use (like Toasts)
    val token = auth.currentAccessTokenOrNull().toString()
    Log.d("token",token.toString())
    // Scaffold provides the structure for app bars, FABs, and main content
    Scaffold(
        topBar = {
            // This WeekdayTabBar will remain fixed at the top
            Column(modifier = Modifier.fillMaxWidth().wrapContentHeight().padding(10.dp)){
                WeekdayTabBar(
                    modifier = Modifier.fillMaxWidth(), // Ensure it takes full width
                    selectedTab = selectedDay,
                    onTabSelected = { newDay ->
                        selectedDay = newDay
                        // Data for the new day will be loaded/reset via the
                        // remember(selectedDay) key on timetableDataMap
                    }
                )
            }
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().wrapContentHeight().padding(5.dp)
                .background(Color.Transparent)){
                Button(
                    // onClick would trigger saving the current state of timetableDataMap
                    onClick = {
                        println("Saving data for $selectedDay: $timetableDataMap")
                        // Example: onSave(selectedDay, timetableDataMap.toMap()) // Pass immutable copy
                        // Show a Toast or Snackbar confirmation (optional)
                        // Toast.makeText(context, "Saved ${selectedDay.name} Timetable", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp), // Apply rounding
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(
                        "Save ${
                            selectedDay.name.lowercase().replaceFirstChar { it.uppercase() }
                        } Timetable", color = Color.White
                    )
                }
            }
        }
    ) { innerPadding -> // This is the padding needed for content below topBar and above bottomBar

        // LazyColumn is efficient for lists, even fixed-size ones
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding), // Apply padding from Scaffold!
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp), // Padding for the list items
            verticalArrangement = Arrangement.spacedBy(16.dp) // Space between cards
        ) {
            items(fixedStartTimes, key = { it.toNanoOfDay() }) { startTime ->
                // Get the current data for this specific time slot from our state map
                // Use getOrDefault to safely handle potential (though unlikely here) missing keys
                val currentSlotData = timetableDataMap.getOrDefault(startTime, TimetableSlotData())

                TimeSlotCard(
                    startTime = startTime,
                    // Pass initial values from our state map
                    initialLectureType = currentSlotData.lectureType,
                    initialSubject1 = currentSlotData.subject1,
                    initialSubject2 = currentSlotData.subject2,
                    initialProfessor = currentSlotData.professor,

                    // Pass available options
                    availableLectureTypes = sampleLectureTypes,
                    availableSubjects = sampleSubjects,
                    availableProfessors = sampleProfessors,

                    // Callback when data inside *this* card changes
                    onDataChanged = { type, sub1, sub2, prof ->
                        timetableDataMap[startTime] = TimetableSlotData(type, sub1, sub2, prof)
                    },
                    // Callback to clear data for *this* card
                    onDelete = {
                        timetableDataMap[startTime] = TimetableSlotData() // Reset to default empty state
                    }
                )
            }
        }

    }

}

// --- Preview ---
@Preview(showBackground = true)
@Composable
fun TimetableScreenPreview() {
    MaterialTheme { // Apply Material Theme
        TimetableScreenManual()
    }
}

// --- Mock/Dummy WeekdayTabBar for Preview ---
// Replace with your actual implementation
object WeekdayTab { val MON = "Monday"; val TUE = "Tuesday"; val WED = "Wednesday"; val THU = "Thursday"; val FRI = "Friday"; val SAT = "Saturday" }




// Make sure you have the TimeSlotCard and CustomDropdownMenu composables available
// (Code from previous responses)