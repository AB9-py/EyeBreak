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
        var due by mutableStateOf<Long?>(null)
            private set
        var status by mutableStateOf("")
            private set
        var lastAttempt by mutableStateOf("")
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
        if (intent?.action == STOP || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (running) return restartMode()
        quick = BuildConfig.DEBUG && intent?.getBooleanExtra("quick", false) == true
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
            status = if (intent == null) "Service restarted. A fresh interval has begun." else ""
            lastAttempt = ""
            running = true
            error = ""
            reconcile()
        } catch (e: RuntimeException) {
            error = "Couldn’t start reminders. Check permissions and try again."
            stopSelf()
        }
        return restartMode()
    }

    private fun restartMode() = if (running && !quick) START_STICKY else START_NOT_STICKY

    private fun reconcile(off: Boolean = false) {
        handler.removeCallbacks(deadline)
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val awake = getSystemService(PowerManager::class.java).isInteractive
        val active = !off && awake && !getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val action = timer.update(active)
        val delay = action.delay
        due = delay?.let { SystemClock.elapsedRealtime() + it }
        if (delay == null) {
            Preview.finish("")
            // Only retry while the display is awake. Unlock broadcasts can race keyguard dismissal.
            if (awake) handler.postDelayed(deadline, 2_000L)
        } else {
            handler.postDelayed(deadline, delay)
            if (action.reset) status = "Timer reset after 20 seconds or more locked."
            if (action.remind) {
                status = ""
                Preview.schedule(this, 0)
                val stamp = android.text.format.DateFormat.getTimeFormat(this).format(java.util.Date())
                lastAttempt = if (Preview.busy) "Overlay requested at $stamp"
                    else "Overlay failed at $stamp. Check display access."
            }
        }
        Insights.record(this, active, action.reset, action.remind && Preview.busy)
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.areNotificationsEnabled() &&
            (Build.VERSION.SDK_INT < 33 || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED)) {
            manager.notify(1, notification(delay))
        }
    }

    private fun notification(delay: Long? = null): Notification {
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
            .setContentText(if (delay == null) "Waiting for unlock" else "Time until next eye break")
            .apply {
                if (delay != null) {
                    setWhen(System.currentTimeMillis() + delay)
                    setShowWhen(true)
                    setUsesChronometer(true)
                    setChronometerCountDown(true)
                }
            }
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(deadline)
        if (running) Insights.record(this, false, stop = true)
        if (running) unregisterReceiver(screen)
        Preview.finish("")
        due = null
        running = false
        quick = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
