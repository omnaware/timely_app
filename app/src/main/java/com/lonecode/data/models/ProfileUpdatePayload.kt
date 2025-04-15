package com.lonecode.data.models

@kotlinx.serialization.Serializable

// this is same like a model class for updating specific fields in table
data class ProfileUpdatePayload(
    val name: String? = null,
    val email: String? = null,
    val contact_no: String? = null,
    val department: String? = null
)