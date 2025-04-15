package com.lonecode.home

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.lonecode.dashboard.DashboardScreen
import com.lonecode.data.repository.AuthRepositoryImpl
import com.lonecode.login.LoginViewModel
import com.lonecode.nav.BottomNavItem
import com.lonecode.nav.BottomNavigationBar
import com.lonecode.notification.NotificationScreen
import com.lonecode.profile.ProfileScreen
import com.lonecode.timetablecard.TimetableHostScreen
import com.lonecode.utils.SharedPrefsManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    mainNavController: NavController,
    context: Context,
    route: String
) {
    val innerNavController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val authRepositoryImpl = AuthRepositoryImpl()
    val pref = SharedPrefsManager(context)
    val isProfessor = pref.getRole() == "Professor"
    val LoginViewModel = LoginViewModel(pref)

    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController = mainNavController, isProfessor = isProfessor)
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            when (route) {
                BottomNavItem.Dashboard.route -> DashboardScreen(navController = mainNavController)
                BottomNavItem.Timetable.route -> TimetableHostScreen()
                BottomNavItem.Notification.route -> NotificationScreen(mainNavController,pref)
                BottomNavItem.Profile.route -> {
                    ProfileScreen( mainNavController = mainNavController)
                }
            }
        }
        }
    }
