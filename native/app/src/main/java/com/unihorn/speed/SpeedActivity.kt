package com.unihorn.speed

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Fonds clairs proposés dans Apparence (mêmes teintes que la maquette). */
private val BACKGROUNDS = listOf(
    0xFFF4F5F7, 0xFFFFFFFF, 0xFFF7F3EA, 0xFFE8F0EA,
    0xFFF3ECE2, 0xFFE6E9EE, 0xFFEEF2F7, 0xFFF6EEF0,
)

/** Son joué par niveau d'alerte. */
private val BEEPS = listOf(
    ToneGenerator.TONE_PROP_BEEP,
    ToneGenerator.TONE_PROP_BEEP2,
    ToneGenerator.TONE_PROP_ACK,
    ToneGenerator.TONE_PROP_NACK,
)

/** Couleurs de la maquette Speed (thème clair et sombre). */
data class Palette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val fg: Color,
    val muted: Color,
    val primary: Color,
    val primaryInk: Color,
    val danger: Color,
)

private fun palette(dark: Boolean, bgIndex: Int, bubbleAlpha: Float): Palette =
    if (dark) {
        Palette(
            bg = Color(0xFF17191D),
            surface = Color(0xFF22252B).copy(alpha = bubbleAlpha),
            surface2 = Color(0xFF2A2E35), line = Color(0xFF2F333A),
            fg = Color(0xFFE9EAEC), muted = Color(0xFF8A8F98),
            primary = Color(0xFFF5A524), primaryInk = Color(0xFF1C1F24),
            danger = Color(0xFFE0736B),
        )
    } else {
        Palette(
            bg = Color(BACKGROUNDS[bgIndex.coerceIn(0, BACKGROUNDS.lastIndex)]),
            surface = Color(0xFFFFFFFF).copy(alpha = bubbleAlpha),
            surface2 = Color(0xFFE6E9EE), line = Color(0xFFDDE1E7),
            fg = Color(0xFF1C1F24), muted = Color(0xFF6B7079),
            primary = Color(0xFFF5A524), primaryInk = Color(0xFF1C1F24),
            danger = Color(0xFFB4534B),
        )
    }

private enum class Page { COMPTEUR, REGLAGES, INFOS, COMPTEUR_REG, ALERTES, APPARENCE, HISTORIQUE }

class SpeedActivity : ComponentActivity() {
    private lateinit var prefs: SpeedPrefs
    private lateinit var gps: GpsTracker
    private val speedMps = mutableStateOf<Float?>(null)
    private val hasPermission = mutableStateOf(false)
    private lateinit var trip: TripStats
    private lateinit var history: TripHistory
    private val tripTick = mutableStateOf(0)
    private var tone: ToneGenerator? = null
    private var lastBeep = 0L

