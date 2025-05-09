package com.lonecode.timetablecard.readonly

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.timetable.TimeSlot // Use original TimeSlot/Course
import com.example.timetable.RecessSlotCard // Re-use existing Recess card visual
import com.lonecode.timetablecard.TimetableViewModel.Companion.RECESS_START_TIME // Access constant

@Composable
fun ReadOnlyTimeSlotItem(
    timeSlot: TimeSlot,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) { // Apply modifier to the container
        when {
            // Use existing Recess card as it's display-only anyway
            timeSlot.startTime == RECESS_START_TIME && timeSlot.course == null -> {
                RecessSlotCard(timeSlot = timeSlot, modifier = Modifier.fillMaxWidth())
            }
            // Show the new ReadOnlyEmptySlotCard
            timeSlot.course == null -> {
                ReadOnlyEmptySlotCard(
                    timeSlot = timeSlot,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // Show the new ReadOnlyOccupiedSlotCard
            else -> {
                ReadOnlyOccupiedSlotCard(
                    timeSlot = timeSlot, // Pass full slot data
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}