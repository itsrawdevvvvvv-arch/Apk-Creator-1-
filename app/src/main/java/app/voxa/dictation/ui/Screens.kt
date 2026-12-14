package app.voxa.dictation.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.voxa.dictation.BubbleService
import app.voxa.dictation.BuildConfig
import app.voxa.dictation.Deliver
import app.voxa.dictation.Dictation
import app.voxa.dictation.Entry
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

val NAV = listOf(
    "home" to "Home",
    "features" to "Features",
    "history" to "History",
    "style" to "Style",
    "dict" to "Dictionary",
    "snips" to "Snippets",
    "settings" to "Settings"
)

val LANGS = listOf(
    "en" to "English", "auto" to "Auto", "hi" to "Hindi", "bn" to "Bengali", "ta" to "Tamil",
    "te" to "Telugu", "mr" to "Marathi", "gu" to "Gujarati", "kn" to "Kannada", "ml" to "Malayalam",
    "pa" to "Punjabi", "ur" to "Urdu", "es" to "Spanish", "fr" to "French", "de" to "German",
    "pt" to "Portuguese", "it" to "Italian", "nl" to "Dutch", "ru" to "Russian", "ar" to "Arabic",
    "zh" to "Chinese", "ja" to "Japanese", "ko" to "Korean", "id" to "Indonesian", "tr" to "Turkish"
)

@Composable
fun Root(onBubbleToggle: (Boolean) -> Unit) {
    var tab by remember { mutableStateOf("home") }
    BoxWithConstraints(Modifier.fillMaxSize().background(Bg).systemBarsPadding()) {
        val wide = maxWidth > 720.dp
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Sidebar(tab) { tab = it }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Screen(tab, { tab = it }, onBubbleToggle)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                TopTabs(tab) { tab = it }
                Box(Modifier.weight(1f)) {
                    Screen(tab, { tab = it }, onBubbleToggle)
                }
            }
        }
    }
}

@Composable
fun Screen(tab: String, onTab: (String) -> Unit, onBubbleToggle: (Boolean) -> Unit) {
    when (tab) {
        "features" -> FeaturesScreen()
        "history" -> HistoryScreen()
        "style" -> StyleScreen()
        "dict" -> DictScreen()
        "snips" -> SnipScreen()
        "settings" -> SettingsScreen(onBubbleToggle)
        else -> HomeScreen(onTab)
    }
}

@Composable
fun Sidebar(tab: String, onPick: (String) -> Unit) {
    Column(
        Modifier.width(220.dp).fillMaxHeight().background(Plane).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Brand()
        NAV.forEach { (id, name) -> NavItem(id == tab, name) { onPick(id) } }
        Spacer(Modifier.weight(1f))
        EngineFooter()
    }
}

@Composable
fun TopTabs(tab: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Plane)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Brand()
            NAV.forEach { (id, name) ->
                Text(
                    name,
                    color = if (id == tab) Pink else Ink,
                    fontWeight = if (id == tab) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (id == tab) Color(0xFF2B1424) else Color.Transparent)
                        .clickable { onPick(id) }
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
    }
}

@Composable
fun Brand() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 14.dp)
    ) {
        Box(
            Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(Pink),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Bg))
        }
        Spacer(Modifier.width(9.dp))
        Text("Voxa", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
fun NavItem(active: Boolean, label: String, onClick: () -> Unit) {
    Text(
        label,
        color = if (active) Pink else Ink,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        fontSize = 15.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0xFF2B1424) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

@Composable
fun EngineFooter() {
    val st = Store.state
    val ok = Regex("^[A-Za-z0-9_\\-]{20,}$").matches(st.cfg.groqKey)
    Column(Modifier.padding(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (ok) Pink else Mute))
            Spacer(Modifier.width(6.dp))
            Text(if (ok) "Groq Whisper" else "Add a Groq key", fontSize = 13.sp, color = Ink)
        }
        Text(MODES.firstOrNull { it.id == st.cfg.mode }?.n ?: "", fontSize = 12.sp, color = Mute)
    }
}

/* ------------------------------------------------------------------ home */

