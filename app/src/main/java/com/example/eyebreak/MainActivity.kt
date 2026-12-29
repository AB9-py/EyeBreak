package com.example.eyebreak

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var allowed by mutableStateOf(false)
    private var help by mutableStateOf(false)

    private var notifications by mutableStateOf(false)
    private val requestNotifications = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { notifications = it }

    private fun start(quick: Boolean) {
        allowed = Settings.canDrawOverlays(this)
        if (!allowed) return
        Preview.finish("")
        try {
            startForegroundService(Intent(this, ReminderService::class.java).putExtra("quick", quick))
        } catch (e: RuntimeException) {
            ReminderService.error = "Android blocked startup. Try again with this screen open."
        }
    }

    override fun onResume() {
        super.onResume()
        allowed = Settings.canDrawOverlays(this)
        notifications = getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()
        if (!allowed) {
            Preview.finish("")
            if (ReminderService.running) stopService(Intent(this, ReminderService::class.java))
        }
    }

    private fun settings() {
        help = runCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }.recoverCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }.isFailure
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Insights.load(this)
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF91E5CD),
                onPrimary = Color(0xFF00382F), surfaceVariant = Color(0xFF233832))
            else lightColorScheme(primary = Color(0xFF006957), background = Color(0xFFF7FAF7),
                surfaceVariant = Color(0xFFE1F1EA))
            MaterialTheme(colorScheme = colors) {
                Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
                    var insights by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    if (insights) Insights.Screen { insights = false }
                    else Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
                        .padding(24.dp), verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(painterResource(R.drawable.eye), null, Modifier.size(56.dp), tint = colors.primary)
                            Text("20•20•20", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                            Text("A little distance goes a long way.", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(12.dp))
                            Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceVariant) {
                                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    val running = ReminderService.running
                                    Text(when {
                                        !allowed -> "Permission needed"
                                        running && ReminderService.quick -> "10-second test active"
                                        running -> "Reminders active"
                                        else -> "Reminders off"
                                    }, style = MaterialTheme.typography.titleLarge)
                                    Text(when {
                                        !allowed -> "Allow display over other apps so reminders can appear while you use your phone. Select 20•20•20 in Settings, allow access, then return here."
                                        running && ReminderService.quick -> "A reminder appears every 10 seconds until you stop this test."
                                        else -> "Every 20 minutes of unlocked screen time, look 6 metres away for 20 seconds."
                                    })
                                    if (running) {
                                        val due = ReminderService.due
                                        if (due == null) Text("Waiting for unlock")
                                        else {
                                            val seconds by produceState(0L, due) {
                                                while (true) {
                                                    value = ((due - android.os.SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0)
                                                    kotlinx.coroutines.delay(1000)
                                                }
                                            }
                                            Text("Next reminder in %02d:%02d".format(seconds / 60, seconds % 60),
                                                style = MaterialTheme.typography.titleMedium, color = colors.primary)
                                        }
                                        for (note in listOf(ReminderService.status, ReminderService.lastAttempt)) {
                                            if (note.isNotEmpty()) Text(note, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (help && !allowed) Text("Open Settings → Apps → Special app access → Display over other apps.")
                                    if (ReminderService.error.isNotEmpty()) Text(ReminderService.error)
                                    if (!running && Preview.message.isNotEmpty() && allowed)
                                        Text(Preview.message, color = colors.primary)
                                    Button(onClick = {
                                        when {
                                            running -> stopService(Intent(this@MainActivity, ReminderService::class.java))
                                            !allowed -> settings()
                                            else -> start(false)
                                        }
                                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                                        Text(when {
                                            running -> "Stop reminders"
                                            !allowed -> "Grant permission"
                                            else -> "Enable reminders"
                                        })
                                    }
                                    if (allowed && !running) {
                                        OutlinedButton(onClick = {
                                            if (Preview.busy) Preview.finish("") else Preview.schedule(this@MainActivity)
                                        }, modifier = Modifier.fillMaxWidth()) {
                                            Text(if (Preview.busy) "Cancel preview" else "Preview in 10 seconds")
                                        }
                                        if (BuildConfig.DEBUG) TextButton(onClick = { start(true) }) {
                                            Text("Test every 10 seconds")
                                        }
                                    }
                                }
                            }
                            Text("Lock your phone for 20 seconds to restart the interval. Shorter locks pause it.", style = MaterialTheme.typography.bodyMedium)
                            if (allowed) {
                                Text(if (notifications) "A quiet notification lets you stop reminders at any time."
                                    else "Notifications are off. Reminders still work. Stop them here or allow notifications for a Stop button.",
                                    style = MaterialTheme.typography.bodySmall)
                                if (!notifications) TextButton(onClick = {
                                    if (android.os.Build.VERSION.SDK_INT >= 33)
                                        requestNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                                }) { Text("Allow notifications") }
                            }
                            Text("Works offline. No screen reading or touch tracking.", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { insights = true }) { Text("Insights") }
                            if (allowed) TextButton(onClick = ::settings) { Text("Manage display access") }
                        }
                    }
                }
            }
        }
    }
}
