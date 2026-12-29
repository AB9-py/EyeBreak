package com.example.eyebreak

import java.time.*

data class Day(val active: Long = 0, val requests: Long = 0, val rests: Long = 0,
               val sessions: Long = 0, val total: Long = 0, val longest: Long = 0) {
    fun encode() = listOf(active, requests, rests, sessions, total, longest).joinToString(",")
    companion object {
        fun decode(s: String): Day {
            val n = s.split(",").map { it.toLong() }
            return Day(n[0], n[1], n[2], n[3], n[4], n[5])
        }
    }
}

class History(val days: MutableMap<Long, Day> = mutableMapOf()) {
    private var start: Long? = null
    private var session = 0L

    fun update(now: Long, wall: Instant, zone: ZoneId, active: Boolean,
               reset: Boolean = false, request: Boolean = false, stop: Boolean = false) {
        val today = wall.atZone(zone).toLocalDate().toEpochDay()
        days.keys.retainAll { it in today-13..today }
        // Measure with elapsed time. Calendar boundaries only split the daily totals.
        var left = start?.let { (now - it).coerceAtLeast(0) } ?: 0L
        session += left
        var end = wall.toEpochMilli()
        for (date in today downTo today-13) {
            if (left == 0L) break
            val midnight = LocalDate.ofEpochDay(date).atStartOfDay(zone).toInstant().toEpochMilli()
            val part = minOf(left, end - midnight)
            val d = days[date] ?: Day()
            days[date] = d.copy(active = d.active + part)
            left -= part
            end = midnight
        }
        start = if (active && !stop) now else null
        var d = days[today] ?: Day()
        if ((reset || stop) && session > 0) {
            d = d.copy(rests = d.rests + if (reset) 1 else 0, sessions = d.sessions + 1,
                total = d.total + session, longest = maxOf(d.longest, session))
            session = 0
        }
        if (request) d = d.copy(requests = d.requests + 1)
        days[today] = d
    }

    fun snapshot(now: Long, wall: Instant, zone: ZoneId): Map<Long, Day> {
        val copy = History(days.toMutableMap())
        copy.start = start
        copy.update(now, wall, zone, false)
        return copy.days
    }
}
