package com.lonecode.login

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.messaging.FirebaseMessaging
import com.lonecode.MyFirebaseMessagingService
import com.lonecode.data.repository.AuthRepositoryImpl
import com.lonecode.utils.SharedPrefsManager
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await


class LoginViewModel(private val prefs: SharedPrefsManager): ViewModel() {
    private val _state = mutableStateOf(LoginState())
    val state: State<LoginState> = _state
    val passwordRegex = Regex("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$")
    val abcRegex = Regex("^(ABC|FAC)[a-zA-Z0-9]*\$")
    val repository = AuthRepositoryImpl()
    private val firebaseMessaging = FirebaseMessaging.getInstance()
    private val TAG = "LoginViewModel"

    fun onEmailChange(email: String){
        _state.value = _state.value.copy(email = email)
    }

    fun onPasswordChange(password: String){
        _state.value = _state.value.copy(password = password)
    }

    fun onRoleChange(role: String){
        _state.value = _state.value.copy(role = role)
    }

    fun login() {
        val currentState = _state.value
        Log.d("LoginViewModel", "Login triggered: email=${currentState.email}, password=${currentState.password}")

        if (currentState.email.isBlank() || currentState.password.isBlank()) {
            _state.value = currentState.copy(errorMessage = "All fields are required")
            return
        }

        val isEmailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(currentState.email).matches()
        val isAbcIdValid = abcRegex.matches(currentState.email)

        if (!isEmailValid && !isAbcIdValid) {
            _state.value = currentState.copy(errorMessage = "Invalid email or ID format")
            return
        }

        if (!passwordRegex.matches(currentState.password)) {
            _state.value = currentState.copy(
                errorMessage = "Password must be at least 6 characters and contain both letters and digits"
            )
            return
        }

        _state.value = currentState.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            try {
                val result = repository.signIn(
                    input = currentState.email,
                    password = currentState.password,
                    role = currentState.role.lowercase()

                )
                Log.d("LoginViewModel", "role : {${currentState.role}}")

                result.onSuccess { userData ->
                    Log.d("LoginViewModel", "Login success: $userData")
                    userData?.sem?.let { prefs.saveUserSession(role = userData.role, token = userData.token, userId = userData.userId, sem = it) }
                    repository.updateUserToken(firebaseMessaging.token.await())
                    updateFcmSubscriptions()
                    _state.value = currentState.copy(
                        isLoading = false,
                        errorMessage = null,
                        loginSuccess = true
                    )
                    // You can store token or navigate here
                }.onFailure { error ->
                    Log.e("LoginViewModel", "Login failed: ${error.message}")
                    _state.value = currentState.copy(
                        isLoading = false,
                        errorMessage = error.message,
                        loginSuccess = false
                    )
                }

            } catch (e: Exception) {
                Log.e("LoginViewModel", "Unexpected error: ${e.message}")
                _state.value = currentState.copy(
                    isLoading = false,
                    errorMessage = "Unexpected error occurred"
                )
            }
        }
    }
    private suspend fun updateFcmSubscriptions() { // Make suspend fun for await
        Log.d(TAG, "Updating FCM subscriptions after login...")

        try {
            // Subscribe to general topics (ensure these are always subscribed for logged-in users)
            firebaseMessaging.subscribeToTopic(MyFirebaseMessagingService.BROADCAST_TOPIC).await()
            Log.d(TAG, "Subscribed to ${MyFirebaseMessagingService.BROADCAST_TOPIC}")

            firebaseMessaging.subscribeToTopic(MyFirebaseMessagingService.SYSTEM_TOPIC).await()
            Log.d(TAG, "Subscribed to ${MyFirebaseMessagingService.SYSTEM_TOPIC}")

            // Subscribe to role/semester specific topics
            val userRole = prefs.getRole()
            val userSem = prefs.getSem()

            if ("Student".equals(userRole, ignoreCase = true) && !userSem.isNullOrBlank()) {
                val semesterTopic = "${MyFirebaseMessagingService.SEMESTER_TOPIC_PREFIX}$userSem"
                firebaseMessaging.subscribeToTopic(semesterTopic).await()
                Log.d(TAG, "Subscribed to semester topic: $semesterTopic")
            } else {
                Log.d(TAG, "User is not a student or semester is missing, skipping semester topic subscription.")
                // Optional: If the user might have been a student before and changed roles,
                // you might need logic here to UNSUBSCRIBE from any potential old semester topic.
                // This usually requires knowing the *previous* state.
            }

            Log.d(TAG, "FCM subscriptions updated successfully.")

        } catch (e: Exception) {
            // Handle potential errors during subscription (e.g., network issues)
            Log.e(TAG, "Error updating FCM subscriptions", e)
            // You might want to retry later or notify the user
        }
    }
    fun onErrorShown() {
        _state.value = _state.value.copy(errorMessage = null)
    }


}