package com.lonecode.alert

data class DialogInputData(
    val lectureType: String, // e.g., "Theory", "Practical"
    val subject1Id: Int?, // Use ID from Subject model
    val professor1Id: Int?, // Use ID from ProfessorModel
    val subject2Id: Int? = null, // For Practical
    val professor2Id: Int? = null // For Practical
)
