package com.lonecode.data.models

import com.google.gson.annotations.SerializedName

data class ProfessorModel(
    @SerializedName("id") // Use @SerializedName if JSON keys differ from variable names
    val id: Int,
    @SerializedName("code")
    val code: String,
    @SerializedName("name")
    val name: String
    // Add cleanedName property if needed later for display
    // val cleanedName: String get() = name.replace("\r\n", "").trim()
)