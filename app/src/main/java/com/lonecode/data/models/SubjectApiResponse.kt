package com.lonecode.data.models

import com.google.gson.annotations.SerializedName


data class SubjectApiResponse(
    @SerializedName("count")
    val count: Int,
    @SerializedName("semester")
    val semester: String, // API returns semester as string e.g., "6"
    @SerializedName("subjects")
    val subjects: List<Subject>
)

data class AddSlotResponse(
    @SerializedName("message")
    val msg: String,
    @SerializedName("success")
    val isSuccessful: Boolean
)

data class LectureType(
    val id: String, // e.g., "LEC", "LAB", "TUT" - Use String for flexibility
    val name: String  // e.g., "Lecture", "Practical", "Tutorial"
)