package com.lonecode.notification

data class MsgData(
    val title: String,
    val subject: String,
    val body: String,
    val sentBy: String,
    val time: String? = null
) 