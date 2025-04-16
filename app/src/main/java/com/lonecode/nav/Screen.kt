package com.lonecode.nav

import android.net.Uri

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

object AppDestinations {
    const val UPLOAD_ROUTE = "upload"

    // Use query parameters for potentially long strings like prompt and JSON
    const val TIMETABLE_ROUTE_BASE = "timetable"
    const val ARG_PROMPT = "prompt"
    const val ARG_LTP_JSON = "ltpJson"

    // Route definition with optional arguments
    val TIMETABLE_ROUTE =
        "$TIMETABLE_ROUTE_BASE?$ARG_PROMPT={$ARG_PROMPT}&$ARG_LTP_JSON={$ARG_LTP_JSON}"

    fun timetableRoute(prompt: String, ltpJsonString: String): String {
        // URL Encode arguments for safety
        val encodedPrompt = Uri.encode(prompt)
        val encodedLtp = Uri.encode(ltpJsonString)
        return "$TIMETABLE_ROUTE_BASE?$ARG_PROMPT=$encodedPrompt&$ARG_LTP_JSON=$encodedLtp"
    }
}