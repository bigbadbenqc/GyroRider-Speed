package com.unihorn.speed

import android.content.Context

/** Réglages mémorisés de Speed. */
class SpeedPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("speed", Context.MODE_PRIVATE)

    companion object {
        const val PROFILE_COUNT = 3
        val PROFILE_NAMES = listOf("Monoroue", "Vélo", "Trottinette")
    }

    /** Miles par heure au lieu de km/h. */
    var mph: Boolean
        get() = prefs.getBoolean("mph", false)
        set(value) = prefs.edit().putBoolean("mph", value).apply()

    /** Profil de véhicule actif (0 monoroue, 1 vélo, 2 trottinette). */
    var profile: Int
        get() = prefs.getInt("profile", 0).coerceIn(0, PROFILE_COUNT - 1)
        set(value) = prefs.edit().putInt("profile", value.coerceIn(0, PROFILE_COUNT - 1)).apply()

    /** Limite de vitesse du profil actif dans l'unité affichée ; 0 = aucune limite. */
    var limit: Int
        get() = prefs.getInt("limit$profile", 0)
        set(value) = prefs.edit().putInt("limit$profile", value.coerceIn(0, 200)).apply()

    /** Alerte visuelle quand on dépasse la limite. */
    var alert: Boolean
        get() = prefs.getBoolean("alert", true)
        set(value) = prefs.edit().putBoolean("alert", value).apply()

    /** Bip quand on dépasse la limite. */
    var sound: Boolean
        get() = prefs.getBoolean("sound", true)
        set(value) = prefs.edit().putBoolean("sound", value).apply()

    /** Écran qui reste allumé pendant l'affichage. */
    var keepAwake: Boolean
        get() = prefs.getBoolean("keep", true)
        set(value) = prefs.edit().putBoolean("keep", value).apply()

    var dark: Boolean
        get() = prefs.getBoolean("dark", false)
        set(value) = prefs.edit().putBoolean("dark", value).apply()

    var en: Boolean
        get() = prefs.getBoolean("en", false)
        set(value) = prefs.edit().putBoolean("en", value).apply()
}
