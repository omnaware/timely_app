package com.lonecode.upload

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lonecode.R

@Composable
fun SemesterUploadItem(
    itemState: UploadItemState,
    context: Context,
    enabled: Boolean,
    onFileSelected: (semester: Int, uri: Uri?) -> Unit
) {
    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (enabled) onFileSelected(itemState.semester, uri)
    }
    val animatedProgress by animateFloatAsState(itemState.progress, label = "Progress_${itemState.semester}")
    val isActionable = (itemState.status == UploadStatus.IDLE || itemState.status == UploadStatus.ERROR) && enabled
    val statusColor = when (itemState.status) {
        UploadStatus.SUCCESS -> Color(0xFF34A853); UploadStatus.ERROR -> MaterialTheme.colorScheme.error
        UploadStatus.UPLOADING -> MaterialTheme.colorScheme.primary; else -> MaterialTheme.colorScheme.primary
    }
    val contentColor = if (enabled) LocalContentColor.current else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Semester ${itemState.semester}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = contentColor)
            // Action Button/Icon
            when (itemState.status) {
                UploadStatus.IDLE, UploadStatus.ERROR -> {
                    TextButton(onClick = { if (isActionable) filePickerLauncher.launch("*/*") }, enabled = isActionable) {
                        if (itemState.status == UploadStatus.ERROR) {
                            Icon(Icons.Default.Clear, "Error", Modifier.size(20.dp), tint = statusColor); Spacer(Modifier.width(4.dp))
                        }
                        Icon(painter = painterResource(R.drawable.ic_file_upload), "Upload", Modifier.size(20.dp), tint = if (isActionable) statusColor else contentColor)
                        Spacer(Modifier.width(6.dp))
                        Text(if (itemState.fileName != null && isActionable) "Change File" else "Upload PDF/Image", color = if (isActionable) statusColor else contentColor)
                    }
                }
                UploadStatus.SUCCESS -> Icon(Icons.Filled.CheckCircle, "Success", Modifier.size(24.dp), tint = statusColor)
                UploadStatus.UPLOADING -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = statusColor)
            }
        }
        // File Details (Name, Progress, Error)
        if (itemState.fileName != null) {
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, "File", Modifier.size(18.dp).padding(end = 6.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(itemState.fileName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AnimatedVisibility(itemState.status == UploadStatus.UPLOADING || itemState.status == UploadStatus.SUCCESS) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator({ animatedProgress }, Modifier.fillMaxWidth().height(6.dp), color = statusColor, trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), strokeCap = StrokeCap.Round)
                    }
                }
                AnimatedVisibility(itemState.status == UploadStatus.ERROR && itemState.errorMessage != null) {
                    Column {
                        Spacer(Modifier.height(4.dp))
                        Text(itemState.errorMessage ?: "Upload failed.", color = statusColor, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 24.dp))
                    }
                }
            }
        }
    } // End Main Column
}