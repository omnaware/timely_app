package com.lonecode.upload

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.JsonObject
import com.google.gson.JsonSyntaxException
import kotlinx.coroutines.delay


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: TimetableViewModel = viewModel() // Inject using Hilt or Factory if needed
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // State for animating loading text
    var loadingTextIndex by remember { mutableStateOf(0) }
    val loadingMessages = listOf( /* ... Your loading messages ... */
        "Warming up the algorithms...", "Consulting the scheduling oracles...",
        "Resolving temporal paradoxes...", "Aligning lecture slots...",
        "Optimizing practical sessions...", "Adding recess breaks...",
        "Just wrapping up...", "Almost there..."
    )

    LaunchedEffect(uiState.isLoading) {
        if (uiState.isLoading) {
            while (true) { delay(2500); loadingTextIndex = (loadingTextIndex + 1) % loadingMessages.size }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Generated Timetable") },
                actions = {
                    // Show buttons only when loaded successfully
                    if (!uiState.isLoading && uiState.errorMessage == null && uiState.timetableData != null) {
                        IconButton(onClick = { viewModel.showDownloadDialog() }) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Download PDF")
                        }
                        IconButton(onClick = {
                            viewModel.publishTimetable()
                            Toast.makeText(context, "Publish action (TBD)", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Filled.Send, contentDescription = "Publish") // Changed icon
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box( Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 8.dp), Alignment.TopCenter ) { // Changed padding/alignment
            when {
                // Loading State
                uiState.isLoading -> {
                    Column( Modifier.fillMaxSize().padding(top=60.dp), // Add padding from top
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text(loadingMessages[loadingTextIndex], style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.animateContentSize())
                    }
                }
                // Error State
                uiState.errorMessage != null -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Clear, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("Error Generating Timetable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(uiState.errorMessage ?: "Unknown error", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
                    }
                }
                // Success State
                uiState.timetableData != null -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 16.dp), // Add padding for scroll content
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Sort semester keys if needed (e.g., "Fourth", "Sixth", "Eighth")
                        val sortedSemesters = uiState.timetableData?.keys?.sorted() ?: emptyList() // Simple sort

                        items(sortedSemesters) { semesterName ->
                            val semesterTimetable = uiState.timetableData?.get(semesterName)
                            if (semesterTimetable != null) {
                                SemesterTimetableCard(semesterName, semesterTimetable)
                            }
                        }
                    }
                }
                // Fallback
                else -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Info, null, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("No timetable data loaded.")
                    }
                }
            } // End when
        } // End Box

        // Download Dialog
        if (uiState.showDownloadDialog) {
            DownloadSemesterDialog(
                availableSemesters = uiState.availableSemestersForDownload,
                onDismiss = { viewModel.dismissDownloadDialog() },
                onSelectSemester = { selectedSemester ->
                    viewModel.dismissDownloadDialog()
                    val pdfUrl = viewModel.getPdfUrlForSemester(selectedSemester)
                    if (pdfUrl != null) {
                        Log.i("TimetableScreen", "Viewing PDF for $selectedSemester from $pdfUrl")
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl))
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Log.e("TimetableScreen", "Error starting PDF view intent", e)
                            Toast.makeText(context, "Could not open PDF link.", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "PDF URL not found.", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    } // End Scaffold
}


// --- Helper Composables for Displaying Timetable (Keep from previous answer) ---
@Composable fun SemesterTimetableCard(semesterName: String, semesterData: Map<String, Map<String, JsonObject>>) {
    ElevatedCard(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(semesterName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
            val sortedDays = semesterData.keys.sortedWith(compareBy { listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").indexOf(it) })
            sortedDays.forEach { day ->
                // Explicitly get the data for the current day from the semesterData map
                val dayTimetableData = semesterData[day]
                // Check if data exists for that day before calling DayTimetable
                if (dayTimetableData != null) {
                    DayTimetable(day = day, dayData = dayTimetableData) // Pass the retrieved map explicitly
                }
            }
        }
    }
}

@Composable fun DayTimetable(day: String, dayData: Map<String, JsonObject>) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Text(day, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        val sortedTimeSlots = dayData.keys.sorted()
        sortedTimeSlots.forEach { timeSlot -> dayData[timeSlot]?.let { TimeSlotEntry(timeSlot, it); Spacer(Modifier.height(4.dp)) } }
    }
}

@Composable
fun TimeSlotEntry(timeSlot: String, slotData: JsonObject) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = timeSlot,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))

            if (slotData.has("batch") && slotData.get("batch")?.asString == "All") {
                SlotDetailText(slotData)
            } else {
                val batchMap = remember(slotData) {
                    slotData.keySet()
                        .sorted()
                        .mapNotNull { batchKey ->
                            try {
                                batchKey to slotData.getAsJsonObject(batchKey)
                            } catch (e: Exception) {
                                Log.e("SlotParse", "$batchKey Error", e)
                                null
                            }
                        }
                }

                batchMap.forEach { (batchKey, batchDetails) ->
                    Text(
                        text = "$batchKey:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    SlotDetailText(batchDetails)
                }
            }
        }
    }
}

