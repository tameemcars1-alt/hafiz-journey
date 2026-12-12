package com.hafiz.journey.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.Ayah
import com.hafiz.journey.data.Quran
import com.hafiz.journey.data.arabicDigits
import com.hafiz.journey.data.surahName

/** أنواع الأسئلة */
private sealed interface Question {
    val ayah: Ayah

    /** كلمة ناقصة: يختار الطفل الكلمة الصحيحة من 4 */
    data class MissingWord(override val ayah: Ayah, val blank: Int, val choices: List<String>) : Question {
        val answer: String get() = ayah.words[blank]
    }

    /** ما الآية التالية؟ يختار من 3 آيات */
    data class NextAyah(override val ayah: Ayah, val next: Ayah, val choices: List<Ayah>) : Question

    /** رتّب كلمات الآية */
    data class Arrange(override val ayah: Ayah, val shuffled: List<Int>) : Question
}

private fun same(a: String, b: String) = Quran.plain(a) == Quran.plain(b)

private fun buildQuestions(all: List<Ayah>, from: Int, to: Int, review: Boolean): List<Question> {
    val last = if (to <= 0) all.size else minOf(to, all.size)
    var picked = all.filter { it.inSurah in from..last }
    if (review && picked.size > 8) picked = picked.shuffled().take(8).sortedBy { it.inSurah }
    val pool = all.flatMap { it.words }.distinctBy { Quran.plain(it) }

    return picked.mapIndexed { i, a ->
        val words = a.words
        val canArrange = words.size in 3..8 && words.map { Quran.plain(it) }.distinct().size >= 3
        val nextAyah = all.getOrNull(a.inSurah) // الآية التي بعدها في السورة
        val canNext = nextAyah != null && all.size >= 3 && nextAyah.inSurah <= last
        val types = buildList {
            add(0)
            if (canArrange) add(2)
            if (canNext) add(1)
        }
        when (types[i % types.size]) {
            2 -> {
                var order = words.indices.shuffled()
                var tries = 0
                while (order == words.indices.toList() && tries < 5) { order = words.indices.shuffled(); tries++ }
                Question.Arrange(a, order)
            }
            1 -> {
                val wrong = all.filter { it.inSurah != nextAyah!!.inSurah && it.inSurah != a.inSurah && !same(it.text, nextAyah.text) }
                    .shuffled().take(2)
                Question.NextAyah(a, nextAyah!!, (wrong + nextAyah).shuffled())
            }
            else -> {
                val blank = if (words.size <= 1) 0 else words.indices.random()
                val answer = words[blank]
                val wrong = pool.filter { !same(it, answer) }.shuffled().take(3)
                Question.MissingWord(a, blank, (wrong + answer).shuffled())
            }
        }
    }
}

@Composable
fun QuizScreen(state: AppState, s: Screen.Quiz, go: (Screen) -> Unit) {
    val back: () -> Unit = { go(if (s.review) Screen.Review else Screen.Learn(s.surah)) }
    SurahLoader(s.surah, onBack = back) { ayahs -> QuizContent(state, s, ayahs, go, back) }
}

