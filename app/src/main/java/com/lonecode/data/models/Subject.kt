package com.lonecode.data.models

import com.google.gson.annotations.SerializedName

data class Subject(
    @SerializedName("id")
    val id: Int,
    @SerializedName("code")
    val code: String,
    @SerializedName("name")
    val name: String,
    @SerializedName("sem")
    val sem: Int,
    @SerializedName("is_elective")
    val isElective: Boolean // Changed to camelCase
)