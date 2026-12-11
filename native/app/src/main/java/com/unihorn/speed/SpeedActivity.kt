package com.unihorn.speed

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.location.Location
import android.net.Uri
import android.widget.Toast
import java.io.File
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.delay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.unihorn.shared.BatterySaver
import com.unihorn.shared.ui.Bubble
import com.unihorn.shared.ui.ChoiceChip
import com.unihorn.shared.ui.MenuRow
import com.unihorn.shared.ui.Palette
import com.unihorn.shared.ui.SubHeader
import com.unihorn.shared.ui.SwitchRow
import com.unihorn.shared.SettingsBackup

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

private const val BG_FILE = "speed_bg.jpg"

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
    private val imageTick = mutableStateOf(0)

    private val exportSettings = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) exportTo(uri) }

    private val importSettings = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) importFrom(uri) }

    /** Intervalle du GPS : plus long quand l'économie de batterie est active. */
    private fun gpsInterval(): Long =
        if (BatterySaver.isActive(this, prefs.batterySaver)) 3000L else 1000L

    private fun exportTo(uri: Uri) {
        try {
            val json = SettingsBackup.exportJson(this, listOf("speed"))
            contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            Toast.makeText(this, Lang.tr("Réglages exportés."), Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, Lang.tr("Export impossible."), Toast.LENGTH_SHORT).show()
        }
    }

    private fun importFrom(uri: Uri) {
        try {
            val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Fichier vide")
            SettingsBackup.importJson(this, json, listOf("speed"))
            Toast.makeText(this, Lang.tr("Réglages importés."), Toast.LENGTH_SHORT).show()
            recreate()
        } catch (_: Exception) {
            Toast.makeText(this, Lang.tr("Fichier de réglages invalide."), Toast.LENGTH_SHORT).show()
        }
    }

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) saveBackground(uri)
    }

    private val permissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission.value = locationGranted()
        if (hasPermission.value) gps.start(gpsInterval())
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
        if (locationGranted()) gps.start(gpsInterval())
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

    private fun saveBackground(uri: Uri) {
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                File(filesDir, BG_FILE).outputStream().use { input.copyTo(it) }
            }
            prefs.hasBackground = true
            imageTick.value++
        } catch (_: Exception) {
            Toast.makeText(this, Lang.tr("Image impossible à charger."), Toast.LENGTH_SHORT).show()
        }
    }

    private fun removeBackground() {
        File(filesDir, BG_FILE).delete()
        prefs.hasBackground = false
        imageTick.value++
    }

    private fun loadBackground(): ImageBitmap? {
        if (!prefs.hasBackground) return null
        val file = File(filesDir, BG_FILE)
        if (!file.exists()) return null
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        return BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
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
        var intro by remember { mutableStateOf(prefs.intro) }
        var batterySaver by remember { mutableStateOf(prefs.batterySaver) }
        var display by remember { mutableStateOf(prefs.display) }
        var names by remember { mutableStateOf(prefs.profileNames()) }
        var newProfile by remember { mutableStateOf(false) }
        var imageDim by remember { mutableStateOf(prefs.imageDim) }
        val background = remember(imageTick.value) { loadBackground() }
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

        if (newProfile) {
            var draft by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { newProfile = false },
                title = { Text(Lang.tr("Nouveau profil")) },
                text = {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(20) },
                        singleLine = true,
                        label = { Text(Lang.tr("Nom du profil")) }
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = draft.isNotBlank(),
                        onClick = {
                            val index = prefs.addProfile(draft.trim())
                            if (index >= 0) {
                                names = prefs.profileNames()
                                profile = index
                                prefs.profile = index
                                levels = readLevels(index)
                            } else {
                                Toast.makeText(this@SpeedActivity, Lang.tr("Maximum de profils atteint."), Toast.LENGTH_SHORT).show()
                            }
                            newProfile = false
                        }
                    ) { Text(Lang.tr("Créer")) }
                },
                dismissButton = {
                    TextButton(onClick = { newProfile = false }) { Text(Lang.tr("Annuler")) }
                }
            )
        }

        MaterialTheme(colorScheme = speedScheme(p, dark)) {
            CompositionLocalProvider(LocalContentColor provides p.fg) {
              Box(modifier = Modifier.fillMaxSize().background(p.bg)) {
                if (background != null) {
                    Image(
                        bitmap = background,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = imageDim / 100f)))
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (tabPage) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(p.surface, RoundedCornerShape(10.dp))
                                    .border(BorderStroke(1.dp, p.line), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                GyroLogo(logoSize = 26.dp, track = p.line, accent = p.primary)
                            }
                            Text(
                                "GyroRider Speed",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                modifier = Modifier.weight(1f).padding(start = 12.dp)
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
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape)
                                    .background(p.surface2).border(1.dp, p.line, CircleShape)
                                    .clickable { page = Page.REGLAGES }
                                    .semantics { contentDescription = Lang.tr("Réglages") },
                                contentAlignment = Alignment.Center
                            ) { GearIcon(size = 20.dp, color = p.fg) }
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
                                val number = when {
                                    shown == null -> "--"
                                    display == 1 -> "%.1f".format(shown)
                                    else -> shown.roundToInt().toString()
                                }
                                val numberColor = if (level >= 0) p.danger else p.fg
                                if (display == 1) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            number,
                                            fontSize = 150.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = numberColor
                                        )
                                        Text(unit.uppercase(), fontSize = 16.sp, color = p.muted)
                                    }
                                } else {
                                    Gauge(
                                        fraction = ((shown ?: 0f) / (if (mph) 50f else 80f)).coerceIn(0f, 1f),
                                        over = level >= 0,
                                        p = p
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                number,
                                                fontSize = 80.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = numberColor
                                            )
                                            Text(unit.uppercase(), fontSize = 14.sp, color = p.muted)
                                        }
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
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Bubble(p, onClick = { page = Page.COMPTEUR_REG }) {
                                        RowTitle(Lang.tr("Compteur"), Lang.tr("Affichage, unité, écran allumé"), p) { Pictogram(1, 22.dp, p.primary) }
                                    }
                                    Bubble(p, onClick = { page = Page.ALERTES }) {
                                        RowTitle(Lang.tr("Alertes"), Lang.tr("Profils et vitesses d'alerte"), p) { Pictogram(2, 22.dp, p.primary) }
                                    }
                                    Bubble(p, onClick = { page = Page.APPARENCE }) {
                                        RowTitle(Lang.tr("Apparence"), Lang.tr("Fond, couleurs, transparence"), p) { Pictogram(6, 22.dp, p.primary) }
                                    }
                                    Bubble(p, onClick = { page = Page.INFOS }) {
                                        RowTitle(Lang.tr("Infos"), Lang.tr("Version et aide"), p) { Pictogram(8, 22.dp, p.primary) }
                                    }
                                }
                            }

                            Page.COMPTEUR_REG -> {
                                SubHeader(Lang.tr("Compteur"), p) { page = Page.REGLAGES }
                                Bubble(p) {
                                    Text(Lang.tr("Affichage"), fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ChoiceChip(Lang.tr("Jauge"), display == 0, p, Modifier.weight(1f)) {
                                            display = 0
                                            prefs.display = 0
                                        }
                                        ChoiceChip(Lang.tr("Numérique"), display == 1, p, Modifier.weight(1f)) {
                                            display = 1
                                            prefs.display = 1
                                        }
                                    }
                                }
                                Bubble(p) {
                                    Text(Lang.tr("Unité"), fontWeight = FontWeight.Medium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ChoiceChip("km/h", !mph, p, Modifier.weight(1f)) {
                                            mph = false
                                            prefs.mph = false
                                        }
                                        ChoiceChip("mph", mph, p, Modifier.weight(1f)) {
                                            mph = true
                                            prefs.mph = true
                                        }
                                    }
                                }
                                Bubble(p) {
                                    SwitchRow(Lang.tr("Garder l'écran allumé"), keepAwake, p) {
                                        keepAwake = it
                                        prefs.keepAwake = it
                                        applyKeepAwake(it)
                                    }
                                    Text(
                                        Lang.tr("Empêche la mise en veille lorsque l'appareil le permet."),
                                        fontSize = 12.sp,
                                        color = p.muted
                                    )
                                    SwitchRow(Lang.tr("Économie de batterie"), batterySaver, p) {
                                        batterySaver = it
                                        prefs.batterySaver = it
                                        if (locationGranted()) {
                                            gps.stop()
                                            gps.start(gpsInterval())
                                        }
                                    }
                                    Text(
                                        Lang.tr("Le GPS se met à jour moins souvent pour économiser la batterie."),
                                        fontSize = 12.sp,
                                        color = p.muted
                                    )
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
                                                Lang.tr(names[profile]),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("▾", color = p.muted)
                                        }
                                    }
                                    DropdownMenu(expanded = profileMenu, onDismissRequest = { profileMenu = false }) {
                                        names.forEachIndexed { index, name ->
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
                                Button(
                                    onClick = {
                                        Toast.makeText(this@SpeedActivity, Lang.tr("Profil enregistré"), Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.primaryInk),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(Lang.tr("Enregistrer le profil")) }
                                OutlinedButton(
                                    onClick = { newProfile = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(Lang.tr("Nouveau profil")) }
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
                                Text(Lang.tr("Fond photo").uppercase(), fontSize = 13.sp, color = p.muted)
                                OutlinedButton(
                                    onClick = { pickImage.launch("image/*") },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(Lang.tr("Ajouter une image")) }
                                if (background != null) {
                                    TextButton(
                                        onClick = {
                                            removeBackground()
                                        }
                                    ) { Text(Lang.tr("Retirer l'image")) }
                                    Bubble(p) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                Lang.tr("Assombrir le fond"),
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text("$imageDim %", color = p.muted)
                                        }
                                        Slider(
                                            value = imageDim.toFloat(),
                                            onValueChange = {
                                                imageDim = it.roundToInt()
                                                prefs.imageDim = imageDim
                                            },
                                            valueRange = 0f..80f
                                        )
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
                                    Text(
                                        "GyroRider Speed",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        Lang.tr("Version") + " 0.1.0-kotlin",
                                        color = p.muted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        Lang.tr("Compteur de vitesse GPS pour monoroue, vélo et trottinette."),
                                        color = p.muted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Bubble(p) {
                                    Text(Lang.tr("Sauvegarde"), fontWeight = FontWeight.Medium)
                                    Text(
                                        Lang.tr("Enregistre tes réglages dans un fichier, pour les retrouver après une réinstallation ou sur un autre téléphone."),
                                        fontSize = 12.sp,
                                        color = p.muted
                                    )
                                    OutlinedButton(
                                        onClick = { exportSettings.launch("gyrorider-speed-reglages.json") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(Lang.tr("Exporter les réglages")) }
                                    OutlinedButton(
                                        onClick = { importSettings.launch(arrayOf("application/json", "text/plain")) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(Lang.tr("Importer les réglages")) }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = p.surface,
                                    border = BorderStroke(1.dp, p.line),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        MenuRow(Lang.tr("Aide"), Lang.tr("Bientôt disponible"), p, false) {
                                            Toast.makeText(this@SpeedActivity, Lang.tr("Bientôt disponible"), Toast.LENGTH_SHORT).show()
                                        }
                                        MenuRow(Lang.tr("Confidentialité"), Lang.tr("Bientôt disponible"), p, false) {
                                            Toast.makeText(this@SpeedActivity, Lang.tr("Bientôt disponible"), Toast.LENGTH_SHORT).show()
                                        }
                                        MenuRow(Lang.tr("Code source"), "GitHub", p, true) {
                                            startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/bigbadbenqc/gyrorider-speed"))
                                            )
                                        }
                                    }
                                }
                                Bubble(p) {
                                    SwitchRow(Lang.tr("Introduction au démarrage"), intro, p) {
                                        intro = it
                                        prefs.intro = it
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
              var introShown by rememberSaveable { mutableStateOf(prefs.intro) }
              LaunchedEffect(Unit) {
                  delay(1400)
                  introShown = false
              }
              AnimatedVisibility(
                  visible = introShown,
                  modifier = Modifier.fillMaxSize(),
                  exit = fadeOut(animationSpec = tween(450))
              ) {
                  SplashPage()
              }
              }
            }
        }
    }
}

/** Page blanche de démarrage avec le logo, comme la maquette. */
@Composable
private fun SplashPage() {
    Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        GyroLogo(logoSize = 168.dp, track = Color(0xFFCDD3DC), accent = Color(0xFFF5A524))
    }
}

/** Logo GyroRider Speed : jauge en arc, partie colorée et aiguille. */
@Composable
private fun GyroLogo(logoSize: Dp, track: Color, accent: Color) {
    Canvas(modifier = Modifier.size(logoSize)) {
        val k = size.width / 64f
        fun pt(x: Float, y: Float) = Offset(x * k, y * k)
        val stroke = 3.5f * k
        drawArc(
            color = track, startAngle = 135f, sweepAngle = 270f, useCenter = false,
            topLeft = pt(8f, 16f), size = Size(48f * k, 48f * k),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = accent, startAngle = 135f, sweepAngle = 154f, useCenter = false,
            topLeft = pt(8f, 16f), size = Size(48f * k, 48f * k),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(color = accent, start = pt(32f, 40f), end = pt(44f, 26f), strokeWidth = 3.2f * k, cap = StrokeCap.Round)
        drawCircle(color = accent, radius = 3.5f * k, center = pt(32f, 40f))
    }
}

@Composable
private fun TabBar(current: Page, p: Palette, onPick: (Page) -> Unit) {
    val tabs = listOf(Page.COMPTEUR to "Compteur", Page.REGLAGES to "Réglages")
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

/** Rangée de réglages au style de Horn : titre, sous-titre et pictogramme dans un disque. */
@Composable
private fun RowTitle(title: String, subtitle: String, p: Palette, icon: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(p.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { icon() }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = p.muted)
        }
    }
}

/** Schéma Material comme dans Horn : mêmes couleurs que le fond, les bulles et le texte. */
private fun speedScheme(p: Palette, dark: Boolean): ColorScheme =
    if (dark) darkColorScheme(
        primary = p.primary, onPrimary = p.primaryInk, background = p.bg, onBackground = p.fg,
        surface = p.surface, onSurface = p.fg, surfaceVariant = p.surface2,
        onSurfaceVariant = p.muted, outline = p.line,
    ) else lightColorScheme(
        primary = p.primary, onPrimary = p.primaryInk, background = p.bg, onBackground = p.fg,
        surface = p.surface, onSurface = p.fg, surfaceVariant = p.surface2,
        onSurfaceVariant = p.muted, outline = p.line,
    )
