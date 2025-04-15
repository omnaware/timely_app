package com.lonecode.data.models

import kotlinx.serialization.Serializable

@Serializable
// for login session storage
data class UserData(
    val email: String,
    val token: String,
    val userId: String,
    val role: String,
    val sem: String? = null
)