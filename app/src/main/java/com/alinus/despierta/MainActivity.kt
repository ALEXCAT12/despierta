// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.alinus.despierta.ui.DespiertaTheme
import com.alinus.despierta.ui.MainScreen
import com.alinus.despierta.ui.NeonBackdrop

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DespiertaTheme {
                Box(Modifier.fillMaxSize()) {
                    NeonBackdrop()
                    MainScreen()
                }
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
