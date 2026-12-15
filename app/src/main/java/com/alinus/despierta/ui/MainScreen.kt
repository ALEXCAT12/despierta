// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alinus.despierta.ChallengeActivity
import com.alinus.despierta.Difficulty
import com.alinus.despierta.R
import com.alinus.despierta.LockForegroundService
import com.alinus.despierta.Permissions
import com.alinus.despierta.ScheduleLogic
import com.alinus.despierta.SettingsStore

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var showPicker by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }

    var enabled by remember { mutableStateOf(store.enabled) }
    var startText by remember { mutableStateOf(ScheduleLogic.format(store.startHour, store.startMinute)) }
    var endText by remember { mutableStateOf(ScheduleLogic.format(store.endHour, store.endMinute)) }
    var selectedPackages by remember { mutableStateOf(store.blockedPackages) }
    var difficultyName by remember { mutableStateOf(store.difficulty) }
    var problemCount by remember { mutableIntStateOf(store.problemCount) }
    var blocksToday by remember { mutableIntStateOf(store.blocksToday()) }
    var unlockUntil by remember { mutableStateOf(store.unlockedUntil) }
    var monitorMode by remember { mutableStateOf(store.monitorMode) }

    var accessibilityOk by remember { mutableStateOf(Permissions.isAccessibilityEnabled(context)) }
    var usageAccessOk by remember { mutableStateOf(Permissions.hasUsageStatsPermission(context)) }
    var overlayOk by remember { mutableStateOf(Permissions.canDrawOverlays(context)) }
    var notificationsOk by remember { mutableStateOf(Permissions.hasNotificationPermission(context)) }
    var batteryOk by remember { mutableStateOf(Permissions.isIgnoringBatteryOptimizations(context)) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val requestNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notificationsOk = Permissions.hasNotificationPermission(context) }

    fun refresh() {
        enabled = store.enabled
        startText = ScheduleLogic.format(store.startHour, store.startMinute)
        endText = ScheduleLogic.format(store.endHour, store.endMinute)
        selectedPackages = store.blockedPackages
        difficultyName = store.difficulty
        problemCount = store.problemCount
        blocksToday = store.blocksToday()
        unlockUntil = store.unlockedUntil
        monitorMode = store.monitorMode
        accessibilityOk = Permissions.isAccessibilityEnabled(context)
        usageAccessOk = Permissions.hasUsageStatsPermission(context)
        overlayOk = Permissions.canDrawOverlays(context)
        notificationsOk = Permissions.hasNotificationPermission(context)
        batteryOk = Permissions.isIgnoringBatteryOptimizations(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showPicker) {
        AppPickerScreen(store = store, onBack = { showPicker = false; refresh() })
        return
    }

    if (showDiagnostics) {
        DiagnosticsScreen(onBack = { showDiagnostics = false; refresh() })
        return
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = NeonWhite,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edge_alarm),
                            contentDescription = null,
                            tint = NeonPurple,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Despierta",
                            style = MaterialTheme.typography.titleLarge.copy(
                                shadow = Shadow(NeonPurple, blurRadius = 14f)
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0x22081414),
                    titleContentColor = NeonWhite
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard("Permisos") {
                if (monitorMode == SettingsStore.MODE_USAGE) {
                    PermissionRow(
                        label = "Acceso a datos de uso (necesario)",
                        ok = usageAccessOk,
                        optional = false,
                        iconRes = R.drawable.ic_edge_gear
                    ) {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                } else {
                    PermissionRow(
                        label = "Accesibilidad (necesario)",
                        ok = accessibilityOk,
                        optional = false,
                        iconRes = R.drawable.ic_edge_gear
                    ) {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                PermissionRow(
                    label = "Mostrar sobre otras apps (necesario)",
                    ok = overlayOk,
                    optional = false,
                    iconRes = R.drawable.ic_edge_eye
                ) {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    PermissionRow(
                        label = "Notificaciones",
                        ok = notificationsOk,
                        optional = false,
                        iconRes = R.drawable.ic_edge_bell
                    ) {
                        requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                PermissionRow(
                    label = "Sin optimización de batería (recomendado)",
                    ok = batteryOk,
                    optional = true,
                    iconRes = R.drawable.ic_edge_battery
                ) {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showDiagnostics = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonWhite),
                    border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.8f))
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edge_sliders),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir diagnóstico")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x2AB026FF), contentColor = NeonWhite),
                border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.8f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bloqueo por horario", style = MaterialTheme.typography.titleMedium)
                        Text("De $startText a $endText", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = enabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeonPurple,
                            checkedTrackColor = Color(0x66FFFFFF),
                            uncheckedThumbColor = Color(0xFFB9B2C7),
                            uncheckedTrackColor = Color(0x33FFFFFF)
                        ),
                        onCheckedChange = { value ->
                            enabled = value
                            store.enabled = value
                            if (value) {
                                runCatching { LockForegroundService.start(context) }
                            } else {
                                LockForegroundService.stop(context)
                                store.clearUnlock()
                                refresh()
                            }
                        }
                    )
                }
            }

            SectionCard("Horario") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showStartPicker = true }, modifier = Modifier.weight(1f)) {
                        Text("Desde $startText")
                    }
                    OutlinedButton(onClick = { showEndPicker = true }, modifier = Modifier.weight(1f)) {
                        Text("Hasta $endText")
                    }
                }
                if (store.startHour * 60 + store.startMinute == store.endHour * 60 + store.endMinute) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Inicio y fin iguales: el bloqueo no se aplicará.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (store.startHour * 60 + store.startMinute > store.endHour * 60 + store.endMinute) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "El rango cruza la medianoche.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            SectionCard("Apps bloqueadas") {
                Text(
                    if (selectedPackages.isEmpty()) "Ninguna app seleccionada" else
                        selectedPackages.joinToString(" · ") { packageLabel(context, it) },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonWhite),
                    border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.7f))
                ) {
                    Text("Elegir apps")
                }
            }

            SectionCard("Reto matemático") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Difficulty.ALL.forEach { difficulty ->
                        FilterChip(
                            selected = difficultyName == difficulty.name,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0x1FFFFFFF),
                                labelColor = NeonWhite,
                                selectedContainerColor = NeonPurple.copy(alpha = 0.75f),
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            onClick = {
                                difficultyName = difficulty.name
                                store.difficulty = difficulty.name
                            },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(difficultyIcon(difficulty.name)),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(difficulty.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    Difficulty.entries.find { it.name == difficultyName }?.description ?: "",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(16.dp))
                Text("Problemas a resolver: $problemCount")
                Slider(
                    value = problemCount.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = NeonOrange,
                        activeTrackColor = NeonGreen,
                        inactiveTrackColor = Color(0x44FFFFFF)
                    ),
                    onValueChange = {
                        problemCount = it.toInt()
                        store.problemCount = it.toInt()
                    },
                    valueRange = 1f..SettingsStore.MAX_PROBLEMS.toFloat(),
                    steps = SettingsStore.MAX_PROBLEMS - 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionCard("Estado") {
                Text("Bloqueos hoy: $blocksToday")
                if (unlockUntil > System.currentTimeMillis()) {
                    Text("Desbloqueado hasta las ${ScheduleLogic.formatMillis(unlockUntil)}")
                } else {
                    Text("Sin desbloqueo anticipado")
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { if (unlockUntil > System.currentTimeMillis()) 1f else 0f },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = {
                        context.startActivity(
                            Intent(context, ChallengeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonWhite),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f))
                ) {
                    Text("Probar el reto")
                }
            }

            Text(
                "El bloqueo depende de que el servicio de accesibilidad siga activo. " +
                    "Fuera de este horario, el límite de Bienestar Digital sigue funcionando como lo configuraste.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showStartPicker) {
        val state = rememberTimePickerState(
            initialHour = store.startHour,
            initialMinute = store.startMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showStartPicker = false },
            title = { Text("Hora de inicio") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    store.startHour = state.hour
                    store.startMinute = state.minute
                    startText = ScheduleLogic.format(state.hour, state.minute)
                    showStartPicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("Cancelar") } }
        )
    }

    if (showEndPicker) {
        val state = rememberTimePickerState(
            initialHour = store.endHour,
            initialMinute = store.endMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showEndPicker = false },
            title = { Text("Hora de fin") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    store.endHour = state.hour
                    store.endMinute = state.minute
                    endText = ScheduleLogic.format(state.hour, state.minute)
                    showEndPicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { showEndPicker = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0x1AFFFFFF), contentColor = NeonWhite),
        border = BorderStroke(1.dp, Color(0x55B026FF))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

private fun difficultyIcon(name: String): Int = when (name) {
    "FACIL" -> R.drawable.ic_edge_star
    "MEDIA" -> R.drawable.ic_edge_education
    "DIFICIL" -> R.drawable.ic_edge_bolt
    "EXPERTO" -> R.drawable.ic_edge_award
    "MAESTRO" -> R.drawable.ic_edge_rocket
    else -> R.drawable.ic_edge_star
}

@Composable
private fun PermissionRow(
    label: String,
    ok: Boolean,
    optional: Boolean,
    iconRes: Int,
    onClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (optional && !ok) {
                Text("Recomendado", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (!ok) {
            TextButton(onClick = onClick) { Text("Activar") }
        }
    }
}
