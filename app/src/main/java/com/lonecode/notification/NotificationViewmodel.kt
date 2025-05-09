package com.lonecode.notification.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.notification.MsgData
import com.lonecode.data.RetrofitInstance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow // Import for asStateFlow()
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException


class NotificationViewModel : ViewModel() {

    // StateFlow for the list of notifications
    private val _notifications = MutableStateFlow<List<MsgData>>(emptyList())
    val notifications: StateFlow<List<MsgData>> = _notifications.asStateFlow() // Use asStateFlow for public exposure

    // StateFlow for loading state
    private val _isLoading = MutableStateFlow<Boolean>(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _isLoading.value = true // Set loading ON
            try {
                val response = RetrofitInstance.api.getNotifications() // Assuming response is List<YourApiNotificationObject>

                //  Map API Response to MsgData
                val msgList = response.mapNotNull { apiNotification ->
                    // Handle potential parsing errors for individual items gracefully
                    try {
                        MsgData(
                            id = apiNotification.id,
                            title = apiNotification.title ?: "No Title", // Provide defaults if fields can be null
                            topic = mapTopic(apiNotification.topic),
                            body = apiNotification.body ?: "",
                            professor_name = apiNotification.professor_name ?: "Unknown Professor",
                            time = formatTimeAgo(apiNotification.created_at), // Format display time
                            created_at = apiNotification.created_at // Store original time if needed
                        )
                    } catch (e: Exception) {
                        Log.e("NotificationVM", "Error mapping notification: ${apiNotification.id}", e)
                        null
                    }
                }

                _notifications.value = msgList.sortedByDescending { it.created_at }

            } catch (e: Exception) {
                Log.e("NotificationVM", "Error loading notifications", e)
                _notifications.value = emptyList() // Set empty list on error
                // Optionally, you could expose an error state here too
            } finally {
                _isLoading.value = false // Set loading OFF regardless of success or failure
            }
        }
    }

    // Accepts the ID of the notification to delete
    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            // Optional: Set a specific _isDeleting state if you want finer control
            // _isLoading.value = true // Or reuse general loading indicator

            // --- Store current list before trying to delete ---
            val currentNotifications = _notifications.value

            try {

                val response = RetrofitInstance.api.deleteNotificationById(notificationId)

                _notifications.value = currentNotifications.filterNot { it.id == notificationId }
                Log.d("NotificationVM", "Notification $notificationId deleted successfully.")



            } catch (e: Exception) {
                Log.e("NotificationVM", "Error deleting notification ID: $notificationId", e)
                // Optional: Show error message to user
                _notifications.value = currentNotifications // Revert local state if API call fails
            } finally {
                // Optional: Turn off specific deleting state or general loading state
                // _isLoading.value = false
            }
        }
    }

    // Helper function to map topics (keeps mapping logic separate)
    private fun mapTopic(topic: String?): String {
        return when (topic ?: "") {
            "semester_4" -> "sem 4" // Consistent capitalization
            "semester_3" -> "sem 3"
            "semester_5" -> "sem 5"
            "semester_6" -> "sem 6"
            "semester_7" -> "sem 7"
            "semester_8" -> "sem 8"
            "broadcast" -> "broadcast"
            "" -> "Common" // Handle empty string explicitly if needed
            else -> topic ?: "Common" // Keep unknown topics or default to Common
        }
    }


    private fun formatTimeAgo(dateTimeString: String?): String {
        if (dateTimeString.isNullOrBlank()) return "Unknown"

        return try {
            // --- Define formatters for common ISO-like patterns (T and space separator) ---
            val formatters = listOf(
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"), // Handle space separator
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")      // Handle space separator without micros
                // Add more patterns here if your API might return other formats
            )

            var notificationLocalTime: LocalDateTime? = null
            for (formatter in formatters) {
                try {
                    notificationLocalTime = LocalDateTime.parse(dateTimeString, formatter)
                    break // Stop if parsing is successful
                } catch (e: DateTimeParseException) {
                    // Try the next formatter
                }
            }

            // If none of the formatters worked
            if (notificationLocalTime == null) {
                throw DateTimeParseException("Could not parse date: $dateTimeString with known formats", dateTimeString, 0)
            }

            // --- Timezone Handling ---
            val utcZone = ZoneOffset.UTC // Define the UTC zone
            val systemZone = ZoneId.systemDefault() // Get device's local zone

            // 1. Assume the parsed LocalDateTime is in UTC
            val notificationTimeUtc: ZonedDateTime = notificationLocalTime.atZone(utcZone)

            // 2. Get the current time in the device's local timezone
            val now: ZonedDateTime = ZonedDateTime.now(systemZone)

            // 3. For comparing dates (like "Yesterday"), convert the notification time to the *local* zone
            val notificationTimeInLocalZone = notificationTimeUtc.withZoneSameInstant(systemZone)

            // Robustness check: If the original UTC time is somehow in the future relative to now
            if (notificationTimeUtc.isAfter(now)) {
                Log.w("formatTimeAgo", "Parsed time $notificationTimeUtc appears to be in the future relative to $now")
                return "Just now" // Treat future times as "Just now"
            }

            // --- Calculate Duration and Relative Time ---
            val duration = Duration.between(notificationTimeUtc, now) // Compare the actual points in time
            val notificationDateLocal = notificationTimeInLocalZone.toLocalDate() // Use local date for comparison
            val todayLocal = now.toLocalDate()
            val yesterdayLocal = todayLocal.minusDays(1)

            when {
                duration.isNegative || duration.seconds < 60 -> "Just now" // Handle potential small negative due to clock skew
                duration.toMinutes() < 60 -> "${duration.toMinutes()} min ago"
                // Check if it happened today (using local date comparison)
                duration.toHours() < 24 && notificationDateLocal.isEqual(todayLocal) -> {
                    val hours = duration.toHours()
                    if (hours == 1L) "1 hour ago" else "$hours hours ago"
                }
                // Check if it happened yesterday (using local date comparison)
                notificationDateLocal.isEqual(yesterdayLocal) -> "Yesterday"
                duration.toDays() < 7 -> "${duration.toDays()} days ago"
                duration.toDays() < 30 -> {
                    val weeks = duration.toDays() / 7
                    if (weeks == 1L) "1 week ago" else "$weeks weeks ago"
                }
                duration.toDays() < 365 -> {
                    val months = duration.toDays() / 30 // Approximation
                    if (months <= 1L) "1 month ago" else "$months months ago"
                }
                else -> {
                    val years = duration.toDays() / 365 // Approximation
                    if (years == 1L) "1 year ago" else "$years years ago"
                }
            }
        } catch (e: DateTimeParseException) {
            Log.e("formatTimeAgo", "Error parsing date: $dateTimeString", e)
            "Invalid Date"
        } catch (e: Exception) {
            Log.e("formatTimeAgo", "Unexpected error formatting time for: $dateTimeString", e)
            "Unknown Time"
        }
    }
}