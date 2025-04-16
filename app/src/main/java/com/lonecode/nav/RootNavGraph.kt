package com.lonecode.nav

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.lonecode.createTimetable.CreateTimetableScreen
import com.lonecode.editTimetable.EditTimetableScreen
import com.lonecode.login.LoginScreen
import com.lonecode.login.LoginViewModel
import com.lonecode.notification.NewNotificationScreen
import com.lonecode.notification.NotificationScreen
import com.lonecode.signup.SignupForm
import com.lonecode.upload.TimetableScreen
import com.lonecode.upload.UploadScreen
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
        composable(AppDestinations.UPLOAD_ROUTE) { // <-- Route is "upload"
            UploadScreen(
                viewModel = viewModel(),
                onGenerateTimetable = { prompt, ltpJsonString ->
                    navController.navigate(AppDestinations.timetableRoute(prompt, ltpJsonString))
                }
            )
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
        composable(
            route = AppDestinations.TIMETABLE_ROUTE,
            arguments = listOf(
                // Define arguments - they are automatically URL decoded
                navArgument(AppDestinations.ARG_PROMPT) { type = NavType.StringType },
                navArgument(AppDestinations.ARG_LTP_JSON) { type = NavType.StringType }
            )
        ) { /* backStackEntry -> // Arguments are implicitly passed via SavedStateHandle */
            // ViewModelProvider or Hilt injects SavedStateHandle automatically
            TimetableScreen(viewModel = viewModel()) // Or HiltViewModel
        }

    }

}