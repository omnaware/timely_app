package com.lonecode.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lonecode.R

// Custom Font Family
val PublicaSans = FontFamily(
    Font(R.font.z_publica_sans_)
)

// Define Material3 Typography Styles
val Typography = Typography(
    // Large Title
    titleLarge = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),

    // Medium Title
    titleMedium = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.15.sp
    ),

    // Small Title
    titleSmall = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),

    // Subtitle (for captions, smaller descriptions)
    labelLarge = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),

    // Default Body Text
    bodyLarge = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),

    // Medium Body Text
    bodyMedium = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.25.sp
    ),

    // Small Body Text
    bodySmall = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp
    ),

    // Hint Text Style
    labelMedium = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Light,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.3.sp,
        color = androidx.compose.ui.graphics.Color.Gray
    ),

    // Error Text Style
    labelSmall = TextStyle(
        fontFamily = PublicaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
        color = androidx.compose.ui.graphics.Color.Red
    )
)
