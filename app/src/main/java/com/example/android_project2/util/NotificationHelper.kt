package com.example.android_project2.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.android_project2.R
import com.example.android_project2.data.model.CampusItem
import com.example.android_project2.data.model.CampusNotification
import com.example.android_project2.data.model.ItemType
import com.example.android_project2.data.repository.CampusRepository
import com.example.android_project2.ui.ItemDetailActivity
import java.util.UUID

object NotificationHelper {

    private const val CHANNEL_ID = "campus_broadcasts_channel"
    private const val CHANNEL_NAME = "Campus Lost & Found Broadcasts"
    private const val CHANNEL_DESC = "Instant campus alerts sent to all students when items are found or lost"

    fun initChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun broadcastNewItem(context: Context, item: CampusItem) {
        initChannel(context)

        val isFound = item.type == ItemType.FOUND
        val alertTitle = if (isFound) "🔔 New Found Item Alert!" else "📢 New Lost Item Alert!"
        val alertMessage = if (isFound) {
            "\"${item.title}\" was found at ${item.campusLocation}. Tap to verify ownership and collect."
        } else {
            "\"${item.title}\" was reported lost at ${item.campusLocation}. Help return it if you find it."
        }

        // 1. Save to in-app Campus Broadcast Inbox
        val notification = CampusNotification(
            id = UUID.randomUUID().toString(),
            title = alertTitle,
            message = alertMessage,
            itemId = item.id,
            itemTitle = item.title,
            itemLocation = item.campusLocation,
            type = item.type,
            timestamp = System.currentTimeMillis(),
            isRead = false
        )
        CampusRepository.addNotification(notification)

        // 2. Dispatch Android System Notification if permission granted
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (hasPermission) {
            val intent = Intent(context, ItemDetailActivity::class.java).apply {
                putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.id)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                item.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(alertTitle)
                .setContentText(alertMessage)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alertMessage))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setDefaults(NotificationCompat.DEFAULT_ALL)

            try {
                val notificationManager = NotificationManagerCompat.from(context)
                notificationManager.notify(item.id.hashCode(), builder.build())
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }
}
