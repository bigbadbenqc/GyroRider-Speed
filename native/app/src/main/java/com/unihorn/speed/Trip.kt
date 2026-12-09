package com.unihorn.speed

import android.content.SharedPreferences
import android.location.Location

/**
 * Statistiques du trajet, sauvegardées entre deux ouvertures de l'appli.
 * Le temps n'est compté que pendant que le GPS suit le trajet (écran affiché).
 */
class TripStats(private val prefs: SharedPreferences) {
    var distanceM = prefs.getFloat("dist", 0f).toDouble()
        private set
    var maxMps = prefs.getFloat("max", 0f)
        private set
    private var elapsed = prefs.getLong("elapsed", 0L)
    private var lastUpdate = 0L
    private var lastSave = 0L
    private var last: Location? = null

    fun update(loc: Location) {
        val now = System.currentTimeMillis()
        // Un écart de plus de 10 s (signal perdu) ne compte pas comme temps de roulage.
        if (lastUpdate > 0L) elapsed += minOf(now - lastUpdate, 10_000L)
        lastUpdate = now
        // Ignore les points imprécis et le bruit quand on est à l'arrêt.
        if (!loc.hasAccuracy() || loc.accuracy <= 30f) {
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
        if (now - lastSave > 5_000L) save()
    }

    /** Écrit les statistiques (appelé régulièrement et à la mise en pause). */
    fun save() {
        lastSave = System.currentTimeMillis()
        prefs.edit()
            .putFloat("dist", distanceM.toFloat())
            .putFloat("max", maxMps)
            .putLong("elapsed", elapsed)
            .apply()
    }

    fun reset() {
        distanceM = 0.0
        maxMps = 0f
        elapsed = 0L
        lastUpdate = 0L
        last = null
        prefs.edit().clear().apply()
    }

    fun elapsedMs(): Long = elapsed

    fun avgMps(): Float {
        val seconds = elapsed / 1000.0
        return if (seconds > 0) (distanceM / seconds).toFloat() else 0f
    }
}
