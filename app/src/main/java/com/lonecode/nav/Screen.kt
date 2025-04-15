package com.lonecode.nav

sealed class Screen(val route: String){
//    Main Screens
    object Login: Screen("login")
    object Home: Screen("home")
    object UploadPDF: Screen("upload_pdf")
    object EditTimetable: Screen("edit_timetable")
    object CreateTimetable: Screen("create_timetable")
    object CreateNotification: Screen("create_notification")
    object Signup: Screen("signup")

//    Nav Screens
    object Dashboard: Screen("dashboard")
    object Timetable: Screen("timetable")
    object Notification: Screen("notification")
    object Profile: Screen("profile")


}