package com.lonecode.timetablecard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun DownloadTimetableDialog(
    showDialog: Boolean,
    semesters: List<String>,
    onSemesterSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(text = "Select Semester to Download")
            },
            text = {
                if (semesters.isEmpty()) {
                    Text("Semester list is empty. Cannot download.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp) // Limit height
                    ) {
                        items(semesters) { semester ->
                            Text(
                                text = semester,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSemesterSelected(semester) // Call ViewModel function with selected semester
                                        // Dialog dismissal is handled by the ViewModel's startDownloadTimetable
                                    }
                                    .padding(vertical = 12.dp, horizontal = 16.dp) // Add padding
                            )
                            Divider() // Optional: Add dividers between items
                        }
                    }
                }
            },
            confirmButton = {
                // No confirm button needed, selection handles confirmation
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        )
    }
}