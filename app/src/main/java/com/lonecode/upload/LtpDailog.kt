package com.lonecode.upload

// Jetpack Compose UI Imports
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

@Composable
fun LtpDisplayDialog(
    ltpJsonString: String,
    onDismiss: () -> Unit,
    onGenerateClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // Icon = { Icon(Icons.Default.DataObject, contentDescription = "JSON Data") }, // Optional Icon
        title = { Text("LTP Data Loaded") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Timetable data loaded successfully. Review the JSON below:",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                // Box containing scrollable Text area for JSON
                Box(
                    modifier = Modifier
                        .heightIn(min = 100.dp, max = 400.dp) // Set min/max height for scrollability
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                        .verticalScroll(rememberScrollState()) // Make the content scrollable
                        .padding(horizontal = 8.dp, vertical = 12.dp) // Padding inside the box
                ) {
                    Text(
                        text = ltpJsonString, // Display the pretty-printed JSON
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), // Use Monospace font
                        modifier = Modifier.fillMaxWidth() // Allow text to take full width for wrapping
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onGenerateClick) {
                // Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize)) // Optional Icon
                // Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text("Generate Timetable")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}