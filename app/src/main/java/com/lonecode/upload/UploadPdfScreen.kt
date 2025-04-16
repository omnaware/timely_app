package com.lonecode.upload


import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.Gson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadScreen(
    viewModel: UploadViewModel = viewModel(),
    // Callback to trigger navigation with prompt and LTP JSON string
    onGenerateTimetable: (prompt: String, ltpJsonString: String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var dropdownExpanded by remember { mutableStateOf(false) }
    val semesterTypes = listOf("Even", "Odd")

    val showConfirmationDialog = uiState.showLtpDialog
    val ltpDataMapForNav = uiState.ltpDataForNav

    Scaffold(
        topBar = { TopAppBar(title = { Text("Upload Semester Files") }) }
    ) { paddingValues ->
        Card(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                // Title
                Text(
                    text = when(uiState.selectedSemesterType){
                        "Even" -> "Upload Even Semester Files"; "Odd" -> "Upload Odd Semester Files"; else -> "Select Semester Type" },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 20.dp)
                )

                // Dropdown
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { if (!uiState.isUploadingAll) dropdownExpanded = !dropdownExpanded },
                ) {
                    OutlinedTextField(
                        value = uiState.selectedSemesterType ?: "Select Type...", onValueChange = {}, readOnly = true,
                        label = { Text("Semester Type") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        enabled = !uiState.isUploadingAll, modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = dropdownExpanded, onDismissRequest = { dropdownExpanded = false }) {
                        semesterTypes.forEach { selectionOption ->
                            DropdownMenuItem(
                                text = { Text(selectionOption) }, enabled = !uiState.isUploadingAll,
                                onClick = { viewModel.updateSemesterType(selectionOption); dropdownExpanded = false }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Upload Items List
                if (uiState.selectedSemesterType != null) {
                    Column {
                        uiState.uploadItems.forEach { itemState ->
                            SemesterUploadItem(itemState, context, !uiState.isUploadingAll) { sem, uri ->
                                viewModel.onFileSelected(sem, uri, context)
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    // Status Message Area
                    AnimatedVisibility(visible = uiState.overallUploadMessage != null || uiState.isUploadingAll) {
                        Row( Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.Center, Alignment.CenterVertically) {
                            if(uiState.isUploadingAll && uiState.overallUploadMessage?.contains("Ready") != true) {
                                CircularProgressIndicator(Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = uiState.overallUploadMessage ?: "", style = MaterialTheme.typography.bodyMedium,
                                color = if (uiState.overallUploadMessage?.contains("failed|error", ignoreCase = true) == true) MaterialTheme.colorScheme.error else LocalContentColor.current
                            )
                        }
                    }

                    // Upload Button
                    Button(
                        onClick = { viewModel.uploadAllSelectedFiles(context) },
                        enabled = uiState.isUploadAllEnabled && !uiState.isUploadingAll,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp)
                    ) {
                        Icon(Icons.Filled.KeyboardArrowUp, null); Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Upload Files")
                    }
                } else {
                    Text("Please select 'Even' or 'Odd'...", Modifier.align(Alignment.CenterHorizontally).padding(top = 20.dp))
                }
            } // End Card Column
        } // End Card

        // Confirmation Dialog (Shows when showLtpDialog is true)
        if (showConfirmationDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissLtpDialog() },
                icon = { Icon(Icons.Default.DateRange, null) },
                title = { Text("Ready to Generate?") },
                text = { Text("LTP data loaded. Proceed to generate timetable?") },
                confirmButton = {
                    Button(
                        enabled = ltpDataMapForNav != null,
                        onClick = {
                            if (ltpDataMapForNav != null) {
                                // --- Construct Prompt (Refine as needed) ---
                                val type = uiState.selectedSemesterType ?: "Selected"
                                val sems = ltpDataMapForNav.keys.joinToString(" & Sem ")
                                val prompt = "Generate a ${type} timetable for ${sems}.\n" +
                                        "Just give the json output, strictly following the provided JSON structure and constraints.\n" +
                                        "Also mention lecture_type (Theory or Practical).\n" +
                                        "Also add a fixed recess slot for each day from 13:30 to 14:00 (lecture_type: Recess, professor: Recess, batch: All).\n" +
                                        "Keep each lecture/theory slot exactly 1 hour long.\n" +
                                        "Use two consecutive 1-hour slots for practical labs (total 2 hours).\n" +
                                        "If a semester included in the request is \"Eighth\", schedule only a half day (e.g., slots before the 13:30 recess) and ensure even its practicals are only 1 hour long slots.\n" +
                                        "For practical slots, schedule two batches (Batch1, Batch2) in parallel within their respective hour(s).\n" +
                                        "Semesters less than 7 must have a 2-hour practical session (two consecutive 1hr slots) scheduled each day, excluding Friday and Saturday.\n" +
                                        "Strictly use 24-hour format time (e.g., 14:00).\n" +
                                        "Use the provided LTP data for subject details, L-T-P hours, and categories to determine scheduling constraints." // Your detailed prompt
                                Log.d("UploadScreen", "Prompt for generation: ${prompt.take(500)}...")
                                // ----------------------------------------

                                // --- Serialize Map to JSON String ---
                                val ltpJsonString = try { Gson().toJson(ltpDataMapForNav) } catch (e: Exception) { null }
                                // ---------------------------------

                                if (ltpJsonString != null) {
                                    onGenerateTimetable(prompt, ltpJsonString) // Trigger navigation
                                    viewModel.clearLtpDataForNavigation() // Clear temp data
                                    viewModel.dismissLtpDialog() // Dismiss dialog state
                                } else {
                                    Log.e("UploadScreen", "Failed to serialize LTP data for navigation")
                                    Toast.makeText(context, "Error preparing data", Toast.LENGTH_SHORT).show()
                                    viewModel.dismissLtpDialog()
                                }
                            } else {
                                Log.e("UploadScreen", "Generate clicked but LTP map was null!")
                                viewModel.dismissLtpDialog()
                            }
                        }
                    ) { Text("Generate") }
                },
                dismissButton = { TextButton(onClick = { viewModel.dismissLtpDialog() }) { Text("Cancel") } }
            )
        } // End Dialog
    } // End Scaffold
}