@Composable
fun HomeScreen(onTab: (String) -> Unit) {
    val st = Store.state
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Console() }
        item { UsageBlock() }
        item { StatsRow() }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Latest", fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.weight(1f))
                if (st.hist.size > 4) Text(
                    "All",
                    fontSize = 13.sp,
                    color = Mute,
                    modifier = Modifier.clickable { onTab("history") }.padding(6.dp)
                )
            }
        }
        if (st.hist.isEmpty()) {
            item { EmptyBox("Nothing yet. Your first dictation shows up here.") }
        } else {
            items(st.hist.take(4)) { e -> EntryRow(e) }
        }
        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
fun Console() {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF3D1029), Color(0xFF170B13), Bg),
                    radius = 1200f
                )
            )
            .border(1.dp, Color(0xFF4A1D38), RoundedCornerShape(20.dp))
            .padding(20.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            TalkKey()
            Spacer(Modifier.height(18.dp))
            Text(
                Dictation.status,
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Waveform()
            Spacer(Modifier.height(12.dp))
            Text(
                if (Dictation.live.isBlank())
                    "Hold the key, speak, let go. Clean text lands in whatever field has focus."
                else Dictation.live,
                fontSize = 15.sp,
                color = Color(0xFFE0CFD9),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            ModeChips()
        }
    }
}

@Composable
fun TalkKey() {
    val ctx = LocalContext.current
    val phase = Dictation.phase
    val bg = when (phase) {
        "rec" -> Color.White
        "busy" -> Color(0xFF6B3554)
        else -> Pink
    }
    val tint = if (phase == "rec") Pink else Color.White
    Box(
        Modifier
            .size(148.dp)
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
    Canvas(Modifier.fillMaxWidth().height(62.dp)) {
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
fun ModeChips() {
    val st = Store.state
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MODES.forEach { m ->
            val on = st.cfg.mode == m.id
            Text(
                m.n,
                fontSize = 13.sp,
                color = if (on) Color.White else Ink,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) Pink else Color.Transparent)
                    .border(1.dp, if (on) Pink else Color(0xFF5A3350), RoundedCornerShape(50))
                    .clickable { Store.update { s -> s.copy(cfg = s.cfg.copy(mode = m.id)) } }
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            )
        }
    }
}

@Composable
fun UsageBlock() {
    val st = Store.state
    val now = System.currentTimeMillis()
    val hour = st.use.filter { now - it.t < 3_600_000L }.sumOf { it.secs }
    val day = st.use.filter { now - it.t < 86_400_000L }.sumOf { it.secs }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        UsageBar("Last hour", hour, 7200.0)
        UsageBar("Last 24 hours", day, 28800.0)
        Text(
            "Groq free-tier audio limit (7,200 s/hour, 28,800 s/day). Your plan may differ.",
            fontSize = 12.sp,
            color = Mute
        )
    }
}

@Composable
fun UsageBar(label: String, used: Double, cap: Double) {
    val frac = (used / cap).coerceIn(0.0, 1.0).toFloat()
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, color = Mute, modifier = Modifier.width(104.dp))
            Box(
                Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(6.dp)).background(Plane)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(frac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (frac > 0.85f) Alarm else Pink)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "${used.toInt()}s / ${(cap / 60).toInt()}m",
                fontSize = 12.sp,
                color = Mute,
                modifier = Modifier.width(96.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun StatsRow() {
    val st = Store.state
    val now = System.currentTimeMillis()
    val week = st.hist.filter { now - it.t < 7 * 86_400_000L }
    val wordsWeek = week.sumOf { it.words }
    val secsAll = st.hist.sumOf { it.secs }
    val wordsAll = st.hist.sumOf { it.words }
    val wpm = if (secsAll > 0) (wordsAll / (secsAll / 60.0)).toInt() else 0
    val savedMin = if (secsAll > 0) ((wordsAll / 40.0) - (secsAll / 60.0)).toInt().coerceAtLeast(0) else 0
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatCell("$wordsWeek", "words this week", Modifier.weight(1f))
        StatCell("$wpm", "avg words / min", Modifier.weight(1f))
        StatCell("${savedMin}m", "saved vs typing", Modifier.weight(1f))
        StatCell("${st.hist.size}", "dictations", Modifier.weight(1f))
    }
}

@Composable
fun StatCell(big: String, small: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(big, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        Text(small, fontSize = 11.sp, color = Mute)
    }
}

/* -------------------------------------------------------------- features */

