package com.example.eyebreak

import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.*

object Insights {
    private var history by mutableStateOf<History?>(null)
    private var since = 0L
    private var loaded = false
    private fun prefs(c: Context) = c.getSharedPreferences("insights", Context.MODE_PRIVATE)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(c)
        if (!p.getBoolean("enabled", false)) return
        val h = History()
        val today = LocalDate.now().toEpochDay()
        since = p.getLong("since", today)
        for (key in today-13..today) {
            p.getString(key.toString(), null)?.let { h.days[key] = Day.decode(it) }
        }
        history = h
        save(c, h)
    }

    private fun save(c: Context, h: History) {
        val edit = prefs(c).edit().clear().putBoolean("enabled", true).putLong("since", since)
        h.days.forEach { (date, day) -> edit.putString(date.toString(), day.encode()) }
        edit.apply()
    }

    fun record(c: Context, active: Boolean, reset: Boolean = false,
               request: Boolean = false, stop: Boolean = false) {
        if (ReminderService.quick) return
        load(c)
        val h = history ?: return
        h.update(SystemClock.elapsedRealtime(), Instant.now(), ZoneId.systemDefault(), active, reset, request, stop)
        save(c, h)
    }

    @Composable
    fun Screen(back: () -> Unit) {
        val c = LocalContext.current
        BackHandler(onBack = back)
        val h = history
        var confirm by remember { mutableStateOf(false) }
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TextButton(onClick = back) { Text("‹  Back") }
                Text("Insights", style = MaterialTheme.typography.headlineLarge)
                Text("See your unlocked time while regular reminders run. Previews and test mode are excluded.")
                if (h == null) {
                    Text("Daily totals stay on this phone for up to 14 days. Turning insights off clears them. No app names or Digital Wellbeing access.")
                    Button(onClick = {
                        since = LocalDate.now().toEpochDay()
                        history = History()
                        record(c, ReminderService.running && ReminderService.due != null)
                        if (ReminderService.quick) save(c, history!!)
                    }) { Text("Turn on insights") }
                } else {
                    val now by produceState(Instant.now(), h) {
                        while (true) {
                            value = Instant.now()
                            kotlinx.coroutines.delay(1000)
                        }
                    }
                    val zone = ZoneId.systemDefault()
                    val today = now.atZone(zone).toLocalDate().toEpochDay()
                    val days = h.snapshot(SystemClock.elapsedRealtime(), now, zone)
                    val week = (today-6..today).map { days[it] ?: Day() }
                    val previous = (today-13..today-7).map { days[it] }
                    val total = week.sumOf { it.active }
                    val count = week.sumOf { it.sessions }
                    val prior = previous.sumOf { it?.active ?: 0 }
                    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Tracked time · Last 7 days")
                            Text(duration(total), style = MaterialTheme.typography.displaySmall)
                            if (today - since >= 13 && prior > 0)
                                Text("%+.0f%% vs previous 7 days".format((total-prior)*100.0/prior))
                            else Text("Previous week comparison pending", style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Metric("Reminder requests", week.sumOf { it.requests }.toString())
                            Metric("Locks of 20 s or more", week.sumOf { it.rests }.toString())
                            Metric("Longest session", if (count > 0) duration(week.maxOf { it.longest }) else "—")
                            Metric("Average session", if (count > 0) duration(week.sumOf { it.total } / count) else "—")
                        }
                    }
                    Text("Sessions count when you unlock after a 20-second break or stop reminders. Shorter locks pause the clock. The app can’t tell whether you looked away.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { confirm = true }) { Text("Turn off and clear insights") }
                }
            }
        }
        if (confirm) AlertDialog(onDismissRequest = { confirm = false },
            title = { Text("Clear all insights?") },
            text = { Text("This deletes your saved totals. Reminders will keep their current settings.") },
            confirmButton = { TextButton(onClick = {
                history = null
                prefs(c).edit().clear().apply()
                confirm = false
            }) { Text("Clear and turn off") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
    }

    @Composable private fun Metric(label: String, value: String) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(label, Modifier.weight(1f))
            Text(value, color = MaterialTheme.colorScheme.primary)
        }
    }

    private fun duration(ms: Long): String = when {
        ms < 60000 -> "${ms/1000}s"
        ms < 3600000 -> "${ms/60000}m"
        else -> "${ms/3600000}h ${ms/60000%60}m"
    }
}
