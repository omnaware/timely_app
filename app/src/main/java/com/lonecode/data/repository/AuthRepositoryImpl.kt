package com.lonecode.data.repository

import android.util.Log
import com.lonecode.data.SupabaseClient
import com.lonecode.data.models.Professor
import com.lonecode.data.models.ProfessorModel
import com.lonecode.data.models.Student
import com.lonecode.data.models.UserData
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepositoryImpl : AuthRepository {
    private val auth = SupabaseClient.auth
    private val db = SupabaseClient.database

    override suspend fun signIn(input: String, password: String, role: String): Result<UserData> {
        return try {
            val email = if (isID(input)){
                getEmailFromId(input) ?: return Result.failure(Exception("No user found for provided ID"))
            }
            else{
                input
            }
//            authentication using email and pass
            val session = auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
             val token = auth.currentAccessTokenOrNull()
             val user = token?.let { auth.retrieveUser(it) }
             val metadata = user?.userMetadata
             val actualRole = metadata?.get("role")?.toString()?.removeSurrounding("\"")
            Log.d("actual role","{$actualRole}")
            Log.d("sem","{$actualRole}")

             if (actualRole == role) {
                 Result.success(
                     UserData(
                         email = user?.email ?: "",
                         role = if (actualRole == "student") "Student" else "Professor",
                         userId = if(actualRole == "student") user.userMetadata!!.get("abc_id").toString() else user?.userMetadata!!.get("fac_id").toString(),
                         token = token.toString(),
                         sem = if(actualRole == "student") user.userMetadata!!.get("sem").toString() else ""
                     )
                 )
             }
             else {
                 Result.failure(Exception("Role mismatch. You selected $role but account is $actualRole."))
             }

        } catch (e: Exception) {
             Result.failure(e)
         }
    }

    override suspend fun logout() {
        auth.signOut()
    }


    //    helper function to check if the input is an abc id
    private fun isID(input: String): Boolean {
        return input.startsWith("ABC", true) || input.startsWith("FAC", true)
    }

    //  Helper to retrieve email from student/professor table using ID
    private suspend fun getEmailFromId(input: String): String? {
        return when {
            input.startsWith("ABC", true) -> {
                db.from("students")
                    .select { filter { eq("abc_id", input) } }
                    .decodeList<Student>()
                    .firstOrNull()?.email
            }

            input.startsWith("FAC", true) -> {
                println("professor")
                db.from("professors")
                    .select { filter { eq("fac_id", input) } }
                    .decodeList<Professor>()
                    .firstOrNull()?.email
            }

            else -> null
        }
    }

    override suspend fun updateUserToken(token: String) {
        val token = auth.currentAccessTokenOrNull()?: run {
            Log.d("No token updated", "User not logged in")
            return
        }
        val user = token?.let { auth.retrieveUser(it) }


        val userId = user?.id
        val email = user?.email ?: throw Exception("Email not found")

        val role = user?.userMetadata?.get("role")?.toString()?.removeSurrounding("\"")
        val sem = user?.userMetadata?.get("sem")
        val abcId = user?.userMetadata?.get("abc_id")
        val facId = user?.userMetadata?.get("fac_id")

        val updateData = mapOf(
            "id" to userId,
            "email" to email,
            "token" to token,
            "role" to role,
            "sem" to sem?.toString(),
            "abc_id" to abcId?.toString(),
            "fac_id" to facId?.toString()
        )
        Log.d("updated token data","$updateData")

        db.from("user_tokens").upsert(updateData)
    }
    override suspend fun getProfessorDetailsById(id: String): Professor? {
        try {
            val cleanedId = id.trim().replace("\"", "") // Remove surrounding quotes if any
            Log.d("ProfessorLookup", "Looking up professor with cleaned ID: $cleanedId")

            val result = db.from("professors")
                .select {
                    filter {
                        eq("fac_id", cleanedId)
                    }
                    limit(1)
                }
                .decodeSingleOrNull<Professor>()

            if (result != null) {
                Log.d("ProfessorLookup", "Professor found: ${result.name}")
            } else {
                Log.w("ProfessorLookup", "No professor found with ID: $cleanedId")
            }

            return result
        } catch (e: Exception) {
            Log.e("ProfessorLookup", "Error during lookup", e)
            return null
        }
    }




}