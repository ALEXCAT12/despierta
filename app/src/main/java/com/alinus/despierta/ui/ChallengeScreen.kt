// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alinus.despierta.MathGenerator
import com.alinus.despierta.ScheduleLogic
import com.alinus.despierta.R
import com.alinus.despierta.SettingsStore
import java.util.Calendar

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChallengeScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }

    val problems = remember { MathGenerator.generateList(store.difficultyEnum, store.problemCount) }
    var index by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var unlockAt by remember { mutableStateOf(0L) }

    fun check() {
        val value = answer.trim().toIntOrNull()
        error = value != problems[index].answer
        answer = ""
        if (!error) {
            if (index == problems.lastIndex) {
                unlockAt = ScheduleLogic.endOfWindowMillis(Calendar.getInstance(), store.window)
                store.unlockedUntil = unlockAt
                done = true
            } else {
                index++
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = NeonWhite,
        topBar = {
            TopAppBar(
                title = { Text("Reto para desbloquear") },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0x22081414),
                    titleContentColor = NeonWhite
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (done) {
                Icon(
                    painter = painterResource(R.drawable.ic_edge_check),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "¡Bien hecho!",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        shadow = Shadow(NeonGreen, blurRadius = 18f)
                    ),
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Apps desbloqueadas hasta las ${ScheduleLogic.formatMillis(unlockAt)}",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = onFinished,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = DeepBackground
                    )
                ) {
                    Text("Entendido")
                }
            } else {
                Text(
                    "Resuelve ${problems.size} problemas para usar las apps antes de la hora",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                LinearProgressIndicator(
                    progress = { (index + 1).toFloat() / problems.size },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("Problema ${index + 1} de ${problems.size}")

                Spacer(Modifier.height(32.dp))
                Text(
                    problems[index].text,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(24.dp))
                OutlinedTextField(
                    value = answer,
                    onValueChange = { if (it.length <= 7) answer = it },
                    label = { Text("Tu respuesta") },
                    isError = error,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { check() }),
                    supportingText = {
                        if (error) Text("Incorrecto, inténtalo de nuevo") else Text("Escribe solo el número")
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { check() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonPurple,
                        contentColor = Color.White
                    )
                ) {
                    Text("Comprobar")
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "No puedes cerrar esta pantalla hasta terminar el reto.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
