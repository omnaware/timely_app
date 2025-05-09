package com.lonecode.data.models.timetable

import com.google.gson.annotations.SerializedName

data class SwapRequest(
    @SerializedName("id1") val slot1Id: Int,
    @SerializedName("id2") val slot2Id: Int
)

data class SwapResponse(
    @SerializedName("message") val message: String,
    @SerializedName("error") val error: String?
)