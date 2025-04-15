package com.lonecode.splash

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.lonecode.utils.SharedPrefsManager
import kotlinx.coroutines.delay

class SplashViewModel(private val prefs: SharedPrefsManager) : ViewModel() {

    private val _isLoading = mutableStateOf(true)
    val isLoading: androidx.compose.runtime.State<Boolean> = _isLoading

    suspend fun checkLoginAsync(): Boolean {
        delay(1000) // Optional: simulate splash/loading
        val loggedIn = prefs.isLoggedIn()
        _isLoading.value = false
        return loggedIn
    }
}
