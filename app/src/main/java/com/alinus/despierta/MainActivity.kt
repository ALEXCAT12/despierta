package com.alinus.despierta

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.alinus.despierta.ui.DespiertaTheme
import com.alinus.despierta.ui.MainScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DespiertaTheme {
                MainScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (SettingsStore(this).enabled) {
            runCatching { LockForegroundService.start(this) }
        }
    }
}
