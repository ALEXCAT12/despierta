// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

/**
 * Puente invisible: se abre desde el botón "Salir" de la ventana de bloqueo.
 * Al ser una actividad en primer plano puede mandar al escritorio sin que
 * Android bloquee el inicio desde segundo plano.
 */
class ExitActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(home) }
        finish()
    }
}
