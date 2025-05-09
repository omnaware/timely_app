package com.lonecode.timetablecard.readonly

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timetable.Course // Use original Course/TimeSlot
import com.example.timetable.TimeSlot

@Composable
fun ReadOnlyOccupiedSlotCard(
    timeSlot: TimeSlot,
    modifier: Modifier = Modifier
) {
    val course = timeSlot.course ?: return // Should have a course here

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp), // Consistent style
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), // Consistent elevation
        colors = CardDefaults.cardColors(containerColor = course.color) // Use course color
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Adjust padding slightly since drag handle and buttons are removed
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // --- NO DRAG HANDLE ICON ---
            // Icon(ImageVector.vectorResource(R.drawable.ic_drag), ...)

            // Time Column (adjust padding slightly if needed)
            Column(Modifier.padding(end = 16.dp)) { // Increased end padding
                Text(
                    "${timeSlot.startTime}\n${timeSlot.endTime}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    lineHeight = 16.sp
                )
            }

            // Course Details Column (same as original)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                when (course) {
                    is Course.Theory -> {
                        Text(course.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(3.dp))
                        Text("${course.code} • Prof: ${course.professor}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("Loc: ${course.location}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                    is Course.Lab -> {
                        Text("${course.batch1Subject} | ${course.batch2Subject}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, lineHeight = 18.sp)
                        Spacer(Modifier.height(3.dp))
                        Text("B1:${course.batch1Professor} | B2:${course.batch2Professor}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("Loc: ${course.location}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }

        } // End Main Row
    } // End Card
}