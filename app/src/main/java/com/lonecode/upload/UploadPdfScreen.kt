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
import com.lonecode.data.models.upload.SubjectLtpData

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
                                val ltpMapToSend: Map<String, List<SubjectLtpData>> = ltpDataMapForNav.associate { semesterData ->

                                    semesterData.semester to semesterData.subjects // Key: semester name, Value: list of subjects
                                }
                                val type = uiState.selectedSemesterType ?: "Selected"
                                val sems = ltpMapToSend.keys.joinToString(" & Sem ")
                                val prompt = """Generate a ${type} sem timetable for ${sems} timetable just give the json and validation report in output noting else and follow strict json structure, also mention lecture_type (Theory or Practical)  alos pls also add a fixed recess slot for each day 13:30-14:00 (but lec type Recess,and in professor Recess and batch All)  and pl keep each slot 1 hr only if practical use two consecutive slots  (if sem is 8th even then only two slots of or only half day clg each day and keep the slots 1hr if practical then alos one hr so it is easy to store in database ) pls follow the elective mapping table to map the elective** subjects with direct subject name its strict to follow all the rules constraints and use the mappings provided to you pls use only one hr slots if lab then use two consecutive 1 hr slots for practical there will be two batches batch 1 and batch 2 means in one hr these both batches will run in parallel for diffrent subjects and instructors & of this type there will be two slots. 
                                    semesters < 7 should have a practical of 2hr every day as said of 1 hr each consecutive each day expect friday and saturday and follow 24hr time format 
                                also keep in mind that there will be two hrs practical slot each day except(Fri and Sat) (occupy two consecutive time slots so total will be two hrs) and also apply proper elective subject mapping and professor mapping ensure all the constraints applied
                                lecture -> 1 hour Practical-> 2 hour (two consecutive timelsots wiht each slot having(two batches Batch1(subject 1) and Batch 2(subject2) same for second slot))
                                and for (Open Elective I subject use professor as TBD) also make the elective subject mapping as per given dont jsut give names like Elective II use names given in mapping """
                                Log.d("UploadScreen", "Prompt for generation: ${prompt.take(500)}...")
                                // ----------------------------------------

                                val ltpJsonString = try {
                                    // Serialize the MAP, not the original LIST
                                    Gson().toJson(ltpMapToSend)
                                } catch (e: Exception) {
                                    Log.e("UploadScreen", "Failed to serialize transformed LTP Map", e)
                                    null
                                }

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