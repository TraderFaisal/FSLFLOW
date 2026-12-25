package com.faisal.voiceflow

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF080B10)
private val Panel = Color(0xFF111923)
private val Neon = Color(0xFF53F28B)
private val Muted = Color(0xFF91A0AE)

class MainActivity : ComponentActivity() {
    private var refreshPermissions by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        refreshPermissions++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Neon, onPrimary = Color(0xFF06130B),
                    background = Bg, surface = Panel, onSurface = Color.White
                )
            ) {
                var language by remember { mutableStateOf("bn-BD") }
                var running by remember { mutableStateOf(false) }
                val micGranted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                val overlayGranted = Settings.canDrawOverlays(this)
                val accessibilityEnabled = InsertService.isEnabled(this)
                val notificationGranted = Build.VERSION.SDK_INT < 33 ||
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                refreshPermissions

                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(0xFF101B20), Bg, Color(0xFF07090D)))
                    )
                ) {
                    Column(
                        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(44.dp).background(Neon.copy(alpha = .12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Text("F", color = Neon, fontSize = 24.sp, fontWeight = FontWeight.Black) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("FSL FLOW", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                Text("VOICE DICTATION • ANY APP", fontSize = 10.sp, color = Muted, letterSpacing = 1.5.sp)
                            }
                            Surface(color = Neon.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
                                Text("v0.2.0", color = Neon, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), fontSize = 11.sp)
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Panel),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("SPEECH ENGINE", color = Neon, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                                Text("Your voice.\nInstantly typed.", color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                                Text("Tap the floating mic, speak naturally, and insert the recognized text into the focused input field.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusDot(running)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (running) "FLOATING MIC ACTIVE" else "READY TO START", color = if (running) Neon else Muted, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text("SETUP CHECKLIST", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        PermissionCard("01", "Microphone access", "Required to convert your speech into text.", micGranted) {
                            val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
                            if (Build.VERSION.SDK_INT >= 33 && !notificationGranted) permissions += Manifest.permission.POST_NOTIFICATIONS
                            requestPermissions(permissions.toTypedArray(), 101)
                        }
                        PermissionCard("02", "Display over other apps", "Allows the floating microphone to stay above other apps.", overlayGranted) {
                            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                        }
                        PermissionCard("03", "Accessibility text insertion", "Inserts dictated text into the currently focused text field. It does not press Send.", accessibilityEnabled) {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }

                        Text("RECOGNITION LANGUAGE", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("bn-BD" to "বাংলা", "en-US" to "English", "hi-IN" to "हिन्दी").forEach { (code, label) ->
                                FilterChip(
                                    selected = language == code,
                                    onClick = { language = code },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Neon.copy(alpha = .18f),
                                        selectedLabelColor = Neon
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (!micGranted) {
                                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
                                } else if (!overlayGranted) {
                                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                } else if (!accessibilityEnabled) {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                } else {
                                    startForegroundService(Intent(this@MainActivity, BubbleService::class.java).putExtra("lang", language))
                                    running = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Neon, contentColor = Color(0xFF07140B))
                        ) {
                            Text("START FLOATING MICROPHONE", fontWeight = FontWeight.ExtraBold, letterSpacing = .5.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                stopService(Intent(this@MainActivity, BubbleService::class.java))
                                running = false
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) { Text("STOP SERVICE") }

                        Text(
                            "Privacy: speech is handled by the Android speech recognition provider configured on your device. Accessibility is used for text insertion only.",
                            color = Muted, fontSize = 11.sp, lineHeight = 16.sp,
                            modifier = Modifier.padding(bottom = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusDot(active: Boolean) {
    Box(Modifier.size(8.dp).background(if (active) Neon else Muted, CircleShape))
}

@Composable
private fun PermissionCard(number: String, title: String, detail: String, granted: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(number, color = Neon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(detail, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
            Spacer(Modifier.width(8.dp))
            Surface(color = if (granted) Neon.copy(alpha = .14f) else Color(0xFF29313A), shape = RoundedCornerShape(50)) {
                Text(if (granted) "READY" else "SET UP", color = if (granted) Neon else Muted,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
