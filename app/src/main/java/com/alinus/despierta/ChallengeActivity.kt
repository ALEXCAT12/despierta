// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.alinus.despierta.ui.ChallengeScreen
import com.alinus.despierta.ui.DespiertaTheme
import com.alinus.despierta.ui.NeonBackdrop

class ChallengeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // No se puede salir con el botón atrás mientras no esté resuelto.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        setContent {
            DespiertaTheme {
                Box(Modifier.fillMaxSize()) {
                    NeonBackdrop()
                    ChallengeScreen(onFinished = { finish() })
                }
            }
        }
    }
}
