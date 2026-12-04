package com.alinus.despierta

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.view.accessibility.AccessibilityEvent
import java.util.Calendar

/**
 * Detecta cuándo el usuario abre una app bloqueada. La ventana con el reto se dibuja
 * como overlay (TYPE_APPLICATION_OVERLAY) porque Android bloquea iniciar activities
 * desde segundo plano aunque la app tenga permiso de superposición.
 */
class BlockAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val windowManager: WindowManager by lazy { getSystemService(Context.WINDOW_SERVICE) as WindowManager }
    private var overlayView: View? = null
    private var overlayIsTest = false
    private var lastBlockAt = 0L

    private val overlayTicker = object : Runnable {
        override fun run() {
            val store = SettingsStore(this@BlockAccessibilityService)
            val stillBlocked = store.enabled &&
                ScheduleLogic.isInside(Calendar.getInstance(), store.window) &&
                System.currentTimeMillis() >= store.unlockedUntil
            if (!stillBlocked && !overlayIsTest) removeOverlay()
            handler.postDelayed(this, 3_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
        instance = this
        handler.removeCallbacks(overlayTicker)
        handler.post(overlayTicker)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName == this.packageName) return

        val store = SettingsStore(this)
        if (!store.enabled) return
        if (System.currentTimeMillis() < store.unlockedUntil) return
        if (!ScheduleLogic.isInside(Calendar.getInstance(), store.window)) return
        if (packageName !in store.blockedPackages) return
        // Si quedó una ventana oculta (permiso concedido después), la reemplazamos.
        removeOverlay()

        val now = System.currentTimeMillis()
        if (now - lastBlockAt < 1_500L) return
        lastBlockAt = now

        store.recordBlock()
        Log.d(TAG, "BLOCKING $packageName -> overlay reto")
        performGlobalAction(GLOBAL_ACTION_HOME)
        handler.post { showChallengeOverlay(packageName) }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        isConnected = false
        instance = null
        handler.removeCallbacksAndMessages(null)
        removeOverlay()
        super.onDestroy()
    }

    private fun removeOverlay() {
        overlayView?.let { runCatching { windowManager.removeViewImmediate(it) } }
        overlayView = null
        overlayIsTest = false
    }

    /** Sale del reto sin desbloquear las apps: vuelve al escritorio. */
    private fun exitChallenge() {
        removeOverlay()
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    /** Lo usa la pantalla de diagnóstico para probar la ventana real sin tocar el horario. */
    fun showTestOverlay() {
        if (!isConnected) return
        handler.post { showChallengeOverlay("com.instagram.android", testMode = true) }
    }

    private fun showChallengeOverlay(packageName: String, testMode: Boolean = false) {
        if (overlayView != null) return
        val store = SettingsStore(this)
        val problems = MathGenerator.generateList(store.difficultyEnum, store.problemCount)
        var index = 0

        val label = runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)

        val themedContext = ContextThemeWrapper(this, R.style.Theme_Despierta)

        val exitOnBack = View.OnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                exitChallenge()
                true
            } else {
                false
            }
        }

        val root = LinearLayout(themedContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(18, 8, 36), Color.rgb(6, 24, 38))
            )
            setPadding(64, 140, 64, 140)
            isClickable = true
            isFocusable = true
            setOnKeyListener(exitOnBack)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val icon = ImageView(themedContext).apply {
            setImageResource(R.drawable.ic_edge_lock)
            setColorFilter(Color.rgb(176, 38, 255))
            layoutParams = LinearLayout.LayoutParams(120, 120)
        }

        val title = TextView(themedContext).apply {
            text = "App bloqueada"
            textSize = 26f
            setTextColor(Color.rgb(176, 38, 255))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(themedContext).apply {
            text = "$label está bloqueado hasta las ${ScheduleLogic.formatMinutes(store.window.endMinutes)}"
            textSize = 16f
            setTextColor(Color.rgb(220, 210, 205))
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 40)
        }
        val progress = TextView(themedContext).apply {
            text = "Problema 1 de ${problems.size}"
            textSize = 16f
            setTextColor(Color.rgb(255, 190, 156))
            gravity = Gravity.CENTER
        }
        val problemText = TextView(themedContext).apply {
            text = problems[0].text
            textSize = 42f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 32)
        }
        val input = EditText(themedContext).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Tu respuesta"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(150, 140, 135))
            gravity = Gravity.CENTER
            isSingleLine = true
            setOnKeyListener(exitOnBack)
        }
        val error = TextView(themedContext).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.rgb(255, 130, 120))
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }
        val button = Button(themedContext).apply {
            text = "Comprobar"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(176, 38, 255))
            setOnClickListener {
                val value = input.text.toString().trim().toIntOrNull()
                error.text = ""
                input.text.clear()
                if (value == problems[index].answer) {
                    index++
                    if (index >= problems.size) {
                        if (!testMode) {
                            store.unlockedUntil = ScheduleLogic.endOfWindowMillis(
                                Calendar.getInstance(), store.window
                            )
                            Log.d(TAG, "reto resuelto, desbloqueado hasta ${store.unlockedUntil}")
                        } else {
                            Log.d(TAG, "reto de prueba resuelto (no modifica el horario)")
                        }
                        removeOverlay()
                    } else {
                        progress.text = "Problema ${index + 1} de ${problems.size}"
                        problemText.text = problems[index].text
                    }
                } else {
                    error.text = "Incorrecto, inténtalo de nuevo"
                }
            }
        }
        val hint = TextView(themedContext).apply {
            text = "Resuelve el reto para poder usar la app"
            textSize = 13f
            setTextColor(Color.rgb(170, 160, 155))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        val exitButton = Button(themedContext).apply {
            text = "Salir al inicio (las apps siguen bloqueadas)"
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(18, 42, 58))
            setPadding(16, 12, 16, 12)
            setOnClickListener { exitChallenge() }
        }

        root.addView(icon)
        root.addView(title)
        root.addView(subtitle)
        root.addView(progress)
        root.addView(problemText)
        root.addView(input)
        root.addView(error)
        root.addView(button)
        root.addView(hint)
        root.addView(exitButton)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
        }

        runCatching {
            windowManager.addView(root, params)
            overlayView = root
            overlayIsTest = testMode
            input.post {
                input.requestFocus()
                runCatching {
                    (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showSoftInput(input, 0)
                }
            }
        }.onFailure { Log.e(TAG, "no se pudo mostrar overlay", it) }
    }

    companion object {
        private const val TAG = "DespiertaA11y"

        /** Lo consulta la pantalla de diagnóstico para saber si el sistema tiene el servicio enlazado. */
        @Volatile
        var isConnected: Boolean = false
            private set

        @Volatile
        var instance: BlockAccessibilityService? = null
            private set
    }
}
