package com.hafiz.journey.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.AudioCache
import com.hafiz.journey.data.Ayah
import com.hafiz.journey.data.AyahPlayer
import com.hafiz.journey.data.Quran
import com.hafiz.journey.data.Listener
import com.hafiz.journey.data.Recite
import com.hafiz.journey.data.SurahPlayer
import com.hafiz.journey.data.reciterOf
import com.hafiz.journey.data.ReciteResult
import com.hafiz.journey.data.VoiceRecorder
import com.hafiz.journey.data.arabicDigits
import com.hafiz.journey.data.reciterName
import com.hafiz.journey.data.surahName
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/** يحمّل السورة ويعرض حالة التحميل أو الخطأ */
@Composable
fun SurahLoader(surah: Int, onBack: () -> Unit, content: @Composable (List<Ayah>) -> Unit) {
    val context = LocalContext.current
    var ayahs by remember(surah) { mutableStateOf<List<Ayah>?>(null) }
    var error by remember(surah) { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(surah, attempt) {
        error = false
        try {
            ayahs = Quran.surah(context, surah)
        } catch (e: Exception) {
            error = true
        }
    }
    val a = ayahs
    when {
        a != null -> content(a)
        error -> Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("تعذّر تحميل السورة", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(
                "تأكد من الاتصال بالإنترنت أول مرة، وبعدها تعمل السورة بدون إنترنت.",
                textAlign = TextAlign.Center, color = C.Muted,
            )
            Button(onClick = { attempt++ }, colors = ButtonDefaults.buttonColors(containerColor = C.Green)) { Text("إعادة المحاولة") }
            Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = C.White, contentColor = C.Ink)) { Text("رجوع") }
        }
        else -> Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = C.Green)
            Text("جارٍ تجهيز السورة…", color = C.Muted)
        }
    }
}

