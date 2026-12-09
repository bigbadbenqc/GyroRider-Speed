package com.unihorn.speed

/** Textes français (par défaut) et anglais. La clé est le texte français. */
object Lang {
    var en = false

    fun tr(fr: String): String = if (!en) fr else EN[fr] ?: fr

    private val EN = mapOf(
        "Réglages" to "Settings",
        "Localisation requise" to "Location required",
        "Autorise la localisation pour afficher ta vitesse." to "Allow location to show your speed.",
        "Autoriser" to "Allow",
        "Recherche du signal GPS…" to "Searching for GPS…",
        "Hors limite" to "Over limit",
        "Limite" to "Limit",
        "Aucune limite" to "No limit",
        "Aucune" to "None",
        "Miles par heure (mph)" to "Miles per hour (mph)",
        "Alerte de dépassement" to "Over-limit alert",
        "Son d'alerte" to "Alert sound",
        "Écran allumé" to "Keep screen on",
        "Apparence" to "Appearance",
        "Thème sombre" to "Dark theme",
        "Langue" to "Language",
        "Infos" to "About",
        "Compteur de vitesse GPS pour monoroue, vélo et trottinette." to "GPS speedometer for unicycles, bikes and scooters.",
        "Version" to "Version",
        "Trajet" to "Trip",
        "Monoroue" to "Unicycle",
        "Vélo" to "Bike",
        "Trottinette" to "Scooter",
        "Profil" to "Profile",
        "Historique" to "History",
        "Aucun trajet enregistré" to "No trip recorded",
        "Effacer l'historique" to "Clear history",
        "Distance" to "Distance",
        "Vitesse max" to "Top speed",
        "Vitesse moyenne" to "Average speed",
        "Temps" to "Time",
        "Réinitialiser" to "Reset",
    )
}
