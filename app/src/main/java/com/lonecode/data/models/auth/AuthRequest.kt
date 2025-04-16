package com.lonecode.data.models.auth

import com.google.gson.annotations.SerializedName

// Request model handles both student and professor, using nulls for non-applicable fields
data class SignUpRequest(
    // Common Required Fields
    @SerializedName("name") val name: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("role") val role: String, // "student" or "professor" (lowercase)
    @SerializedName("department") val department: String, // Now required for both

    // Student Specific Fields (Nullable)
    @SerializedName("abc_id") val abcId: String? = null,
    @SerializedName("rollno") val rollNo: String? = null,
    @SerializedName("semester") val semester: Int? = null, // API expects Int

    // Professor Specific Fields (Nullable)
    @SerializedName("fac_id") val facId: String? = null,
    @SerializedName("contact_no") val contactNo: String? = null,
    @SerializedName("exp") val experience: Int? = null, // API expects Int

    // Common Optional Field
    @SerializedName("profile_pic") val profilePicUrl: String? = null
)

// SignUpResponse remains the same
data class SignUpResponse(
    val message: String,
    val role: String,
    val error: String? = null
)