@Composable
fun FeaturesScreen() {
    val cards = listOf(
        Triple("01", "Hold the bubble") to
            ("Hold the floating key, speak, let go. Voxa types the clean text into whatever field has focus." to
                "Turn on the bubble in Settings, then hold it over any app."),
        Triple("02", "Hands-free") to
            ("For long dictation: quick-tap the bubble to lock recording on, tap again to finish." to
                "Tap, tap, talk as long as you want, tap."),
        Triple("03", "Auto clean-up") to
            ("Removes ums and false starts, adds punctuation and capital letters." to
                "\"um so like send it tomorrow\" becomes \"Send it tomorrow.\""),
        Triple("04", "Backtrack") to
            ("Change your mind mid-sentence. Voxa keeps only the correction." to
                "\"Coffee at 2, actually 3\" becomes \"Coffee at 3.\""),
        Triple("05", "Smart lists") to
            ("Say numbers or \"first, second\" and Voxa writes a numbered list." to
                "\"one eggs two milk three bread\" becomes a 3-line list."),
        Triple("06", "Voice commands") to
            ("Say \"new line\" or \"new paragraph\" for breaks. End with \"press enter\"." to
                "\"Sounds good new line thanks press enter\""),
        Triple("07", "Command Mode") to
            ("Select text in any app, hold the bubble and say \"Hey Voxa\" plus an instruction. Voxa rewrites the selection. With nothing selected, it writes new text." to
                "\"Hey Voxa, make this more formal\""),
        Triple("08", "Dictionary & snippets") to
            ("Teach Voxa names it keeps mishearing, and phrases that expand into whole blocks." to
                "\"my booking link\" becomes your calendar URL."),
        Triple("09", "Styles") to
            ("Clean, Email, Chat, AI prompt, Notes, Custom or Raw. Pick the voice before you speak." to
                "Tap a chip on Home.")
    )
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Features", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(
                    "Everything Voxa can do, and how to use it. Hold the bubble to try any of these.",
                    fontSize = 14.sp,
                    color = Mute,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
            }
        }
        items(cards) { c ->
            VCard {
                Text(
                    "${c.first.first}  ${c.first.second}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink
                )
                Spacer(Modifier.height(6.dp))
                Text(c.second.first, fontSize = 14.sp, color = Mute)
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(0.dp))
                        .border(width = 0.dp, color = Color.Transparent)
                ) {
                    Row {
                        Box(Modifier.width(3.dp).height(34.dp).background(Pink))
                        Spacer(Modifier.width(9.dp))
                        Text(c.second.second, fontSize = 14.sp, color = Ink)
                    }
                }
            }
        }
    }
}

/* --------------------------------------------------------------- history */

fun whenText(t: Long): String =
    SimpleDateFormat("d MMM · h:mm a", Locale.getDefault()).format(Date(t))

@Composable
fun EntryRow(e: Entry) {
    val cb = LocalClipboardManager.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Text(e.out, fontSize = 15.sp, color = Ink)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${whenText(e.t)} · ${MODES.firstOrNull { it.id == e.mode }?.n ?: e.mode} · " +
                    "${e.words} words · ${"%.1f".format(e.secs)}s",
                fontSize = 12.sp,
                color = Mute,
                modifier = Modifier.weight(1f)
            )
            SmallButton("Copy") { cb.setText(AnnotatedString(e.out)) }
            Spacer(Modifier.width(6.dp))
            SmallButton("✕") { Store.deleteEntry(e.t) }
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("History", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(10.dp))
                VField(q, { q = it }, "Search your dictations")
            }
        }
        if (list.isEmpty()) {
            item { EmptyBox(if (q.isBlank()) "No history yet." else "No matches.") }
        } else {
            items(list) { e -> EntryRow(e) }
        }
    }
}

/* ----------------------------------------------------------------- style */

