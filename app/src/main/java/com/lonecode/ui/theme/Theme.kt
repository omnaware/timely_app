package com.lonecode.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

//private val DarkColorScheme = darkColorScheme(
//    primary = Purple80,
//    secondary = PurpleGrey80,
//    tertiary = Pink80
//)
//
//private val LightColorScheme = lightColorScheme(
//    primary = Purple40,
//    secondary = PurpleGrey40,
//    tertiary = Pink40
//
//    /* Other default colors to override
//    background = Color(0xFFFFFBFE),
//    surface = Color(0xFFFFFBFE),
//    onPrimary = Color.White,
//    onSecondary = Color.White,
//    onTertiary = Color.White,
//    onBackground = Color(0xFF1C1B1F),
//    onSurface = Color(0xFF1C1B1F),
//    */
//)
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0E8EEA),
    secondary = Color(0xFF66B7F1),
    onPrimary = Color.White,
    surface = Color.White,
    onSurface = Color.Black,
    background = Color(0xFFF5F7FB),
    onSurfaceVariant = Color.Gray
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF0E8EEA),
    secondary = Color(0xFF66B7F1),
    onPrimary = Color.Black,
    surface = Color(0xFF1E1E1E),
    onSurface = Color.White,
    background = Color(0xFF121212),
    onSurfaceVariant = Color.LightGray
)

@Composable
fun TimelyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, //  force it to use your colors
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
