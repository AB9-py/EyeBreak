package com.example.eyebreak

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat

class ReminderService : Service() {
    companion object {
        var running by mutableStateOf(false)
            private set
        var quick by mutableStateOf(false)
            private set
        var error by mutableStateOf("")
        private const val STOP = "com.example.eyebreak.STOP"
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var timer: SessionTimer
    private val deadline = Runnable { reconcile() }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            reconcile(intent.action == Intent.ACTION_SCREEN_OFF)
        }
    }

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP || intent == null || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (running) return START_NOT_STICKY
        quick = BuildConfig.DEBUG && intent.getBooleanExtra("quick", false)
        timer = SessionTimer(SystemClock::elapsedRealtime, if (quick) 10_000 else 1_200_000)
        try {
            val notification = notification()
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(1, notification)
            ContextCompat.registerReceiver(this, screen, IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }, ContextCompat.RECEIVER_NOT_EXPORTED)
            running = true
            error = ""
            reconcile()
        } catch (e: RuntimeException) {
            error = "Couldn’t start reminders. Check permissions and try again."
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun reconcile(off: Boolean = false) {
        handler.removeCallbacks(deadline)
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val active = !off && getSystemService(PowerManager::class.java).isInteractive &&
            !getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val action = timer.update(active)
        if (!active) Preview.finish("")
        if (action.remind) Preview.schedule(this, 0)
        action.delay?.let { handler.postDelayed(deadline, it) }
    }

    private fun notification(): Notification {
        val channel = NotificationChannel("timer", "Reminder service", NotificationManager.IMPORTANCE_LOW)
        channel.setSound(null, null)
        channel.enableVibration(false)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val stop = PendingIntent.getService(this, 1, Intent(this, ReminderService::class.java)
            .setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, channel.id)
            .setSmallIcon(R.drawable.eye)
            .setContentTitle(if (quick) "Eye break test active" else "Eye break reminders active")
            .setContentText(if (quick) "Every 10 seconds until stopped" else "Every 20 minutes of unlocked screen time")
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(deadline)
        if (running) unregisterReceiver(screen)
        Preview.finish("")
        running = false
        quick = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