@Composable
fun StyleScreen() {
    val st = Store.state
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Style", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(
                    "How Voxa writes what you say. Cleanup runs on Groq after the transcript.",
                    fontSize = 14.sp,
                    color = Mute,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
            }
        }
        items(MODES) { m ->
            val on = st.cfg.mode == m.id
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) Color(0xFF2B1424) else Card)
                    .border(1.dp, if (on) Pink else Line, RoundedCornerShape(14.dp))
                    .clickable { Store.update { s -> s.copy(cfg = s.cfg.copy(mode = m.id)) } }
                    .padding(14.dp)
            ) {
                Text(m.n, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (on) Pink else Ink)
                Spacer(Modifier.height(4.dp))
                Text(m.d, fontSize = 13.sp, color = Mute)
                if (m.id == "custom") {
                    Spacer(Modifier.height(10.dp))
                    VArea(st.cfg.custom, { v -> Store.update { s -> s.copy(cfg = s.cfg.copy(custom = v)) } },
                        "Your instructions to the model")
                }
            }
        }
    }
}

/* ------------------------------------------------------------ dictionary */

@Composable
fun DictScreen() {
    val st = Store.state
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Dictionary", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(
                    "Heard as → Write as. Also sent to Whisper as a hint, so names come out right the first time.",
                    fontSize = 14.sp,
                    color = Mute,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
            }
        }
        itemsIndexed(st.dict) { i, w ->
            VCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        VField(w.from, { v ->
                            Store.update { s ->
                                s.copy(dict = s.dict.toMutableList().also { it[i] = it[i].copy(from = v) })
                            }
                        }, "Heard as")
                        Spacer(Modifier.height(8.dp))
                        VField(w.to, { v ->
                            Store.update { s ->
                                s.copy(dict = s.dict.toMutableList().also { it[i] = it[i].copy(to = v) })
                            }
                        }, "Write as")
                    }
                    Spacer(Modifier.width(8.dp))
                    SmallButton("✕") {
                        Store.update { s -> s.copy(dict = s.dict.filterIndexed { j, _ -> j != i }) }
                    }
                }
            }
        }
        item {
            VButton("Add word", primary = true) {
                Store.update { s -> s.copy(dict = s.dict + Word("", "")) }
            }
        }
    }
}

/* -------------------------------------------------------------- snippets */

