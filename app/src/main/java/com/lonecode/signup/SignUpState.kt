package com.lonecode.signup

data class SignupState(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val role: String = "student", // Default role
    val abcId: String = "",
    val rollNo: String = "",
    val department: String = "",
    val semester: String = "",
    val profilePicUrl: String = "",

    // --- Control Fields ---
    val currentStep: Int = 1, // Track the current step (1 or 2)
    val isLoading: Boolean = false,
    val signupSuccess: Boolean? = null, // null: not attempted, true: success, false: failure
    val errorMessage: String? = null
)