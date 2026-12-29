package com.example.eyebreak

import android.animation.ValueAnimator
import android.app.KeyguardManager
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.input.InputManager
import android.os.*
import android.provider.Settings
import android.view.*
import android.view.WindowManager.LayoutParams
import android.widget.TextView
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

// Application context keeps the one-shot preview alive across rotation and Home.
object Preview : BroadcastReceiver() {
    private val messages = ReminderCopy()
    private val handler = Handler(Looper.getMainLooper())
    private var context by mutableStateOf<Context?>(null)
    private var pill: TextView? = null
    var message by mutableStateOf("")
        private set
    val busy get() = context != null

    override fun onReceive(c: Context, intent: Intent) = finish("Preview cancelled on lock.")

    fun schedule(activity: Context, seconds: Int = 10) {
        if (busy) return
        val c = activity.applicationContext
        if (!Settings.canDrawOverlays(c)) {
            message = "Grant display access before previewing."
            return
        }
        ContextCompat.registerReceiver(c, this, IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED)
        context = c
        countdown(seconds)
    }

    private fun countdown(seconds: Int) {
        if (seconds == 0) show(context ?: return)
        else {
            message = "Switch to another app · ${seconds}s"
            handler.postDelayed({ countdown(seconds - 1) }, 1000)
        }
    }

    private fun show(c: Context) {
        if (!Settings.canDrawOverlays(c)) return finish("Display access is off.")
        if (!c.getSystemService(PowerManager::class.java).isInteractive ||
            c.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
            return finish("Unlock your phone and try again.")
        fun dp(n: Int) = (n * c.resources.displayMetrics.density).roundToInt()
        val view = TextView(c).apply {
            text = android.text.SpannableStringBuilder().apply {
                append(messages.next())
                append("\n")
                val start = length
                append("Look 6 m away for 20 s")
                setSpan(android.text.style.RelativeSizeSpan(0.88f), start, length,
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            minHeight = dp(48)
            minWidth = dp(220)
            maxWidth = dp(300)
            setPadding(dp(16), dp(7), dp(16), dp(7))
            background = GradientDrawable().apply {
                cornerRadius = dp(80).toFloat()
                setColor(Color.rgb(32,33,36))
            }
            val eye = c.getDrawable(R.drawable.eye)!!.mutate()
            eye.setTint(Color.WHITE)
            eye.setBounds(0,0,dp(22),dp(22))
            setCompoundDrawablesRelative(eye,null,null,null)
            compoundDrawablePadding = dp(10)
        }
        val params = LayoutParams(-2,-2,LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(14)
            if (Build.VERSION.SDK_INT >= 30)
                setFitInsetsTypes(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            alpha = if (Build.VERSION.SDK_INT >= 31)
                minOf(.75f,c.getSystemService(InputManager::class.java).maximumObscuringOpacityForTouch)
                else 1f
        }
        try {
            c.getSystemService(WindowManager::class.java).addView(view,params)
        } catch (e: RuntimeException) {
            return finish("Couldn’t show the preview. Check display access.")
        }
        pill = view
        message = "Preview in progress"
        if (ValueAnimator.areAnimatorsEnabled()) {
            view.alpha = 0f
            view.animate().alpha(1f).setDuration(170).start()
            handler.postDelayed({ view.animate().alpha(0f).setDuration(200).start() }, 3800)
        }
        handler.postDelayed({ finish("Preview ended.") },4000)
    }

    fun finish(result: String) {
        val c = context ?: run { message = result; return }
        handler.removeCallbacksAndMessages(null)
        pill?.let {
            it.animate().cancel()
            if (it.isAttachedToWindow) c.getSystemService(WindowManager::class.java).removeViewImmediate(it)
        }
        pill = null
        c.unregisterReceiver(this)
        context = null
        message = result
    }
}