@Composable
fun SnipScreen() {
    val st = Store.state
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Text("Snippets", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text(
                    "Say the trigger, get the whole block. URLs and templates arrive intact.",
                    fontSize = 14.sp,
                    color = Mute,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
            }
        }
        itemsIndexed(st.snips) { i, s ->
            VCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VField(s.trigger, { v ->
                        Store.update { x ->
                            x.copy(snips = x.snips.toMutableList().also { it[i] = it[i].copy(trigger = v) })
                        }
                    }, "Trigger", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    SmallButton("✕") {
                        Store.update { x -> x.copy(snips = x.snips.filterIndexed { j, _ -> j != i }) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                VArea(s.text, { v ->
                    Store.update { x ->
                        x.copy(snips = x.snips.toMutableList().also { it[i] = it[i].copy(text = v) })
                    }
                }, "Text it expands to")
            }
        }
        item {
            VButton("Add snippet", primary = true) {
                Store.update { s -> s.copy(snips = s.snips + Snip("", "")) }
            }
        }
    }
}

/* -------------------------------------------------------------- settings */

@Composable
fun SettingsScreen(onBubbleToggle: (Boolean) -> Unit) {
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings", fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }

        item {
            VCard {
                Text("Groq key", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Free at console.groq.com/keys. Your audio goes to Groq with your own key, nowhere else.",
                    fontSize = 13.sp,
                    color = Mute
                )
                Spacer(Modifier.height(10.dp))
                VField(
                    st.cfg.groqKey,
                    { v -> Store.update { s -> s.copy(cfg = s.cfg.copy(groqKey = v.trim())) } },
                    "gsk_…",
                    password = true
                )
            }
        }

        item {
            VCard {
                Text("Permissions", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(10.dp))
                PermRow("Microphone", mic) {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
                PermRow("Draw over other apps", overlay) {
                    ctx.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + ctx.packageName)
                        )
                    )
                }
                PermRow("Auto-paste (Accessibility)", acc) {
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Without Accessibility, Voxa copies the text to your clipboard and shows it in a notification.",
                    fontSize = 12.sp,
                    color = Mute
                )
            }
        }

        item {
            VCard {
                Text("Floating bubble", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "A talk key that sits over every app. Hold to talk, quick-tap to lock, drag to move.",
                    fontSize = 13.sp,
                    color = Mute
                )
                Spacer(Modifier.height(10.dp))
                ToggleRow("Show the bubble", st.cfg.bubble) { on ->
                    if (!on) BubbleService.off(ctx)
                    onBubbleToggle(on)
                    overlay = BubbleService.canDraw(ctx)
                }
            }
        }

        item {
            VCard {
                Text("Behaviour", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(10.dp))
                ToggleRow("Type text into the focused field", st.cfg.autoPaste) { v ->
                    Store.update { s -> s.copy(cfg = s.cfg.copy(autoPaste = v)) }
                }
                ToggleRow("AI clean-up", st.cfg.aiClean) { v ->
                    Store.update { s -> s.copy(cfg = s.cfg.copy(aiClean = v)) }
                }
                ToggleRow("Notify after each dictation", st.cfg.notify) { v ->
                    Store.update { s -> s.copy(cfg = s.cfg.copy(notify = v)) }
                }
            }
        }

        item {
            VCard {
                Text("Language", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LANGS.forEach { (code, name) ->
                        val on = st.cfg.lang == code
                        Text(
                            name,
                            fontSize = 13.sp,
                            color = if (on) Color.White else Ink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (on) Pink else Color.Transparent)
                                .border(1.dp, if (on) Pink else Line, RoundedCornerShape(50))
                                .clickable { Store.update { s -> s.copy(cfg = s.cfg.copy(lang = code)) } }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        item {
            VCard {
                Text("Command Mode", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Start a dictation with this word to treat the rest as an instruction instead of text.",
                    fontSize = 13.sp,
                    color = Mute
                )
                Spacer(Modifier.height(10.dp))
                VField(
                    st.cfg.wake,
                    { v -> Store.update { s -> s.copy(cfg = s.cfg.copy(wake = v)) } },
                    "Wake word"
                )
                Spacer(Modifier.height(8.dp))
                Text("Say: \"Hey ${st.cfg.wake.ifBlank { "Voxa" }}, make this shorter\"", fontSize = 13.sp, color = Ink)
            }
        }

        item {
            VCard {
                Text("Try it", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VButton("Copy test text") {
                        Deliver.copy(ctx, "Hello from Voxa")
                    }
                    VButton("Start bubble") {
                        if (BubbleService.canDraw(ctx)) BubbleService.on(ctx) else onBubbleToggle(true)
                    }
                }
            }
        }

        item {
            VCard {
                Text("Data", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${st.hist.size} dictations · ${st.dict.size} dictionary words · ${st.snips.size} snippets. " +
                        "Everything is stored on this phone.",
                    fontSize = 13.sp,
                    color = Mute
                )
                Spacer(Modifier.height(10.dp))
                VButton("Clear history") {
                    Store.update { s -> s.copy(hist = emptyList(), use = emptyList()) }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Text("Voxa for Android · build ${BuildConfig.BUILD_STAMP}", fontSize = 12.sp, color = Mute)
                Spacer(Modifier.height(4.dp))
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
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(8.dp).clip(CircleShape).background(if (granted) Pink else Mute)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
        if (!granted) SmallButton("Allow") { onAsk() }
        else Text("On", fontSize = 12.sp, color = Mute)
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Pink,
                uncheckedThumbColor = Mute,
                uncheckedTrackColor = Plane,
                uncheckedBorderColor = Line
            )
        )
    }
}

/* ---------------------------------------------------------------- pieces */

@Composable
fun VCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Card)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(14.dp),
        content = content
    )
}

@Composable
fun VButton(text: String, primary: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 14.sp,
        color = if (primary) Color.White else Ink,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (primary) Pink else Bg)
            .border(1.dp, if (primary) Pink else Line, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    )
}

@Composable
fun SmallButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 13.sp,
        color = Ink,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Line, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
fun VField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, color = Mute, fontSize = 14.sp) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(10.dp),
        colors = fieldColors(),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun VArea(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, color = Mute, fontSize = 14.sp) },
        minLines = 3,
        shape = RoundedCornerShape(10.dp),
        colors = fieldColors(),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
    focusedBorderColor = Pink,
    unfocusedBorderColor = Line,
    cursorColor = Pink,
    focusedContainerColor = Bg,
    unfocusedContainerColor = Bg
)

@Composable
fun EmptyBox(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(26.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 14.sp, color = Mute, textAlign = TextAlign.Center)
    }
}

fun words(s: String): Int = Proc.words(s)