@Composable
fun StageTabs(active: Int, onListen: () -> Unit, onTest: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.White)
            .border(1.dp, C.Line, RoundedCornerShape(16.dp)).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("1 · استمع وردّد", "2 · اختبر").forEachIndexed { i, label ->
            val sel = active == i
            Box(
                Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (sel) C.Ink else Color.Transparent)
                    .clickable { if (i == 1) onTest() else onListen() },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (sel) C.White else C.Muted, fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = if (selected) C.White else C.Ink,
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) C.Green else C.White)
            .border(1.dp, if (selected) C.Green else C.Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
fun LearnScreen(state: AppState, s: Screen.Learn, go: (Screen) -> Unit) {
    SurahLoader(s.surah, onBack = { go(Screen.Map) }) { ayahs -> LearnContent(state, s, ayahs, go) }
}

@Composable
private fun LearnContent(state: AppState, s: Screen.Learn, ayahs: List<Ayah>, go: (Screen) -> Unit) {
    val context = LocalContext.current
    val surah = s.surah
    val total = ayahs.size
    LaunchedEffect(surah, total) { state.setTotal(surah, total) }

    val progress = state.progress[surah]
    val mastered = progress?.mastered == true
    val full = s.full || mastered
    val memorized = (progress?.memorized ?: 0).coerceIn(0, total)
    val from = if (full) 1 else (memorized + 1).coerceAtMost(total)
    val to = if (full) total else minOf(total, memorized + state.dailyAyahs).coerceAtLeast(from)
    val range = ayahs.subList(from - 1, to)

    var cur by remember(surah, from) { mutableIntStateOf(from) }
    var playing by remember { mutableStateOf(false) }
    var repeatDone by remember { mutableIntStateOf(0) }
    var hideText by remember { mutableStateOf(false) }
    val peeked = remember { mutableStateListOf<Int>() }
    var showMeaning by remember { mutableStateOf(state.showMeaning) }
    var recording by remember { mutableStateOf(false) }
    var recVersion by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var playJob by remember { mutableStateOf<Job?>(null) }
    val reciteResults = remember(surah) { mutableStateMapOf<Int, ReciteResult>() }
    val rewarded = remember(surah) { mutableStateListOf<Int>() }

    val scope = rememberCoroutineScope()
    val player = remember { AyahPlayer() }
    val surahPlayer = remember { SurahPlayer() }
    val reciterObj = reciterOf(state.reciter)
    val kids = reciterObj.wholeSurah
    var surahLoading by remember { mutableStateOf(false) }
    val recorder = remember { VoiceRecorder(context) }
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            player.stop()
            surahPlayer.release()
            recorder.stop()
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(cur) {
        val idx = (cur - from + 1).coerceAtLeast(0)
        try { listState.animateScrollToItem(idx) } catch (_: Exception) { }
    }

    fun stopPlaying() {
        playJob?.cancel()
        player.stop()
        surahPlayer.pause()
        surahLoading = false
        playing = false
    }

    // تحديث شريط تقدّم السورة أثناء التشغيل
    LaunchedEffect(surahPlayer.playing) {
        while (surahPlayer.playing) { surahPlayer.tick(); delay(500) }
    }
    // عند تغيير القارئ نوقف أي تشغيل
    LaunchedEffect(state.reciter) { playJob?.cancel(); player.stop(); surahPlayer.release(); playing = false }

    fun toggleSurah() {
        if (surahPlayer.playing) { surahPlayer.pause(); return }
        message = null
        playJob?.cancel(); player.stop(); playing = false
        playJob = scope.launch {
            try {
                surahLoading = true
                val f = AudioCache.surahFile(context, reciterObj, surah)
                if (!surahPlayer.isLoaded(f.absolutePath)) {
                    if (!surahPlayer.load(f.absolutePath)) {
                        f.delete()
                        message = "تعذّر تشغيل التسجيل، حاول مرة أخرى"
                        return@launch
                    }
                }
                surahPlayer.play(state.speed)
            } catch (e: Exception) {
                message = "تعذّر تحميل التسجيل. تأكد من الإنترنت ثم حاول مرة أخرى."
            } finally {
                surahLoading = false
            }
        }
    }

    fun startPlaying(start: Int) {
        stopPlaying()
        message = null
        playing = true
        playJob = scope.launch {
            try {
                var k = start
                outer@ while (k <= to) {
                    cur = k
                    repeatDone = 0
                    val ayah = ayahs[k - 1]
                    val f = try {
                        AudioCache.file(context, state.reciter, ayah.global)
                    } catch (e: Exception) {
                        message = "تعذّر تحميل الصوت. تأكد من الإنترنت ثم حاول مرة أخرى."
                        break@outer
                    }
                    if (k < to) {
                        val nextGlobal = ayahs[k].global
                        launch { runCatching { AudioCache.file(context, state.reciter, nextGlobal) } }
                    }
                    for (i in 1..state.repeatCount) {
                        val ok = player.playOnce(listOf(f.absolutePath), state.speed)
                        if (!ok) {
                            f.delete()
                            message = "تعذّر تشغيل الصوت، اضغط تشغيل مرة أخرى."
                            break@outer
                        }
                        repeatDone = i
                        delay(400)
                    }
                    if (!state.autoContinue || k == to) break
                    k++
                    delay(600)
                }
            } finally {
                playing = false
            }
        }
    }

    fun currentRecording(): File? {
        recVersion.let { } // لإعادة القراءة بعد كل تسجيل
        return state.recordingsFor(surah, cur).firstOrNull()
    }

    fun toggleRecord() {
        if (recording) {
            recorder.stop()
            recording = false
            state.trimRecordings(surah, cur)
            recVersion++
        } else {
            stopPlaying()
            val f = File(state.recDir, "${surah}_${cur}_${System.currentTimeMillis()}.m4a")
            recording = recorder.start(f)
            if (!recording) message = "تعذّر تشغيل الميكروفون"
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) toggleRecord() else message = "يحتاج التسجيل إلى إذن الميكروفون"
    }

    val listener = remember { Listener(context) }
    DisposableEffect(Unit) { onDispose { listener.stop() } }

    fun startRecite() {
        stopPlaying()
        if (recording) toggleRecord()
        message = null
        val ayah = ayahs[cur - 1]
        listener.start(
            onResult = { heard ->
                val res = Recite.best(ayah.words, heard)
                if (res != null) {
                    reciteResults[ayah.inSurah] = res
                    if (res.stars > 0 && !rewarded.contains(ayah.inSurah)) {
                        rewarded.add(ayah.inSurah); state.addStars(res.stars)
                    }
                }
            },
            onError = { message = it },
        )
    }

    val recitePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecite() else message = "يحتاج التسميع إلى إذن الميكروفون"
    }

    fun recite() {
        val ok = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ok) startRecite() else recitePermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun select(k: Int) {
        if (listener.listening) listener.stop()
        if (recording) toggleRecord()
        if (!kids) stopPlaying()
        repeatDone = 0; cur = k
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "سورة ${surahName(surah)}",
            subtitle = if (full) "الاستماع للسورة كاملة · $total آية" else "ورد اليوم: " +
                if (from == to) "الآية $from" else "الآيات $from–$to",
            onBack = { stopPlaying(); go(Screen.Map) },
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!full) {
                        ProgressBar(memorized.toFloat() / total)
                        StageTabs(0, onListen = {}, onTest = { stopPlaying(); go(Screen.Quiz(surah, from, to, review = false)) })
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!kids) Chip("التكرار ×${state.repeatCount}") {
                            val opts = listOf(1, 3, 5, 7, 10)
                            state.repeatCount = opts[(opts.indexOf(state.repeatCount) + 1).mod(opts.size)]
                            state.save()
                        }
                        Chip(if (state.speed < 1f) "السرعة ×0.75" else "السرعة عادية", state.speed < 1f) {
                            state.speed = if (state.speed < 1f) 1f else 0.75f; state.save()
                        }
                        Chip("إخفاء الآيات", hideText) { hideText = !hideText; peeked.clear() }
                        Chip("المعنى", showMeaning) { showMeaning = !showMeaning }
                        if (!kids) Chip("تشغيل متتابع", state.autoContinue) { state.autoContinue = !state.autoContinue; state.save() }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ar.husary", "kids.husary", "ar.minshawi", "kids.minshawi").forEach { id ->
                            Chip(reciterName(id), state.reciter == id) {
                                if (state.reciter != id) { state.reciter = id; state.save() }
                            }
                        }
                    }
                    if (kids) Text(
                        "يقرأ الشيخ ويردد الأطفال خلفه، وتُشغَّل السورة كاملة. اقرأ مع الأطفال وأنت تتابع الآيات.",
                        fontSize = 13.sp, color = C.Muted,
                    ) else Text("القارئ: ${reciterName(state.reciter)}", fontSize = 13.sp, color = C.Muted)
                }
            }
            items(range, key = { it.inSurah }) { ayah ->
                AyahCard(
                    ayah = ayah,
                    current = ayah.inSurah == cur,
                    hidden = hideText && !peeked.contains(ayah.inSurah),
                    showMeaning = showMeaning,
                    scale = state.textScale,
                    recite = reciteResults[ayah.inSurah],
                    onClick = {
                        if (hideText && !peeked.contains(ayah.inSurah)) peeked.add(ayah.inSurah)
                        else select(ayah.inSurah)
                    },
                )
            }
        }

        // لوحة التحكم
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(C.White)
                .border(1.dp, C.Line, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            message?.let { Text(it, color = C.Red, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            if (kids) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${reciterObj.name} · السورة كاملة", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (surahLoading) "جارٍ التحميل…" else "${timeLabel(surahPlayer.position)} / ${timeLabel(surahPlayer.duration)}",
                            fontSize = 13.sp, color = C.Muted,
                        )
                    }
                    ProgressBar(
                        if (surahPlayer.duration > 0) surahPlayer.position.toFloat() / surahPlayer.duration else 0f,
                        height = 8,
                    )
                }
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("الآية ${arabicDigits(cur)} · التكرار $repeatDone من ${state.repeatCount}", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Dots(repeatDone, state.repeatCount)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (kids) {
                    RoundIcon(Icons.Filled.Forward10, "تقديم 10 ثوانٍ", enabled = surahPlayer.duration > 0) { surahPlayer.seekBy(10_000) }
                    IconButton(
                        onClick = { toggleSurah() },
                        modifier = Modifier.size(76.dp).clip(CircleShape).background(C.Green),
                    ) {
                        if (surahLoading) CircularProgressIndicator(Modifier.size(32.dp), color = C.White, strokeWidth = 3.dp)
                        else Icon(
                            if (surahPlayer.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            if (surahPlayer.playing) "إيقاف" else "تشغيل", tint = C.White, modifier = Modifier.size(40.dp),
                        )
                    }
                    RoundIcon(Icons.Filled.Replay10, "رجوع 10 ثوانٍ", enabled = surahPlayer.duration > 0) { surahPlayer.seekBy(-10_000) }
                } else {
                    RoundIcon(Icons.Filled.SkipPrevious, "الآية السابقة", enabled = cur > from) { select(cur - 1) }
                    IconButton(
                        onClick = { if (playing) stopPlaying() else startPlaying(cur) },
                        modifier = Modifier.size(76.dp).clip(CircleShape).background(C.Green),
                    ) {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            if (playing) "إيقاف" else "تشغيل", tint = C.White, modifier = Modifier.size(40.dp),
                        )
                    }
                    RoundIcon(Icons.Filled.SkipNext, "الآية التالية", enabled = cur < to) { select(cur + 1) }
                }
                IconButton(
                    onClick = {
                        val ok = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (ok || recording) toggleRecord() else permission.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(if (recording) C.Red else C.Blue),
                ) {
                    Icon(
                        if (recording) Icons.Filled.Stop else Icons.Filled.Mic,
                        if (recording) "إيقاف التسجيل" else "سجّل صوتك", tint = C.White,
                    )
                }
            }
            if (listener.listening) {
                ListeningPanel(
                    ayahNumber = cur,
                    level = listener.level,
                    live = listener.partial,
                    ayah = ayahs[cur - 1],
                    onDone = { listener.finish() },
                    onCancel = { listener.stop() },
                )
            } else {
                Button(
                    onClick = { recite() },
                    colors = ButtonDefaults.buttonColors(containerColor = C.BlueSoft, contentColor = C.Ink),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Filled.RecordVoiceOver, null, tint = C.Blue)
                    Text("  سمّع الآية ${arabicDigits(cur)} من حفظك", fontWeight = FontWeight.ExtraBold)
                }
            }
            val mine = currentRecording()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        recording -> "جارٍ التسجيل… اقرأ الآية ثم اضغط إيقاف"
                        mine != null -> "سجّلت صوتك لهذه الآية"
                        else -> "ردّد بعد القارئ، ثم سجّل صوتك بالميكروفون"
                    },
                    fontSize = 14.sp, color = if (recording) C.Red else C.Muted, modifier = Modifier.weight(1f),
                )
                if (mine != null && !recording) Chip("▶ صوتي") {
                    stopPlaying()
                    playing = true
                    playJob = scope.launch {
                        try { player.playOnce(listOf(mine.absolutePath)) } finally { playing = false }
                    }
                }
            }
            when {
                !full -> Button(
                    onClick = { stopPlaying(); go(Screen.Quiz(surah, from, to, review = false)) },
                    colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("حفظت الورد؟ اختبر نفسك", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
                mastered -> Button(
                    onClick = { stopPlaying(); go(Screen.Quiz(surah, 1, -1, review = true)) },
                    colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("راجع السورة باختبار", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

@Composable
private fun AyahCard(
    ayah: Ayah,
    current: Boolean,
    hidden: Boolean,
    showMeaning: Boolean,
    scale: Float,
    recite: ReciteResult?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (current) Color(0xFFFFFBEF) else C.White)
            .border(if (current) 2.dp else 1.dp, if (current) C.Gold else C.Line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hidden) {
            Text(
                "﴿${arabicDigits(ayah.inSurah)}﴾  اقرأها من حفظك، ثم اضغط لتتأكد",
                color = C.Muted, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            )
            if (recite != null) ReciteView(recite, scale)
        } else {
            Text(
                "${ayah.text} ﴿${arabicDigits(ayah.inSurah)}﴾",
                fontFamily = QuranFont, fontSize = (28 * scale).sp, lineHeight = (58 * scale).sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            val m = ayah.meaning
            if (recite != null) ReciteView(recite, scale)
            if (showMeaning && m != null) {
                Text(
                    m, fontSize = (14 * scale).sp, lineHeight = (22 * scale).sp, color = C.Muted,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.Ground).padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.size(52.dp).clip(CircleShape).background(C.Ground).border(1.dp, C.Line, CircleShape),
    ) { Icon(icon, label, tint = if (enabled) C.Ink else C.Line) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReciteView(r: ReciteResult, scale: Float) {
    val good = r.score >= 0.9f
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (good) C.Mint else C.GoldSoft).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            when {
                r.score >= 0.999f -> "ما شاء الله! قراءة كاملة ${r.percent}% · +3 نجوم"
                good -> "أحسنت! ${r.percent}% · +3 نجوم"
                r.score >= 0.7f -> "قريب جداً ${r.percent}% · +1 نجمة، راجع الكلمات الحمراء"
                else -> "${r.percent}% · استمع للآية مرة أخرى ثم أعد التسميع"
            },
            fontWeight = FontWeight.ExtraBold, color = if (good) C.Green else C.GoldInk, fontSize = 15.sp,
        )
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            r.words.forEachIndexed { i, w ->
                val ok = r.matched[i]
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp))
                        .background(if (ok) Color.Transparent else C.RedSoft).padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    QuranWord(w, (22 * scale).sp, color = if (ok) C.Green else C.Red)
                }
            }
        }
        Text("سمعتُ: ${r.heard}", fontSize = 12.sp, color = C.Muted)
    }
}

/** لوحة الاستماع داخل التطبيق أثناء تسميع الطفل */
@Composable
private fun ListeningPanel(
    ayahNumber: Int,
    level: Float,
    live: String,
    ayah: Ayah,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val pulse = androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f + level * 0.35f, label = "pulse",
    ).value
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.BlueSoft).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(52.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .clip(CircleShape).background(C.Blue),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Mic, null, tint = C.White) }
            Column(Modifier.weight(1f)) {
                Text("أستمع إليك… اقرأ الآية ${arabicDigits(ayahNumber)} من حفظك", fontWeight = FontWeight.ExtraBold)
                Text("اضغط «انتهيت» عندما تكمل القراءة", fontSize = 13.sp, color = C.Muted)
            }
        }
        if (live.isNotBlank()) {
            val r = Recite.compare(ayah.words, live)
            Text(
                "${r.percent}%",
                fontWeight = FontWeight.ExtraBold,
                color = if (r.score >= 0.9f) C.Green else C.Blue,
            )
            Text(live, fontSize = 14.sp, color = C.Ink, textAlign = TextAlign.Center)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(46.dp),
            ) { Text("انتهيت", fontWeight = FontWeight.ExtraBold) }
            Button(
                onClick = onCancel,
                colors = ButtonDefaults.buttonColors(containerColor = C.White, contentColor = C.Ink),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(0.6f).height(46.dp),
            ) { Text("إلغاء") }
        }
    }
}

private fun timeLabel(ms: Int): String {
    val t = (ms / 1000).coerceAtLeast(0)
    return String.format(java.util.Locale.US, "%d:%02d", t / 60, t % 60)
}
