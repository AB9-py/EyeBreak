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

    override fun onResume() {
        super.onResume()
        allowed = Settings.canDrawOverlays(this)
        if (!allowed) Preview.finish("Display access is off.")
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
        enableEdgeToEdge()
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF91E5CD),
                onPrimary = Color(0xFF00382F), surfaceVariant = Color(0xFF233832))
            else lightColorScheme(primary = Color(0xFF006957), background = Color(0xFFF7FAF7),
                surfaceVariant = Color(0xFFE1F1EA))
            MaterialTheme(colorScheme = colors) {
                Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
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
                                    Text(if (allowed) "Ready to preview" else "Permission needed",
                                        style = MaterialTheme.typography.titleLarge)
                                    Text(if (allowed) "Start the preview, then switch apps. The reminder will appear for four seconds. Try scrolling through it."
                                        else "Allow display over other apps so the reminder can appear while you use your phone. Select 20•20•20 in Settings, allow access, then return here.")
                                    if (help && !allowed) Text("Open Settings → Apps → Special app access → Display over other apps.")
                                    if (Preview.message.isNotEmpty() && allowed) Text(Preview.message, color = colors.primary)
                                    Button(onClick = {
                                        when {
                                            Preview.busy -> Preview.finish("Preview cancelled.")
                                            !allowed -> settings()
                                            else -> Preview.schedule(this@MainActivity)
                                        }
                                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                                        Text(when {
                                            Preview.busy -> "Cancel preview"
                                            !allowed -> "Grant permission"
                                            else -> "Preview in 10 seconds"
                                        })
                                    }
                                }
                            }
                            Text("Every 20 minutes, look 6 metres away for 20 seconds. This build only previews the reminder.", style = MaterialTheme.typography.bodyMedium)
                            Text("Works offline. No screen reading or touch tracking.", style = MaterialTheme.typography.bodySmall)
                            if (allowed) TextButton(onClick = ::settings) { Text("Manage display access") }
                        }
                    }
                }
            }
        }
    }
}
