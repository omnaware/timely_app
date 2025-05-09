package com.lonecode.data.repository

import com.lonecode.data.SupabaseClient
import com.lonecode.data.models.Professor
import com.lonecode.data.models.Student
import com.lonecode.profile.UserProfile

class ProfileRepositryImpl: ProfileRepository {
    private val auth = SupabaseClient.auth
    private val db = SupabaseClient.database
    val user = auth.currentUserOrNull()

    override suspend fun getUserDisplayName(): String? {
        val metadata = user?.userMetadata
        val role = metadata?.get("role")?.toString()?.removeSurrounding("\"") ?: return null
        val id = when (role) {
            "student" -> metadata["abc_id"]?.toString()?.removeSurrounding("\"")
            "professor" -> metadata["fac_id"]?.toString()?.removeSurrounding("\"")
            else -> null
        } ?: return null
        return when(role){
            "student" -> {
                val student = db.from("students")
                    .select { filter { eq("abc_id", id) } }
                    .decodeSingle<Student>()
                student.name
            }
            "professor" -> {
                val professor = db.from("professors")
                    .select { filter { eq("fac_id", id) } }
                    .decodeSingle<Professor>()
                professor.name
            }
            else -> null
        }
    }

    override suspend fun getUserProfile(): UserProfile? {

        val metadata = user?.userMetadata
        val role = metadata?.get("role")?.toString()?.removeSurrounding("\"") ?: return null

        val id = when (role) {
            "student" -> metadata["abc_id"]?.toString()?.removeSurrounding("\"")
            "professor" -> metadata["fac_id"]?.toString()?.removeSurrounding("\"")
            else -> null
        } ?: return null

        return when (role) {
            "student" -> {
                val student = db.from("students")
                    .select { filter { eq("abc_id", id) } }
                    .decodeSingle<Student>()

                student.contact_no?.let {
                    UserProfile.Student(
                        fullName = student.name,
                        role = "student",
                        email = student.email,
                        phoneNumber = it,
                        department = student.department,
                        faculty = "Engineering", // or use actual field if present
                        abcId = student.abc_id,
                        sem = student.sem,
                        rollno = student.rollno
                    )
                }
            }

            "professor" -> {
                val professor = db.from("professors")
                    .select { filter { eq("fac_id", id) } }
                    .decodeSingle<Professor>()

                UserProfile.Professor(
                    fullName = professor.name,
                    role = "professor",
                    email = professor.email,
                    phoneNumber = professor.contact_no,
                    department = professor.department,
                    faculty = "Engineering", // or use actual field if present
                    facultyId = professor.fac_id,
                    experiance = professor.exp
                )
            }

            else -> null
        }
    }


    override suspend fun updateProfile(updatedProfile: UserProfile, changedFields: Map<String, String>): UserProfile {
        when (updatedProfile) {
            is UserProfile.Student -> {
                db.from("students")
                    .update(changedFields){
                        filter { eq("abc_id", updatedProfile.abcId) }
                    }
            }

            is UserProfile.Professor -> {
                db.from("professors")
                    .update(changedFields){
                        filter { eq("fac_id", updatedProfile.facultyId) }
                    }

            }
        }
        changedFields["email"]?.let { newEmailRaw ->
            val newEmail = newEmailRaw.trim().lowercase().replace("\\s".toRegex(), "")
            if (user?.email != newEmail) {
                try {
                    auth.updateUser {
                        email = newEmail
                    }
                    println("updated")
                } catch (e: Exception) {
                    println("Failed to update email in auth: ${e.message}")
                }
            }
        }



        return updatedProfile
    }
}