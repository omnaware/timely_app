package com.lonecode.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.lonecode.utils.SharedPrefsManager

class LoginViewModelFactory(
    private val prefs: SharedPrefsManager
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(prefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
