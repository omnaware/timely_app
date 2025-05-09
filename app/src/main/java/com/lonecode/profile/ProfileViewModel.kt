package com.lonecode.profile

import android.util.Log
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonecode.data.repository.ProfileRepositryImpl
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    // Original Profile
    private val userProfiledata = mutableStateOf<UserProfile>(
        UserProfile.Professor(
            fullName = "John Smith",
            role = "Professor",
            email = "professor@example.com",
            phoneNumber = "+1 234 567 8900",
            department = "Computer Science",
            faculty = "Engineering",
            facultyId = "FAC-001",
            experiance = "3"
        )
    )
    private val profileRepo = ProfileRepositryImpl()
    private val _userProfile = mutableStateOf<UserProfile?>(null)
    val userProfile: State<UserProfile?> = _userProfile


    // Editing State
    private val _isEditing = mutableStateOf(false)
    val isEditing: State<Boolean> = _isEditing

    // Temporary Editable Profile
    private val _editableProfile = mutableStateOf<UserProfile?>(null)
    val editableProfile: State<UserProfile?> = _editableProfile

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _errorMessage = mutableStateOf<String?>(null)
    val errorMessage: State<String?> = _errorMessage
    // Load profile from Supabase via AuthRepositoryImpl
    fun loadUserProfile() {
        Log.d("Method called",userProfile.value.toString())
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            try {
                val profile = profileRepo.getUserProfile()
                if (profile != null) {
                    _userProfile.value = profile
                    Log.d("Method called",userProfile.value.toString())
                } else {
                    _errorMessage.value = "Failed to load profile."
                    Log.d("Method called",userProfile.value.toString())
                }
            } catch (e: Exception) {
                Log.d("Method called",e.message.toString())
                _errorMessage.value = e.localizedMessage ?: "An error occurred."
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Start Editing
    fun startEditing() {
        _editableProfile.value = _userProfile.value
        _isEditing.value = true
    }

    // Cancel Editing
    fun cancelEditing() {
        _editableProfile.value = null
        _isEditing.value = false
    }

    // Save Changes
    fun saveChanges() {
        viewModelScope.launch {
            val original = _userProfile.value
            val updated = _editableProfile.value

            if (original != null && updated != null) {
                val changedFields = getChangedFields(original, updated)

                if (changedFields.isNotEmpty()) {
                    try {
                        val newProfile = profileRepo.updateProfile(updated, changedFields)
                        _userProfile.value = newProfile
                        Log.d("ProfileViewModel", "Updated fields: $changedFields")
                    } catch (e: Exception) {
                        _errorMessage.value = e.message
                        Log.e("ProfileViewModel", "Update failed: ${e.message}")
                    }
                }
                _isEditing.value = false
                _editableProfile.value = null
            }
        }
    }


    // Field-wise Updates
    fun updateName(newName: String) {
        _editableProfile.value = _editableProfile.value?.let {
            when (it) {
                is UserProfile.Professor -> it.copy(fullName = newName)
                is UserProfile.Student -> it.copy(fullName = newName)
            }
        }
    }

//    fun updateEmail(newEmail: String) {
//        _editableProfile.value = _editableProfile.value?.let {
//            when (it) {
//                is UserProfile.Professor -> it.copy(email = newEmail)
//                is UserProfile.Student -> it.copy(email = newEmail)
//            }
//        }
//    }

    fun updatePhone(newPhone: String) {
        _editableProfile.value = _editableProfile.value?.let {
            when (it) {
                is UserProfile.Professor -> it.copy(phoneNumber = newPhone)
                is UserProfile.Student -> it.copy(phoneNumber = newPhone)
            }
        }
    }

    fun updateDepartment(newDepartment: String) {
        _editableProfile.value = _editableProfile.value?.let {
            when (it) {
                is UserProfile.Professor -> it.copy(department = newDepartment)
                is UserProfile.Student -> it.copy(department = newDepartment)
            }
        }
    }
    fun updateYearorExp(newSem: String) {
        _editableProfile.value = _editableProfile.value?.let {
            when (it) {
                is UserProfile.Professor -> it.copy(experiance = newSem)
                is UserProfile.Student -> it.copy(sem = newSem)
            }
        }
    }
    fun updateRollno(newRoll: String) {
        _editableProfile.value = _editableProfile.value?.let {
            when (it) {
                is UserProfile.Professor -> it.copy()
                is UserProfile.Student -> it.copy(rollno = newRoll)
            }
        }
    }




    private fun getChangedFields(old: UserProfile, new: UserProfile): Map<String,String> {
        val changed = mutableMapOf<String, String>()

        when {
            old is UserProfile.Student && new is UserProfile.Student -> {
                if (old.fullName != new.fullName) changed["name"] = new.fullName
//                if (old.email != new.email) changed["email"] = new.email
                if (old.phoneNumber != new.phoneNumber) changed["contact_no"] = new.phoneNumber
                if (old.department != new.department) changed["department"] = new.department
                // Only fields that are editable
                if(old.sem != new.sem) changed["sem"] = new.sem
                if (old.rollno != new.sem) changed["rollno"] = new.rollno
            }

            old is UserProfile.Professor && new is UserProfile.Professor -> {
                if (old.fullName != new.fullName) changed["name"] = new.fullName
//                if (old.email != new.email) changed["email"] = new.email
                if (old.phoneNumber != new.phoneNumber) changed["contact_no"] = new.phoneNumber
                if (old.department != new.department) changed["department"] = new.department
                if(old.experiance != new.experiance) changed["exp"] = new.experiance
            }
        }

        return changed
    }




}