    private val permissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission.value = locationGranted()
        if (hasPermission.value) gps.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = SpeedPrefs(this)
        trip = TripStats(getSharedPreferences("trip", MODE_PRIVATE))
        history = TripHistory(getSharedPreferences("trip_history", MODE_PRIVATE))
        Lang.en = prefs.en
        gps = GpsTracker(this) { loc -> onLocation(loc) }
        tone = try {
            ToneGenerator(AudioManager.STREAM_ALARM, 80)
        } catch (_: RuntimeException) {
            null
        }
        hasPermission.value = locationGranted()
        setContent { SpeedApp() }
    }

    override fun onResume() {
        super.onResume()
        applyKeepAwake(prefs.keepAwake)
        if (locationGranted()) gps.start()
    }

    override fun onPause() {
        trip.save()
        gps.stop()
        super.onPause()
    }

    override fun onDestroy() {
        gps.stop()
        tone?.release()
        tone = null
        super.onDestroy()
    }

    private fun locationGranted(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun applyKeepAwake(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** Vitesse affichée selon l'unité choisie (km/h ou mph). */
    private fun toDisplay(mps: Float, mph: Boolean): Float =
        if (mph) mps * 2.2369363f else mps * 3.6f

    private fun onLocation(loc: Location) {
        trip.update(loc)
        tripTick.value++
        onSpeed(if (loc.hasSpeed()) loc.speed else null)
    }

    private fun formatDuration(ms: Long): String {
        val s = ms / 1000
        return "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    }

    private fun readLevels(profile: Int): List<Int> =
        List(SpeedPrefs.LEVEL_COUNT) { prefs.level(profile, it) }

    /** Niveau le plus haut dépassé (0 à 3), ou -1 si aucun. */
    private fun exceededLevel(shown: Float): Int {
        var found = -1
        for (i in 0 until SpeedPrefs.LEVEL_COUNT) {
            val limit = prefs.level(prefs.profile, i)
            if (limit > 0 && shown > limit) found = i
        }
        return found
    }

    /**
     * Change un niveau de 5 en gardant l'ordre croissant 1 < 2 < 3 < 4.
     * Un niveau réduit sous le précédent actif se désactive.
     */
    private fun adjustLevel(levels: List<Int>, index: Int, delta: Int, profile: Int): List<Int> {
        val current = levels[index]
        val lower = levels.take(index).filter { it > 0 }.maxOrNull() ?: 0
        val upper = levels.drop(index + 1).filter { it > 0 }.minOrNull() ?: 201
        val next = when {
            delta < 0 -> if (current == 0 || current - 5 <= lower) 0 else current - 5
            current == 0 -> lower + 5
            else -> current + 5
        }
        if (next == current) return levels
        if (delta > 0 && (next >= upper || next > 200)) return levels
        prefs.setLevel(profile, index, next)
        return levels.mapIndexed { i, v -> if (i == index) next else v }
    }

    private fun resetTrip() {
        if (trip.distanceM > 0.0 || trip.elapsedMs() > 0L) {
            history.add(
                TripHistory.Entry(System.currentTimeMillis(), trip.distanceM, trip.maxMps, trip.elapsedMs())
            )
        }
        trip.reset()
        tripTick.value++
    }

    private fun onSpeed(mps: Float?) {
        speedMps.value = mps
        if (mps == null || !prefs.alert || !prefs.sound) return
        val index = exceededLevel(toDisplay(mps, prefs.mph))
        if (index < 0) return
        val now = System.currentTimeMillis()
        if (now - lastBeep > 3000L) {
            lastBeep = now
            tone?.startTone(BEEPS[index], 250)
        }
    }

    @Composable
    private fun SpeedApp() {
        var page by remember { mutableStateOf(Page.COMPTEUR) }
        var dark by remember { mutableStateOf(prefs.dark) }
        var mph by remember { mutableStateOf(prefs.mph) }
        var profile by remember { mutableStateOf(prefs.profile) }
        var levels by remember { mutableStateOf(readLevels(prefs.profile)) }
        var profileMenu by remember { mutableStateOf(false) }
        var alert by remember { mutableStateOf(prefs.alert) }
        var sound by remember { mutableStateOf(prefs.sound) }
        var keepAwake by remember { mutableStateOf(prefs.keepAwake) }
        var en by remember { mutableStateOf(prefs.en) }
        var bgIndex by remember { mutableStateOf(prefs.bgIndex) }
        var bubbleOpacity by remember { mutableStateOf(prefs.bubbleOpacity) }
        Lang.en = en
        val p = palette(dark, bgIndex, bubbleOpacity / 100f)
        val mps = speedMps.value
        val granted = hasPermission.value
        @Suppress("UNUSED_VARIABLE")
        val ticks = tripTick.value
        val unit = if (mph) "mph" else "km/h"
        val shown = mps?.let { toDisplay(it, mph) }
        val level = if (shown != null && alert) exceededLevel(shown) else -1
        val tabPage = page == Page.COMPTEUR || page == Page.REGLAGES || page == Page.INFOS

        BackHandler(enabled = page != Page.COMPTEUR) {
            page = if (page == Page.HISTORIQUE || page == Page.REGLAGES) Page.COMPTEUR else Page.REGLAGES
        }

        CompositionLocalProvider(LocalContentColor provides p.fg) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.bg)
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tabPage) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "GyroRider Speed",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = p.surface,
                            border = BorderStroke(1.dp, p.line),
                            modifier = Modifier.clickable {
                                en = !en
                                prefs.en = en
                            }
                        ) {
                            Text(
                                if (en) "FR" else "EN",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    TabBar(page, p) { page = it }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (page) {
                        Page.COMPTEUR -> {
                            if (!granted) {
                                Bubble(p) {
                                    Text(Lang.tr("Localisation requise"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(Lang.tr("Autorise la localisation pour afficher ta vitesse."), color = p.muted)
                                    Button(onClick = {
                                        permissions.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }) { Text(Lang.tr("Autoriser")) }
                                }
                            } else {
                                Text(
                                    if (mps == null) Lang.tr("Recherche du signal GPS…") else Lang.tr("GPS actif"),
                                    color = p.muted,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Gauge(
                                fraction = ((shown ?: 0f) / (if (mph) 50f else 80f)).coerceIn(0f, 1f),
                                over = level >= 0,
                                p = p
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        shown?.roundToInt()?.toString() ?: "--",
                                        fontSize = 80.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (level >= 0) p.danger else p.fg
                                    )
                                    Text(unit.uppercase(), fontSize = 14.sp, color = p.muted)
                                }
                            }
                            if (level >= 0) {
                                Text(
                                    Lang.tr("Niveau") + " ${level + 1} " + Lang.tr("dépassé"),
                                    color = p.danger,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            val dist = if (mph) trip.distanceM / 1609.344 else trip.distanceM / 1000.0
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard(Lang.tr("Max"), "%.0f %s".format(toDisplay(trip.maxMps, mph), unit), p, Modifier.weight(1f))
                                StatCard(Lang.tr("Moyenne"), "%.0f %s".format(toDisplay(trip.avgMps(), mph), unit), p, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard(Lang.tr("Distance"), "%.2f %s".format(dist, if (mph) "mi" else "km"), p, Modifier.weight(1f))
                                StatCard(Lang.tr("Durée"), formatDuration(trip.elapsedMs()), p, Modifier.weight(1f))
                            }
                            TextButton(onClick = { page = Page.HISTORIQUE }) {
                                Text(Lang.tr("Historique des trajets"))
                            }
                            OutlinedButton(onClick = { resetTrip() }, modifier = Modifier.fillMaxWidth()) {
                                Text(Lang.tr("Réinitialiser"))
                            }
                        }

                        Page.REGLAGES -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surface,
                                border = BorderStroke(1.dp, p.line),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    MenuRow(Lang.tr("Compteur"), Lang.tr("Affichage, unité, écran allumé"), p, false) {
                                        page = Page.COMPTEUR_REG
                                    }
                                    MenuRow(Lang.tr("Alertes"), Lang.tr("Profils et vitesses d'alerte"), p, false) {
                                        page = Page.ALERTES
                                    }
                                    MenuRow(Lang.tr("Apparence"), Lang.tr("Fond, couleurs, transparence"), p, false) {
                                        page = Page.APPARENCE
                                    }
                                    MenuRow(Lang.tr("Infos"), Lang.tr("Version et aide"), p, true) {
                                        page = Page.INFOS
                                    }
                                }
                            }
                        }

                        Page.COMPTEUR_REG -> {
                            SubHeader(Lang.tr("Compteur"), p) { page = Page.REGLAGES }
                            Bubble(p) {
                                SwitchRow(Lang.tr("Miles par heure (mph)"), mph, p) {
                                    mph = it
                                    prefs.mph = it
                                }
                                SwitchRow(Lang.tr("Écran allumé"), keepAwake, p) {
                                    keepAwake = it
                                    prefs.keepAwake = it
                                    applyKeepAwake(it)
                                }
                            }
                        }

                        Page.ALERTES -> {
                            SubHeader(Lang.tr("Alertes de vitesse"), p) { page = Page.REGLAGES }
                            Text(Lang.tr("Profil actif").uppercase(), fontSize = 13.sp, color = p.muted)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = p.surface,
                                    border = BorderStroke(1.dp, p.line),
                                    modifier = Modifier.fillMaxWidth().clickable { profileMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            Lang.tr(SpeedPrefs.PROFILE_NAMES[profile]),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("▾", color = p.muted)
                                    }
                                }
                                DropdownMenu(expanded = profileMenu, onDismissRequest = { profileMenu = false }) {
                                    SpeedPrefs.PROFILE_NAMES.forEachIndexed { index, name ->
                                        DropdownMenuItem(
                                            text = { Text(Lang.tr(name)) },
                                            onClick = {
                                                profile = index
                                                prefs.profile = index
                                                levels = readLevels(index)
                                                profileMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            Text(Lang.tr("Vitesses d'alerte").uppercase(), fontSize = 13.sp, color = p.muted)
                            Bubble(p) {
                                levels.forEachIndexed { index, value ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .background(if (value > 0) p.primary else p.surface2, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${index + 1}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (value > 0) p.primaryInk else p.fg
                                            )
                                        }
                                        Text(
                                            "${Lang.tr("Niveau")} ${index + 1}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            if (value > 0) "$value $unit" else Lang.tr("Désactivé"),
                                            fontSize = 15.sp,
                                            color = if (value > 0) p.fg else p.muted
                                        )
                                        OutlinedButton(
                                            onClick = { levels = adjustLevel(levels, index, -5, profile) },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.size(width = 40.dp, height = 36.dp)
                                        ) { Text("−") }
                                        OutlinedButton(
                                            onClick = { levels = adjustLevel(levels, index, 5, profile) },
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.size(width = 40.dp, height = 36.dp)
                                        ) { Text("+") }
                                    }
                                }
                            }
                            Text(
                                Lang.tr("Laisse un niveau vide pour le désactiver. Chaque niveau joue son propre son. Les niveaux doivent augmenter : 1 < 2 < 3 < 4."),
                                fontSize = 12.sp,
                                color = p.muted
                            )
                            Bubble(p) {
                                SwitchRow(Lang.tr("Alerte de dépassement"), alert, p) {
                                    alert = it
                                    prefs.alert = it
                                }
                                SwitchRow(Lang.tr("Son d'alerte"), sound, p) {
                                    sound = it
                                    prefs.sound = it
                                }
                            }
                        }

                        Page.APPARENCE -> {
                            SubHeader(Lang.tr("Apparence"), p) { page = Page.REGLAGES }
                            Text(Lang.tr("Thème").uppercase(), fontSize = 13.sp, color = p.muted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                ChoiceChip(Lang.tr("Clair"), !dark, p, Modifier.weight(1f)) {
                                    dark = false
                                    prefs.dark = false
                                }
                                ChoiceChip(Lang.tr("Sombre"), dark, p, Modifier.weight(1f)) {
                                    dark = true
                                    prefs.dark = true
                                }
                            }
                            Text(Lang.tr("Fond (thème clair)").uppercase(), fontSize = 13.sp, color = p.muted)
                            for (row in 0 until 2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    for (col in 0 until 4) {
                                        val index = row * 4 + col
                                        val selected = bgIndex == index
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .background(Color(BACKGROUNDS[index]), RoundedCornerShape(12.dp))
                                                .border(
                                                    BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.primary else p.line),
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    bgIndex = index
                                                    prefs.bgIndex = index
                                                }
                                        )
                                    }
                                }
                            }
                            Bubble(p) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        Lang.tr("Opacité des bulles"),
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("$bubbleOpacity %", color = p.muted)
                                }
                                Slider(
                                    value = bubbleOpacity.toFloat(),
                                    onValueChange = {
                                        bubbleOpacity = it.roundToInt()
                                        prefs.bubbleOpacity = bubbleOpacity
                                    },
                                    valueRange = 60f..100f
                                )
                            }
                        }

                        Page.INFOS -> {
                            Bubble(p) {
                                Text("GyroRider Speed", fontWeight = FontWeight.Bold)
                                Text(Lang.tr("Version") + " 0.1.0-kotlin", color = p.muted)
                                Text(
                                    Lang.tr("Compteur de vitesse GPS pour monoroue, vélo et trottinette."),
                                    color = p.muted
                                )
                            }
                            Bubble(p) {
                                SwitchRow(Lang.tr("Langue") + " : English", en, p) {
                                    en = it
                                    prefs.en = it
                                }
                            }
                        }

                        Page.HISTORIQUE -> {
                            SubHeader(Lang.tr("Historique"), p) { page = Page.COMPTEUR }
                            val entries = history.all()
                            if (entries.isEmpty()) {
                                Text(Lang.tr("Aucun trajet enregistré"), color = p.muted)
                            }
                            entries.forEach { e ->
                                Bubble(p) {
                                    Text(
                                        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(e.date)),
                                        fontWeight = FontWeight.Bold
                                    )
                                    val dist = if (mph) e.distanceM / 1609.344 else e.distanceM / 1000.0
                                    Text(Lang.tr("Distance") + " : " + "%.2f".format(dist) + " " + (if (mph) "mi" else "km"))
                                    Text(Lang.tr("Vitesse max") + " : " + "%.0f".format(toDisplay(e.maxMps, mph)) + " " + unit)
                                    Text(Lang.tr("Temps") + " : " + formatDuration(e.elapsedMs))
                                }
                            }
                            if (entries.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        history.clear()
                                        tripTick.value++
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(Lang.tr("Effacer l'historique")) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabBar(current: Page, p: Palette, onPick: (Page) -> Unit) {
    val tabs = listOf(Page.COMPTEUR to "Compteur", Page.REGLAGES to "Réglages", Page.INFOS to "Infos")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.surface2, RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        tabs.forEach { (page, label) ->
            val selected = current == page
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (selected) p.surface else Color.Transparent,
                        RoundedCornerShape(9.dp)
                    )
                    .clickable { onPick(page) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    Lang.tr(label),
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) p.fg else p.muted
                )
            }
        }
    }
}

@Composable
private fun SubHeader(title: String, p: Palette, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.line),
            modifier = Modifier.size(40.dp).clickable(onClick = onBack)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text("‹", fontSize = 22.sp)
            }
        }
        Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp)
    }
}

@Composable
private fun MenuRow(title: String, subtitle: String, p: Palette, last: Boolean, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 13.sp, color = p.muted)
            }
            Text("›", fontSize = 18.sp, color = p.muted)
        }
        if (!last) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.line))
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, p: Palette, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.primary else p.line),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, p: Palette, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.line),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label.uppercase(), fontSize = 12.sp, color = p.muted)
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Jauge en arc de 270° ; la partie remplie suit la vitesse. */
@Composable
private fun Gauge(fraction: Float, over: Boolean, p: Palette, content: @Composable () -> Unit) {
    Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2f
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = p.line,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arc,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (fraction > 0f) {
                drawArc(
                    color = if (over) p.danger else p.primary,
                    startAngle = 135f,
                    sweepAngle = 270f * fraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arc,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
private fun Bubble(p: Palette, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.line)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, p: Palette, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = p.primary,
                checkedThumbColor = p.primaryInk,
            )
        )
    }
}
