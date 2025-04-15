package com.lonecode.alert

import com.lonecode.home.WeekdayTab

data class TimetableSlotSaveData(
    val lectureTypeId: String?, // Selected LectureType ID ("LAB", "LEC")
    val subject1Id: Int?,       // Selected Subject ID
    val professor1Id: Int?,     // Selected Professor ID
    val subject2Id: Int?,       // Selected Subject 2 ID (for Labs)
    val professor2Id: Int?,     // Selected Professor 2 ID (for Labs)
    val targetDay: WeekdayTab,
    val targetStartTime: String,
    val targetEndTime: String
    // No existingApiSlotId needed as Edit is blocked
)