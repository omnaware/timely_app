package com.lonecode.upload
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable fun DownloadSemesterDialog(availableSemesters: List<String>, onDismiss: () -> Unit, onSelectSemester: (semester: String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text("Download Timetable PDF") },
        text = {
            Column {
                Text("Select semester to download:")
                Spacer(Modifier.height(16.dp))
                availableSemesters.forEach { semester ->
                    TextButton(onClick = { onSelectSemester(semester) }, modifier = Modifier.fillMaxWidth()) {
                        Text(semester, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}