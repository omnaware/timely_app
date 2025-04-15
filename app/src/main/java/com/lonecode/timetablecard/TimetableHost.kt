package com.lonecode.timetablecard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember

@Composable
fun TimetableHostScreen() {
    // Example state: list of timetable slots
    val slots = remember { mutableStateListOf<TimetableSlot>() }

    TimetableScreenManual()
}
