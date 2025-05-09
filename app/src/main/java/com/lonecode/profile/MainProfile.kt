package com.lonecode.profile
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lonecode.data.repository.AuthRepositoryImpl
import com.lonecode.utils.SharedPrefsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
fun ProfileScreen(
    mainNavController: NavController,
    profileViewModel: ProfileViewModel = viewModel()
) {
    val editableProfile by profileViewModel.editableProfile
    val isEditing by profileViewModel.isEditing
    val userProfileState = profileViewModel.userProfile
    val userProfile = userProfileState.value
    val isLoading = profileViewModel.isLoading

    LaunchedEffect (Unit) {
        if(userProfile == null){
            Log.d("called launch effect","called")
            profileViewModel.loadUserProfile()
        }
    }


//    for logout function :
    val coroutineScope = rememberCoroutineScope()
    val authRepositoryImpl = AuthRepositoryImpl()
    val pref = SharedPrefsManager(LocalContext.current)

    val role = when (userProfile) {
        is UserProfile.Professor -> {"Professor"}
        is UserProfile.Student ->{"Student"}
        else -> {"N.A"}
    }

    if(isLoading.value){
        LoadingDialog(isLoading.value)
    }else{
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Profile Image",
                    modifier = Modifier.size(60.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (userProfile != null) {
                Text(
                    text = userProfile.fullName ?: "N.A",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 🔄 Animated Content Switch
            AnimatedContent(targetState = isEditing, label = "") { editing ->
                if (editing) {
                    editableProfile?.let {
                        EditableProfileCard(
                            userData = it,
                            onCancelClick = { profileViewModel.cancelEditing() },
                            onSaveChanges = {profileViewModel.saveChanges()},
                            onNameChange = {profileViewModel.updateName(it)},
                            onEmailChange = { },
                            onDepartmentChange = {profileViewModel.updateDepartment(it)},
                            onPhoneChange = { profileViewModel.updatePhone(it)},
                            onYearorExpChange = {profileViewModel.updateYearorExp(it)},
                            onRollNoChange =  {profileViewModel.updateRollno(it)}
                        )
                    }
                } else {
                    if (userProfile != null) {
                        ReadOnlyProfileScreen(
                            mainNavController = mainNavController,
                            userProfile = userProfile,
                            onEditProfile = { profileViewModel.startEditing() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            // Logout
            Button(
                onClick ={
                    coroutineScope.launch {
                        authRepositoryImpl.logout()
                        val currentUserRole = pref.getRole()
                        val currentUserSem = pref.getSem()
                        val currentUserId = pref.getUserId()
                        pref.clearSession()
                        Log.d("LogoutCheck", "isLoggedIn = ${pref.isLoggedIn()}")
                        withContext(Dispatchers.IO) {
                            authRepositoryImpl.unsubscribeFromFcmTopics(currentUserRole, currentUserSem)
                        }
                        mainNavController.navigate("login") {
                            popUpTo("home") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = MaterialTheme.colorScheme.onError)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", color = MaterialTheme.colorScheme.onError)
            }
        }
    }

}
