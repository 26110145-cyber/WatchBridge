package com.example.watchmapsbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class MapsListenerService : NotificationListenerService() {

    private var lastSentText = ""
    private var lastSentTime = 0L

    companion object {
        const val CHANNEL_ID = "maps_bridge_channel"
        const val NOTIFICATION_ID = 1001
        const val PREFS_NAME = "watch_maps_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_LAST_MSG = "last_msg"
        private const val MIN_INTERVAL_MS = 4000L // Chống rung liên tục mỗi giây
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName != "com.google.android.apps.maps") return

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, true)) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim() ?: ""

        if (title.isEmpty() && text.isEmpty()) return

        val cleanMessage = listOf(title, text)
            .filter { it.isNotEmpty() }
            .joinToString(" • ")

        val now = System.currentTimeMillis()
        if (cleanMessage == lastSentText || (now - lastSentTime) < MIN_INTERVAL_MS) {
            return
        }

        lastSentText = cleanMessage
        lastSentTime = now

        prefs.edit().putString(KEY_LAST_MSG, cleanMessage).apply()
        sendToWatch(cleanMessage)
    }

    private fun sendToWatch(message: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle("Chỉ đường")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Maps Bridge",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Đẩy chỉ đường gọn nhẹ lên Redmi Watch 5 Active"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
