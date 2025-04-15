package com.lonecode.timetablecard

import androidx.compose.ui.graphics.Color

data class OverlayMsg(
    val id: Long = System.currentTimeMillis(),
    val title: String = "Success",
    val text: String,
    val backgroundColor: Color,
    val textColor: Color = Color.Black // Default or use MaterialTheme.colorScheme.on...
)
