package com.example.watchmapsbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import java.util.Locale

class MapsListenerService : NotificationListenerService() {

    @Volatile
    private var lastInstructionKey = ""
    @Volatile
    private var lastAlertZone = Int.MAX_VALUE
    @Volatile
    private var lastSentTime = 0L

    private data class Direction(val arrow: String, val label: String)

    companion object {
        const val CHANNEL_ID = "maps_bridge_channel"
        const val NOTIFICATION_ID = 1001
        const val PREFS_NAME = "watch_maps_prefs"
        const val KEY_ENABLED = "enabled"
        const val KEY_LAST_MSG = "last_msg"

        private const val MIN_MANEUVER_INTERVAL_MS = 1500L
        private const val MIN_ZONE_INTERVAL_MS = 2500L
        private const val ZONE_FAR = 1000
        private const val ZONE_500 = 500
        private const val ZONE_200 = 200
        private const val ZONE_50 = 50
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName != "com.google.android.apps.maps") return

        // Bỏ qua thông báo gom nhóm (group summary)
        if (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, true)) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim() ?: ""

        if (title.isEmpty() && text.isEmpty() && bigText.isEmpty()) return

        val bodySource = if (bigText.length > text.length) bigText else text
        val textIsEtaOnly = bodySource.lowercase(Locale.ROOT).let {
            (it.contains("phút") || it.contains("giờ") || it.contains("min") || it.contains("hr")) &&
                !it.contains("rẽ") && !it.contains("vào") && !it.contains("turn")
        }

        val combinedForMatch = if (textIsEtaOnly) title else "$title $bodySource"
        val direction = matchDirection(combinedForMatch)

        val distanceMeters = parseDistanceMeters(title)
            ?: if (!textIsEtaOnly) parseDistanceMeters(bodySource) else null
        val currentZone = getDistanceZone(distanceMeters)

        val rawBody = when {
            textIsEtaOnly && title.isNotEmpty() -> title
            bodySource.isNotEmpty() -> bodySource
            else -> title
        }
        val cleanBody = rawBody
            .replace(
                Regex(
                    """^(rẽ\s+(ngoặt\s+|gắt\s+)?(sang\s+)?(phải|trái)|chếch\s+(sang\s+)?(phải|trái)|đi\s+thẳng|tiếp\s+tục(\s+đi\s+thẳng)?)\s*(vào|theo|trên|lên|xuống|về phía|sang)?\s*""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .trim()
            .ifEmpty { rawBody }

        val instructionKey = "${direction.label}|${normalizeForCompare(rawBody)}"
        val now = System.currentTimeMillis()
        val isNewInstruction = instructionKey != lastInstructionKey
        val enteredCloserZone = !isNewInstruction &&
            distanceMeters != null &&
            currentZone < lastAlertZone

        val shouldSend = when {
            isNewInstruction && (now - lastSentTime) >= MIN_MANEUVER_INTERVAL_MS -> true
            enteredCloserZone && (now - lastSentTime) >= MIN_ZONE_INTERVAL_MS -> true
            else -> false
        }

        if (!shouldSend) return

        lastInstructionKey = instructionKey
        lastAlertZone = currentZone
        lastSentTime = now

        val watchTitle = if (distanceMeters != null) {
            "${direction.arrow} ${direction.label} • ${formatDistance(distanceMeters)}"
        } else {
            "${direction.arrow} ${direction.label}"
        }

        prefs.edit().putString(KEY_LAST_MSG, "$watchTitle\n$cleanBody").apply()
        sendToWatch(watchTitle, cleanBody)
    }

    private fun matchDirection(text: String): Direction {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            containsAny(lower, "quay đầu", "quay dau", "u-turn", "uturn") ->
                Direction("↺", "QUAY ĐẦU")
            containsAny(lower, "vòng xuyến", "vong xuyen", "bùng binh", "bung binh", "roundabout", "lối ra") ->
                Direction("↻", "VÒNG XUYẾN")
            containsAny(lower, "điểm đến", "đã đến", "tới nơi", "arrived", "destination") ->
                Direction("◎", "ĐẾN NƠI")
            containsAny(lower, "chếch sang phải", "chếch phải", "nhánh phải", "giữ bên phải", "slight right", "keep right") ->
                Direction("↗", "CHẾCH PHẢI")
            containsAny(lower, "chếch sang trái", "chếch trái", "nhánh trái", "giữ bên trái", "slight left", "keep left") ->
                Direction("↖", "CHẾCH TRÁI")
            containsAny(lower, "rẽ phải", "rẽ ngoặt sang phải", "rẽ gắt phải", "ngoặt phải", "sang phải", "về phía phải", "turn right") ||
                Regex("""\bright\b""").containsMatchIn(lower) ->
                Direction("↱", "RẼ PHẢI")
            containsAny(lower, "rẽ trái", "rẽ ngoặt sang trái", "rẽ gắt trái", "ngoặt trái", "sang trái", "về phía trái", "turn left") ||
                Regex("""\bleft\b""").containsMatchIn(lower) ->
                Direction("↰", "RẼ TRÁI")
            containsAny(lower, "đi thẳng", "tiếp tục", "straight", "continue", "head") ->
                Direction("↑", "ĐI THẲNG")
            else ->
                Direction("↑", "CHỈ ĐƯỜNG")
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun parseDistanceMeters(text: String): Int? {
        val match = Regex("""(\d+(?:[.,]\d+)?)\s*(km|m)\b""", RegexOption.IGNORE_CASE).find(text)
            ?: return null
        val rawNumber = match.groupValues[1]
        val unit = match.groupValues[2].lowercase(Locale.ROOT)
        return if (unit == "km") {
            val value = rawNumber.replace(',', '.').toDoubleOrNull() ?: return null
            (value * 1000).toInt()
        } else {
            val normalized = if (Regex("""^\d+[.,]\d{3}$""").matches(rawNumber)) {
                rawNumber.replace(".", "").replace(",", "")
            } else {
                rawNumber.replace(',', '.')
            }
            normalized.toDoubleOrNull()?.toInt()
        }
    }

    private fun getDistanceZone(meters: Int?): Int {
        return when {
            meters == null -> Int.MAX_VALUE
            meters <= 60 -> ZONE_50
            meters <= 220 -> ZONE_200
            meters <= 550 -> ZONE_500
            else -> ZONE_FAR
        }
    }

    private fun formatDistance(meters: Int): String {
        return if (meters >= 1000) {
            if (meters % 1000 == 0) "${meters / 1000}km"
            else String.format(Locale.US, "%.1fkm", meters / 1000.0)
        } else {
            "${meters}m"
        }
    }

    private fun normalizeForCompare(text: String): String {
        return text.lowercase(Locale.ROOT)
            .replace(Regex("""\d+(?:[.,]\d+)?\s*(km|m)\b"""), "")
            .replace(Regex("""[^\p{L}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun sendToWatch(title: String, body: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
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
