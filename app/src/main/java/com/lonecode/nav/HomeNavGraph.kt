package com.lonecode.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.lonecode.dashboard.DashboardScreen
import com.lonecode.data.repository.ProfileRepositryImpl
import com.lonecode.notification.NotificationScreen
import com.lonecode.profile.ProfileScreen
import com.lonecode.timetablecard.TimetableHostScreen
import com.lonecode.timetablecard.TimetableScreenMain
import com.lonecode.utils.SharedPrefsManager
import kotlinx.coroutines.coroutineScope

@Composable
fun HomeNavGraph(
    mainNavController: NavController,

    sharedPrefs: SharedPrefsManager
){
    val isProfessor = if (sharedPrefs.getRole() == "Professor") true else false
    val innerNavController = rememberNavController()
    val profileRepositryImpl = ProfileRepositryImpl()

    Scaffold(
        bottomBar = {
            BottomNavigationBar(navController = innerNavController, isProfessor = isProfessor)
        }
    ) { padding ->
        NavHost(
            navController = innerNavController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Screen.Dashboard.route) {

                DashboardScreen( navController = mainNavController)
            }
            composable(Screen.Timetable.route) {
                TimetableScreenMain(modifier = Modifier)
            }
            composable(Screen.Notification.route) {
                NotificationScreen(mainNavController,sharedPrefs)
            }
            composable(Screen.Profile.route) {
                ProfileScreen(mainNavController = mainNavController)
            }
        }
    }

}