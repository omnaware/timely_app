package com.lonecode.timetablecard

data class TimetableSlot(
//    val id: Int,
    val startTime: String,
    val endTime: String,
    val lectureType: String = "Lecture",
    val subject: String? = null,
    val subjectBatch1: String? = null,
    val subjectBatch2: String? = null,
    val professor: String? = null,
    val batch: String = "Both",
    val availableSubjects: List<String> = listOf("Maths", "Chemistry", "Physics"),
    val availableProfessors: List<String> = listOf("Dr. Brown", "Dr. Smith", "Dr. Williams")
)
