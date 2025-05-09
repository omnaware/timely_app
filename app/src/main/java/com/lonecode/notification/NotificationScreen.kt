package com.lonecode.notification

// Keep necessary imports
import androidx.compose.foundation.ExperimentalFoundationApi // Keep if using animateItemPlacement
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.lonecode.nav.Screen
import com.lonecode.notification.MsgData // Your data class
import com.lonecode.notification.viewmodel.NotificationViewModel
import com.lonecode.notification.viewmodel.NotificationViewModelFactory
import com.lonecode.utils.SharedPrefsManager

// Removed OptIn for swipe APIs, kept ExperimentalFoundationApi if needed
@OptIn( ExperimentalFoundationApi::class)
@Composable
fun NotificationScreen(
    navController: NavController,
    sharedPrefs: SharedPrefsManager,
    viewModel: NotificationViewModel = viewModel(factory = NotificationViewModelFactory())
) {
    val notifications by viewModel.notifications.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isProfessor = sharedPrefs.getRole() == "Professor"

    // --- Refresh data every time the screen comes into view ---
    LaunchedEffect(Unit) {
        viewModel.loadNotifications()
    }
    // --- End Refresh ---

    Scaffold { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // Top Row: Title + Button (Same as before)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sent Notifications",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isProfessor) {
                    Button(
                        onClick = { navController.navigate(Screen.CreateNotification.route) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Send,
                            contentDescription = "Send New",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Send New",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            // Content Area: Loading, Empty, or List
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    isLoading -> {
                        // Loading State
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    notifications.isEmpty() && !isLoading -> { // Ensure not loading before showing empty
                        // Empty State
                        Box(
                            modifier = Modifier.fillMaxSize().padding(bottom = 56.dp, start = 16.dp, end = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No notifications sent yet.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        // Notification List
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = notifications,
                                key = { notification -> notification.id } // Keep the key!
                            ) { notificationItem ->
                                // Pass the onLongClick lambda to MsgCard
                                MsgCard(
                                    msgData = notificationItem,
                                    modifier = Modifier.animateItemPlacement(), // Animate add/remove
                                    onLongClick = { itemToDelete ->
                                        // Call the ViewModel function on long press
                                        viewModel.deleteNotification(itemToDelete.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    } // End Scaffold
} // End NotificationScreen Composable