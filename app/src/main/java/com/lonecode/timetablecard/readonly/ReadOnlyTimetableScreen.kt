package com.lonecode.timetablecard.readonly

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.timetable.TimeSlot // Use original TimeSlot

@Composable
fun ReadOnlyTimetableScreen(
    timeSlots: List<TimeSlot>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
    // --- NO EDITING CALLBACKS ---
    // onAddClick: (slot: TimeSlot) -> Unit,
    // onEditClick: (course: Course, slot: TimeSlot) -> Unit,
    // onDeleteClick: (course: Course, slot: TimeSlot) -> Unit,
    // onDrop: (draggedIndex: Int, targetIndex: Int) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (!isLoading) {
            if (timeSlots.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(0.dp) // Keep items touching
                ) {
                    itemsIndexed(
                        items = timeSlots,
                        key = { _, item -> item.id } // Use stable key
                    ) { index, timeSlot ->
                        // --- Call the NEW ReadOnlyTimeSlotItem ---
                        ReadOnlyTimeSlotItem(
                            timeSlot = timeSlot,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                // Empty state
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No schedule found for this day.")
                }
            }
        }
        // Loading indicator handled by parent (ReadOnlyTimetableScreenMain)
    }
}