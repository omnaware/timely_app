package com.lonecode.login

data class LoginState(
    val email: String = "",
    val password: String = "",
    val role: String = "Student",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val loginSuccess: Boolean? = null
){
    val emailHint: String
        get() = when (role){
            "Student" -> "Email or ABC ID"
            "Professor" -> "Email or ID"
            else -> "Email"
        }
}