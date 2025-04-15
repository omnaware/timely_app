package com.lonecode.timetable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lonecode.timetablecard.TimetableSlot

//@Composable
//fun TimetableCard(
//    slot: TimetableSlotCard,
//    onEdit: () -> Unit,
//    onDelete: () -> Unit,
//    onAdd: () -> Unit,
//    modifier: Modifier = Modifier
//) {
//    val backgroundColor = when (slot.type) {
//        "Lab" -> Color(0xFFe3f2fd)
//        "Lecture" -> Color(0xFFe8f5e9)
//        "Seminar" -> Color(0xFFf3e5f5)
//        else -> Color.White
//    }
//
//    Card(
//        modifier = modifier
//            .padding(4.dp)
//            .fillMaxWidth(),
//        colors = CardDefaults.cardColors(containerColor = backgroundColor),
//        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
//    ) {
//        Row(
//            modifier = Modifier.padding(8.dp),
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            Icon(Icons.Default.ArrowDropDown, contentDescription = "Drag", tint = Color.Gray)
//
//            Spacer(Modifier.width(8.dp))
//            Text("${slot.startTime} - ${slot.endTime}", fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
//
//            Spacer(Modifier.width(8.dp))
//
//            if (slot.isScheduled) {
//                Column (Modifier.weight(1f)) {
//                    Text(slot.subjectName, fontWeight = FontWeight.Bold)
//                    Text("${slot.subjectCode} • ${slot.profCode}", style = MaterialTheme.typography.bodySmall)
//                }
//
//                IconButton(onClick = onEdit) {
//                    Icon(Icons.Default.Edit, contentDescription = "Edit")
//                }
//
//                IconButton(onClick = onDelete) {
//                    Icon(Icons.Default.Delete, contentDescription = "Delete")
//                }
//
//            } else {
//                Row(
//                    Modifier.weight(1f),
//                    verticalAlignment = Alignment.CenterVertically,
//                    horizontalArrangement = Arrangement.SpaceBetween
//                ) {
//                    Text("No class scheduled", color = Color.Gray)
//                    IconButton(onClick = onAdd) {
//                        Icon(Icons.Default.Add, contentDescription = "Add")
//                    }
//                }
//            }
//        }
//    }
//}
