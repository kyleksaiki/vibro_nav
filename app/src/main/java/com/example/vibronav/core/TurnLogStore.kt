package com.example.vibronav.core

import androidx.compose.runtime.mutableStateListOf

/**
 * A tiny, app-wide log of detected turns.
 *
 * The notification listener appends to this when it fires a buzz; the Log
 * screen reads from it. Because it's a Compose snapshot list, the Log screen
 * updates automatically whenever a new turn is added — no manual refresh.
 *
 * This lives in memory only, so it clears when the app process is killed.
 * (Persisting to disk with DataStore/Room is a good later upgrade.)
 */
object TurnLogStore {

    data class Entry(
        val direction: String,   // "LEFT" or "RIGHT"
        val timeMillis: Long,    // when it was detected
        val detail: String,      // the Maps instruction text it came from
        val buzzed: Boolean,     // true if a band was connected and actually got the command
    )

    /** Newest first. Observed directly by the Log screen. */
    val entries = mutableStateListOf<Entry>()

    fun record(direction: String, detail: String, buzzed: Boolean) {
        entries.add(0, Entry(direction, System.currentTimeMillis(), detail, buzzed))
        // Keep memory bounded.
        while (entries.size > 100) {
            entries.removeAt(entries.lastIndex)
        }
    }

    fun clear() = entries.clear()
}