// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta.ui

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alinus.despierta.BlockAccessibilityService
import com.alinus.despierta.BlockOverlay
import com.alinus.despierta.LockForegroundService
import com.alinus.despierta.Permissions
import com.alinus.despierta.R
import com.alinus.despierta.SettingsStore

data class DiagnosticCheck(val name: String, val ok: Boolean, val detail: String)

private fun tipsForDevice(): String {
    val device = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
    return when {
        "xiaomi" in device || "redmi" in device || "poco" in device ->
            "Xiaomi / Redmi / POCO: además de los permisos, activa Inicio automático en " +
                "Ajustes → Apps → Despierta → Inicio automático, y bloquea la app en recientes " +
                "para que el sistema no la cierre. Si reinstalas el APK, vuelve a conceder " +
                "\"Mostrar sobre otras apps\"."

        "samsung" in device ->
            "Samsung: ve a Ajustes → Aplicaciones → Despierta → Batería y elige Nunca dormir. " +
                "También conviene desactivar \"Poner a dormir aplicaciones poco usadas\"."

        "huawei" in device || "honor" in device ->
            "Huawei / Honor: activa Inicio automático en Ajustes → Aplicaciones → Despierta → " +
                "Inicio → Administrar inicio automático, y protege la app de cierre en recientes."

        "oppo" in device || "realme" in device || "oneplus" in device ->
            "OPPO / realme / OnePlus: en Ajustes → Batería activa el inicio automático y la " +
                "asociación de procesos de Despierta, y mantén el permiso de superposición."

        "vivo" in device || "iqoo" in device ->
            "vivo / iQOO: activa Inicio automático y Asociación de procesos en " +
                "Ajustes → Batería → Gestión de alto consumo."

        "google" in device || "pixel" in device ->
            "Pixel / Android stock: no hay ajustes de fabricante adicionales. Con accesibilidad " +
                "y superposición concedidos debería funcionar sin más."

        else ->
            "Revisa que la optimización de batería esté desactivada para Despierta y, si tu " +
                "fabricante tiene un \"inicio automático\" o \"apps protegidas\", añade la app."
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var checks by remember { mutableStateOf(emptyList<DiagnosticCheck>()) }
    var askAboutRedBox by remember { mutableStateOf(false) }
    var overlayFailure by remember { mutableStateOf<String?>(null) }
    var monitorMode by remember { mutableStateOf(SettingsStore(context).monitorMode) }

    fun refresh() {
        val serviceEnabled = Permissions.isAccessibilityEnabled(context)
        val serviceConnected = BlockAccessibilityService.isConnected
        val usageAccess = Permissions.hasUsageStatsPermission(context)
        val overlay = Settings.canDrawOverlays(context)
        val notifications = Permissions.hasNotificationPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        val battery = Permissions.isIgnoringBatteryOptimizations(context)

        checks = listOf(
            DiagnosticCheck(
                if (monitorMode == SettingsStore.MODE_USAGE) "Acceso a datos de uso" else "Servicio de accesibilidad",
                if (monitorMode == SettingsStore.MODE_USAGE) usageAccess else serviceEnabled && serviceConnected,
                if (monitorMode == SettingsStore.MODE_USAGE) {
                    if (usageAccess) "Concedido: Despierta puede detectar qué app está al frente."
                    else "No concedido: activa el acceso para Despierta en Ajustes → Acceso a datos de uso."
                } else when {
                    serviceEnabled && serviceConnected -> "Permiso concedido y servicio conectado"
                    serviceEnabled -> "Permiso concedido, pero el servicio no está conectado. Abre la app o reinicia el móvil."
                    else -> "No concedido: la app no puede detectar cuándo abres TikTok o Instagram."
                }
            ),
            DiagnosticCheck(
                "Permiso de superposición",
                overlay,
                if (overlay) "Concedido" else "No concedido: el reto no puede aparecer sobre otras apps."
            ),
            DiagnosticCheck(
                "Notificaciones",
                notifications,
                if (notifications) "Activadas" else "Desactivadas: no verás el aviso permanente."
            ),
            DiagnosticCheck(
                "Optimización de batería",
                battery,
                if (battery) "Desactivada para Despierta" else "Activa: el sistema puede detener la app."
            )
        )
    }

    fun showRedBoxTest() {
        overlayFailure = null
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val box = TextView(context).apply {
            text = "PRUEBA DESPIERTA"
            setBackgroundColor(android.graphics.Color.rgb(200, 45, 40))
            setTextColor(android.graphics.Color.WHITE)
            textSize = 16f
            setPadding(24, 24, 24, 24)
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 200
        }

        Handler(Looper.getMainLooper()).post {
            runCatching {
                windowManager.addView(box, params)
                Handler(Looper.getMainLooper()).postDelayed({
                    runCatching { windowManager.removeViewImmediate(box) }
                    askAboutRedBox = true
                }, 2_500L)
            }.onFailure { error ->
                overlayFailure = "No se pudo dibujar: ${error.javaClass.simpleName}${error.message?.let { " - $it" } ?: ""}"
            }
        }
    }

    fun openSettings(action: String, uri: Uri? = null) {
        val intent = Intent(action)
        if (uri != null) intent.data = uri
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun selectMonitorMode(mode: String) {
        monitorMode = mode
        SettingsStore(context).monitorMode = mode
        runCatching { LockForegroundService.start(context) }
        if (mode == SettingsStore.MODE_USAGE && !Permissions.hasUsageStatsPermission(context)) {
            openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        } else if (mode == SettingsStore.MODE_ACCESSIBILITY && !Permissions.isAccessibilityEnabled(context)) {
            openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        }
        refresh()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = NeonWhite,
        topBar = {
            TopAppBar(
                title = { Text("Diagnóstico") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0x22081414),
                    titleContentColor = NeonWhite
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edge_arrow_left),
                            contentDescription = "Volver"
                        )
                    }
                }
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
            Text(
                "Comprobaciones",
                style = MaterialTheme.typography.titleMedium,
                color = NeonWhite
            )
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x1AFFFFFF), contentColor = NeonWhite),
                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Método de detección", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "El modo de estadísticas de uso permite probar Despierta sin tener su servicio de accesibilidad activo. " +
                            "Puede detectar la app con un pequeño retraso.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    ActionButton(
                        if (monitorMode == SettingsStore.MODE_USAGE) "✓ Estadísticas de uso (sin accesibilidad)" else "Usar estadísticas de uso",
                        R.drawable.ic_edge_eye
                    ) { selectMonitorMode(SettingsStore.MODE_USAGE) }
                    Spacer(Modifier.height(6.dp))
                    ActionButton(
                        if (monitorMode == SettingsStore.MODE_ACCESSIBILITY) "✓ Accesibilidad (más inmediata)" else "Usar accesibilidad",
                        R.drawable.ic_edge_gear
                    ) { selectMonitorMode(SettingsStore.MODE_ACCESSIBILITY) }
                    if (monitorMode == SettingsStore.MODE_USAGE && !Permissions.hasUsageStatsPermission(context)) {
                        Spacer(Modifier.height(8.dp))
                        ActionButton("Conceder acceso a datos de uso", R.drawable.ic_edge_gear) {
                            openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        }
                    }
                }
            }
            checks.forEach { check ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(
                            if (check.ok) R.drawable.ic_edge_check else R.drawable.ic_edge_close
                        ),
                        contentDescription = null,
                        tint = if (check.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(check.name)
                        Text(check.detail, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Button(
                onClick = { refresh() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonPurple,
                    contentColor = Color.White
                )
            ) {
                Text("Volver a comprobar")
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x1AFFFFFF), contentColor = NeonWhite),
                border = BorderStroke(1.dp, Color(0x55B026FF))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Prueba real de superposición", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Mostraremos un cuadro rojo 2,5 segundos. Si lo ves, la ventana del reto " +
                            "podrá aparecer sobre cualquier app.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showRedBoxTest() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonPurple,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Mostrar cuadro rojo")
                    }
                    if (overlayFailure != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(overlayFailure!!, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x1AFFFFFF), contentColor = NeonWhite),
                border = BorderStroke(1.dp, Color(0x55B026FF))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Tu móvil", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("${Build.MANUFACTURER} ${Build.MODEL}")
                    Spacer(Modifier.height(8.dp))
                    Text(tipsForDevice(), style = MaterialTheme.typography.bodySmall)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0x1AFFFFFF), contentColor = NeonWhite),
                border = BorderStroke(1.dp, NeonOrange.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Apps de banca (Nu, etc.)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (monitorMode == SettingsStore.MODE_USAGE) {
                            "Estás probando estadísticas de uso para que Despierta no dependa de accesibilidad. " +
                                "El reto sigue apareciendo como ventana sobre otras apps; comprobaremos si Nu también " +
                                "reacciona a ese permiso."
                        } else {
                            "Los bancos pueden bloquear el ingreso cuando detectan accesibilidad activa. " +
                                "Prueba el modo de estadísticas de uso arriba para mantener Despierta funcionando " +
                                "sin ese servicio."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    ActionButton(
                        if (monitorMode == SettingsStore.MODE_USAGE) "Abrir acceso a datos de uso" else "Probar modo sin accesibilidad",
                        R.drawable.ic_edge_gear
                    ) {
                        if (monitorMode == SettingsStore.MODE_USAGE) {
                            openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        } else {
                            selectMonitorMode(SettingsStore.MODE_USAGE)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Al reactivarlo, abre Despierta para ver el check en verde.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            ActionButton("Abrir ajustes de accesibilidad", R.drawable.ic_edge_gear) {
                openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            }

            ActionButton("Abrir permiso de superposición", R.drawable.ic_edge_eye) {
                openSettings(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            }

            ActionButton("Abrir ajustes de batería", R.drawable.ic_edge_battery) {
                openSettings(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}")
                )
            }

            ActionButton("Probar ventana de bloqueo (y el botón Salir)", R.drawable.ic_edge_rocket) {
                BlockOverlay.show(
                    context = context,
                    overlayOwner = context,
                    packageName = context.packageName,
                    testMode = true,
                    onExit = { BlockOverlay.launchHomeViaActivity(context) }
                )
            }
        }
    }

    if (askAboutRedBox) {
        AlertDialog(
            onDismissRequest = { askAboutRedBox = false },
            title = { Text("¿Viste el cuadro rojo?") },
            text = { Text("Apareció durante 2,5 segundos en la esquina superior izquierda.") },
            confirmButton = {
                TextButton(onClick = {
                    askAboutRedBox = false
                    checks = checks + DiagnosticCheck(
                        "Prueba visual de superposición", true, "Confirmada por ti"
                    )
                }) { Text("Sí, lo vi") }
            },
            dismissButton = {
                TextButton(onClick = {
                    askAboutRedBox = false
                    checks = checks + DiagnosticCheck(
                        "Prueba visual de superposición",
                        false,
                        "No apareció: revisa el permiso de superposición y los ajustes del fabricante."
                    )
                }) { Text("No lo vi") }
            }
        )
    }
}

@Composable
private fun ActionButton(text: String, iconRes: Int, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonWhite),
        border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.6f))
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}
