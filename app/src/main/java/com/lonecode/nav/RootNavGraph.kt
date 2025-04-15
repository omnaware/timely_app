package com.lonecode.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.lonecode.createTimetable.CreateTimetableScreen
import com.lonecode.editTimetable.EditTimetableScreen
import com.lonecode.login.LoginScreen
import com.lonecode.login.LoginViewModel
import com.lonecode.notification.NewNotificationScreen
import com.lonecode.notification.NotificationScreen
import com.lonecode.signup.SignupForm
import com.lonecode.upload.UplaodPdfScreen
import com.lonecode.utils.SharedPrefsManager

@Composable
fun RootNavGraph(
    navController: NavHostController,
    startDestination: String,
    sharedPrefs: SharedPrefsManager
){
    NavHost(navController = navController,startDestination = startDestination) {
        composable(Screen.Login.route){
            val viewModel = LoginViewModel(sharedPrefs)
            LoginScreen(
                viewModel = viewModel,
                onLoginSuccess = { },
                navController = navController
            )
        }
        composable(Screen.Home.route){
            HomeNavGraph(mainNavController = navController,sharedPrefs = sharedPrefs)
        }
        composable(Screen.UploadPDF.route){
            UplaodPdfScreen()
        }
        composable(Screen.EditTimetable.route){
            EditTimetableScreen()
        }
        composable(Screen.CreateTimetable.route){
            CreateTimetableScreen()
        }
        composable(Screen.Notification.route){
            NotificationScreen(navController =navController,sharedPrefs)
        }
        composable(Screen.CreateNotification.route){
            NewNotificationScreen(
                navController
            )
        }
        composable(Screen.Signup.route){
            SignupForm(navController = navController)
        }
    }

}