package com.lonecode.profile

sealed class UserProfile {
    abstract val fullName: String
    abstract val role: String
    abstract val email: String
    abstract val phoneNumber: String
    abstract val department: String
    abstract val faculty: String

    data class Professor(
        override val fullName: String,
        override val role: String,
        override val email: String,
        override val phoneNumber: String,
        override val department: String,
        override val faculty: String,
        val facultyId: String,
        val experiance: String
    ): UserProfile()

    data class Student(
        override val fullName: String,
        override val role: String,
        override val email: String,
        override val phoneNumber: String,
        override val department: String,
        override val faculty: String,
        val abcId: String,
        val year: String,
        val rollno: String
    ): UserProfile()
}