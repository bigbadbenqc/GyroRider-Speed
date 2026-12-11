package com.unihorn.speed

import androidx.compose.ui.graphics.Color
import com.unihorn.shared.ui.Palette
import android.graphics.Color as AndroidColor
import java.time.LocalDate

/**
 * Thème saisonnier du jour (mode « Automatique ») :
 * Saint-Valentin (1 au 14 février), hiver (décembre à février), Noël (15 au 26 décembre),
 * Québec (24 juin), Canada (1er juillet), Halloween (15 au 31 octobre), sinon le fond par défaut.
 */
fun seasonalPreset(today: LocalDate = LocalDate.now()): String {
    val m = today.monthValue
    val d = today.dayOfMonth
    return when {
        m == 6 && d == 24 -> "quebec"
        m == 7 && d == 1 -> "canada"
        m == 2 && d <= 14 -> "valentin"
        m == 10 && d >= 15 -> "halloween"
        m == 12 && d in 15..26 -> "noel"
        m == 12 || m <= 2 -> "hiver"
        else -> "default"
    }
}

object Presets {
    /** Fonds proposés en thème clair, dans l'ordre de la maquette. */
    val names = listOf(
        "auto", "default", "blanc", "sable", "sauge", "beige", "gris", "ardoise", "rose",
        "valentin", "halloween", "hiver", "noel", "quebec", "canada",
    )

    private val table: Map<String, List<String>> = mapOf(
        "default" to listOf("#FFFFFF", "#FFFFFF", "#E6E9EE", "#DDE1E7", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "blanc" to listOf("#F4F5F7", "#FFFFFF", "#F4F5F7", "#E6E9EE", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "sable" to listOf("#F7F3EA", "#FFFFFF", "#EFE8D8", "#E4DDCD", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "sauge" to listOf("#E8F0EA", "#FFFFFF", "#D9E6DC", "#CFDDD2", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "beige" to listOf("#F3ECE2", "#FFFFFF", "#E8DCCB", "#E2D6C4", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "gris" to listOf("#E6E9EE", "#FFFFFF", "#D9DEE6", "#CDD3DC", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "ardoise" to listOf("#EEF2F7", "#FFFFFF", "#E0E8F2", "#D3DDEA", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "rose" to listOf("#F6EEF0", "#FFFFFF", "#EEDDE2", "#E7D3D9", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        // Thèmes saisonniers : hiver (bleu glacé) et Québec (bleu fleurdelisé).
        "hiver" to listOf("#E4F0F8", "#FFFFFF", "#D2E6F3", "#BCD6E8", "#1B2A38", "#5C7185", "#3FA9D8", "#0B2B3D"),
        "quebec" to listOf("#E9EEF8", "#FFFFFF", "#DCE4F4", "#C5D1EA", "#1C1F24", "#5A6478", "#1F4FA3", "#FFFFFF"),
        "valentin" to listOf("#FDF0F3", "#FFFFFF", "#F9DDE5", "#F0C4D0", "#3A1A24", "#8A5A69", "#E0457B", "#FFFFFF"),
        "halloween" to listOf("#FFF3E6", "#FFFFFF", "#FBE0C4", "#F0C49A", "#2B1A0E", "#7A5A3E", "#E8731A", "#1C1F24"),
        "noel" to listOf("#EEF6EE", "#FFFFFF", "#DCEDDC", "#BBD9BB", "#173A1E", "#557A5A", "#C8102E", "#FFFFFF"),
        "canada" to listOf("#FFF5F5", "#FFFFFF", "#FBE3E3", "#F2C4C4", "#3A1212", "#7A4A4A", "#D52B1E", "#FFFFFF"),
    )

    /** Thème sombre (indépendant des fonds clairs). */
    val dark = Palette(
        bg = Color(0xFF17191D),
        surface = Color(0xFF22252B),
        surface2 = Color(0xFF2A2E35),
        line = Color(0xFF2F333A),
        fg = Color(0xFFE9EAEC),
        muted = Color(0xFF8A8F98),
        primary = Color(0xFFF5A524),
        primaryInk = Color(0xFF1C1F24),
    )

    fun palette(name: String): Palette {
        val c = (table[name] ?: table.getValue("default")).map { Color(AndroidColor.parseColor(it)) }
        return Palette(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
    }
}
