package com.lonecode.notification

import android.widget.Toast
import androidx.compose.foundation.layout.* // Keep existing layout imports
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.* // Import other needed icons like Category, Edit, Message etc.
import androidx.compose.material3.* // Use M3 components
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lonecode.R
import com.lonecode.nav.Screen
// Remove CustomDropdownMenu import if it's M2 or custom and replace with M3 ExposedDropdownMenuBox
// import com.lonecode.timetablecard.CustomDropdownMenu
// Remove InputField import and replace with M3 OutlinedTextField
// import com.lonecode.input.InputField
import com.lonecode.utils.SharedPrefsManager // Keep if needed

// Predefined titles list
val predefinedTitles = listOf(
    "Lecture Cancelled",
    "Lecture Rescheduled",
    "Extra Lecture Scheduled",
    "Practical Cancelled",
    "No College Today",
    "Assignment Reminder",
    "Important Update"
)

@OptIn(ExperimentalMaterial3Api::class) // Needed for ExposedDropdownMenuBox
@Composable
fun NewNotificationScreen(
    navController: NavController,
    viewModel: NewNotificationViewModel = viewModel(),
) {
    // State variables
    var selectedSemester by remember { mutableStateOf<String?>(null) }
    var titleText by remember { mutableStateOf("") } // Handles both selection and custom input
    var messageText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSemesterDropdownExpanded by remember { mutableStateOf(false) }
    var isTitleDropdownExpanded by remember { mutableStateOf(false) }

    // Context, Prefs, ViewModel states
    val prefs = SharedPrefsManager(LocalContext.current)
    val context = LocalContext.current
    val sendStatus by viewModel.sendStatus.collectAsState()
    // val professor by viewModel.professor.collectAsState() // Only needed if displaying prof name here
    val isLoading by viewModel.isLoading.collectAsState()

    // Load professor data when screen loads
    LaunchedEffect(Unit) {
        viewModel.loadProfessor(prefs.getUserId().toString())
    }

    // Observe send status for showing toasts and navigating back
    LaunchedEffect(sendStatus) {
        sendStatus?.let { result ->
            // Clear the flow value so the toast doesn't re-show on config change
            viewModel.clearSendStatus() // Add this function to ViewModel

            result.onSuccess {
                Toast.makeText(context, "Notification sent!", Toast.LENGTH_SHORT).show()
                navController.popBackStack()
            }.onFailure {
                errorMessage = "Failed: ${it.message}" // Show error inline
                // Toast.makeText(context, "Failed: ${it.message}", Toast.LENGTH_LONG).show()
            }
            // Reset status in ViewModel if needed after handling
            // viewModel.resetSendStatus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Notification") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        // Loading Dialog
        if (isLoading) {
            Dialog(onDismissRequest = {}) { // Prevent dismissal while loading
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface // Use theme color
                ) {
                    Row( // Use Row for better alignment
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Sending...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Main Content Column - Scrollable
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // Apply padding from Scaffold
                .padding(horizontal = 16.dp, vertical = 20.dp) // Add consistent screen padding
                .verticalScroll(rememberScrollState()), // Make column scrollable
            verticalArrangement = Arrangement.spacedBy(16.dp) // Consistent spacing between elements
        ) {

            // --- Semester Dropdown ---
            ExposedDropdownMenuBox(
                expanded = isSemesterDropdownExpanded,
                onExpandedChange = { isSemesterDropdownExpanded = !isSemesterDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = selectedSemester ?: "",
                    onValueChange = { }, // Read-only, selection happens in menu items
                    readOnly = true,
                    label = { Text("Select Semester/Target") },
                    placeholder = { Text("Select Semester or Broadcast") },
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_timetable), contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isSemesterDropdownExpanded) },
                    modifier = Modifier
                        .menuAnchor() // Important for positioning the dropdown
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors() // Use default M3 colors
                )
                ExposedDropdownMenu(
                    expanded = isSemesterDropdownExpanded,
                    onDismissRequest = { isSemesterDropdownExpanded = false }
                ) {
                    listOf("Sem 3", "Sem 4", "Sem 5", "Sem 6", "Sem 7", "Sem 8", "Broadcast").forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item) },
                            onClick = {
                                selectedSemester = item
                                viewModel.onDropdownSelectionChanged(item)
                                isSemesterDropdownExpanded = false
                                errorMessage = null // Clear error on selection change
                            }
                        )
                    }
                }
            }

            // --- Title Dropdown/TextField ---
            ExposedDropdownMenuBox(
                expanded = isTitleDropdownExpanded,
                onExpandedChange = { isTitleDropdownExpanded = !isTitleDropdownExpanded }
            ) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it }, // Allow typing custom title
                    label = { Text("Title") },
                    placeholder = { Text("Select or type a title") },
                    leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isTitleDropdownExpanded) }, // Typo corrected
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true, // Title should be single line
                    colors = OutlinedTextFieldDefaults.colors()
                )
                ExposedDropdownMenu(
                    expanded = isTitleDropdownExpanded,
                    onDismissRequest = { isTitleDropdownExpanded = false }
                ) {
                    predefinedTitles.forEach { title ->
                        DropdownMenuItem(
                            text = { Text(title) },
                            onClick = {
                                titleText = title // Set text field to selected title
                                isTitleDropdownExpanded = false
                                errorMessage = null
                            }
                        )
                    }
                }
            }


            // --- Message Text Area ---
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                label = { Text("Message Body") },
                placeholder = { Text("Enter the full notification message here...") },
                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_email), contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 150.dp), // Make it look like a text area
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors()
                // minLines = 5 // Alternative to defaultMinSize
            )

            // --- Error Message Display ---
            errorMessage?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error, // Use theme error color
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }

            // --- Send Button ---
            Button(
                onClick = {
                    // Validation
                    if (selectedSemester == null || viewModel.topic.isBlank()) {
                        errorMessage = "Please select a target semester or broadcast"
                        return@Button
                    }
                    if (titleText.isBlank()) {
                        errorMessage = "Please enter or select a title"
                        return@Button
                    }
                    if (messageText.isBlank()) {
                        errorMessage = "Message body cannot be empty"
                        return@Button
                    }

                    // Clear error and send
                    errorMessage = null
                    viewModel.sendNotification(
                        title = titleText,
                        messageBody = messageText,
                        // Topic is already set in ViewModel via onDropdownSelectionChanged
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp), // Slightly taller button
                enabled = !isLoading, // Disable button while loading
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp) // Match input field rounding
            ) {
                Icon(
                    imageVector = Icons.Filled.Send,
                    contentDescription = "Send",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Send Notification", fontWeight = FontWeight.SemiBold)
            }
        } // End Main Content Column
    } // End Scaffold
}

// Keep this utility function or move it to a utils file
fun formatProfessorName(rawName: String?): String {
    val name = rawName?.removePrefix("prof.")?.trim() ?: return "N/A" // Handle null input
    val parts = name.split("\\s+".toRegex()).filter { it.isNotBlank() } // Filter empty parts

    return when {
        parts.size >= 2 -> {
            val firstInitial = parts[0].firstOrNull()?.uppercase() ?: ""
            val lastName = parts.subList(1, parts.size).joinToString(" ")
            "Prof. $firstInitial $lastName"
        }
        parts.size == 1 -> "Prof. ${parts[0]}" // Handle single name like "Chandan"
        else -> "Prof. ?" // Handle cases with no valid name parts
    }
}