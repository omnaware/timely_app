package com.lonecode.upload // Or your actual package

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.JsonObject
import com.lonecode.R
import com.lonecode.ui.theme.TimelyTheme // Import your theme
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.lonecode.timetablecard.TimetableUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    viewModel: TimetableViewModel = viewModel(),
    onNavigateBack: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() } // For showing publish messages
    val scope = rememberCoroutineScope()

    // --- Effect for Showing Snackbars on Publish Status Change ---
    LaunchedEffect(uiState.publishSuccessMessage) {
        uiState.publishSuccessMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short
            )
            viewModel.clearPublishMessages() // Clear message after showing
        }
    }
    LaunchedEffect(uiState.publishErrorMessage) {
        uiState.publishErrorMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Long, // Show errors for longer
                withDismissAction = true
            )
            viewModel.clearPublishMessages() // Clear message after showing
        }
    }
    // --- End Effect ---


    TimelyTheme {
        Scaffold(
            topBar = {
                TimetableTopAppBar(
                    uiState = uiState,
                    onDownloadClick = { viewModel.showDownloadDialog() },
                    onPublishClick = {
                        if (!uiState.isPublishing) { // Prevent multiple clicks
                            viewModel.publishTimetable()
                        }
                    },
                    onBackClick = onNavigateBack
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }, // Add SnackbarHost
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when {
                    uiState.isLoading -> LoadingState() // For initial generation
                    uiState.errorMessage != null -> ErrorState(uiState.errorMessage)
                    uiState.timetableData != null -> TimetableContent(uiState.timetableData!!)
                    else -> EmptyState()
                }

                // --- Overlay for Publishing Status ---
                if (uiState.isPublishing) {
                    PublishingOverlay()
                }
                // --- End Overlay ---
            }

            if (uiState.showDownloadDialog) {
                DownloadSemesterDialog(
                    availableSemesters = uiState.availableSemestersForDownload,
                    onDismiss = { viewModel.dismissDownloadDialog() },
                    onSelectSemester = { selectedSemester ->
                        viewModel.dismissDownloadDialog()
                        handlePdfDownload(context, viewModel, selectedSemester)
                    }
                )
            }
        }
    }
}
private fun handlePdfDownload(context: Context, viewModel: TimetableViewModel, semester: String) {
    val pdfUrl = viewModel.getPdfUrlForSemester(semester)
    if (pdfUrl != null) {
        Log.i("TimetableScreen", "Viewing PDF for $semester from $pdfUrl")
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl)).apply {
                // Optional: Add flags if needed, e.g., for opening in a new task or granting read URI permission
                // addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.e("TimetableScreen", "No PDF viewer found", e)
            Toast.makeText(context, "No application found to open PDF.", Toast.LENGTH_LONG).show()
        }
        catch (e: Exception) {
            Log.e("TimetableScreen", "Error starting PDF view intent", e)
            Toast.makeText(context, "Could not open PDF link.", Toast.LENGTH_SHORT).show()
        }
    } else {
        Toast.makeText(context, "PDF URL not found for $semester.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun PublishingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)), // Semi-transparent overlay
        contentAlignment = Alignment.Center
    ) {
        Card(
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Publishing Timetable...",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimetableTopAppBar(
    uiState: TimetableScreenState, // Now TimetableScreenState
    onDownloadClick: () -> Unit,
    onPublishClick: () -> Unit,
    onBackClick: (() -> Unit)?
) {
    TopAppBar(
        title = { Text("Generated Timetable", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = { /* ... */ },
        actions = {
            AnimatedVisibility(
                visible = !uiState.isLoading && uiState.errorMessage == null && uiState.timetableData != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row {
                    IconButton(onClick = onDownloadClick) { /* ... */ }
                    IconButton(
                        onClick = onPublishClick,
                        enabled = !uiState.isPublishing // Disable while publishing
                    ) {
                        if (uiState.isPublishing) {
                            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_insert),
                                contentDescription = "Publish Timetable",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface, // Use surface for app bar
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

// --- State Composables (Loading, Error, Empty, Success) ---
@Composable
private fun LoadingState() {
    var loadingTextIndex by remember { mutableStateOf(0) }
    val loadingMessages = listOf(
        "Crafting your schedule...",
        "Consulting the time lords...",
        "Aligning academic stars...",
        "Optimizing your learning journey...",
        "Brewing the perfect timetable...",
        "Just a moment more..."
    )

    // Animate loading text
    LaunchedEffect(Unit) { // Key to Unit ensures it runs once on composition
        while (true) {
            delay(2000) // Change message every 2 seconds
            loadingTextIndex = (loadingTextIndex + 1) % loadingMessages.size
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(24.dp))
        Text(
            text = loadingMessages[loadingTextIndex],
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .animateContentSize() // Smooth transition between texts
                .padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun ErrorState(errorMessage: String?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp), // More padding for error state
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Info, // A more descriptive error icon
            contentDescription = "Error",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Oops! Something went wrong.",
            style = MaterialTheme.typography.titleMedium, // Use titleMedium for error heading
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            errorMessage ?: "An unknown error occurred while generating the timetable.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant // Softer color for error details
        )
        // Optional: Add a retry button here if applicable
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Clear, // Icon suggesting emptiness or waiting
            contentDescription = "No data",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(60.dp)
        )
        Spacer(Modifier.height(20.dp))
        Text(
            "No Timetable Data",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Timetable data has not been loaded or generated yet.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimetableContent(timetableData: Map<String, Map<String, Map<String, JsonObject>>>) {
    // Sort semesters: "Semester 1", "Semester 2", etc. or by your specific naming
    val sortedSemesters = remember(timetableData) {
        timetableData.keys.sortedWith(compareBy {
            // Basic numeric sort if semester names are like "Semester X"
            it.substringAfterLast(" ").toIntOrNull() ?: Int.MAX_VALUE
        }).toList() // Use toList for stability with LazyColumn items
    }

    if (sortedSemesters.isEmpty()) {
        EmptyState() // Show empty state if, after sorting, there's nothing (shouldn't happen if timetableData is not null)
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp), // Consistent padding
        contentPadding = PaddingValues(top = 16.dp, bottom = 72.dp), // Padding for content, bottom for FAB if any
        verticalArrangement = Arrangement.spacedBy(20.dp) // Increased spacing between semester cards
    ) {
        items(items = sortedSemesters, key = { it }) { semesterName ->
            val semesterTimetable = timetableData[semesterName]
            if (semesterTimetable != null) {
                SemesterTimetableCard(semesterName, semesterTimetable)
            }
        }
    }
}

// Order of days for sorting
private val dayOrder = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

@Composable
fun SemesterTimetableCard(semesterName: String, semesterData: Map<String, Map<String, JsonObject>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), // Subtle elevation
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface) // Use surface color
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = semesterName,
                style = MaterialTheme.typography.titleLarge, // Use titleLarge for semester
                color = MaterialTheme.colorScheme.primary, // Highlight semester name
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Sort days according to a predefined order
            val sortedDays = remember(semesterData) {
                semesterData.keys.sortedWith(compareBy { dayOrder.indexOf(it).let { if (it == -1) Int.MAX_VALUE else it } })
            }

            if (sortedDays.isEmpty()) {
                Text(
                    "No schedule available for this semester.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                sortedDays.forEach { day ->
                    semesterData[day]?.let { dayTimetableData ->
                        if (dayTimetableData.isNotEmpty()) { // Only show day if it has entries
                            DayTimetable(day = day, dayData = dayTimetableData)
                            if (day != sortedDays.last()) { // Add divider between days
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) // Softer divider
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DayTimetable(day: String, dayData: Map<String, JsonObject>) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = day,
            style = MaterialTheme.typography.titleMedium, // Use titleMedium for day
            fontWeight = FontWeight.Bold, // As per your typography but can be explicit
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Sort time slots (e.g., "09:00-10:00", "10:00-11:00")
        val sortedTimeSlots = remember(dayData) { dayData.keys.sorted() }

        if (sortedTimeSlots.isEmpty()) {
            Text(
                "No classes scheduled for $day.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
            )
        } else {
            sortedTimeSlots.forEach { timeSlot ->
                dayData[timeSlot]?.let { slotJson ->
                    TimeSlotEntry(timeSlot = timeSlot, slotData = slotJson)
                    Spacer(Modifier.height(10.dp)) // Spacing between time slot entries
                }
            }
        }
    }
}

@Composable
fun TimeSlotEntry(timeSlot: String, slotData: JsonObject) {
    // Determine if it's a lecture or practical based on "type" or batch structure
    val isPractical = slotData.has("batch") && slotData.get("batch")?.asString != "All" ||
            slotData.keySet().any { it.startsWith("Batch") } // More robust check for batch structure

    val cardColors = if (isPractical) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), // Lighter secondary for practicals
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer // Ensure text is readable
        )
    } else {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), // Slightly transparent surface variant for lectures
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    val border = if (isPractical) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary) else null


    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp), // Softer corners
        colors = cardColors,
        border = border
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top // Align time to the top
        ) {
            // Time Slot on the left
            Text(
                text = timeSlot.replace("-", "\n-\n"), // Break time slot for better vertical fit
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), // Use labelMedium for time
                color = if (isPractical) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.25f).padding(end = 8.dp) // Allocate space for time
            )

            VerticalDivider( // Visual separator
                modifier = Modifier.height(IntrinsicSize.Min).padding(vertical = 4.dp), // Adjust height
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            )

            // Slot details on the right
            Column(Modifier.weight(0.75f).padding(start = 10.dp)) {
                // Common logic for "All" batches or single entry practicals
                if (slotData.has("batch") && slotData.get("batch")?.asString == "All" || !isPractical) {
                    SlotDetailContent(slotData, isLecture = !isPractical)
                } else {
                    // Handling multiple batches for practicals
                    val batchMap = remember(slotData) {
                        slotData.keySet()
                            .filter { it.startsWith("Batch") } // Ensure we only process batch keys
                            .sorted()
                            .mapNotNull { batchKey ->
                                try {
                                    batchKey to slotData.getAsJsonObject(batchKey)
                                } catch (e: IllegalStateException) { // Catch if not an object (though it should be)
                                    Log.e("SlotParse", "Error parsing batch '$batchKey': Not a JsonObject.", e)
                                    null
                                } catch (e: Exception) {
                                    Log.e("SlotParse", "Generic error parsing batch '$batchKey'.", e)
                                    null
                                }
                            }
                    }

                    if (batchMap.isEmpty() && isPractical) {
                        // If it's marked as practical but no "Batch X" found, display main content as practical
                        SlotDetailContent(slotData, isLecture = false)
                    } else {
                        batchMap.forEachIndexed { index, (batchKey, batchDetails) ->
                            Text(
                                text = batchKey, // e.g., "Batch A"
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface, // Darker for batch title
                                modifier = Modifier.padding(top = if (index > 0) 6.dp else 0.dp) // Add top padding for subsequent batches
                            )
                            SlotDetailContent(batchDetails, isLecture = false) // Batches are practicals
                        }
                    }
                }
            }
        }
    }
}

// In TimeScreen.kt

@Composable
fun SlotDetailContent(details: JsonObject, isLecture: Boolean) {
    // Helper function to safely get string or default
    fun JsonObject.getStringOrNull(key: String): String? {
        val element = this.get(key)
        // Check if element is not null AND not JsonNull before calling asString
        return if (element != null && !element.isJsonNull) {
            element.asString
        } else {
            null // Return actual null if key missing or value is JsonNull
        }
    }

    val subject = details.getStringOrNull("subject") ?: "N/A"
    val professor = details.getStringOrNull("professor") // Will be null if missing or JsonNull
    val room = details.getStringOrNull("room")           // Will be null if missing or JsonNull

    Text(
        text = subject,
        style = if (isLecture) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface
    )

    // Only display professor and room if they are not null (after safe extraction)
    professor?.let {
        Text(
            text = "Prof: $it",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
    room?.let {
        Text(
            text = "Room: $it",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}