package com.lonecode.alert

// Removed unused AnimatedVisibility imports for clarity in this specific function
// import androidx.compose.animation.AnimatedVisibility
// import androidx.compose.animation.fadeIn
// import androidx.compose.animation.fadeOut
// import androidx.compose.animation.slideInVertically
// import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api // Import needed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue // Import the correct enum
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
// Removed unused zIndex import
// import androidx.compose.ui.zIndex

@OptIn(ExperimentalMaterial3Api::class) // Add OptIn annotation here or on the calling function/file
@Composable
fun DismissibleMessageCard(
    message: String,
    backgroundColor: Color,
    textColor: Color = Color.Black,
    onDismiss: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        // positionalThreshold = { totalDistance -> totalDistance * 0.5f }, // Default threshold, you can customize
        confirmValueChange = { dismissValue -> // The parameter here is of type SwipeToDismissBoxValue
            // Use the correct enum and its members
            if (dismissValue == SwipeToDismissBoxValue.EndToStart || dismissValue == SwipeToDismissBoxValue.StartToEnd) {
                onDismiss()
                true // Confirm the change (allow dismissal)
            } else {
                false // Don't confirm (snap back to Settled)
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        // Provide background content (e.g., icons) if desired, otherwise leave it empty
        backgroundContent = {
            // You can add optional background content here that appears during swipe
            // Example:
            // val color = when (dismissState.dismissDirection) { ... }
            // Box(Modifier.fillMaxSize().background(color)) { ... Icons ... }
        },
        content = { // Renamed from 'dismissContent' in M2 to just 'content' in M3
            Card(
                colors = CardDefaults.cardColors(containerColor = backgroundColor),
                modifier = Modifier
                    .fillMaxWidth()
                    // Apply padding *outside* the Card if you want space around it
                    // If you want padding *inside* the card, apply it to the Text
                    .padding(horizontal = 16.dp, vertical = 8.dp) // Example padding around the card
                    .clip(RoundedCornerShape(12.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp) // Adjusted elevation slightly
            ) {
                Text(
                    text = "Success",
                    modifier = Modifier.padding(16.dp), // Padding inside the card
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = message,
                    modifier = Modifier.padding(16.dp), // Padding inside the card
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    )
}