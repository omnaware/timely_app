package com.lonecode // Or your actual package

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context // Import Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.lonecode.data.repository.AuthRepository
import com.lonecode.data.repository.AuthRepositoryImpl
import com.lonecode.utils.SharedPrefsManager // Import your SharedPrefsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// MyFirebaseMessagingService.kt
class MyFirebaseMessagingService : FirebaseMessagingService() {
        val authImpl: AuthRepositoryImpl = AuthRepositoryImpl()
    companion object {
        private const val TAG = "MyFirebaseMsgService" // Tag for logging
        // Define topic constants for clarity and maintainability
        const val BROADCAST_TOPIC = "broadcast"
        const val SYSTEM_TOPIC = "system"
        const val SEMESTER_TOPIC_PREFIX = "semester_" // Prefix for semester topics
    }

    /**
     * Called if the FCM registration token is updated. This may occur if the previous token had expired,
     * the app is restored on a new device, the user uninstalls/reinstalls the app, or the user clears app data.
     *
     * This is a good place to ensure the device is subscribed to the correct topics based on
     * the current user's status.
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Token: $token")

        // Optional: Upload this token to your backend (e.g., Supabase)
        // sendRegistrationToServer(token)
        CoroutineScope(Dispatchers.IO).launch {
            Log.d("token updating in database","...d.")
            authImpl.updateUserToken(token)
        }
        // Subscribe to relevant topics based on current SharedPreferences state
        subscribeToTopics()
    }

    /**
     * Subscribes the user to relevant FCM topics based on their role and semester
     * stored in SharedPreferences.
     *
     * NOTE: You should also call this method after a user successfully logs in
     * or updates their relevant details (like semester) to ensure immediate
     * subscription changes without waiting for a token refresh.
     * You might want to make this function public or provide another way
     * to trigger it from your UI/ViewModel layer.
     */
    fun subscribeToTopics() {
        // Use applicationContext in Services/BroadcastReceivers
        val prefsManager = SharedPrefsManager(applicationContext)
        val firebaseMessaging = FirebaseMessaging.getInstance()

        // 1. Subscribe ALL users (even logged out) to broadcast and system topics
        //    Adjust this if you only want logged-in users subscribed.
        firebaseMessaging.subscribeToTopic(BROADCAST_TOPIC)
            .addOnCompleteListener { task ->
                val msg = if (task.isSuccessful) "Subscribed to $BROADCAST_TOPIC topic" else "Failed to subscribe to $BROADCAST_TOPIC topic"
                Log.d(TAG, msg)
                if (!task.isSuccessful) {
                    Log.w(TAG, "Subscription failed: ", task.exception)
                }
            }

        firebaseMessaging.subscribeToTopic(SYSTEM_TOPIC)
            .addOnCompleteListener { task ->
                val msg = if (task.isSuccessful) "Subscribed to $SYSTEM_TOPIC topic" else "Failed to subscribe to $SYSTEM_TOPIC topic"
                Log.d(TAG, msg)
                if (!task.isSuccessful) {
                    Log.w(TAG, "Subscription failed: ", task.exception)
                }
            }

        // 2. Conditionally subscribe to semester topic if the user is a logged-in student
        if (prefsManager.isLoggedIn()) {
            val role = prefsManager.getRole()
            val semester = prefsManager.getSem() // Use getSem() as defined in SharedPrefsManager

            Log.d(TAG, "User logged in. Role: $role, Semester: $semester")

            // Check if the role is "Student" (case-insensitive) and semester is not null/empty
            if ("Student".equals(role, ignoreCase = true) && !semester.isNullOrBlank()) {
                val semesterTopic = "$SEMESTER_TOPIC_PREFIX$semester"
                firebaseMessaging.subscribeToTopic(semesterTopic)
                    .addOnCompleteListener { task ->
                        val msg = if (task.isSuccessful) "Subscribed to $semesterTopic topic" else "Failed to subscribe to $semesterTopic topic"
                        Log.d(TAG, msg)
                        if (!task.isSuccessful) {
                            Log.w(TAG, "Subscription failed: ", task.exception)
                        }
                    }
            } else {
                // Optional: Log why student topic wasn't subscribed
                Log.d(TAG, "Not subscribing to semester-specific topic. Role or Semester invalid/missing.")
                // Consider unsubscribing from any *previous* semester topic here if the role/semester changed,
                // although this logic is often better placed in the profile update/logout flow.
                // For example: unsubscribeFromOldSemesterTopicIfNeeded(prefsManager, firebaseMessaging)
            }
        } else {
            Log.d(TAG, "User not logged in. Skipping role-specific subscriptions.")
            // Optional: Ensure unsubscription from any previous student topics if user just logged out.
            // This cleanup is better handled in the actual logout function.
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        Log.d(TAG, "From: ${remoteMessage.from}") // Log the sender (topic or specific token)

        if (remoteMessage.data.isNotEmpty()) {
            Log.d(TAG, "Message data payload: " + remoteMessage.data)
        }

        // Check if message contains a notification payload.
        remoteMessage.notification?.let {
            Log.d(TAG, "Message Notification Title: ${it.title}")
            Log.d(TAG, "Message Notification Body: ${it.body}")

            val title = it.title ?: "New Notification" // Use default if null
            val message = it.body ?: "You have a new message." // Use default if null

            showNotification(title, message)
        }
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "default_channel" // You might want different channels for different types

        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification) // Ensure this drawable exists
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true) // Dismiss notification when tapped
        // .setContentIntent(pendingIntent) // Uncomment to add tap action

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Since Android O (API 26) notification channel is required.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "General Notifications", // User-visible name
                NotificationManager.IMPORTANCE_HIGH // Importance level
            )
            // channel.description = "Channel for general app notifications" // Optional description
            manager.createNotificationChannel(channel)
        }

        // Use a unique ID for each notification to ensure they don't overwrite each other
        val notificationId = System.currentTimeMillis().toInt()
        manager.notify(notificationId, notificationBuilder.build())
    }

    // Optional: Function to send token to your server
    // private fun sendRegistrationToServer(token: String?) {
    //     if (token != null) {
    //         Log.d(TAG, "sendRegistrationTokenToServer($token)")
    //         // Implement logic to send token to your app server (Supabase, etc.)
    //         // This might involve checking if the user is logged in first.
    //     } else {
    //          Log.w(TAG, "Cannot send null token to server")
    //     }
    // }


}