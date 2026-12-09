package com.unihorn.speed

import android.content.Context

/** Réglages mémorisés de Speed. */
class SpeedPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("speed", Context.MODE_PRIVATE)

    companion object {
        const val PROFILE_COUNT = 3
        const val LEVEL_COUNT = 4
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

    /** Vitesse d'un niveau d'alerte du profil, dans l'unité affichée ; 0 = désactivé. */
    fun level(profile: Int, index: Int): Int {
        val legacy = if (index == 0) prefs.getInt("limit$profile", 0) else 0
        return prefs.getInt("lvl${profile}_$index", legacy)
    }

    fun setLevel(profile: Int, index: Int, value: Int) {
        prefs.edit().putInt("lvl${profile}_$index", value.coerceIn(0, 200)).apply()
    }

    /** Alerte visuelle quand on dépasse un niveau. */
    var alert: Boolean
        get() = prefs.getBoolean("alert", true)
        set(value) = prefs.edit().putBoolean("alert", value).apply()

    /** Bip quand on dépasse un niveau. */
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

    /** Index du fond clair choisi (0 à 7). */
    var bgIndex: Int
        get() = prefs.getInt("bg", 0).coerceIn(0, 7)
        set(value) = prefs.edit().putInt("bg", value.coerceIn(0, 7)).apply()

    /** Opacité des bulles, en pourcentage (60 à 100). */
    var bubbleOpacity: Int
        get() = prefs.getInt("bubble", 85).coerceIn(60, 100)
        set(value) = prefs.edit().putInt("bubble", value.coerceIn(60, 100)).apply()

    /** Affichage du compteur : 0 jauge, 1 numérique. */
    var display: Int
        get() = prefs.getInt("display", 0).coerceIn(0, 1)
        set(value) = prefs.edit().putInt("display", value.coerceIn(0, 1)).apply()

    /** Une photo de fond est enregistrée dans le dossier de l'app. */
    var hasBackground: Boolean
        get() = prefs.getBoolean("hasBg", false)
        set(value) = prefs.edit().putBoolean("hasBg", value).apply()

    /** Assombrissement du fond photo, en pourcentage (0 à 80). */
    var imageDim: Int
        get() = prefs.getInt("imageDim", 0).coerceIn(0, 80)
        set(value) = prefs.edit().putInt("imageDim", value.coerceIn(0, 80)).apply()

    var en: Boolean
        get() = prefs.getBoolean("en", false)
        set(value) = prefs.edit().putBoolean("en", value).apply()
}
