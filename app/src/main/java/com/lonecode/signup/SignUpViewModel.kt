package com.lonecode.signup

import android.util.Log
import android.util.Patterns
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.auth.SignUpRequest
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class SignUpViewModel : ViewModel() {

    private val _state = mutableStateOf(SignupState())
    val state: State<SignupState> = _state

    // Regex patterns
    private val passwordRegex =
        Regex("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$") // 6+ chars, letters & digits
    private val studentIdRegex = Regex("^(?i)ABC.*") // Starts with ABC (case-insensitive)
    private val facultyIdRegex = Regex("^(?i)FAC.*") // Starts with FAC (case-insensitive)

    // Basic phone number regex (adjust as needed for specific country formats)
    private val phoneRegex = Regex("^\\+?[0-9]{10,13}$") // Optional +, 10-13 digits


    private val authApi = RetrofitInstance.api

    // --- Event Handlers (Clear error on change) ---
    fun onNameChange(name: String) {
        _state.value = _state.value.copy(name = name, errorMessage = null)
    }

    fun onEmailChange(email: String) {
        _state.value = _state.value.copy(email = email, errorMessage = null)
    }

    fun onPasswordChange(password: String) {
        _state.value = _state.value.copy(password = password, errorMessage = null)
    }

    fun onConfirmPasswordChange(confirmPassword: String) {
        _state.value = _state.value.copy(confirmPassword = confirmPassword, errorMessage = null)
    }

    fun onRoleChange(role: String) {
        _state.value = _state.value.copy(role = role, errorMessage = null)
    }

    // Step 2 Common
    fun onDepartmentChange(department: String) {
        _state.value = _state.value.copy(department = department, errorMessage = null)
    }

    fun onProfilePicUrlChange(profilePicUrl: String) {
        _state.value = _state.value.copy(profilePicUrl = profilePicUrl, errorMessage = null)
    }

    // Step 2 Student Specific
    fun onAbcIdChange(abcId: String) {
        _state.value = _state.value.copy(abcId = abcId, errorMessage = null)
    }

    fun onRollNoChange(rollNo: String) {
        _state.value = _state.value.copy(rollNo = rollNo, errorMessage = null)
    }

    fun onSemesterChange(semester: String) {
        _state.value = _state.value.copy(semester = semester, errorMessage = null)
    }

    // Step 2 Professor Specific
    fun onFacIdChange(facId: String) {
        _state.value = _state.value.copy(facId = facId, errorMessage = null)
    }

    fun onContactNoChange(contactNo: String) {
        _state.value = _state.value.copy(contactNo = contactNo, errorMessage = null)
    }

    fun onExperienceChange(experience: String) {
        _state.value = _state.value.copy(experience = experience, errorMessage = null)
    }


    // --- Step Navigation ---
    fun goToNextStep() {
        val validationError = validateStep1(_state.value)
        if (validationError != null) {
            _state.value = _state.value.copy(errorMessage = validationError)
        } else {
            _state.value = _state.value.copy(currentStep = 2, errorMessage = null)
        }
    }

    fun goToPreviousStep() {
        if (_state.value.currentStep > 1) {
            _state.value =
                _state.value.copy(currentStep = _state.value.currentStep - 1, errorMessage = null)
        }
    }

    // --- Actions ---
    fun signup() {
        val current = _state.value
        if (current.isLoading || current.currentStep != 2) return

        val validationError = validateAllInput(current) // Validate everything before final submit
        if (validationError != null) {
            _state.value = current.copy(errorMessage = validationError)
            return
        }

        // Try converting numeric fields, handle errors
        val semesterInt =
            if (current.role == UserRoles.STUDENT) current.semester.trim().toIntOrNull() else null
        val experienceInt = if (current.role == UserRoles.PROFESSOR) current.experience.trim()
            .toIntOrNull() else null

        // Check conversion errors (if fields were required and non-numeric)
        if (current.role == UserRoles.STUDENT && current.semester.isNotBlank() && semesterInt == null) {
            _state.value = current.copy(errorMessage = "Semester must be a valid number.")
            return
        }
        if (current.role == UserRoles.PROFESSOR && current.experience.isNotBlank() && experienceInt == null) {
            _state.value = current.copy(errorMessage = "Experience must be a valid number (years).")
            return
        }


        _state.value = current.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                // Build the request based on the role
                val request = SignUpRequest(
                    name = current.name.trim(),
                    email = current.email.trim(),
                    password = current.password, // Assuming password doesn't need trimming
                    role = current.role.lowercase(), // Send lowercase role
                    department = current.department.trim(),
                    profilePicUrl = current.profilePicUrl.trim().takeIf { it.isNotBlank() },

                    // Conditional fields
                    abcId = if (current.role == UserRoles.STUDENT) current.abcId.trim() else null,
                    rollNo = if (current.role == UserRoles.STUDENT) current.rollNo.trim() else null,
                    semester = if (current.role == UserRoles.STUDENT) semesterInt else null,

                    facId = if (current.role == UserRoles.PROFESSOR) current.facId.trim() else null,
                    contactNo = if (current.role == UserRoles.PROFESSOR) current.contactNo.trim() else null,
                    experience = if (current.role == UserRoles.PROFESSOR) experienceInt else null
                )

                Log.d("SignUpViewModel", "Signup Request: $request")
                val response = authApi.signup(request)

                // Assuming your API returns success/failure within the response body
                // Adjust this based on how your RetrofitInstance/API call is set up
                // If authApi.signup throws HttpException on failure, the catch block handles it.
                // If it returns a custom Result/Response wrapper, handle success/failure here.

                // Example: If authApi.signup returns the SignUpResponse directly on success
                // and throws HttpException on network/server errors (like 4xx, 5xx)
//                if (response.error == null) { // Check for logical errors returned by the API
//                    Log.d("Signup", "Success: ${response.message}")
//                    _state.value = _state.value.copy(
//                        isLoading = false,
//                        signupSuccess = true
//                    )
//                } else {
//                    Log.e("Signup", "API Error: ${response.error}")
//                    _state.value = _state.value.copy(
//                        isLoading = false,
//                        errorMessage = response.error, // Show backend error message
//                        signupSuccess = false
//                    )
//                }

                // ---- Alternative Handling (if using a Result wrapper like Kotlin's Result) ----

                response.onSuccess { successResponse ->
                    Log.d("Signup", "Success: ${successResponse.message}")
                    _state.value = _state.value.copy(
                        isLoading = false,
                        signupSuccess = true
                    )
                }.onFailure { throwable ->
                    Log.e("Signup", "Failure: ${throwable.message}")
                    val message = when (throwable) {
                        is HttpException -> "Server error (${throwable.code()}). Check details."
                        is IOException -> "Network error. Please check connection."
                        else -> throwable.message ?: "An unexpected error occurred."
                    }
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = message,
                        signupSuccess = false
                    )
                }


            } catch (e: Exception) {
                Log.e("SignUpViewModel", "Signup Exception: ${e.message}", e)
                val message = when (e) {
                    is HttpException -> "Server error (${e.code()}). Please try again." // More user-friendly
                    is IOException -> "Network error. Please check your connection."
                    else -> "An unexpected error occurred. Please try again." // Generic fallback
                }
                _state.value = _state.value.copy(
                    isLoading = false,
                    signupSuccess = false,
                    errorMessage = message
                )
            }
        }
    }

    // --- Validation Helpers ---
    private fun validateStep1(state: SignupState): String? {
        if (state.name.isBlank()) return "Name cannot be empty"
        if (state.email.isBlank()) return "Email cannot be empty"
        if (!Patterns.EMAIL_ADDRESS.matcher(state.email).matches()) return "Invalid email format"
        if (state.password.isBlank()) return "Password cannot be empty"
        if (!passwordRegex.matches(state.password)) return "Password: 6+ chars, must include letters & digits"
        if (state.confirmPassword.isBlank()) return "Confirm Password cannot be empty"
        if (state.password != state.confirmPassword) return "Passwords do not match"
        // Role is always selected via RadioButton, usually doesn't need validation here
        return null // Step 1 is valid
    }

    private fun validateAllInput(state: SignupState): String? {
        // Validate Step 1 fields first
        val step1Error = validateStep1(state)
        if (step1Error != null) return step1Error

        // Validate Step 2 common fields
        if (state.department.isBlank()) return "Department cannot be empty"

        // Validate Step 2 role-specific fields
        when (state.role) {
            UserRoles.STUDENT -> {
                if (state.abcId.isBlank()) return "ABC ID cannot be empty"
                if (!studentIdRegex.matches(state.abcId)) return "ABC ID must start with 'ABC'"
                if (state.rollNo.isBlank()) return "Roll No. cannot be empty"
                // Could add numeric check for rollNo if needed: state.rollNo.toIntOrNull() == null
                if (state.semester.isBlank()) return "Semester cannot be empty"
                if (state.semester.toIntOrNull() == null || state.semester.toInt() <= 0) return "Semester must be a positive number"
            }

            UserRoles.PROFESSOR -> {
                if (state.facId.isBlank()) return "Faculty ID cannot be empty"
                if (!facultyIdRegex.matches(state.facId)) return "Faculty ID must start with 'FAC'"
                if (state.contactNo.isBlank()) return "Contact No. cannot be empty"
                if (!phoneRegex.matches(state.contactNo)) return "Invalid Contact No. format"
                if (state.experience.isBlank()) return "Experience (years) cannot be empty"
                val expInt = state.experience.toIntOrNull()
                if (expInt == null || expInt < 0) return "Experience must be a valid non-negative number"
            }

            else -> return "Invalid role selected" // Should not happen with RadioButtons
        }

        // Profile Pic URL is optional, no validation needed if blank
        // Could add URL format validation if needed: if (state.profilePicUrl.isNotBlank() && !Patterns.WEB_URL.matcher(state.profilePicUrl).matches()) return "Invalid Profile Picture URL format"

        return null // All fields are valid for the selected role
    }

    // --- State Reset ---
    fun onErrorShown() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun onSignupSuccessAcknowledged() {
        _state.value = _state.value.copy(signupSuccess = null)
    }
}

