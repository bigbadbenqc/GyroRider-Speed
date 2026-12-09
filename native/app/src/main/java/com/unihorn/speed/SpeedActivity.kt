package com.unihorn.speed

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.location.Location
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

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

private fun palette(dark: Boolean): Palette =
    if (dark) {
        Palette(
            bg = Color(0xFF17191D), surface = Color(0xFF22252B), surface2 = Color(0xFF2A2E35),
            line = Color(0xFF2F333A), fg = Color(0xFFE9EAEC), muted = Color(0xFF8A8F98),
            primary = Color(0xFFF5A524), primaryInk = Color(0xFF1C1F24), danger = Color(0xFFE0736B),
        )
    } else {
        Palette(
            bg = Color(0xFFF4F5F7), surface = Color(0xFFFFFFFF), surface2 = Color(0xFFE6E9EE),
            line = Color(0xFFDDE1E7), fg = Color(0xFF1C1F24), muted = Color(0xFF6B7079),
            primary = Color(0xFFF5A524), primaryInk = Color(0xFF9A5B00), danger = Color(0xFFB4534B),
        )
    }

private enum class Page { COMPTEUR, REGLAGES, APPARENCE, INFOS, TRAJET, HISTORIQUE }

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

    private fun onSpeed(mps: Float?) {
        speedMps.value = mps
        if (mps == null || !prefs.alert || !prefs.sound || prefs.limit <= 0) return
        if (toDisplay(mps, prefs.mph) > prefs.limit) {
            val now = System.currentTimeMillis()
            if (now - lastBeep > 3000L) {
                lastBeep = now
                tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 250)
            }
        }
    }

    @Composable
    private fun SpeedApp() {
        var page by remember { mutableStateOf(Page.COMPTEUR) }
        var dark by remember { mutableStateOf(prefs.dark) }
        var mph by remember { mutableStateOf(prefs.mph) }
        var limit by remember { mutableStateOf(prefs.limit) }
        var profile by remember { mutableStateOf(prefs.profile) }
        var alert by remember { mutableStateOf(prefs.alert) }
        var sound by remember { mutableStateOf(prefs.sound) }
        var keepAwake by remember { mutableStateOf(prefs.keepAwake) }
        var en by remember { mutableStateOf(prefs.en) }
        Lang.en = en
        val p = palette(dark)
        val mps = speedMps.value
        val granted = hasPermission.value
        val ticks = tripTick.value
        val unit = if (mph) "mph" else "km/h"

        BackHandler(enabled = page != Page.COMPTEUR) {
            page = when (page) {
                Page.HISTORIQUE -> Page.TRAJET
                Page.REGLAGES -> Page.COMPTEUR
                else -> Page.REGLAGES
            }
        }

        CompositionLocalProvider(LocalContentColor provides p.fg) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.bg)
                    .statusBarsPadding()
                    .padding(16.dp)
            ) {
                when (page) {
                    Page.COMPTEUR -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("GyroRider Speed", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(Lang.tr(SpeedPrefs.PROFILE_NAMES[profile]), color = p.muted)
                            }
                            Pill(Lang.tr("Réglages"), p) { page = Page.REGLAGES }
                        }
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            when {
                                !granted -> {
                                    Text(Lang.tr("Localisation requise"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        Lang.tr("Autorise la localisation pour afficher ta vitesse."),
                                        color = p.muted,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Button(onClick = {
                                        permissions.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }) { Text(Lang.tr("Autoriser")) }
                                }
                                mps == null -> Text(Lang.tr("Recherche du signal GPS…"), color = p.muted)
                                else -> {
                                    val shown = toDisplay(mps, mph)
                                    val over = alert && limit > 0 && shown > limit
                                    Text(
                                        shown.roundToInt().toString(),
                                        fontSize = 150.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (over) p.danger else p.fg
                                    )
                                    Text(unit, fontSize = 22.sp, color = p.muted)
                                    if (over) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(Lang.tr("Hors limite"), color = p.danger, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Text(
                            if (limit > 0) "${Lang.tr("Limite")} : $limit $unit" else Lang.tr("Aucune limite"),
                            color = p.muted,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Page.REGLAGES -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Header(Lang.tr("Réglages"), p)
                            Bubble(p) {
                                Text(Lang.tr("Profil"), fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SpeedPrefs.PROFILE_NAMES.forEachIndexed { index, name ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (index == profile) p.primary else p.surface2,
                                            border = BorderStroke(1.dp, p.line),
                                            modifier = Modifier.clickable {
                                                profile = index
                                                prefs.profile = index
                                                limit = prefs.limit
                                            }
                                        ) {
                                            Text(
                                                Lang.tr(name),
                                                color = if (index == profile) p.primaryInk else p.fg,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Bubble(p) {
                                SwitchRow(Lang.tr("Miles par heure (mph)"), mph, p) {
                                    mph = it
                                    prefs.mph = it
                                }
                            }
                            Bubble(p) {
                                Text(Lang.tr("Limite") + " : " + if (limit > 0) "$limit $unit" else Lang.tr("Aucune"))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        limit = (limit - 5).coerceAtLeast(0)
                                        prefs.limit = limit
                                    }) { Text("−5") }
                                    OutlinedButton(onClick = {
                                        limit = (limit + 5).coerceAtMost(200)
                                        prefs.limit = limit
                                    }) { Text("+5") }
                                    TextButton(onClick = {
                                        limit = 0
                                        prefs.limit = 0
                                    }) { Text(Lang.tr("Aucune")) }
                                }
                            }
                            Bubble(p) {
                                SwitchRow(Lang.tr("Alerte de dépassement"), alert, p) {
                                    alert = it
                                    prefs.alert = it
                                }
                                SwitchRow(Lang.tr("Son d'alerte"), sound, p) {
                                    sound = it
                                    prefs.sound = it
                                }
                                SwitchRow(Lang.tr("Écran allumé"), keepAwake, p) {
                                    keepAwake = it
                                    prefs.keepAwake = it
                                    applyKeepAwake(it)
                                }
                            }
                            Bubble(p, onClick = { page = Page.TRAJET }) {
                                Text(Lang.tr("Trajet"), fontWeight = FontWeight.Bold)
                            }
                            Bubble(p, onClick = { page = Page.APPARENCE }) {
                                Text(Lang.tr("Apparence"), fontWeight = FontWeight.Bold)
                            }
                            Bubble(p, onClick = { page = Page.INFOS }) {
                                Text(Lang.tr("Infos"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Page.TRAJET -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Header(Lang.tr("Trajet"), p)
                            Bubble(p) {
                                val dist = if (mph) trip.distanceM / 1609.344 else trip.distanceM / 1000.0
                                Text(Lang.tr("Distance") + " : " + "%.2f".format(dist) + " " + (if (mph) "mi" else "km"))
                                Text(Lang.tr("Vitesse max") + " : " + "%.0f".format(toDisplay(trip.maxMps, mph)) + " " + unit)
                                Text(Lang.tr("Vitesse moyenne") + " : " + "%.0f".format(toDisplay(trip.avgMps(), mph)) + " " + unit)
                                Text(Lang.tr("Temps") + " : " + formatDuration(trip.elapsedMs()))
                            }
                            Bubble(p, onClick = { page = Page.HISTORIQUE }) {
                                Text(Lang.tr("Historique"), fontWeight = FontWeight.Bold)
                            }
                            Button(onClick = {
                                if (trip.distanceM > 0.0 || trip.elapsedMs() > 0L) {
                                    history.add(
                                        TripHistory.Entry(
                                            System.currentTimeMillis(),
                                            trip.distanceM,
                                            trip.maxMps,
                                            trip.elapsedMs()
                                        )
                                    )
                                }
                                trip.reset()
                                tripTick.value++
                            }) { Text(Lang.tr("Réinitialiser")) }
                        }
                    }

                    Page.HISTORIQUE -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Header(Lang.tr("Historique"), p)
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
                                Button(onClick = {
                                    history.clear()
                                    tripTick.value++
                                }) { Text(Lang.tr("Effacer l'historique")) }
                            }
                        }
                    }

                    Page.APPARENCE -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Header(Lang.tr("Apparence"), p)
                            Bubble(p) {
                                SwitchRow(Lang.tr("Thème sombre"), dark, p) {
                                    dark = it
                                    prefs.dark = it
                                }
                                SwitchRow(Lang.tr("Langue") + " : English", en, p) {
                                    en = it
                                    prefs.en = it
                                    Lang.en = it
                                }
                            }
                        }
                    }

                    Page.INFOS -> {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Header(Lang.tr("Infos"), p)
                            Bubble(p) {
                                Text("GyroRider Speed", fontWeight = FontWeight.Bold)
                                Text(Lang.tr("Version") + " 0.1.0-kotlin", color = p.muted)
                                Text(
                                    Lang.tr("Compteur de vitesse GPS pour monoroue, vélo et trottinette."),
                                    color = p.muted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private val locationPermissionsLabel = Unit

    @Composable
    private fun Header(title: String, p: Palette) {
        Text(
            title,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun Pill(text: String, p: Palette, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = p.surface2,
        border = BorderStroke(1.dp, p.line),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(text, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
    }
}

@Composable
private fun Bubble(p: Palette, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = p.surface,
        border = BorderStroke(1.dp, p.line)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
