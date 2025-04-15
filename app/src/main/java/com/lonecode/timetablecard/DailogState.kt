package com.lonecode.timetablecard

import com.example.timetable.TimeSlot

data class DialogState(
    val isEditing: Boolean,
    val slot: TimeSlot? = null, // Slot being edited or to be added
    val selectedLectureType: String = "",
    val selectedSubject1: String = "",
    val selectedSubject2: String = "",
    val selectedProfessor1: String = "",
    val selectedProfessor2: String = ""
)