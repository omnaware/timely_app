package com.lonecode.notification

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.Professor
import com.lonecode.data.repository.AuthRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow // Import needed
import kotlinx.coroutines.launch

data class NotificationRequest(
    val professor_name: String,
    val topic: String,
    val title: String,
    val body: String,
    val code: String
)
data class NotificationResponse(
    val message_id: String,
    val success: Boolean
)


class NewNotificationViewModel : ViewModel() {

    private val _sendStatus = MutableStateFlow<Result<NotificationResponse>?>(null)
    val sendStatus: StateFlow<Result<NotificationResponse>?> = _sendStatus.asStateFlow() // Expose as StateFlow

    private val _professor = MutableStateFlow<Professor?>(null)
    val professor: StateFlow<Professor?> = _professor.asStateFlow() // Expose as StateFlow

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow() // Expose as StateFlow

    private val authImpl = AuthRepositoryImpl()

    // Keep topic accessible within ViewModel but private setter is good practice
    var topic: String = ""
        private set

    fun loadProfessor(id: String) {
        // Only load if professor is not already loaded or if ID changes significantly
//        if (_professor.value?.id?.toString() == id || id.isBlank()) return // Avoid redundant loading

        viewModelScope.launch {
            _isLoading.value = true // Show loading indicator while fetching professor
            try {
                Log.d("NewNotificationVM", "Loading professor with ID: $id")
                val prof = authImpl.getProfessorDetailsById(id)
                if (prof != null) {
                    _professor.value = prof
                    Log.d("NewNotificationVM", "Professor loaded: ${prof.name}")
                } else {
                    _professor.value = null // Ensure null if not found
                    Log.e("NewNotificationVM", "No professor found with ID: $id")
                    // Optionally set an error state here
                }
            } catch (e: Exception) {
                _professor.value = null // Ensure null on error
                Log.e("NewNotificationVM", "Failed to fetch professor", e)
                // Optionally set an error state here
            } finally {
                _isLoading.value = false // Hide loading indicator
            }
        }
    }

    fun onDropdownSelectionChanged(selection: String) {
        topic = when (selection.lowercase()) {
            "sem 3" -> "semester_3"
            "sem 4" -> "semester_4"
            "sem 5" -> "semester_5"
            "sem 6" -> "semester_6"
            "sem 7" -> "semester_7"
            "sem 8" -> "semester_8"
            // "system" -> "system" // Keep or remove if not needed
            "broadcast" -> "broadcast"
            else -> "" // Default or invalid selection
        }
        Log.d("NewNotificationVM", "Topic set to: $topic for selection: $selection")
    }

    fun sendNotification(title: String, messageBody: String) {
        val currentProfessor = _professor.value

        // Moved validation checks to the UI for immediate feedback,
        // but keep essential checks here as a safeguard.
        if (currentProfessor == null) {
            _sendStatus.value = Result.failure(Exception("Professor data not available."))
            Log.e("NewNotificationVM", "Attempted to send notification without professor data")
            return
        }
        if (topic.isBlank()) {
            _sendStatus.value = Result.failure(Exception("Internal error: Topic is blank."))
            Log.e("NewNotificationVM", "Attempted to send notification with blank topic")
            return
        }
        if (title.isBlank() || messageBody.isBlank()) {
            _sendStatus.value = Result.failure(Exception("Internal error: Title or Body is blank."))
            Log.e("NewNotificationVM", "Attempted to send notification with blank title/body")
            return
        }


        val request = NotificationRequest(
            // Use safe call and provide default if somehow name is null
            professor_name = currentProfessor.name ?: "Unknown Professor",
            topic = topic,
            title = title.trim(), // Trim whitespace
            body = messageBody.trim(), // Trim whitespace
            // Use the utility function for consistent formatting
            code = formatProfessorName(currentProfessor.name)
        )

        viewModelScope.launch {
            _isLoading.value = true
            _sendStatus.value = null // Clear previous status before sending
            Log.d("NewNotificationVM", "Sending notification: $request")
            try {
                val response = RetrofitInstance.api.sendNotification(request)

                if (response.isSuccessful && response.body() != null) {
                    _sendStatus.value = Result.success(response.body()!!) // Use non-null assertion after check
                    Log.d("NewNotificationVM", "Notification sent successfully: ${response.body()}")
                } else {
                    val errorBody = response.errorBody()?.string() ?: "Unknown error"
                    _sendStatus.value = Result.failure(Exception("Failed: ${response.code()} - $errorBody"))
                    Log.e("NewNotificationVM", "Request failed: ${response.code()} - $errorBody")
                }
            } catch (e: Exception) {
                _sendStatus.value = Result.failure(e)
                Log.e("NewNotificationVM", "Exception sending notification", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Function to clear the status flow after it's been handled in the UI
    fun clearSendStatus() {
        _sendStatus.value = null
    }
}