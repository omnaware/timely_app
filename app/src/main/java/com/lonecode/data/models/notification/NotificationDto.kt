package com.lonecode.data.models.notification

data class NotificationDto(
    val id: String,
    val title: String,
    val body: String,
    val topic: String,
    val created_at: String,
    val professor_name: String
)
