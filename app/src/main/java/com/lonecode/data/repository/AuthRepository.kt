package com.lonecode.data.repository

import com.lonecode.data.models.Professor
import com.lonecode.data.models.ProfessorModel
import com.lonecode.data.models.UserData

interface AuthRepository {
    suspend fun signIn(email: String, password: String,role: String): Result<UserData>
//    suspend fun signUp(email: String, password: String): Result<String>
suspend fun logout()
//    fun getCurrentUserEmail(): String?
suspend fun updateUserToken(token: String): Unit
    suspend fun getProfessorDetailsById(id: String): Professor?
}