package com.example.eyebreak

import kotlin.random.Random

class ReminderCopy(private val random: Random = Random.Default) {
    private val lines = listOf(
        "Go spot a cloud.",
        "Give pixels the cold shoulder.",
        "Find the farthest tree.",
        "Look up. Any birds?",
        "Let your eyes roam.",
        "Make eyes at the horizon.",
        "Find a faraway speck.",
        "Go window shopping. Literally.",
        "Stare down a distant lamp.",
        "Switch to panorama mode.",
        "Find a rooftop. Any rooftop.",
        "Give the skyline a nod."
    )
    private val remaining = mutableListOf<String>()
    private var last: String? = null

    fun next(): String {
        if (remaining.isEmpty()) {
            remaining.addAll(lines)
            remaining.shuffle(random)
            if (remaining.last() == last) {
                val first = remaining.first()
                remaining[0] = remaining.last()
                remaining[remaining.lastIndex] = first
            }
        }
        return remaining.removeAt(remaining.lastIndex).also { last = it }
    }
}
