package com.lonecode.data.models.timetable

import com.google.gson.annotations.SerializedName

data class PublishTimetableResponse(
    @SerializedName("status")
    val status: String, // Expected values: "success" or "error"

    @SerializedName("message")
    val message: String,

    @SerializedName("errors")
    val errors: List<String>? = null, // Optional: Only present if status is "error" and backend provides details

    @SerializedName("inserted_count")
    val inserted_count: Int? = null // Optional: Only present if status is "success"
)