@Composable
private fun QuizContent(state: AppState, s: Screen.Quiz, ayahs: List<Ayah>, go: (Screen) -> Unit, back: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var attempt by remember { mutableIntStateOf(0) }
    val questions = remember(ayahs, attempt) { buildQuestions(ayahs, s.from, s.to, s.review) }
    var qi by remember(attempt) { mutableIntStateOf(0) }
    var hearts by remember(attempt) { mutableIntStateOf(3) }
    var mistakes by remember(attempt) { mutableIntStateOf(0) }
    var earned by remember(attempt) { mutableIntStateOf(0) }
    var finished by remember(attempt) { mutableStateOf(false) }
    var completedSurah by remember { mutableStateOf(false) }

    // حالة السؤال الحالي
    var solved by remember(attempt, qi) { mutableStateOf(false) }
    var hint by remember(attempt, qi) { mutableStateOf(false) }
    var wrongThisQuestion by remember(attempt, qi) { mutableIntStateOf(0) }
    val wrongPicks = remember(attempt, qi) { mutableStateListOf<String>() }
    val arranged = remember(attempt, qi) { mutableStateListOf<Int>() }

    LaunchedEffect(finished) {
        if (finished) {
            if (s.review) state.completeReview(s.surah, mistakes)
            else completedSurah = state.completeLearning(s.surah, ayahs.size, if (s.to <= 0) ayahs.size else s.to)
        }
    }

    fun correct() {
        solved = true
        val k = if (wrongThisQuestion == 0 && !hint) 3 else 1
        earned += k
        state.addStars(k)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun wrong() {
        wrongThisQuestion++; mistakes++; hearts--
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(
            title = if (s.review) "مراجعة سورة ${surahName(s.surah)}" else "اختبر نفسك",
            subtitle = if (finished || questions.isEmpty() || hearts <= 0) null
            else "سورة ${surahName(s.surah)} · سؤال ${qi + 1} من ${questions.size}",
            onBack = back,
        ) {
            Row {
                repeat(3) { i ->
                    Icon(
                        if (i < hearts) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, null,
                        tint = C.Red, modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when {
                questions.isEmpty() -> Text("لا توجد آيات للاختبار.", color = C.Muted)

                finished -> ResultCard(
                    title = when {
                        s.review -> "أحسنت المراجعة!"
                        completedSurah -> "ما شاء الله! أتممت سورة ${surahName(s.surah)}"
                        else -> "ما شاء الله! أتممت ورد اليوم"
                    },
                    body = buildString {
                        append("ربحت $earned نجمة في الاختبار")
                        if (s.review) append(" و5 نجوم للمراجعة")
                        if (completedSurah) append(" و10 نجوم لإتمام السورة، وحصلت على شهادة في كنزي!")
                    },
                    primary = "العودة للخريطة" to { go(Screen.Map) },
                    secondary = if (completedSurah) ("شاهد شهادتك" to { go(Screen.Treasure) }) else null,
                )

                hearts <= 0 -> ResultCard(
                    title = "لا بأس، حاول مرة أخرى",
                    body = "استمع للآيات مرة أخرى ثم عد للاختبار، أنت تقدر!",
                    primary = "أعد الاختبار" to { attempt += 1 },
                    secondary = "ارجع للاستماع" to { go(Screen.Learn(s.surah, full = s.review)) },
                )

                else -> {
                    val q = questions[qi]
                    if (!s.review) StageTabs(1, onListen = back, onTest = {})
                    ProgressBar(qi.toFloat() / questions.size, color = C.Gold)

                    when (q) {
                        is Question.MissingWord -> MissingWordView(q, solved, hint, wrongPicks) { c ->
                            if (!solved && !wrongPicks.contains(c)) {
                                if (same(c, q.answer)) correct() else { wrongPicks.add(c); wrong() }
                            }
                        }
                        is Question.NextAyah -> NextAyahView(q, solved, wrongPicks) { a ->
                            if (!solved && !wrongPicks.contains(a.text)) {
                                if (a.inSurah == q.next.inSurah) correct() else { wrongPicks.add(a.text); wrong() }
                            }
                        }
                        is Question.Arrange -> ArrangeView(q, arranged, solved, hint) { idx ->
                            if (!solved && !arranged.contains(idx)) {
                                val expected = q.ayah.words[arranged.size]
                                if (same(q.ayah.words[idx], expected)) {
                                    arranged.add(idx)
                                    if (arranged.size == q.ayah.words.size) correct()
                                } else wrong()
                            }
                        }
                    }

                    if (solved) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Ink).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(Modifier.size(52.dp).clip(CircleShape).background(C.Gold), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Star, null, tint = C.Ink, modifier = Modifier.size(30.dp))
                            }
                            Text(
                                if (wrongThisQuestion == 0 && !hint) "أحسنت! +3 نجوم" else "أحسنت! +1 نجمة",
                                color = C.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = { if (qi < questions.size - 1) qi++ else finished = true },
                            colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                        ) {
                            Text(if (qi < questions.size - 1) "السؤال التالي" else "إنهاء", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    } else if (q !is Question.NextAyah) {
                        OutlinedButton(
                            onClick = { hint = true },
                            enabled = !hint,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) {
                            Icon(Icons.Filled.Lightbulb, null, tint = C.Ink)
                            Text(
                                if (q is Question.Arrange) "  تلميح: أظهر الكلمة التالية" else "  تلميح: أول حرف",
                                color = C.Ink, fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            VSpace(16)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MissingWordView(q: Question.MissingWord, solved: Boolean, hint: Boolean, wrongPicks: List<String>, onPick: (String) -> Unit) {
    Text("أكمل الآية: اختر الكلمة الناقصة", fontSize = 17.sp, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Card {
        FlowRow(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            q.ayah.words.forEachIndexed { i, w ->
                if (i == q.blank) {
                    Box(
                        Modifier.align(Alignment.CenterVertically)
                            .defaultMinSize(minWidth = 86.dp, minHeight = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (solved) C.Mint else C.Ground)
                            .border(2.dp, if (solved) C.Green else C.Line, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val shown = when {
                            solved -> w
                            hint -> Quran.plain(w).take(1) + "…"
                            else -> ""
                        }
                        QuranWord(shown, 26.sp, color = if (solved) C.Green else C.Muted)
                    }
                } else {
                    QuranWord(w, 26.sp, modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
            QuranWord("﴿${arabicDigits(q.ayah.inSurah)}﴾", 22.sp, color = C.Green, modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
    q.choices.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { c ->
                val isAnswer = same(c, q.answer)
                val isWrong = wrongPicks.contains(c)
                ChoiceButton(
                    text = c, quran = true,
                    good = solved && isAnswer, bad = isWrong,
                    modifier = Modifier.weight(1f).heightIn(min = 72.dp),
                ) { onPick(c) }
            }
            if (row.size == 1) Box(Modifier.weight(1f))
        }
    }
}

@Composable
private fun NextAyahView(q: Question.NextAyah, solved: Boolean, wrongPicks: List<String>, onPick: (Ayah) -> Unit) {
    Text("ما الآية التي تأتي بعد هذه الآية؟", fontSize = 17.sp, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Card(bg = C.Ink, border = null) {
        Text(
            "${q.ayah.text} ﴿${arabicDigits(q.ayah.inSurah)}﴾",
            fontFamily = QuranFont, fontSize = 24.sp, lineHeight = 48.sp, color = C.White,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
    q.choices.forEach { a ->
        ChoiceButton(
            text = a.text, quran = true, small = true,
            good = solved && a.inSurah == q.next.inSurah, bad = wrongPicks.contains(a.text),
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        ) { onPick(a) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArrangeView(q: Question.Arrange, arranged: List<Int>, solved: Boolean, hint: Boolean, onPick: (Int) -> Unit) {
    Text("رتّب كلمات الآية بالترتيب الصحيح", fontSize = 17.sp, fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    val words = q.ayah.words
    Card(bg = if (solved) C.Mint else C.White) {
        FlowRow(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (arranged.isEmpty()) Text("اضغط الكلمات بالترتيب…", color = C.Muted, modifier = Modifier.padding(12.dp))
            arranged.forEach { i -> QuranWord(words[i], 26.sp, color = C.Ink) }
            if (solved) QuranWord("﴿${arabicDigits(q.ayah.inSurah)}﴾", 22.sp, color = C.Green)
        }
    }
    val nextExpected = if (arranged.size < words.size) words[arranged.size] else null
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        q.shuffled.forEach { i ->
            if (!arranged.contains(i)) {
                val highlight = hint && nextExpected != null && same(words[i], nextExpected)
                ChoiceButton(
                    text = words[i], quran = true, good = highlight, bad = false,
                    modifier = Modifier.defaultMinSize(minWidth = 80.dp, minHeight = 58.dp),
                ) { onPick(i) }
            }
        }
    }
}

@Composable
private fun ChoiceButton(
    text: String,
    quran: Boolean,
    good: Boolean,
    bad: Boolean,
    modifier: Modifier,
    small: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when { good -> C.Mint; bad -> C.RedSoft; else -> C.White }
    val border = when { good -> C.Green; bad -> C.Red; else -> C.Line }
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = bg, contentColor = C.Ink),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        modifier = modifier,
    ) {
        // الكلمة في منتصف المربع تماماً
        Box(contentAlignment = Alignment.Center) {
            if (quran) QuranWord(text, if (small) 20.sp else 24.sp, color = C.Ink, lineMul = if (small) 1.9f else 1.6f)
            else Text(text, fontSize = 18.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ResultCard(
    title: String,
    body: String,
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>?,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Icons.Filled.EmojiEvents, null, tint = C.Gold, modifier = Modifier.size(110.dp))
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(body, fontSize = 17.sp, color = C.Muted, textAlign = TextAlign.Center)
        Button(
            onClick = primary.second,
            colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text(primary.first, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
        if (secondary != null) OutlinedButton(
            onClick = secondary.second,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(secondary.first, color = C.Ink, fontWeight = FontWeight.Bold) }
    }
}
