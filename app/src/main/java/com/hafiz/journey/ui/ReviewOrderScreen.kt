package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.Ayah
import com.hafiz.journey.data.arabicDigits
import com.hafiz.journey.data.surahName

private val WrongBg = Color(0xFFFCE7E5)

/**
 * ترتيب كلمات الآية في المراجعة: يضغط الطفل الكلمات بترتيبها الصحيح،
 * ولا تُفتح الآية التالية إلا بعد الترتيب الكامل.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewOrderScreen(state: AppState, s: Screen.ReviewOrder, go: (Screen) -> Unit) {
    // يبقى عدد الأخطاء طوال المراجعة، وينتهي بحفظه عند آخر آية
    var mistakes by rememberSaveable { mutableStateOf(0) }

    SurahLoader(s.surah, onBack = { go(Screen.ReviewModes(s.surah)) }) { ayahs ->
        val k = s.ayah.coerceIn(1, ayahs.size)
        val ayah: Ayah = ayahs[k - 1]
        val words = ayah.words
        val last = ayahs.size

        // فهارس الكلمات المرتبة، وترتيب ظهورها في البنك مخلوط
        var placed by remember(k) { mutableStateOf(listOf<Int>()) }
        var wrongPick by remember(k) { mutableStateOf<Int?>(null) }
        var hinted by remember(k) { mutableStateOf(false) }
        var wrongThis by remember(k) { mutableIntStateOf(0) }
        val pool = remember(k) { words.indices.shuffled().let { if (it == words.indices.toList() && words.size > 1) it.reversed() else it } }

        val solved = words.isNotEmpty() && placed.size == words.size
        val nextNeeded = if (placed.size < words.size) words[placed.size] else null

        fun tap(idx: Int) {
            if (solved) return
            if (words[idx] == nextNeeded) {
                placed = placed + idx
                wrongPick = null
                hinted = false
                if (placed.size == words.size) {
                    state.addStars(if (wrongThis == 0) 3 else 1)
                }
            } else {
                wrongPick = idx
                wrongThis++
                mistakes++
            }
        }

        fun nextAyah() {
            if (k < last) go(Screen.ReviewOrder(s.surah, k + 1))
            else {
                state.completeReview(s.surah, mistakes)
                mistakes = 0
                go(Screen.Review)
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TopBar(
                title = "رتّب الكلمات",
                subtitle = "مراجعة سورة ${surahName(s.surah)} · الآية ${arabicDigits(k)} من ${arabicDigits(last)}",
                onBack = { go(Screen.ReviewModes(s.surah)) },
            )

            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ProgressBar(if (words.isEmpty()) 0f else placed.size.toFloat() / words.size)

                Text(
                    "اضغط الكلمات بترتيب الآية، من اليمين إلى اليسار",
                    fontSize = 14.sp, color = C.Muted,
                )

                // خانات الترتيب
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.White)
                        .padding(14.dp).heightIn(min = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("مكان الكلمات", fontSize = 12.sp, color = C.Muted, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        words.forEachIndexed { i, _ ->
                            val filled = i < placed.size
                            Box(
                                Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
                                    .background(if (filled) C.Mint else C.Ground)
                                    .border(2.dp, if (filled) C.Green else if (i == placed.size && !solved) C.Gold else C.Line, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (filled) QuranWord(words[placed[i]], 24.sp, color = C.Green)
                                else Text(" ", fontSize = 24.sp)
                            }
                        }
                    }
                    wrongPick?.let {
                        Text(
                            "ليست في مكانها، جرّب مرة أخرى",
                            fontSize = 14.sp, color = C.Red, fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(WrongBg).padding(8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                    if (solved) Text(
                        "ما شاء الله! رتّبت الآية كاملة",
                        fontSize = 14.sp, color = C.Green, fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }

                // بنك الكلمات
                Text("الكلمات المتاحة", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pool.filter { it !in placed }.forEach { idx ->
                        val isWrong = wrongPick == idx
                        val isHint = hinted && words[idx] == nextNeeded
                        Box(
                            Modifier.heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (isWrong) WrongBg else C.White)
                                .border(2.dp, when {
                                    isWrong -> C.Red
                                    isHint -> C.Gold
                                    else -> C.Line
                                }, RoundedCornerShape(14.dp))
                                .clickable(enabled = !solved) { tap(idx) }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) { QuranWord(words[idx], 26.sp, color = C.Ink) }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { placed = emptyList(); wrongPick = null; hinted = false },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        enabled = placed.isNotEmpty() && !solved,
                    ) { Text("مسح", color = C.Ink, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { hinted = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                        enabled = !solved && !hinted && nextNeeded != null,
                    ) {
                        Icon(Icons.Filled.Lightbulb, null, tint = C.Ink)
                        Text("  تلميح", color = C.Ink, fontWeight = FontWeight.Bold)
                    }
                }

                // لا تُفتح الآية التالية قبل الترتيب الكامل
                Button(
                    onClick = { nextAyah() },
                    enabled = solved,
                    colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Text(
                        when {
                            !solved -> "أتقن الترتيب أولاً"
                            k < last -> "الآية التالية"
                            else -> "أنهِ المراجعة"
                        },
                        fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}
