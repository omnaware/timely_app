package com.lonecode.data.models

import kotlinx.serialization.Serializable

@Serializable
// database repesentation of the professor table
data class Professor(
    val name: String,
    val department: String,
    val contact_no: String,
    val fac_id: String,
    val email: String,
    val password: String,
    val role : String = "professor",
    val exp: String
)
