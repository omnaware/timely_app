package com.lonecode.dashboard

import android.content.Context // Import Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.platform.LocalContext // Import LocalContext
import androidx.compose.ui.unit.dp
import com.lonecode.home.WeekdayTab
import com.lonecode.home.WeekdayTabBar
import com.lonecode.utils.DateUtils
import kotlinx.coroutines.launch
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorderAfterLongPress
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.lonecode.data.repository.ProfileRepositryImpl
import com.lonecode.nav.AppDestinations
import com.lonecode.nav.Screen
import com.lonecode.timetablecard.readonly.ReadOnlyTimetableScreenMain // Import ReadOnly Screen
import com.lonecode.utils.SharedPrefsManager // Import SharedPrefsManager

@Composable
fun DashboardScreen(navController: NavController) { // Remove userName parameter, fetch it
    // --- Dependencies ---
    val context: Context = LocalContext.current // Get context
    val profileRepositoryImpl = remember { ProfileRepositryImpl() } // Remember instance
    val sharedPrefsManager = remember { SharedPrefsManager(context) } // Remember instance

    // --- State ---
    val userNameState = remember { mutableStateOf<String?>(null) }
    // Read the role *once* using remember. If role can change during the session (unlikely),
    // you might need a more complex state management approach.
    val userRole = remember { sharedPrefsManager.getRole() }

    // --- Effects ---
    // Fetch user display name when the screen launches
    LaunchedEffect(Unit) {
        userNameState.value = profileRepositoryImpl.getUserDisplayName()
    }

    // --- UI Logic ---
    val firstName = extractFirstName(userNameState.value)
    val isProfessor = userRole.equals("professor", ignoreCase = true) // Check role (case-insensitive)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Apply padding only at the top/sides for the welcome message
            .padding(top = 16.dp)
    ) {
        // --- Welcome Message ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                // Apply padding only at the top/sides for the welcome message
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
        ) {
            Text(
                text = "Welcome back, $firstName",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                // Show different subtitles based on role
                text = if (isProfessor) "Here's what's happening with your classes."
                else "Check your schedule.", // Or more specific student message
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }




        Spacer(modifier = Modifier.height(16.dp))

        // --- Conditional Content ---
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isProfessor) {
                // --- Professor View ---
                QuickActionsSection(
                    onUploadClick = { navController.navigate(AppDestinations.UPLOAD_ROUTE) },
                    onNotificationClick = { navController.navigate(Screen.Notification.route) },
                    onEditTimetableClick = { navController.navigate(Screen.EditTimetable.route) },
                    onCreateTimetableClick = { navController.navigate(Screen.CreateTimetable.route) }
                )
            } else {
                ReadOnlyTimetableScreenMain(
                    modifier = Modifier.fillMaxSize() // Let timetable fill the box
                )
            }
        }
    }
}

// --- Helper Functions (Keep as they are) ---

fun extractFirstName(fullName: String?): String {
    if (fullName == null || fullName.isBlank()) return "User" // Default name

    // Handle titles like "Prof." or "Dr." before splitting
    return fullName
        .replaceFirst("^(Prof\\.|prof\\.|Dr\\.)\\s*".toRegex(RegexOption.IGNORE_CASE), "")
        .trim() // Remove leading/trailing whitespace
        .split(Regex("\\s+")) // Split by any whitespace
        .firstOrNull { it.isNotBlank() } // Find the first non-blank part
        ?: "User" // Fallback if name is only whitespace or title
}
