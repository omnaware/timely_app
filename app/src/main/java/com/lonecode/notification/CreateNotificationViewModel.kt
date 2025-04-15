package com.lonecode.notification

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.data.RetrofitInstance
import com.lonecode.data.models.Professor
import com.lonecode.data.repository.AuthRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val sendStatus: StateFlow<Result<NotificationResponse>?> = _sendStatus

    private val _professor = MutableStateFlow<Professor?>(null)
    val professor: StateFlow<Professor?> = _professor

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val authImpl = AuthRepositoryImpl()

    var topic: String = ""
        private set

    fun loadProfessor(id: String) {
        viewModelScope.launch {
            try {
                val prof = authImpl.getProfessorDetailsById(id)
                if (prof != null) {
                    _professor.value = prof
                } else {
                    Log.e("NewNotificationVM", "No professor found with ID: $id")
                }
            } catch (e: Exception) {
                Log.e("NewNotificationVM", "Failed to fetch professor", e)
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
            "system" -> "system"
            "broadcast" -> "broadcast"
            else -> ""
        }
    }

    fun sendNotification(title: String, messageBody: String) {
        val currentProfessor = _professor.value

        if (currentProfessor == null) {
            _sendStatus.value = Result.failure(Exception("Professor not loaded"))
            Log.e("NewNotificationVM", "Attempted to send notification without professor loaded")
            return
        }

        if (topic.isBlank()) {
            _sendStatus.value = Result.failure(Exception("Topic not selected"))
            Log.e("NewNotificationVM", "Attempted to send notification without selecting topic")
            return
        }

        val request = NotificationRequest(
            professor_name = currentProfessor.name,
            topic = topic,
            title = title,
            body = messageBody,
            code = formatProfessorName(currentProfessor.name)
        )

        viewModelScope.launch {
            _isLoading.value = true
            try {
                Log.d("NewNotificationVM", "Sending notification request")
                val response = RetrofitInstance.api.sendNotification(request)

                if (response.isSuccessful) {
                    response.body()?.let {
                        _sendStatus.value = Result.success(it)
                        Log.d("NewNotificationVM", "Notification sent successfully")
                    } ?: run {
                        _sendStatus.value = Result.failure(Exception("Empty response body"))
                        Log.e("NewNotificationVM", "Empty response body")
                    }
                } else {
                    _sendStatus.value = Result.failure(Exception("Failed with HTTP ${response.code()}"))
                    Log.e("NewNotificationVM", "Request failed with code: ${response.code()}")
                }
            } catch (e: Exception) {
                _sendStatus.value = Result.failure(e)
                Log.e("NewNotificationVM", "Error sending notification", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}