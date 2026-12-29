package com.example.eyebreak

class SessionTimer(private val now: () -> Long, private val interval: Long = 1_200_000L) {
    data class Action(val delay: Long?, val remind: Boolean = false, val reset: Boolean = false)
    private var deadline: Long? = null
    private var pausedAt: Long? = null
    private var remaining = interval

    fun update(active: Boolean): Action {
        val t = now()
        if (!active) {
            deadline?.let { remaining = (it - t).coerceAtLeast(0) }
            deadline = null
            if (pausedAt == null) pausedAt = t
            return Action(null)
        }
        val reset = pausedAt?.let { t - it >= 20_000 } ?: false
        if (reset) remaining = interval
        pausedAt = null
        val due = deadline ?: (t + remaining)
        val remind = t >= due
        val next = if (remind) t + interval else due
        deadline = next
        return Action(next - t, remind, reset)
    }
}
