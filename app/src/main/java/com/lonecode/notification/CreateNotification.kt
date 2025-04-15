package com.lonecode.notification

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lonecode.input.InputField
import com.lonecode.timetablecard.CustomDropdownMenu
import com.lonecode.utils.SharedPrefsManager

@Composable
fun NewNotificationScreen(
    navController: NavController,
    viewModel: NewNotificationViewModel = viewModel(),
) {
    var selectedCourse by remember { mutableStateOf<String?>(null) }
    var selectedTitle by remember { mutableStateOf("") }
    var messageText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val prefs = SharedPrefsManager(LocalContext.current)
    val context = LocalContext.current
    val sendStatus by viewModel.sendStatus.collectAsState()
    val professor by viewModel.professor.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadProfessor(prefs.getUserId().toString())
    }

    LaunchedEffect(sendStatus) {
        sendStatus?.let { result ->
            result.onSuccess {
                Toast.makeText(context, "Notification sent successfully!", Toast.LENGTH_SHORT).show()
                navController.popBackStack()
            }.onFailure {
                Toast.makeText(context, "Failed to send: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp), // apply screen padding
            verticalArrangement = Arrangement.Top
        ) {
            val isLoading by viewModel.isLoading.collectAsState()

            if (isLoading) {
                Dialog(onDismissRequest = {}) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 8.dp,
                        color = Color.White
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .width(200.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(text = "Sending Notification...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text("Create Notification", style = MaterialTheme.typography.titleLarge)
            }

            Spacer(modifier = Modifier.height(24.dp))

            CustomDropdownMenu(
                items = listOf("Sem 3", "Sem 4", "Sem 5", "Sem 6", "Sem 7", "Sem 8", "Broadcast"),
                selectedItem = selectedCourse,
                onItemSelected = {
                    selectedCourse = it
                    viewModel.onDropdownSelectionChanged(it)
                },
                placeholder = "Select Semester",
                modifier = Modifier.padding(6.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            InputField(
                value = selectedTitle,
                onValueChange = {selectedTitle = it},
                hint = "Title",
                leadingIcon = com.lonecode.R.drawable.ic_email,
                modifier = Modifier.fillMaxWidth().padding(6.dp)
            )


            Spacer(modifier = Modifier.height(6.dp))
            InputField(
                value = messageText,
                onValueChange = {messageText = it},
                hint = "Enter Message to send ",
                leadingIcon = com.lonecode.R.drawable.ic_email,
                modifier = Modifier.fillMaxWidth().height(200.dp).padding(6.dp)
            )


            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (selectedTitle.isBlank() || messageText.isBlank()) {
                        errorMessage = "Title and message must not be empty"
                        return@Button
                    }

//                    if (professor == null) {
//                        errorMessage = "Professor data not loaded."
//                        return@Button
//                    }

                    errorMessage = null
                    viewModel.sendNotification(
                        title = selectedTitle,
                        messageBody = messageText,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Send",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Notification")
            }

            errorMessage?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

fun formatProfessorName(rawName: String): String {
    val name = rawName.removePrefix("prof.").trim()
    val parts = name.split("\\s+".toRegex())

    return if (parts.size >= 2) {
        val firstInitial = parts[0].firstOrNull()?.uppercase() ?: ""
        val lastName = parts.subList(1, parts.size).joinToString(" ")
        "Prof. $firstInitial $lastName"
    } else {
        // If only one part (like just "Chandan"), return as "Prof. Chandan"
        "Prof. ${parts[0]}"
    }
}

