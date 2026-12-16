package com.mochi.pet

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        setContent {
            MaterialTheme {
                key(tick) {
                    var showChat by remember { mutableStateOf(false) }
                    if (showChat) {
                        ChatScreen(onBack = { showChat = false })
                    } else {
                        val prefs = getSharedPreferences("mochi", MODE_PRIVATE)
                        val allowed = Settings.canDrawOverlays(this)
                        Column(
                            Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🐱 Mochi AI Pet", fontSize = 28.sp)
                            Text("Tap: chhedo • Double tap: khelo • Long press: pyaar • Drag: ghumao")
                            Text("Taps ${prefs.getInt("taps", 0)} | Pets ${prefs.getInt("pets", 0)} | Plays ${prefs.getInt("plays", 0)}")
                            if (!allowed) Button(onClick = {
                                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                            }) { Text("1. Overlay permission do") }
                            Button(enabled = allowed, onClick = {
                                startForegroundService(Intent(this@MainActivity, OverlayService::class.java))
                            }) { Text("Mochi ko bulao") }
                            OutlinedButton(onClick = {
                                stopService(Intent(this@MainActivity, OverlayService::class.java))
                            }) { Text("Mochi ko sulao (stop)") }
                            OutlinedButton(onClick = { showChat = true }) { Text("Mochi se baat karo") }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        tick++
    }
}
