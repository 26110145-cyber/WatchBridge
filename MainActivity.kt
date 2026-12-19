package com.example.watchmapsbridge

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        createTestChannel()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF121212)
                ) {
                    BridgeScreen()
                }
            }
        }
    }

    private fun createTestChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                MapsListenerService.CHANNEL_ID,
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

@Composable
fun BridgeScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(MapsListenerService.PREFS_NAME, Context.MODE_PRIVATE) }

    var isServiceEnabled by remember { mutableStateOf(prefs.getBoolean(MapsListenerService.KEY_ENABLED, true)) }
    var lastMessage by remember { mutableStateOf(prefs.getString(MapsListenerService.KEY_LAST_MSG, "Chưa có dữ liệu dẫn đường") ?: "") }
    var hasNotificationAccess by remember { mutableStateOf(isNotificationServiceEnabled(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "WatchMaps Bridge",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Đẩy chỉ đường Google Maps lên Redmi Watch 5 Active",
            fontSize = 14.sp,
            color = Color(0xFFB0B0B0)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trạng thái quyền đọc thông báo", color = Color.White, fontSize = 15.sp)
                    Text(
                        text = if (hasNotificationAccess) "ĐÃ BẬT" else "CHƯA BẬT",
                        color = if (hasNotificationAccess) Color(0xFF4CAF50) else Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mở cài đặt cấp quyền Notification Access")
                }

                Button(
                    onClick = {
                        hasNotificationAccess = isNotificationServiceEnabled(context)
                        lastMessage = prefs.getString(MapsListenerService.KEY_LAST_MSG, "Chưa có dữ liệu dẫn đường") ?: ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Làm mới trạng thái", color = Color.White)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Bật chuyển tiếp Google Maps", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text("Tự lọc và đẩy sang Mi Fitness", color = Color(0xFFAAAAAA), fontSize = 12.sp)
                }
                Switch(
                    checked = isServiceEnabled,
                    onCheckedChange = {
                        isServiceEnabled = it
                        prefs.edit().putBoolean(MapsListenerService.KEY_ENABLED, it).apply()
                    }
                )
            }
        }

        Button(
            onClick = {
                val sample = "Rẽ phải 200m • Đường Nguyễn Trãi"
                sendTestNotification(context, sample)
                prefs.edit().putString(MapsListenerService.KEY_LAST_MSG, sample).apply()
                lastMessage = sample
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Gửi thử thông báo lên đồng hồ", color = Color.White)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            Text("Dòng dẫn đường gần nhất:", color = Color(0xFFAAAAAA), fontSize = 12.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(lastMessage, color = Color(0xFF80CBC4), fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun isNotificationServiceEnabled(context: Context): Boolean {
    val pkgName = context.packageName
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    if (!TextUtils.isEmpty(flat)) {
        val names = flat.split(":")
        for (name in names) {
            val cn = ComponentName.unflattenFromString(name)
            if (cn != null && TextUtils.equals(pkgName, cn.packageName)) {
                return true
            }
        }
    }
    return false
}

private fun sendTestNotification(context: Context, message: String) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notification = NotificationCompat.Builder(context, MapsListenerService.CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_map)
        .setContentTitle("Chỉ đường")
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setOnlyAlertOnce(false)
        .setAutoCancel(true)
        .build()
    manager.notify(MapsListenerService.NOTIFICATION_ID, notification)
}
