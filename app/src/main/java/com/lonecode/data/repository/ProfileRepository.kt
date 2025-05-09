package com.lonecode.data.repository

import com.lonecode.profile.UserProfile

interface ProfileRepository {
    suspend fun getUserProfile(): UserProfile?

    suspend fun updateProfile(updatedProfile: UserProfile, changes: Map<String, String>): UserProfile

    suspend fun getUserDisplayName(): String?
}