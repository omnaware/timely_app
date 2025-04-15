package com.lonecode.nav

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.vector.ImageVector
import com.lonecode.R

sealed class BottomNavItem(
    val route: String,
    @DrawableRes val icon: Int,
    val label: String
){
    object Dashboard : BottomNavItem("dashboard", R.drawable.ic_dashboard, "Dashboard")
    object Timetable : BottomNavItem("timetable",R.drawable.ic_timetable,"Timetable")
    object Notification : BottomNavItem("notification",R.drawable.ic_notification,"Notification")
    object Profile : BottomNavItem("profile",R.drawable.ic_profile,"Profile")

}