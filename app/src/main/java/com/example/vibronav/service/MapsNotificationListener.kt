package com.example.vibronav.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.vibronav.ble.BleManager
import com.example.vibronav.core.TurnLogStore

/**
 * Listens to system notifications, keeps only the ones from Google Maps,
 * reads the turn instruction text, and asks BleManager to buzz the correct wrist.
 *
 * ⚠️ IMPORTANT: Declaring this service in the manifest is NOT enough.
 * The user must turn VibroNav ON under:
 *     Settings ▸ Notifications ▸ Notification access
 *     (on some phones: Settings ▸ Apps ▸ Special app access ▸ Notification access)
 * Until then, this service receives nothing.
 *
 * ⚠️ Also note: Google Maps changes its notification wording by version and
 * language, and sometimes uses a custom layout. Watch Logcat (tag "VibroNav/Listener")
 * while navigating to see the exact text that arrives, then tune parseDirection().
 */
class MapsNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "VibroNav/Listener"
        private const val MAPS_PACKAGE = "com.google.android.apps.maps"
    }

    enum class Direction { LEFT, RIGHT, NONE }

    // --- De-duplication state ---
    // Maps refreshes its notification ~once per second while you approach a turn,
    // so the SAME maneuver would otherwise buzz over and over. We remember the last
    // turn we buzzed and ignore repeats of it within a short window.
    private var lastDirection: Direction = Direction.NONE
    private var lastBuzzAtMs: Long = 0L
    private val repeatSuppressMs = 8000L   // tune this: lower = more eager, higher = fewer repeats

    override fun onListenerConnected() {
        Log.d(TAG, "Notification access granted — listener connected.")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != MAPS_PACKAGE) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        // Maps usually puts the maneuver ("Turn left onto …") in the title and
        // distance/ETA in the text. We scan all fields to be safe.
        val combined = listOf(title, text, subText, bigText)
            .filter { it.isNotBlank() }
            .joinToString(" | ")

        if (combined.isBlank()) return
        Log.d(TAG, "Maps notification: $combined")

        when (parseDirection(combined)) {
            Direction.LEFT -> onTurn(Direction.LEFT, combined)
            Direction.RIGHT -> onTurn(Direction.RIGHT, combined)
            Direction.NONE -> { /* arrival, continue straight, rerouting, etc. */ }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName == MAPS_PACKAGE) {
            Log.d(TAG, "Maps navigation notification removed (navigation likely ended).")
            // Reset so the next trip's first turn always buzzes, even if it's the
            // same direction as the last turn of the previous trip.
            lastDirection = Direction.NONE
            lastBuzzAtMs = 0L
        }
    }

    /**
     * Very small keyword parser. Returns LEFT or RIGHT only when the text
     * clearly mentions one and not the other. Extend this for your language
     * and for "slight"/"sharp"/"keep" variants as needed.
     */
    private fun parseDirection(raw: String): Direction {
        val s = " ${raw.lowercase()} "
        val leftHits = listOf("turn left", "left onto", "keep left", "exit left", " left ")
            .any { s.contains(it) }
        val rightHits = listOf("turn right", "right onto", "keep right", "exit right", " right ")
            .any { s.contains(it) }

        return when {
            leftHits && !rightHits -> Direction.LEFT
            rightHits && !leftHits -> Direction.RIGHT
            else -> Direction.NONE
        }
    }

    private fun onTurn(direction: Direction, detail: String) {
        val now = System.currentTimeMillis()

        // If this is the same turn Maps is just re-posting (distance/ETA ticking
        // down), skip it. A genuinely new maneuver — a different direction, or the
        // same direction after the suppress window — buzzes normally.
        val isJustARepeat = direction == lastDirection && (now - lastBuzzAtMs) < repeatSuppressMs
        if (isJustARepeat) {
            Log.d(TAG, "Same turn ($direction) repeating — not buzzing again.")
            return
        }

        lastDirection = direction
        lastBuzzAtMs = now

        Log.d(TAG, "Buzzing for turn: $direction")
        val ble = BleManager.getInstance(applicationContext)
        val wrist = when (direction) {
            Direction.LEFT -> BleManager.Wrist.LEFT
            Direction.RIGHT -> BleManager.Wrist.RIGHT
            Direction.NONE -> return
        }
        val buzzed = ble.isConnected(wrist)
        ble.buzz(wrist)

        // Record it for the Log screen (one entry per maneuver).
        TurnLogStore.record(direction.name, detail, buzzed)
    }
}