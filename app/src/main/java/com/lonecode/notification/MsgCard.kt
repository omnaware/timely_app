package com.lonecode.notification

import androidx.compose.animation.animateContentSize // Import for smooth expansion
import androidx.compose.foundation.ExperimentalFoundationApi // Import for combinedClickable
import androidx.compose.foundation.combinedClickable // Import for click + long press
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications // Using filled icon
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.* // Import getValue/setValue delegates
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
// Remove pointerInput import if not used elsewhere
// import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow // Import for ellipsis
import androidx.compose.ui.unit.dp
import com.lonecode.notification.MsgData // Your data class



// Define max characters for summary and lines
private const val SUMMARY_MAX_LENGTH =20
private const val SUMMARY_MAX_LINES = 1

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MsgCard(
    msgData: MsgData,
    modifier: Modifier = Modifier,
    onLongClick: (MsgData) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme

    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { isExpanded = !isExpanded },
                onLongClick = { onLongClick(msgData) }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Notifications,
                contentDescription = "Notification Icon",
                tint = colors.primary.copy(alpha = 0.8f), // Soft primary tone
                modifier = Modifier
                    .size(24.dp)
                    .align(Alignment.CenterVertically)
                    .padding(top = 2.dp)
            )

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize()
            ) {
                // Title
                Text(
                    text = msgData.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface // Better contrast across themes
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (isExpanded) {
                    Text(
                        text = msgData.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface.copy(alpha = 0.87f) // Standard readable body
                    )
                } else {
                    val summary = if (msgData.body.length > SUMMARY_MAX_LENGTH) {
                        msgData.body.take(SUMMARY_MAX_LENGTH).trimEnd() + "..."
                    } else {
                        msgData.body
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface.copy(alpha = 0.75f),
                        maxLines = SUMMARY_MAX_LINES,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "By: ${formatProfessorName(msgData.professor_name)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.outline.copy(alpha = 0.9f)
                    )
                    Text(
                        text = msgData.time,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.outline.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}
