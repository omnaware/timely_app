package com.lonecode.utils

import android.content.Context
import android.content.SharedPreferences

class SharedPrefsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("TimelyPrefs", Context.MODE_PRIVATE)

    fun saveUserSession(role: String, token: String, userId: String,sem: String) {
        prefs.edit().apply {
            putString("role", role)
            putString("token", token)
            putString("userId", userId)
            putString("sem",sem)
            putBoolean("isLoggedIn", true)
            apply()
        }
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean("isLoggedIn", false)
    }

    fun getRole(): String? = prefs.getString("role", null)
    fun getToken(): String? = prefs.getString("token", null)
    fun getUserId(): String? = prefs.getString("userId", null)
    fun getSem(): String? = prefs.getString("sem",null)
    fun updateToken(rtoken: String) {
        prefs.edit().apply{
            putString("token",rtoken)
            apply()
        }
    }
    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
