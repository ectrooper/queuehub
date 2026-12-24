package com.ljcf.queuehub.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.ljcf.queuehub.MainActivity
import com.ljcf.queuehub.R
import com.ljcf.queuehub.data.ThemePark

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "queue_hub_alerts"
        const val ANNOUNCEMENTS_CHANNEL_ID = "queue_hub_announcements"
        const val ANNOUNCEMENT_NOTIFICATION_TAG = "queue_hub_announcement"

        const val EXTRA_ACTION = "action"
        const val EXTRA_PARK_ID = "park_id"
        const val EXTRA_OPEN_TAB = "open_tab"
        const val EXTRA_URL = "url"
        const val ACTION_OPEN_STORE = "open_store"
        const val ACTION_OPEN_PARK = "open_park"
        const val ACTION_OPEN_URL = "open_url"
    }

    fun canPostNotifications(): Boolean {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val hasRuntimePermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        return notificationsEnabled && hasRuntimePermission
    }

    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val soundUri = "android.resource://${context.packageName}/${R.raw.qhnotif}".toUri()
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val rideAlertsChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                setSound(soundUri, audioAttributes)
                enableLights(true)
                lightColor = context.getColor(R.color.widget_gold)
                enableVibration(true)
            }

            val announcementsChannel = NotificationChannel(
                ANNOUNCEMENTS_CHANNEL_ID,
                context.getString(R.string.notification_announcements_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_announcements_channel_description)
                setSound(soundUri, audioAttributes)
                enableLights(true)
                lightColor = context.getColor(R.color.widget_gold)
                enableVibration(true)
            }

            manager.createNotificationChannels(listOf(rideAlertsChannel, announcementsChannel))
        }
    }

    fun sendRideNotification(parkId: String, rideName: String, message: String, notificationId: Int) {
        if (!canPostNotifications()) return
        createNotificationChannels()

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_PARK_ID, parkId)
            putExtra("target_ride_name", rideName)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val mapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(EXTRA_PARK_ID, parkId)
            putExtra(EXTRA_OPEN_TAB, "map")
            putExtra("target_ride_name", rideName)
        }

        val mapPendingIntent = PendingIntent.getActivity(
            context,
            notificationId + 10000,
            mapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val park = ThemePark.entries.find { it.id == parkId }
        val parkName = park?.displayName ?: context.getString(R.string.notification_default_park_name)

        // Cargar el logo oficial del parque como icono grande (largeIcon)
        val parkLogoBitmap = park?.logoRes?.let { logoRes ->
            try {
                BitmapFactory.decodeResource(context.resources, logoRes)
            } catch (_: Exception) {
                null
            }
        }

        // Estilo Enriquecido: Color dorado acento (widget_gold), BigTextStyle, logo del parque, SubText y Acción
        val accentColor = context.getColor(R.color.widget_gold)

        val bigTextStyle = NotificationCompat.BigTextStyle()
            .setBigContentTitle(rideName)
            .bigText(message)
            .setSummaryText(parkName)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accentColor)
            .setSubText(parkName)
            .setContentTitle(rideName)
            .setContentText(message)
            .setStyle(bigTextStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.notification_action_view_map),
                mapPendingIntent,
            )
            .setSound("android.resource://${context.packageName}/${R.raw.qhnotif}".toUri())

        if (parkLogoBitmap != null) {
            builder.setLargeIcon(parkLogoBitmap)
        }

        val notification = builder.build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    fun sendAnnouncementNotification(
        title: String,
        body: String,
        notificationId: Int,
        action: String? = null,
        parkId: String? = null,
        openTab: String? = null,
        url: String? = null,
    ) {
        if (!canPostNotifications()) return
        if (title.isBlank() && body.isBlank()) return
        createNotificationChannels()

        val resolvedTitle = title.ifBlank { context.getString(R.string.notification_default_park_name) }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!action.isNullOrBlank()) putExtra(EXTRA_ACTION, action)
            if (!parkId.isNullOrBlank()) putExtra(EXTRA_PARK_ID, parkId)
            if (!openTab.isNullOrBlank()) putExtra(EXTRA_OPEN_TAB, openTab)
            if (!url.isNullOrBlank()) putExtra(EXTRA_URL, url)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val accentColor = context.getColor(R.color.widget_gold)
        val appLabel = context.getString(R.string.notification_default_park_name)

        val bigTextStyle = NotificationCompat.BigTextStyle()
            .setBigContentTitle(resolvedTitle)
            .bigText(body)
            .setSummaryText(appLabel)

        val builder = NotificationCompat.Builder(context, ANNOUNCEMENTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accentColor)
            .setSubText(appLabel)
            .setContentTitle(resolvedTitle)
            .setContentText(body)
            .setStyle(bigTextStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSound("android.resource://${context.packageName}/${R.raw.qhnotif}".toUri())

        if (action == ACTION_OPEN_STORE) {
            builder.addAction(
                R.drawable.ic_notification,
                context.getString(R.string.notification_action_update),
                pendingIntent,
            )
        } else if (action == ACTION_OPEN_URL && !url.isNullOrBlank()) {
            builder.addAction(
                R.drawable.ic_notification,
                context.getString(R.string.notification_action_open),
                pendingIntent,
            )
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ANNOUNCEMENT_NOTIFICATION_TAG, notificationId, builder.build())
    }
}
