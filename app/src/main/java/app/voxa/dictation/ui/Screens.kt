package app.voxa.dictation.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.voxa.dictation.BubbleService
import app.voxa.dictation.BuildConfig
import app.voxa.dictation.Deliver
import app.voxa.dictation.Dictation
import app.voxa.dictation.Entry
import app.voxa.dictation.FileJob
import app.voxa.dictation.MODES
import app.voxa.dictation.PasteAccessibilityService
import app.voxa.dictation.Proc
import app.voxa.dictation.R
import app.voxa.dictation.Snip
import app.voxa.dictation.Store
import app.voxa.dictation.Word
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val TABS = listOf(
    Triple("home", "Home", "home"),
    Triple("files", "Subtitles", "files"),
    Triple("history", "History", "history"),
    Triple("words", "Words", "words"),
    Triple("settings", "Settings", "settings")
)

val LANGS = listOf(
    "en" to "English", "auto" to "Auto", "hi" to "Hindi", "bn" to "Bengali", "ta" to "Tamil",
    "te" to "Telugu", "mr" to "Marathi", "gu" to "Gujarati", "kn" to "Kannada", "ml" to "Malayalam",
    "pa" to "Punjabi", "ur" to "Urdu", "es" to "Spanish", "fr" to "French", "de" to "German",
    "pt" to "Portuguese", "it" to "Italian", "ru" to "Russian", "ar" to "Arabic", "zh" to "Chinese",
    "ja" to "Japanese", "ko" to "Korean", "id" to "Indonesian", "tr" to "Turkish"
)

/* ----------------------------------------------------------------- root */

@Composable
fun Root(onBubbleToggle: (Boolean) -> Unit) {
    var tab by remember { mutableStateOf("home") }
    var showHow by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(Bg).systemBarsPadding()) {
        if (showHow) {
            HowToScreen(onBack = { showHow = false })
        } else {
            Box(Modifier.fillMaxSize().padding(bottom = 96.dp)) {
                when (tab) {
                    "files" -> FilesScreen()
                    "history" -> HistoryScreen()
                    "words" -> WordsScreen()
                    "settings" -> SettingsScreen(onBubbleToggle, onHow = { showHow = true })
                    else -> HomeScreen(onHow = { showHow = true }, onTab = { tab = it })
                }
            }
            BottomBar(tab, Modifier.align(Alignment.BottomCenter)) { tab = it }
        }
    }
}

@Composable
fun BottomBar(tab: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xF2151115))
            .border(1.dp, Line, RoundedCornerShape(30.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TABS.forEach { (id, label, icon) ->
            val on = id == tab
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (on) Color(0xFF2B1424) else Color.Transparent)
                    .clickable { onPick(id) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NavIcon(icon, if (on) Pink else Mute, 21)
                Spacer(Modifier.height(3.dp))
                Text(
                    label,
                    fontSize = 10.sp,
                    color = if (on) Pink else Mute,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

/* ----------------------------------------------------------------- home */

@Composable
fun HomeScreen(onHow: () -> Unit, onTab: (String) -> Unit) {
    val phase = Dictation.phase
    val st = Store.state

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Voxa", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                StatusPill(phase)
            }
        }
        item { TalkPad() }
        if (Dictation.live.isNotBlank()) item { LastTextCard() }
        item { ModeRow() }
        item { StatsStrip() }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, Line, RoundedCornerShape(18.dp))
                    .clickable { onHow() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("How Voxa works", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Text("Nine things you can say", fontSize = 12.sp, color = Mute)
                }
                Text("›", fontSize = 22.sp, color = Pink)
            }
        }
        if (st.hist.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "See all",
                        fontSize = 13.sp,
                        color = Mute,
                        modifier = Modifier.clickable { onTab("history") }.padding(6.dp)
                    )
                }
            }
            items(st.hist.take(2)) { e -> EntryRow(e) }
        }
    }
}

@Composable
fun StatusPill(phase: String) {
    val (label, dot) = when (phase) {
        "rec" -> "Listening" to Pink
        "busy" -> "Working" to Alarm
        else -> "Ready" to Mute
    }
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Plane)
            .border(1.dp, Line, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(7.dp))
        Text(label, fontSize = 12.sp, color = Ink)
    }
}

