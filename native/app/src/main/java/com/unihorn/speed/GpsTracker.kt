package com.unihorn.speed

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle

/** Vitesse GPS en m/s (null si le signal n'a pas de vitesse). Actif seulement quand l'écran est affiché. */
class GpsTracker(context: Context, private val onLocation: (Location) -> Unit) {
    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var running = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onLocation(location)
        }

        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    /** Démarre le GPS ; intervalMs plus long en mode économie de batterie. */
    @SuppressLint("MissingPermission")
    fun start(intervalMs: Long = 1000L) {
        if (running) return
        running = true
        try {
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, intervalMs, 0f, listener)
        } catch (_: Exception) {
            running = false
        }
    }

    fun stop() {
        if (!running) return
        running = false
        try {
            manager.removeUpdates(listener)
        } catch (_: Exception) {
        }
    }
}
