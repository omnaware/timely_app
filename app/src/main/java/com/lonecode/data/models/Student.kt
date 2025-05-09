package com.lonecode.data.models

import kotlinx.serialization.Serializable

@Serializable
// database repesentation of the student table
data class Student(
    val name: String,
    val department: String,
    val sem: String,
    val abc_id: String,
    val email: String,
    val password: String,
    val contact_no: String?,
    val role: String = "student",
    val rollno: String
)