@Composable
fun TalkPad() {
    val phase = Dictation.phase
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF3D1029), Color(0xFF170B13), Bg),
                    radius = 1300f
                )
            )
            .border(1.dp, Color(0xFF4A1D38), RoundedCornerShape(28.dp))
            .padding(vertical = 26.dp, horizontal = 18.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            BigMic()
            Spacer(Modifier.height(18.dp))
            Text(
                when (phase) {
                    "rec" -> "Listening…"
                    "busy" -> "Working…"
                    else -> "Tap to talk"
                },
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                when (phase) {
                    "rec" -> "Tap again when you are done"
                    "busy" -> Dictation.status
                    else -> "Speak, then tap again. Your words appear in the app you were typing in."
                },
                fontSize = 13.sp,
                color = Mute,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Waveform()
        }
    }
}

@Composable
fun BigMic() {
    val ctx = LocalContext.current
    val phase = Dictation.phase
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ring"
    )
    val scale = if (phase == "rec") ring else 1f
    val bg = when (phase) {
        "rec" -> Color.White
        "busy" -> Color(0xFF6B3554)
        else -> Pink
    }
    val tint = if (phase == "rec") Pink else Color.White

    Box(
        Modifier
            .size(156.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(Color(0x33FF2E93))
            .padding(12.dp)
            .clip(CircleShape)
            .background(bg)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val started = Dictation.phase
                        if (started == "idle") {
                            val t0 = System.currentTimeMillis()
                            Dictation.start(ctx)
                            val released = tryAwaitRelease()
                            if (released && Dictation.phase == "rec" &&
                                System.currentTimeMillis() - t0 > 350
                            ) {
                                Dictation.stop(ctx)
                            }
                        } else if (started == "rec") {
                            tryAwaitRelease()
                            if (Dictation.phase == "rec") Dictation.stop(ctx)
                        } else {
                            tryAwaitRelease()
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_mic),
            contentDescription = if (phase == "rec") "Stop dictation" else "Start dictation",
            tint = tint,
            modifier = Modifier.size(58.dp)
        )
    }
}

@Composable
fun Waveform() {
    val wave = Dictation.wave
    Canvas(Modifier.fillMaxWidth().height(46.dp)) {
        val n = wave.size
        if (n == 0) return@Canvas
        val gap = 3.dp.toPx()
        val w = ((size.width - gap * (n - 1)) / n).coerceAtLeast(1f)
        for (i in 0 until n) {
            val amp = wave[i].coerceIn(0f, 1f)
            val h = (amp * size.height).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
                color = Pink,
                topLeft = Offset(i * (w + gap), (size.height - h) / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f)
            )
        }
    }
}

@Composable
fun LastTextCard() {
    val ctx = LocalContext.current
    VCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Your text", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Spacer(Modifier.weight(1f))
            CopyChip { Deliver.copy(ctx, Dictation.live) }
        }
        Spacer(Modifier.height(10.dp))
        Text(Dictation.live, fontSize = 15.sp, color = Ink)
    }
}

@Composable
fun ModeRow() {
    val st = Store.state
    Column {
        Text("Style", fontSize = 13.sp, color = Mute, modifier = Modifier.padding(bottom = 8.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MODES.forEach { m ->
                Chip(m.n, st.cfg.mode == m.id) {
                    Store.update { s -> s.copy(cfg = s.cfg.copy(mode = m.id)) }
                }
            }
        }
    }
}

@Composable
fun StatsStrip() {
    val st = Store.state
    val now = System.currentTimeMillis()
    val week = st.hist.filter { now - it.t < 7 * 86_400_000L }
    val wordsWeek = week.sumOf { it.words }
    val secsAll = st.hist.sumOf { it.secs }
    val wordsAll = st.hist.sumOf { it.words }
    val savedMin = if (secsAll > 0) ((wordsAll / 40.0) - (secsAll / 60.0)).toInt().coerceAtLeast(0) else 0
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("$wordsWeek", "words this week", Modifier.weight(1f))
        StatCard("${st.hist.size}", "dictations", Modifier.weight(1f))
        StatCard("${savedMin}m", "saved", Modifier.weight(1f))
    }
}

