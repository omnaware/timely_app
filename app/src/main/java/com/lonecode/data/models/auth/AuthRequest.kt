package com.lonecode.data.models.auth

import com.google.gson.annotations.SerializedName

data class SignUpRequest(
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("role") val role: String,
    @SerializedName("abc_id") val abcId: String? = null,
    @SerializedName("roll_no") val rollNo: String? = null,
    @SerializedName("department") val department: String? = null,
    @SerializedName("semester") val semester: String? = null,
    @SerializedName("profile_pic_url") val profilePicUrl: String? = null

)
data class SignUpResponse(
    val message: String,
    val role: String,
    val error: String? = null
)