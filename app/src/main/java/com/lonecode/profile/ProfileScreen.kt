package com.lonecode.profile

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.lonecode.data.repository.AuthRepositoryImpl
import com.lonecode.utils.SharedPrefsManager
import kotlinx.coroutines.launch

@Composable
fun ReadOnlyProfileScreen(
    userProfile: UserProfile,
    onEditProfile: () -> Unit,
    mainNavController: NavController
) {


    val label = when(userProfile){
        is UserProfile.Student -> "ABC ID"
        is UserProfile.Professor -> "Faculty ID"
    }
    val id = when(userProfile){
        is UserProfile.Student -> userProfile.abcId
        is UserProfile.Professor -> userProfile.facultyId
    }
    val year_or_exp = when(userProfile){
        is UserProfile.Student -> userProfile.year
        is UserProfile.Professor -> userProfile.experiance
    }
    val label1 = when(userProfile){
        is UserProfile.Student -> "Year"
        is UserProfile.Professor -> "Experiance"
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Personal Information",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                InfoItem(icon = Icons.Default.Person, label = "Full Name", value = userProfile.fullName)
                Spacer(modifier = Modifier.height(6.dp))
                InfoItem(icon = Icons.Default.Email, label = "Email", value = userProfile.email)
                Spacer(modifier = Modifier.height(6.dp))
                InfoItem(icon = Icons.Default.Phone, label = "Phone Number", value = userProfile.phoneNumber)
                Spacer(modifier = Modifier.height(6.dp))
                InfoItem(icon = Icons.Default.DateRange, label = "Department", value = userProfile.department)
                Spacer(modifier = Modifier.height(6.dp))
                InfoItem(icon = Icons.Default.ThumbUp, label = "Faculty", value = userProfile.faculty)
                Spacer(modifier = Modifier.height(6.dp))
                InfoItem(icon = Icons.Default.Info, label = label, value = id)
                Spacer(modifier = Modifier.height(6.dp))
                InfoItem(icon = Icons.Default.Info, label = label1, value = year_or_exp)

                Spacer(modifier = Modifier.height(16.dp))

                // Edit Profile
                Button(
                    onClick = {
                        onEditProfile()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                ) {
                    Text("Edit Profile", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
