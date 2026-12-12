package com.hafiz.journey.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.AudioCache
import com.hafiz.journey.data.Ayah
import com.hafiz.journey.data.AyahPlayer
import com.hafiz.journey.data.Listener
import com.hafiz.journey.data.Quran
import com.hafiz.journey.data.Recite
import com.hafiz.journey.data.ReciteResult
import com.hafiz.journey.data.arabicDigits
import com.hafiz.journey.data.surahName
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class Stage { Start, Live, Result }

private val GoldDash = Color(0xFFF2B544)
private val Slot = Color(0xFFEEF2F0)
private val SlotLine = Color(0xFFC9D6D0)
private val DeepRed = Color(0xFFB3261E)
private val RingTrack = Color(0xFF2B5A4E)

@Composable
fun ReciteScreen(state: AppState, s: Screen.Recite, go: (Screen) -> Unit) {
    val back: () -> Unit = { if (s.review) go(Screen.ReviewModes(s.surah)) else go(Screen.Learn(s.surah)) }
    SurahLoader(s.surah, onBack = back) { ayahs -> ReciteContent(state, s, ayahs, go, back) }
}

@Composable
private fun ReciteContent(state: AppState, s: Screen.Recite, ayahs: List<Ayah>, go: (Screen) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val last = if (s.to <= 0) ayahs.size else minOf(s.to, ayahs.size)
    var current by remember { mutableIntStateOf(s.ayah.coerceIn(1, ayahs.size)) }
    val ayah = ayahs[current - 1]
    val words = ayah.words

    var stage by remember(current) { mutableStateOf(Stage.Start) }
    var showAll by remember { mutableStateOf(false) }
    var hintIndex by remember(current) { mutableIntStateOf(-1) }
    var result by remember(current) { mutableStateOf<ReciteResult?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val rewarded = remember { mutableStateListOf<Int>() }
    var audioLoading by remember { mutableStateOf(false) }
    var audioJob by remember { mutableStateOf<Job?>(null) }
    // عدد المحاولات غير الكاملة في هذه الجلسة، يُحسب منها تقدير المراجعة
    var failedAttempts by remember { mutableIntStateOf(0) }
    // الإخفاء التدريجي: المستوى ١ يخفي ربع الكلمات، والمستوى ٤ يخفيها كلها
    var hideLevel by remember { mutableIntStateOf(1) }
    var reachedLevel by remember { mutableIntStateOf(1) }
    fun isHidden(i: Int) = (i % 4) < hideLevel
    val preShown = List(words.size) { i -> !isHidden(i) }

    val listener = remember { Listener(context) }
    val player = remember { AyahPlayer() }
    DisposableEffect(Unit) { onDispose { listener.stop(); player.stop() } }

    fun finishWith(res: ReciteResult) {
        result = res
        if (res.score < 0.999f) failedAttempts++
        stage = Stage.Result
        if (res.stars > 0 && !rewarded.contains(ayah.global)) {
            rewarded.add(ayah.global)
            state.addStars(res.stars)
        }
    }

    fun begin() {
        message = null
        audioJob?.cancel(); player.stop()
        hintIndex = -1
        stage = Stage.Live
        listener.start(
            onResult = { heard ->
                val best = Recite.best(words, heard + listOf(listener.partial).filter { it.isNotBlank() })
                if (best != null) finishWith(best) else stage = Stage.Start
            },
            onError = { err ->
                val partial = listener.partial
                if (partial.isNotBlank()) finishWith(Recite.compare(words, partial))
                else { message = err; stage = Stage.Start }
            },
        )
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) begin() else message = "يحتاج التسميع إلى إذن الميكروفون"
    }

    fun startListening() {
        val ok = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ok) begin() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun playAyah() {
        listener.stop()
        audioJob?.cancel(); player.stop()
        audioJob = scope.launch {
            try {
                audioLoading = true
                val f = AudioCache.file(context, state.reciter, ayah.global)
                audioLoading = false
                player.playOnce(listOf(f.absolutePath), state.speed)
            } catch (e: Exception) {
                message = "تعذّر تحميل الصوت، تأكد من الإنترنت"
            } finally {
                audioLoading = false
            }
        }
    }

    fun goToAyah(k: Int) {
        listener.stop(); audioJob?.cancel(); player.stop()
        message = null
        hideLevel = 1; reachedLevel = 1
        current = k
    }

    // ما سمعه التطبيق حتى الآن أثناء القراءة
    val live = if (stage == Stage.Live && listener.partial.isNotBlank()) Recite.compare(words, listener.partial) else null
    val matched = live?.matched ?: List(words.size) { false }
    val matchedCount = matched.count { it }
    val nextIndex = matched.indexOfFirst { !it }

    // إذا قال الطفل الآية كاملة صحيحة ننهي الاستماع تلقائياً
    LaunchedEffect(matchedCount, stage) {
        if (stage == Stage.Live && words.isNotEmpty() && matchedCount == words.size) listener.finish()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(
            title = if (stage == Stage.Result) "نتيجة التسميع" else "التسميع الذكي",
            subtitle = "سورة ${surahName(s.surah)} · الآية ${arabicDigits(current)} من ${arabicDigits(last)}",
            onBack = { listener.stop(); back() },
        ) {
            if (stage == Stage.Live && listener.listening) {
                Row(
                    Modifier.clip(CircleShape).background(C.Red).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(C.White))
                    Text("يستمع", color = C.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            message?.let { Text(it, color = C.Red, fontWeight = FontWeight.Bold) }

            when (stage) {
                Stage.Start -> {
                    WordsCard(
                        title = "الآية مخفية… اقرأها من حفظك",
                        words = words, ayahNo = current,
                        revealed = List(words.size) { showAll }, ghost = showAll,
                        next = -1, hint = -1, highlightBorder = false,
                        preShown = preShown,
                    ) {
                        Text(
                            "${arabicDigits(words.size)} كلمات · كل كلمة صحيحة تظهر مكانها باللون الأخضر",
                            fontSize = 14.sp, color = C.Muted, textAlign = TextAlign.Center,
                        )
                    }
                    // مستوى الإخفاء: لا يُفتح المستوى التالي إلا بعد إتقان الحالي
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        (1..4).forEach { l ->
                            Chip("المستوى ${arabicDigits(l)}", selected = l == hideLevel) {
                                if (l <= reachedLevel) hideLevel = l
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(128.dp).clip(CircleShape).background(C.Blue).clickable { startListening() },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.Mic, "ابدأ القراءة", tint = C.White, modifier = Modifier.size(52.dp)) }
                        Text("اضغط وابدأ القراءة", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                        Text("اقرأ بصوت واضح في مكان هادئ", fontSize = 14.sp, color = C.Muted)
                    }
                    OutlinedButton(
                        onClick = { playAyah() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        if (audioLoading) CircularProgressIndicator(Modifier.size(18.dp), color = C.Green, strokeWidth = 2.dp)
                        else Icon(Icons.Filled.PlayArrow, null, tint = C.Green)
                        Text("  اسمع الآية من القارئ أولاً", color = C.Ink, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { go(Screen.Words(s.surah, current)) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) { Text("كلمة بكلمة", color = C.Ink, fontWeight = FontWeight.Bold) }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.White)
                            .border(1.dp, C.Line, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp)
                            .heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("أظهر الآية كاملة أثناء القراءة", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Switch(checked = showAll, onCheckedChange = { showAll = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = C.Green))
                    }
                }

                Stage.Live -> {
                    WordsCard(
                        title = "اقرأ من حفظك… تظهر كل كلمة عندما تقولها صحيحة",
                        words = words, ayahNo = current,
                        revealed = matched.mapIndexed { i, m -> m || showAll || i == hintIndex },
                        ghost = showAll,
                        matched = matched,
                        next = nextIndex, hint = hintIndex, highlightBorder = true,
                        preShown = preShown,
                    ) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${arabicDigits(matchedCount)} من ${arabicDigits(words.size)} كلمات", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                                Text(if (matchedCount == words.size) "أحسنت!" else "الكلمة التالية تنتظرك", fontSize = 14.sp, color = C.Muted)
                            }
                            ProgressBar(if (words.isEmpty()) 0f else matchedCount.toFloat() / words.size)
                        }
                    }
                    MicPulse(listener.level)
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (listener.listening) "أستمع إليك…" else "جارٍ التجهيز…", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        if (listener.partial.isNotBlank()) Text("سمعتُ: «${listener.partial}»", fontSize = 14.sp, color = C.Muted, textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = { if (nextIndex >= 0) hintIndex = nextIndex },
                        enabled = nextIndex >= 0 && hintIndex != nextIndex && !showAll,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.Lightbulb, null, tint = C.Ink)
                        Text("  تلميح: أظهر أول حرف من الكلمة التالية", color = C.Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { listener.finish() },
                            colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(54.dp),
                        ) { Text("انتهيت", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
                        Button(
                            onClick = { listener.stop(); stage = Stage.Start },
                            colors = ButtonDefaults.buttonColors(containerColor = C.White, contentColor = C.Ink),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.width(110.dp).height(54.dp).border(1.dp, C.Line, RoundedCornerShape(16.dp)),
                        ) { Text("إلغاء", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    }
                }

                Stage.Result -> {
                    val r = result ?: Recite.compare(words, "")
                    ScoreBanner(r)
                    WordsCard(
                        title = null, words = words, ayahNo = current,
                        revealed = List(words.size) { true }, ghost = false,
                        matched = r.matched, resultMode = true,
                        next = -1, hint = -1, highlightBorder = false,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Legend(C.Mint, C.Green, "قرأتها صحيحة")
                            Legend(C.RedSoft, C.Red, "نسيتها أو أخطأت فيها")
                        }
                    }
                    val missed = words.filterIndexed { i, _ -> !r.matched[i] }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(if (missed.isEmpty()) C.Mint else C.GoldSoft).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.Lightbulb, null, tint = if (missed.isEmpty()) C.Green else C.GoldInk)
                        Text(
                            when {
                                missed.isEmpty() -> "ما شاء الله! قرأت الآية كاملة بدون أي خطأ"
                                missed.size == 1 -> "ركّز على كلمة «${missed.first()}»: اسمعها من القارئ ثم أعد التسميع"
                                else -> "ركّز على الكلمات الحمراء: اسمع الآية من القارئ ثم أعد التسميع"
                            },
                            fontSize = 14.sp, lineHeight = 21.sp,
                            color = if (missed.isEmpty()) C.Green else Color(0xFF6E4700),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = { startListening() },
                        colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                    ) { Text("أعد التسميع", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
                    // لا ينتقل الطفل إلى الآية التالية قبل أن تُقرأ هذه الآية كاملة صحيحة
                    val perfect = r.matched.all { it }
                    if (!perfect) Text(
                        "لن تنتقل للآية التالية قبل أن تتقن هذه الآية",
                        fontSize = 14.sp, color = Color(0xFF6E4700), fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.GoldSoft).padding(10.dp),
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { playAyah() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp),
                        ) {
                            if (audioLoading) CircularProgressIndicator(Modifier.size(18.dp), color = C.Green, strokeWidth = 2.dp)
                            else Text("اسمع الآية", color = C.Ink, fontWeight = FontWeight.Bold)
                        }
                        Button(
                                onClick = {
                                if (hideLevel < 4) {
                                    hideLevel++
                                    reachedLevel = maxOf(reachedLevel, hideLevel)
                                    result = null
                                    stage = Stage.Start
                                } else if (current < last) goToAyah(current + 1)
                                else if (s.review) {
                                    state.completeReview(s.surah, failedAttempts)
                                    go(Screen.Review)
                                } else back()
                            },
                            enabled = perfect,
                            colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp),
                        ) {
                            Text(
                                when {
                                    !perfect -> "أتقن الآية أولاً"
                                    hideLevel < 4 -> "المستوى التالي"
                                    current < last -> "الآية التالية"
                                    s.review -> "أنهِ المراجعة"
                                    else -> "رجوع للحفظ"
                                },
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** بطاقة الآية: الكلمات الظاهرة والمربعات المخفية */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordsCard(
    title: String?,
    words: List<String>,
    ayahNo: Int,
    revealed: List<Boolean>,
    ghost: Boolean,
    next: Int,
    hint: Int,
    highlightBorder: Boolean,
    matched: List<Boolean>? = null,
    resultMode: Boolean = false,
    preShown: List<Boolean>? = null,
    footer: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(C.White)
            .border(if (highlightBorder) 2.dp else 1.dp, if (highlightBorder) GoldDash else C.Line, shape)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (title != null) Text(title, fontSize = 14.sp, color = C.Muted, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        FlowRow(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 130.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            words.forEachIndexed { i, w ->
                val ok = matched?.getOrNull(i) == true
                when {
                    resultMode -> WordChip(w, if (ok) C.Mint else C.RedSoft, if (ok) C.Green else DeepRed, border = if (ok) null else C.Red,
                        modifier = Modifier.align(Alignment.CenterVertically))
                    ok -> WordChip(w, C.Mint, C.Green, modifier = Modifier.align(Alignment.CenterVertically))
                    // كلمات الإخفاء التدريجي المعروضة من البداية
                    preShown?.getOrNull(i) == true && !ghost -> WordChip(w, C.Ground, C.Muted, modifier = Modifier.align(Alignment.CenterVertically))
                    i == hint && !ghost -> HintSlot(Quran.plain(w).take(1), w, modifier = Modifier.align(Alignment.CenterVertically))
                    revealed.getOrNull(i) == true && ghost -> WordChip(w, Color.Transparent, C.Muted, modifier = Modifier.align(Alignment.CenterVertically))
                    else -> HiddenSlot(w, active = i == next, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
            QuranWord("﴿${arabicDigits(ayahNo)}﴾", 24.sp, color = C.Green, modifier = Modifier.align(Alignment.CenterVertically))
        }
        footer()
    }
}

@Composable
private fun WordChip(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier, border: Color? = null) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.clip(shape).background(bg)
            .then(if (border != null) Modifier.border(2.dp, border, shape) else Modifier)
            .heightIn(min = 58.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { QuranWord(text, 32.sp, color = fg) }
}

private fun slotWidth(word: String) = (Quran.plain(word).length * 16 + 34).coerceIn(60, 160).dp

@Composable
private fun HiddenSlot(word: String, active: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val alpha = if (active) {
        val t = rememberInfiniteTransition(label = "next")
        t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a").value
    } else 1f
    Box(
        modifier.width(slotWidth(word)).height(58.dp).clip(shape)
            .background(if (active) C.Ground else Slot)
            .dashedBorder(if (active) GoldDash else SlotLine, 14f)
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center,
    ) {
        if (active) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1f, 0.6f, 0.3f).forEach { a ->
                Box(Modifier.size(8.dp).graphicsLayer { this.alpha = a }.clip(CircleShape).background(GoldDash))
            }
        }
    }
}

@Composable
private fun HintSlot(letter: String, word: String, modifier: Modifier = Modifier) {
    Box(
        modifier.width(slotWidth(word)).height(58.dp).clip(RoundedCornerShape(14.dp))
            .background(C.GoldSoft).dashedBorder(GoldDash, 14f),
        contentAlignment = Alignment.Center,
    ) { QuranWord("$letter…", 30.sp, color = C.GoldInk) }
}

/** إطار متقطع حول المربع المخفي */
private fun Modifier.dashedBorder(color: Color, radiusDp: Float): Modifier = this.drawBehind {
    val d = density
    drawRoundRect(
        color = color,
        topLeft = Offset(d, d),
        size = Size(size.width - 2 * d, size.height - 2 * d),
        cornerRadius = CornerRadius(radiusDp * d),
        style = Stroke(width = 2f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * d, 7f * d))),
    )
}

@Composable
private fun MicPulse(level: Float) {
    val scale by animateFloatAsState(1f + level * 0.25f, label = "mic")
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(150.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(C.Blue.copy(alpha = 0.10f)))
        Box(Modifier.size(114.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(C.Blue.copy(alpha = 0.18f)))
        Box(Modifier.size(84.dp).clip(CircleShape).background(C.Blue), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Mic, null, tint = C.White, modifier = Modifier.size(38.dp))
        }
    }
}

@Composable
private fun ScoreBanner(r: ReciteResult) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(C.Ink).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(92.dp)) {
                val w = 10.dp.toPx()
                val inset = w / 2
                val arcSize = Size(size.width - w, size.height - w)
                drawArc(RingTrack, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
                drawArc(GoldDash, -90f, 360f * r.score, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
            Text("${arabicDigits(r.percent)}٪", color = C.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                when {
                    r.score >= 0.999f -> "ما شاء الله! قراءة كاملة"
                    r.score >= 0.9f -> "أحسنت!"
                    r.score >= 0.7f -> "قريب جداً!"
                    else -> "حاول مرة أخرى"
                },
                color = C.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold,
            )
            Text(
                "قرأت ${arabicDigits(r.matched.count { it })} كلمات من ${arabicDigits(r.words.size)} صحيحة",
                color = C.Mint, fontSize = 14.sp,
            )
            if (r.stars > 0) Text(
                if (r.stars == 3) "+٣ نجوم" else "+١ نجمة",
                color = GoldDash, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun Legend(bg: Color, line: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(bg).border(1.dp, line, RoundedCornerShape(4.dp)))
        Text(label, fontSize = 13.sp, color = C.Muted)
    }
}
