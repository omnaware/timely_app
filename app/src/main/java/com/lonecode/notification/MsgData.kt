package com.lonecode.notification

data class MsgData(
    val id: String,
    val title: String,
    val topic: String,
    val body: String,
    val professor_name: String,
    val time: String,
    val created_at: String
)