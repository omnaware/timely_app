package com.lonecode.signup


// Define constants for roles to avoid typos
object UserRoles {
    const val STUDENT = "Student"
    const val PROFESSOR = "Professor"
}

data class SignupState(
    // --- Step 1 Fields
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val role: String = UserRoles.STUDENT, // Default role

    // --- Step 2 Fields (Common)
    val department: String = "", // Common to both roles
    val profilePicUrl: String = "", // Optional for both

    // --- Step 2 Fields (Student Specific)
    val abcId: String = "", // Student ID (e.g., ABC1234)
    val rollNo: String = "",
    val semester: String = "", // Keep as String for input

    // --- Step 2 Fields (Professor Specific)
    val facId: String = "", // Faculty ID (e.g., FAC001)
    val contactNo: String = "",
    val experience: String = "", // Keep as String for input (years)

    // --- Control Fields ---
    val currentStep: Int = 1,
    val isLoading: Boolean = false,
    val signupSuccess: Boolean? = null, // null: not attempted, true: success, false: failure
    val errorMessage: String? = null
)