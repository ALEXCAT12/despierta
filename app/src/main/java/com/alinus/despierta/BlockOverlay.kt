// SPDX-License-Identifier: AGPL-3.0-only
package com.alinus.despierta

import android.content.Context
import android.content.Intent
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
import java.util.Calendar

/** Ventana de reto compartida por el modo accesibilidad y el modo estadísticas de uso. */
object BlockOverlay {

    private var overlayView: View? = null
    private var owner: Any? = null
    private var isTest = false
    private var appContext: Context? = null
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            val context = appContext
            if (context != null && overlayView != null && !isTest) {
                val store = SettingsStore(context)
                val stillBlocked = store.enabled &&
                    ScheduleLogic.isInside(Calendar.getInstance(), store.window) &&
                    System.currentTimeMillis() >= store.unlockedUntil
                if (!stillBlocked) remove()
            }
            handler.postDelayed(this, 3_000L)
        }
    }

    fun isShowing(): Boolean = overlayView != null

    fun isOwnedBy(candidate: Any): Boolean = owner === candidate

    fun remove(owner: Any? = null) {
        if (owner != null && owner != this.owner) return
        overlayView?.let { view ->
            runCatching {
                val wm = appContext?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.removeViewImmediate(view)
            }
        }
        overlayView = null
        this.owner = null
        isTest = false
    }

    fun show(
        context: Context,
        overlayOwner: Any,
        packageName: String,
        testMode: Boolean = false,
        onExit: () -> Unit
    ) {
        if (overlayView != null) return
        appContext = context.applicationContext
        val store = SettingsStore(context)
        val problems = MathGenerator.generateList(store.difficultyEnum, store.problemCount)
        var index = 0

        val label = runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)

        val themedContext = ContextThemeWrapper(context, R.style.Theme_Despierta)
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        fun exit() {
            // Primero pedimos el escritorio y dejamos la ventana un instante para
            // que no se vea la app bloqueada mientras se hace la transición.
            onExit()
            handler.postDelayed({ remove() }, 400L)
        }

        val exitOnBack = View.OnKeyListener { _, keyCode, event ->
            if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                exit()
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
        }

        val topBar = LinearLayout(themedContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val topExit = Button(themedContext).apply {
            text = "Salir al inicio"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(18, 42, 58))
            setPadding(12, 8, 12, 8)
            setOnClickListener { exit() }
        }
        topBar.addView(topExit)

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
            setTextColor(Color.rgb(255, 159, 28))
            gravity = Gravity.CENTER
        }
        val problemText = TextView(themedContext).apply {
            text = problems[0].text
            textSize = 34f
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
                        }
                        remove()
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
            setOnClickListener { exit() }
        }

        root.addView(topBar)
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
            this.owner = overlayOwner
            isTest = testMode
            handler.removeCallbacks(ticker)
            handler.post(ticker)
            input.post {
                input.requestFocus()
                runCatching {
                    (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showSoftInput(input, 0)
                }
            }
        }.onFailure { Log.e(TAG, "no se pudo mostrar overlay", it) }
    }

    fun launchHome(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** Sale al escritorio abriendo antes una actividad visible de la app. */
    fun launchHomeViaActivity(context: Context) {
        runCatching {
            context.startActivity(
                Intent(context, ExitActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private const val TAG = "DespiertaA11y"
}
