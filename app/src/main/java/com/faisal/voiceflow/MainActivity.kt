package com.faisal.voiceflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(darkColorScheme(primary = Color(0xFF39FF14), background = Color.Black, surface = Color.Black)) {
                var lang by remember { mutableStateOf("bn-BD") }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("VOICE FLOW AI", style = MaterialTheme.typography.headlineMedium)
                        Action("১. মাইক ও নোটিফিকেশন অনুমতি") {
                            val list = mutableListOf(Manifest.permission.RECORD_AUDIO)
                            if (Build.VERSION.SDK_INT >= 33) list += Manifest.permission.POST_NOTIFICATIONS
                            requestPermissions(list.toTypedArray(), 1)
                        }
                        Action("২. অন্য অ্যাপের উপরে দেখানো") {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        }
                        Text("Accessibility চালু করলে অ্যাপটি ফোকাস করা লেখার ঘর পড়ে ও সেখানে আপনার বলা কথা বসায়।")
                        Action("৩. Accessibility সেটিংস") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        Action("অনুমতি আটকে গেলে: App info") {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                        }
                        listOf("bn-BD" to "বাংলা", "en-US" to "English (US)", "en-GB" to "English (UK)", "hi-IN" to "हिन्दी")
                            .forEach { (code, name) ->
                                FilterChip(selected = lang == code, onClick = { lang = code }, label = { Text(name) })
                            }
                        Action("Start / ভাষা প্রয়োগ") { start(lang) }
                        Action("Stop") { stopService(Intent(this@MainActivity, BubbleService::class.java)) }
                    }
                }
            }
        }
    }

    private fun start(lang: String) {
        val mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!mic || !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "আগে ১ ও ২ নম্বর অনুমতি দিন", Toast.LENGTH_SHORT).show()
            return
        }
        startForegroundService(Intent(this, BubbleService::class.java).putExtra("lang", lang))
    }
}

@Composable
private fun Action(label: String, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth()) { Text(label) }