@Composable
fun StatCard(big: String, small: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(big, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(small, fontSize = 11.sp, color = Mute)
    }
}

/* -------------------------------------------------------------- subtitles */

@Composable
fun FilesScreen() {
    val ctx = LocalContext.current
    var english by remember { mutableStateOf(true) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // not every provider grants persistable access; reading still works now
            }
            FileJob.reset()
            FileJob.run(ctx, uri, english)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Audio to subtitles", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "Pick a recording. Voxa writes an English .srt file you can save to your phone.",
                    fontSize = 13.sp,
                    color = Mute,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            VCard {
                Text("1. Choose your file", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text("MP3, WAV, M4A, OGG, FLAC, MP4 or WebM · up to 25 MB", fontSize = 12.sp, color = Mute)
                Spacer(Modifier.height(12.dp))
                VButton("Choose an audio file", primary = true, modifier = Modifier.fillMaxWidth()) {
                    picker.launch(arrayOf("audio/*", "video/mp4"))
                }
                if (FileJob.name.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(FileJob.name, fontSize = 13.sp, color = Ink)
                    Text(
                        String.format(Locale.US, "%.1f MB", FileJob.sizeMb),
                        fontSize = 12.sp,
                        color = Mute
                    )
                }
            }
        }

        item {
            VCard {
                ToggleRow(
                    "Write subtitles in English",
                    "Hindi or any other language is translated, never left in its own script",
                    english
                ) { english = it }
            }
        }

        if (FileJob.busy) {
            item {
                VCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Pink, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            FileJob.status.ifBlank { "Working…" },
                            fontSize = 14.sp,
                            color = Ink
                        )
                    }
                }
            }
        }

        if (FileJob.error.isNotBlank()) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF2A1420))
                        .border(1.dp, Alarm, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text("Something went wrong", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Alarm)
                    Spacer(Modifier.height(4.dp))
                    Text(FileJob.error, fontSize = 13.sp, color = Ink)
                }
            }
        }

        if (FileJob.srt.isNotBlank()) {
            item {
                VCard {
                    Text(
                        FileJob.cueCount.toString() + " subtitles ready",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink
                    )
                    if (FileJob.note.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(FileJob.note, fontSize = 12.sp, color = Mute)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        FileJob.srt.lines().take(9).joinToString("\n"),
                        fontSize = 12.sp,
                        color = Mute
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VButton("Save to phone", primary = true, modifier = Modifier.weight(1f)) {
                            FileJob.save(ctx)
                        }
                        VButton("Share", modifier = Modifier.weight(1f)) { FileJob.share(ctx) }
                    }
                    if (FileJob.saved.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TickIcon(Pink, 14.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(FileJob.saved, fontSize = 12.sp, color = Pink)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Word by word timings come from Whisper, so the subtitles stay in sync. " +
                    "Long recordings take a minute — keep Voxa open.",
                fontSize = 12.sp,
                color = Mute
            )
        }
    }
}

/* --------------------------------------------------------------- history */

fun whenText(t: Long): String =
    SimpleDateFormat("d MMM · h:mm a", Locale.getDefault()).format(Date(t))

@Composable
fun EntryRow(e: Entry) {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text(e.out, fontSize = 15.sp, color = Ink)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                whenText(e.t) + " · " + (MODES.firstOrNull { it.id == e.mode }?.n ?: e.mode),
                fontSize = 11.sp,
                color = Mute,
                modifier = Modifier.weight(1f)
            )
            CopyChip { Deliver.copy(ctx, e.out) }
            Spacer(Modifier.width(8.dp))
            Text(
                "Delete",
                fontSize = 12.sp,
                color = Mute,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { Store.deleteEntry(e.t) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun HistoryScreen() {
    val st = Store.state
    var q by remember { mutableStateOf("") }
    val list = if (q.isBlank()) st.hist
    else st.hist.filter { it.out.contains(q, true) || it.raw.contains(q, true) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("History", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(10.dp))
                VField(q, { q = it }, "Search what you said")
            }
        }
        if (list.isEmpty()) {
            item { EmptyBox(if (q.isBlank()) "Nothing here yet. Your first dictation shows up here." else "No matches.") }
        } else {
            items(list) { e -> EntryRow(e) }
        }
    }
}

/* ----------------------------------------------------------------- words */

@Composable
fun WordsScreen() {
    var seg by remember { mutableStateOf("style") }
    val st = Store.state

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Words", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    "How Voxa spells your names, and the phrases you use every day.",
                    fontSize = 13.sp,
                    color = Mute,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Plane)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("style" to "Style", "dict" to "Names", "snips" to "Phrases").forEach { (id, label) ->
                        val on = seg == id
                        Text(
                            label,
                            fontSize = 13.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) Ink else Mute,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (on) Card else Color.Transparent)
                                .clickable { seg = id }
                                .padding(vertical = 9.dp)
                        )
                    }
                }
            }
        }

        if (seg == "style") {
            items(MODES) { m ->
                val on = st.cfg.mode == m.id
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (on) Color(0xFF2B1424) else Card)
                        .border(1.dp, if (on) Pink else Line, RoundedCornerShape(18.dp))
                        .clickable { Store.update { s -> s.copy(cfg = s.cfg.copy(mode = m.id)) } }
                        .padding(15.dp)
                ) {
                    Text(m.n, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (on) Pink else Ink)
                    Spacer(Modifier.height(3.dp))
                    Text(m.d, fontSize = 13.sp, color = Mute)
                    if (m.id == "custom") {
                        Spacer(Modifier.height(10.dp))
                        VArea(st.cfg.custom, { v ->
                            Store.update { s -> s.copy(cfg = s.cfg.copy(custom = v)) }
                        }, "Your instructions to the model")
                    }
                }
            }
        }

        if (seg == "dict") {
            item {
                Text(
                    "Heard as → Write as. Also sent to Whisper as a hint, so names come out right the first time.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
            itemsIndexed(st.dict) { i, w ->
                VCard {
                    VField(w.from, { v ->
                        Store.update { s ->
                            s.copy(dict = s.dict.toMutableList().also { it[i] = it[i].copy(from = v) })
                        }
                    }, "Heard as")
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VField(w.to, { v ->
                            Store.update { s ->
                                s.copy(dict = s.dict.toMutableList().also { it[i] = it[i].copy(to = v) })
                            }
                        }, "Write as", modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Remove",
                            fontSize = 12.sp,
                            color = Mute,
                            modifier = Modifier
                                .clickable {
                                    Store.update { s -> s.copy(dict = s.dict.filterIndexed { j, _ -> j != i }) }
                                }
                                .padding(8.dp)
                        )
                    }
                }
            }
            item {
                VButton("Add a name", primary = true, modifier = Modifier.fillMaxWidth()) {
                    Store.update { s -> s.copy(dict = s.dict + Word("", "")) }
                }
            }
        }

        if (seg == "snips") {
            item {
                Text(
                    "Say the short word, get the whole block. Links and templates arrive intact.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
            itemsIndexed(st.snips) { i, s ->
                VCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VField(s.trigger, { v ->
                            Store.update { x ->
                                x.copy(snips = x.snips.toMutableList().also { it[i] = it[i].copy(trigger = v) })
                            }
                        }, "When I say", modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Remove",
                            fontSize = 12.sp,
                            color = Mute,
                            modifier = Modifier
                                .clickable {
                                    Store.update { x -> x.copy(snips = x.snips.filterIndexed { j, _ -> j != i }) }
                                }
                                .padding(8.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    VArea(s.text, { v ->
                        Store.update { x ->
                            x.copy(snips = x.snips.toMutableList().also { it[i] = it[i].copy(text = v) })
                        }
                    }, "Write this instead")
                }
            }
            item {
                VButton("Add a phrase", primary = true, modifier = Modifier.fillMaxWidth()) {
                    Store.update { s -> s.copy(snips = s.snips + Snip("", "")) }
                }
            }
        }
    }
}

/* -------------------------------------------------------------- settings */

@Composable
fun SettingsScreen(onBubbleToggle: (Boolean) -> Unit, onHow: () -> Unit) {
    val ctx = LocalContext.current
    val st = Store.state
    var mic by remember { mutableStateOf(Dictation.hasMic(ctx)) }
    var overlay by remember { mutableStateOf(BubbleService.canDraw(ctx)) }
    var acc by remember { mutableStateOf(PasteAccessibilityService.enabled(ctx)) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        mic = ok
    }

    LaunchedEffect(Unit) {
        while (true) {
            mic = Dictation.hasMic(ctx)
            overlay = BubbleService.canDraw(ctx)
            acc = PasteAccessibilityService.enabled(ctx)
            delay(900)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink) }

        item {
            VCard {
                SectionTitle("Hindi to English", "Speak Hindi, read English")
                ToggleRow(
                    "Turn my Hindi into English",
                    "Uses Whisper's translator. English speech is untouched.",
                    st.cfg.translate
                ) { v -> Store.update { s -> s.copy(cfg = s.cfg.copy(translate = v)) } }
            }
        }

        item {
            VCard {
                SectionTitle("Groq key", "Free at console.groq.com/keys")
                VField(
                    st.cfg.groqKey,
                    { v -> Store.update { s -> s.copy(cfg = s.cfg.copy(groqKey = v.trim())) } },
                    "gsk_…",
                    password = true
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your audio goes to Groq with your own key, and nowhere else.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
        }

        item {
            VCard {
                SectionTitle("Permissions", "Three taps and Voxa is fully awake")
                PermRow("Microphone", mic) { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                PermRow("Draw over other apps", overlay) {
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + ctx.packageName)
                        )
                    )
                }
                PermRow("Type into other apps", acc) {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Without the last one, Voxa copies your text and shows it in a notification instead.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
        }

        item {
            VCard {
                SectionTitle("Floating bubble", "A talk key that sits over every app")
                ToggleRow("Show the bubble", null, st.cfg.bubble) { on ->
                    if (!on) BubbleService.off(ctx)
                    onBubbleToggle(on)
                    overlay = BubbleService.canDraw(ctx)
                }
                Text(
                    "Hold it to talk, quick-tap to lock, drag it anywhere.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
        }

        item {
            VCard {
                SectionTitle("Behaviour")
                ToggleRow("Type text into the app you are in", null, st.cfg.autoPaste) { v ->
                    Store.update { s -> s.copy(cfg = s.cfg.copy(autoPaste = v)) }
                }
                ToggleRow("Tidy up with AI", null, st.cfg.aiClean) { v ->
                    Store.update { s -> s.copy(cfg = s.cfg.copy(aiClean = v)) }
                }
                ToggleRow("Notify after each dictation", null, st.cfg.notify) { v ->
                    Store.update { s -> s.copy(cfg = s.cfg.copy(notify = v)) }
                }
            }
        }

        item {
            VCard {
                SectionTitle("Spoken language", "Only used when Hindi to English is off")
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LANGS.forEach { (code, name) ->
                        Chip(name, st.cfg.lang == code) {
                            Store.update { s -> s.copy(cfg = s.cfg.copy(lang = code)) }
                        }
                    }
                }
            }
        }

        item {
            VCard {
                SectionTitle("Command word", "Say this first to edit instead of type")
                VField(
                    st.cfg.wake,
                    { v -> Store.update { s -> s.copy(cfg = s.cfg.copy(wake = v)) } },
                    "Wake word"
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Select text anywhere, then say \"Hey " + st.cfg.wake.ifBlank { "Voxa" } + ", make this shorter\"",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
        }

        item {
            VCard {
                SectionTitle("Usage today", "Groq free tier: 7,200 s/hour, 28,800 s/day")
                val now = System.currentTimeMillis()
                val hour = st.use.filter { now - it.t < 3_600_000L }.sumOf { it.secs }
                val day = st.use.filter { now - it.t < 86_400_000L }.sumOf { it.secs }
                UsageBar("Last hour", hour, 7200.0)
                Spacer(Modifier.height(8.dp))
                UsageBar("Last 24 h", day, 28800.0)
            }
        }

        item {
            VCard {
                SectionTitle("Your data", "Everything stays on this phone")
                Text(
                    st.hist.size.toString() + " dictations · " + st.dict.size + " names · " +
                        st.snips.size + " phrases",
                    fontSize = 13.sp,
                    color = Mute
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VButton("Clear history") {
                        Store.update { s -> s.copy(hist = emptyList(), use = emptyList()) }
                    }
                    VButton("How it works") { onHow() }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text("Voxa for Android · build " + BuildConfig.BUILD_STAMP, fontSize = 12.sp, color = Mute)
                Spacer(Modifier.height(3.dp))
                Text(
                    "Hold a key. Speak. Let go. A port of the Windows app by the same name.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
        }
    }
}

@Composable
fun PermRow(label: String, granted: Boolean, onAsk: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(if (granted) Pink else Mute))
        Spacer(Modifier.width(9.dp))
        Text(label, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TickIcon(Pink, 13.dp)
                Spacer(Modifier.width(5.dp))
                Text("On", fontSize = 12.sp, color = Mute)
            }
        } else {
            VButton("Allow", primary = true) { onAsk() }
        }
    }
}

@Composable
fun UsageBar(label: String, used: Double, cap: Double) {
    val frac = (used / cap).coerceIn(0.0, 1.0).toFloat()
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 12.sp, color = Mute, modifier = Modifier.width(80.dp))
            Box(
                Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(5.dp)).background(Plane)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(frac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (frac > 0.85f) Alarm else Pink)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                used.toInt().toString() + "s / " + (cap / 60).toInt() + "m",
                fontSize = 11.sp,
                color = Mute,
                textAlign = TextAlign.End,
                modifier = Modifier.width(84.dp)
            )
        }
    }
}

/* ------------------------------------------------------------------ how */

data class Feature(val num: String, val title: String, val body: String, val tryIt: String)

val FEATURES = listOf(
    Feature(
        "01", "Tap and talk",
        "Tap the big pink button, speak, tap again. Your words appear in the app you were typing in.",
        "Try it in a message to yourself."
    ),
    Feature(
        "02", "Hands-free",
        "Tap once and keep talking. Voxa keeps listening until you tap again.",
        "Good for long notes."
    ),
    Feature(
        "03", "Hindi to English",
        "Speak Hindi, read English. Turn it on in Settings.",
        "\"कल मीटिंग है\" becomes \"The meeting is tomorrow.\""
    ),
    Feature(
        "04", "Tidy sentences",
        "Um, uh and false starts disappear. Punctuation and capitals appear.",
        "\"um so like send it tomorrow\" becomes \"Send it tomorrow.\""
    ),
    Feature(
        "05", "Change your mind",
        "Correct yourself out loud and only the correction stays.",
        "\"Coffee at 2, actually 3\" becomes \"Coffee at 3.\""
    ),
    Feature(
        "06", "Lists",
        "Say numbers or first, second, third and Voxa writes a list.",
        "\"one eggs two milk three bread\" becomes a 3-line list."
    ),
    Feature(
        "07", "Say where to break",
        "\"new line\" and \"new paragraph\" add breaks. \"press enter\" adds one at the end.",
        "\"Sounds good new line thanks press enter\""
    ),
    Feature(
        "08", "Edit by talking",
        "Select text in any app, then start with your command word.",
        "\"Hey Voxa, make this more formal\""
    ),
    Feature(
        "09", "Subtitles from audio",
        "Pick any recording and get an English .srt saved to your phone.",
        "Open the Subtitles tab."
    )
)

@Composable
fun HowToScreen(onBack: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹",
                    fontSize = 30.sp,
                    color = Pink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onBack() }
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text("How Voxa works", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Nine things you can say", fontSize = 12.sp, color = Mute)
                }
            }
        }
        items(FEATURES) { f ->
            VCard {
                Text(f.num + "  " + f.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(5.dp))
                Text(f.body, fontSize = 13.sp, color = Mute)
                Spacer(Modifier.height(8.dp))
                Row {
                    Box(Modifier.width(3.dp).height(30.dp).background(Pink))
                    Spacer(Modifier.width(9.dp))
                    Text(f.tryIt, fontSize = 13.sp, color = Ink)
                }
            }
        }
        item {
            VButton("Back to the app", primary = true, modifier = Modifier.fillMaxWidth()) { onBack() }
        }
    }
}

fun words(s: String): Int = Proc.words(s)
