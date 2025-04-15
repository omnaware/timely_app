package com.example.timetable // Or your relevant package

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.lonecode.R // Your R file for resources
import com.lonecode.timetablecard.TimetableViewModel.Companion.RECESS_START_TIME
import kotlin.math.roundToInt

// --- TimetableScreen Composable ---
@Composable
fun TimetableScreen(
    timeSlots: List<TimeSlot>,
    isLoading: Boolean, // Accept loading state from parent
    // --- CORRECTED Callback Signatures ---
    onAddClick: (slot: TimeSlot) -> Unit,
    onEditClick: (course: Course, slot: TimeSlot) -> Unit, // Expects both
    onDeleteClick: (course: Course, slot: TimeSlot) -> Unit, // Expects both
    onDrop: (draggedIndex: Int, targetIndex: Int) -> Unit, // Keep if drag/drop used
    modifier: Modifier = Modifier
) {
    // Internal state for drag mechanics (Keep if using drag/drop)
    var itemHeightPx by remember { mutableStateOf(0f) }
    var draggingItemIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = modifier.fillMaxSize()) {
        // Show content only when not loading
        if (!isLoading) {
            if (timeSlots.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(0.dp) // Keep items touching
                ) {
                    itemsIndexed(
                        items = timeSlots,
                        key = { _, item -> item.id } // Stable UI key
                    ) { index, timeSlot -> // timeSlot is the context for this row
                        val isCurrentlyDragging = index == draggingItemIndex

                        TimeSlotItem(
                            timeSlot = timeSlot,
                            isDragging = isCurrentlyDragging,
                            // Pass down the callbacks correctly
                            onAddClick = { onAddClick(timeSlot) }, // Pass the specific slot
                            // These lambdas now pass BOTH course and the current timeSlot
                            onEditClick = { course -> onEditClick(course, timeSlot) },
                            onDeleteClick = { course -> onDeleteClick(course, timeSlot) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { itemHeightPx = it.size.height.toFloat() }
                                .graphicsLayer { // Apply drag visual effects
                                    translationY = if (isCurrentlyDragging) dragOffset.y else 0f
                                    shadowElevation = if (isCurrentlyDragging) 8.dp.toPx() else 0f
                                    scaleX = if (isCurrentlyDragging) 1.02f else 1f
                                    scaleY = if (isCurrentlyDragging) 1.02f else 1f
                                    alpha = if (isCurrentlyDragging) 0.9f else 1.0f
                                }
                                .zIndex(if (isCurrentlyDragging) 1f else 0f)
                                .pointerInput(timeSlot.course) { // Pointer input for drag
                                    if (timeSlot.course != null && timeSlot.startTime != RECESS_START_TIME) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { draggingItemIndex = index; dragOffset = Offset.Zero },
                                            onDrag = { change, dragAmount -> change.consume(); dragOffset += dragAmount },
                                            onDragEnd = {
                                                draggingItemIndex?.let { draggedIdx ->
                                                    val targetIdx = if (itemHeightPx > 0) (draggedIdx + (dragOffset.y / itemHeightPx).roundToInt()).coerceIn(0, timeSlots.lastIndex) else draggedIdx
                                                    if (timeSlots.getOrNull(targetIdx)?.startTime != RECESS_START_TIME) {
                                                        onDrop(draggedIdx, targetIdx)
                                                    } else { Log.w("DragDrop", "Invalid drop on Recess.") }
                                                }
                                                draggingItemIndex = null; dragOffset = Offset.Zero
                                            },
                                            onDragCancel = { draggingItemIndex = null; dragOffset = Offset.Zero }
                                        )
                                    }
                                } // End pointerInput
                        ) // End TimeSlotItem modifier
                    } // End itemsIndexed lambda
                } // End LazyColumn
            } else {
                // Show empty state if not loading and list is empty
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No schedule found for this day.")
                }
            }
        }
        // Loading indicator is handled by parent (TimetableScreenMain)
    } // End outer Box
}


// --- TimeSlotItem Composable ---
@Composable
fun TimeSlotItem(
    timeSlot: TimeSlot,
    isDragging: Boolean,
    // --- These are the callbacks TimeSlotItem itself provides ---
    onAddClick: () -> Unit,
    onEditClick: (course: Course) -> Unit, // Needs course from within
    onDeleteClick: (course: Course) -> Unit, // Needs course from within
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) { // Apply modifier here
        when {
            timeSlot.startTime == RECESS_START_TIME && timeSlot.course == null -> {
                RecessSlotCard(timeSlot = timeSlot, modifier = Modifier.fillMaxWidth())
            }
            timeSlot.course == null -> {
                EmptySlotCard(
                    timeSlot = timeSlot,
                    onAddClick = onAddClick, // Pass the () -> Unit lambda directly
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                // course is non-null here
                val course = timeSlot.course!!
                OccupiedSlotCard(
                    timeSlot = timeSlot, // Pass full slot data
                    // These lambdas call the callbacks passed INTO TimeSlotItem, providing the course
                    onEditClick = { onEditClick(course) },
                    onDeleteClick = { onDeleteClick(course) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}


// --- RecessSlotCard Composable --- (Assumed Correct - No Changes)
@Composable
fun RecessSlotCard(timeSlot: TimeSlot, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(0.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.Start) { /* Time */
                Text(timeSlot.startTime, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(timeSlot.endTime, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.weight(1f).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) { /* Icon + Text */
                Icon(ImageVector.vectorResource(R.drawable.ic_recess), "Recess", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) // Use primary or other neutral color
                Spacer(Modifier.width(8.dp))
                Text("Recess Break", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(48.dp)) // Placeholder for button space
        }
    }
}

// --- EmptySlotCard Composable --- (Assumed Correct - No Changes)
@Composable
fun EmptySlotCard(timeSlot: TimeSlot, onAddClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(0.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.Start) { /* Time */
                Text(timeSlot.startTime, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(timeSlot.endTime, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("No class scheduled", fontSize = 16.sp, color = Color.Gray, modifier = Modifier.weight(1f).padding(horizontal = 16.dp))
            IconButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, "Add class", tint = MaterialTheme.colorScheme.primary) // Use theme color
            }
        }
    }
}

// --- OccupiedSlotCard Composable --- (Assumed Correct - No Changes in signature needed)
@Composable
fun OccupiedSlotCard(
    timeSlot: TimeSlot,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val course = timeSlot.course ?: return // Should ideally not happen if called correctly

    Card(
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(0.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = course.color)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(ImageVector.vectorResource(R.drawable.ic_drag), "Drag", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(end = 8.dp).size(22.dp))
            Column(Modifier.padding(end = 10.dp)) { /* Time */
                Text("${timeSlot.startTime}\n${timeSlot.endTime}", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.9f), lineHeight = 16.sp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) { /* Course Details */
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
            Row(horizontalArrangement = Arrangement.End) { /* Action Buttons */
                IconButton(onClick = onEditClick, modifier = Modifier.size(36.dp)) { Icon(ImageVector.vectorResource(R.drawable.ic_edit), "Edit", tint = Color.White, modifier = Modifier.size(18.dp)) }
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(36.dp)) { Icon(ImageVector.vectorResource(R.drawable.ic_trash), "Delete", tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        } // End Main Row
    } // End Card
}