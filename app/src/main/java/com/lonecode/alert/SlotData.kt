package com.lonecode.alert

data class SlotData(
    val type: String,
    val subject1: String,
    val subject2: String? = null,
    val prof1: String,
    val prof2: String? = null
)
