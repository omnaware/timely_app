package com.lonecode.timetablecard.readonly

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timetable.TimeSlot // Use original TimeSlot

@Composable
fun ReadOnlyEmptySlotCard(
    timeSlot: TimeSlot,
    modifier: Modifier = Modifier
    // --- NO onAddClick callback ---
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp), // Keep consistent styling
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), // Consistent elevation
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface) // Consistent color
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp), // Consistent padding
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Time Column (same as original)
            Column(horizontalAlignment = Alignment.Start) {
                Text(timeSlot.startTime, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(timeSlot.endTime, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // "No class" Text (occupies middle space)
            Text(
                "No class scheduled",
                fontSize = 16.sp,
                color = Color.Gray,
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp).align(Alignment.CenterVertically) // Ensure it's centered vertically
            )
            // Placeholder for button space to maintain alignment with occupied cards if needed
            Spacer(modifier = Modifier.width(48.dp)) // Width of the IconButton in original
        }
    }
}