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

    private val passwordRegex = Regex("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$")
    private val abcOrFacIdRegex = Regex("^(?i)(ABC|FAC).*")

    private val authApi = RetrofitInstance.api

    // --- Event Handlers (Clear error on change) ---
    fun onNameChange(name: String) { _state.value = _state.value.copy(name = name, errorMessage = null) }
    fun onEmailChange(email: String) { _state.value = _state.value.copy(email = email, errorMessage = null) }
    fun onPasswordChange(password: String) { _state.value = _state.value.copy(password = password, errorMessage = null) }
    fun onConfirmPasswordChange(confirmPassword: String) { _state.value = _state.value.copy(confirmPassword = confirmPassword, errorMessage = null) }
    fun onRoleChange(role: String) { _state.value = _state.value.copy(role = role.lowercase(), errorMessage = null) }
    fun onAbcIdChange(abcId: String) { _state.value = _state.value.copy(abcId = abcId, errorMessage = null) }
    fun onRollNoChange(rollNo: String) { _state.value = _state.value.copy(rollNo = rollNo, errorMessage = null) }
    fun onDepartmentChange(department: String) { _state.value = _state.value.copy(department = department, errorMessage = null) }
    fun onSemesterChange(semester: String) { _state.value = _state.value.copy(semester = semester, errorMessage = null) }
    fun onProfilePicUrlChange(profilePicUrl: String) { _state.value = _state.value.copy(profilePicUrl = profilePicUrl, errorMessage = null) }

    // --- Step Navigation ---
    fun goToNextStep() {
        // Validate Step 1 before proceeding
        val validationError = validateStep1(_state.value)
        if (validationError != null) {
            _state.value = _state.value.copy(errorMessage = validationError)
        } else {
            _state.value = _state.value.copy(currentStep = 2, errorMessage = null) // Clear previous errors
        }
    }

    fun goToPreviousStep() {
        if (_state.value.currentStep > 1) {
            _state.value = _state.value.copy(currentStep = _state.value.currentStep - 1, errorMessage = null)
        }
    }

    // --- Actions ---
    fun signup() {
        val current = _state.value
        if (current.isLoading || current.currentStep != 2) return // Only signup from step 2

        // Validate Step 2 fields (or all fields again for safety)
        val validationError = validateInput(current) // Validate everything before final submit
        if (validationError != null) {
            _state.value = current.copy(errorMessage = validationError)
            return
        }

        _state.value = current.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val request = SignUpRequest(
                    name = current.name.trim(), email = current.email.trim(),
                    password = current.password, role = current.role,
                    rollNo = if (current.role == "student") current.rollNo.trim() else null,
                    department = if (current.role == "student") current.department.trim() else null,
                    abcId = current.abcId.trim(),
                    semester = if (current.role == "student") current.semester.trim() else null,
                    profilePicUrl = current.profilePicUrl.trim().takeIf { it.isNotBlank() }
                )
                Log.d("SignUpViewModel", "Signup Request: $request")
                val response = authApi.signup(request) // Assuming success or throws
                response.onSuccess { response ->
                    // Success block
                    Log.d("Signup", "Success: ")
                    _state.value = _state.value.copy(
                        isLoading = false,
                        signupSuccess = true
                    )
                    // Save session, update token etc.
                }

                response.onFailure { throwable ->
                    // Error block
                    Log.e("Signup", "Failure: ${throwable.message}")
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = throwable.message,
                        signupSuccess = false
                    )
                }

                _state.value = _state.value.copy(isLoading = false, signupSuccess = true, errorMessage = null)
                Log.i("SignUpViewModel", "Signup successful for ${request.email}")

            } catch (e: Exception) {
                Log.e("SignUpViewModel", "Signup Exception: ${e.message}", e)
                val message = when (e) {
                    is HttpException -> "Server error (${e.code()})."; is IOException -> "Network error."; else -> "An unexpected error occurred."
                }
                _state.value = _state.value.copy(isLoading = false, signupSuccess = false, errorMessage = message)
            }
        }
    }

    // --- Validation Helpers ---
    private fun validateStep1(state: SignupState): String? {
        if (state.name.isBlank()) return "Name cannot be empty"
        if (state.email.isBlank()) return "Email cannot be empty"
        if (!Patterns.EMAIL_ADDRESS.matcher(state.email).matches()) return "Invalid email format"
        if (state.password.isBlank()) return "Password cannot be empty"
        if (!passwordRegex.matches(state.password)) return "Password: 6+ chars, letters & digits"
        if (state.confirmPassword.isBlank()) return "Confirm Password cannot be empty"
        if (state.password != state.confirmPassword) return "Passwords do not match"
        // Role validation isn't strictly needed here as it has a default
        return null // Step 1 is valid
    }

    private fun validateInput(state: SignupState): String? {
        // Validate Step 1 fields first
        val step1Error = validateStep1(state)
        if (step1Error != null) return step1Error

        // Validate Step 2 fields
        if (state.abcId.isBlank()) return "ABC/Faculty ID cannot be empty"
        if (!abcOrFacIdRegex.matches(state.abcId)) return "ID must start with ABC or FAC"

        if (state.role == "student") {
            if (state.rollNo.isBlank()) return "Roll No. cannot be empty for students"
            if (state.department.isBlank()) return "Department cannot be empty for students"
            if (state.semester.isBlank()) return "Semester cannot be empty for students"
        }
        // Add specific validations for Faculty if needed for Step 2

        // Profile Pic URL is optional if blank

        return null // All fields are valid
    }

    // --- State Reset ---
    fun onErrorShown() { _state.value = _state.value.copy(errorMessage = null) }
    fun onSignupSuccessAcknowledged() { _state.value = _state.value.copy(signupSuccess = null) }
}