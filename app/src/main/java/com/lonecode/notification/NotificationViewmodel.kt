package com.lonecode.notification.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.data.RetrofitInstance
import com.lonecode.notification.MsgData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class NotificationViewModel : ViewModel() {

    private val _notifications = MutableStateFlow<List<MsgData>>(emptyList())
    val notifications: StateFlow<List<MsgData>> = _notifications

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            try {
                val response = RetrofitInstance.api.getNotifications()
                val msgList = response.map {
                    MsgData(
                        title = it.title,
                        subject = when (it.topic ?: "") {
                            "semester_4" -> "Sem 4"
                            "semester_3" -> "Sem 3"
                            "semester_5" -> "Sem 5"
                            "semester_6" -> "Sem 6"
                            "semester_7" -> "Sem 7"
                            "semester_8" -> "Sem 8"
                            else -> "Common"
                        },
                        body = it.body,
                        sentBy = it.professor_name,
                        time = formatTimeAgo(it.created_at)
                    )
                }
                _notifications.value = msgList
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteNotification(msg: MsgData) {
        viewModelScope.launch {
            try {
                RetrofitInstance.api.deleteNotification(msg)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun formatTimeAgo(dateTimeString: String): String {
        return try {
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS")
            Log.d("formatTimeAgo", dateTimeString)

            val notificationLocalTime = LocalDateTime.parse(dateTimeString, formatter)
            val systemZone = ZoneId.systemDefault()
            val notificationTime = notificationLocalTime.atZone(systemZone)
            val now = ZonedDateTime.now(systemZone)

            if (notificationTime.isAfter(now)) return "Just now"

            val duration = Duration.between(notificationTime, now)
            val notificationDate = notificationTime.toLocalDate()
            val today = now.toLocalDate()
            val yesterday = today.minusDays(1)

            when {
                duration.seconds < 60 -> "Just now"
                duration.toMinutes() < 60 -> "${duration.toMinutes()} min ago"
                duration.toHours() < 24 && notificationDate.isEqual(today) -> "${duration.toHours()} hours ago"
                notificationDate.isEqual(yesterday) -> "Yesterday"
                duration.toDays() < 7 -> "${duration.toDays()} days ago"
                duration.toDays() < 30 -> {
                    val weeks = duration.toDays() / 7
                    if (weeks == 1L) "Last week" else "$weeks weeks ago"
                }
                duration.toDays() < 365 -> {
                    val months = duration.toDays() / 30
                    if (months <= 1L) "Last month" else "$months months ago"
                }
                else -> {
                    val years = duration.toDays() / 365
                    if (years == 1L) "Last year" else "$years years ago"
                }
            }
        } catch (e: Exception) {
            Log.e("formatTimeAgo", "Error parsing date: $dateTimeString", e)
            "Unknown"
        }
    }
}
