package com.unihorn.speed

import android.content.Context

/** Réglages mémorisés de Speed. */
class SpeedPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("speed", Context.MODE_PRIVATE)

    companion object {
        const val LEVEL_COUNT = 4
        const val MAX_PROFILES = 6
        val PROFILE_NAMES = listOf("Monoroue", "Vélo", "Trottinette")
    }

    /** Noms des profils : les trois par défaut, plus ceux créés par l'utilisateur. */
    fun profileNames(): List<String> =
        prefs.getString("names", null)?.split("|")?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
            ?: PROFILE_NAMES

    /** Ajoute un profil et renvoie son index, ou -1 si la limite est atteinte. */
    fun addProfile(name: String): Int {
        val current = profileNames().toMutableList()
        if (current.size >= MAX_PROFILES) return -1
        current.add(name.replace("|", "/"))
        prefs.edit().putString("names", current.joinToString("|")).apply()
        return current.size - 1
    }

    /** Miles par heure au lieu de km/h. */
    var mph: Boolean
        get() = prefs.getBoolean("mph", false)
        set(value) = prefs.edit().putBoolean("mph", value).apply()

    /** Profil de véhicule actif (0 monoroue, 1 vélo, 2 trottinette). */
    var profile: Int
        get() = prefs.getInt("profile", 0).coerceIn(0, profileNames().size - 1)
        set(value) = prefs.edit().putInt("profile", value.coerceIn(0, profileNames().size - 1)).apply()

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

    /** Fond clair choisi : « auto » (thème saisonnier) ou le nom d'un fond, comme dans Horn. */
    var preset: String
        get() = prefs.getString("preset", null) ?: "auto"
        set(value) = prefs.edit().putString("preset", value).apply()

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

    /** Page blanche avec le logo au démarrage. */
    var intro: Boolean
        get() = prefs.getBoolean("intro", true)
        set(value) = prefs.edit().putBoolean("intro", value).apply()

    /** Mode économie de batterie : mise à jour du GPS moins souvent. */
    var batterySaver: Boolean
        get() = prefs.getBoolean("battery", false)
        set(value) = prefs.edit().putBoolean("battery", value).apply()

    var en: Boolean
        get() = prefs.getBoolean("en", false)
        set(value) = prefs.edit().putBoolean("en", value).apply()
}
