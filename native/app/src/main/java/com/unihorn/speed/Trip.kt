package com.unihorn.speed

import android.location.Location

/** Statistiques du trajet en cours (en mémoire, réinitialisables). */
class TripStats {
    var distanceM = 0.0
        private set
    var maxMps = 0f
        private set
    private var startMs = 0L
    private var last: Location? = null

    fun update(loc: Location) {
        if (startMs == 0L) startMs = System.currentTimeMillis()
        // Ignore les points imprécis et le bruit quand on est à l'arrêt.
        if (loc.hasAccuracy() && loc.accuracy > 30f) return
        val prev = last
        if (prev == null) {
            last = loc
        } else {
            val d = prev.distanceTo(loc).toDouble()
            if (d >= 3.0) {
                distanceM += d
                last = loc
            }
        }
        if (loc.hasSpeed() && loc.speed > maxMps) maxMps = loc.speed
    }

    fun reset() {
        distanceM = 0.0
        maxMps = 0f
        startMs = 0L
        last = null
    }

    fun elapsedMs(): Long = if (startMs == 0L) 0L else System.currentTimeMillis() - startMs

    fun avgMps(): Float {
        val seconds = elapsedMs() / 1000.0
        return if (seconds > 0) (distanceM / seconds).toFloat() else 0f
    }
}
