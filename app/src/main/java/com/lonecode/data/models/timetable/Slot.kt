package com.lonecode.data.models.timetable

import com.example.timetable.TimeSlot
import com.google.gson.annotations.SerializedName // If using Gson

// Data class to directly map the API JSON response
data class Slot(
    @SerializedName("id") val id: Int,
    @SerializedName("batch") val batch: String?, // e.g., "All", "Batch 1", null
    @SerializedName("day") val day: String?, // e.g., "Friday", null
    @SerializedName("lecture_type") val lectureType: String?, // e.g., "Theory", "Practical", "Recess", null
    @SerializedName("professor_code") val professorCode: String?, // e.g., "ARG", null
    @SerializedName("semester") val semester: String?, // e.g., "Fourth", null
    @SerializedName("subject") val subject: String?, // e.g., "Data Structure...", null
    @SerializedName("subject_code") val subjectCode: String?, // e.g., "DSPD", null
    @SerializedName("time_slot") val timeSlotString: String?,
    @SerializedName("professor") val professorName: String?// e.g., "11:30:00 - 12:30:00", null
) {

}