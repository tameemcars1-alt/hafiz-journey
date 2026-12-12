package com.hafiz.journey.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.Ayah
import com.hafiz.journey.data.AudioCache
import com.hafiz.journey.data.AyahPlayer
import com.hafiz.journey.data.Listener
import com.hafiz.journey.data.Recite
import com.hafiz.journey.data.arabicDigits
import com.hafiz.journey.data.surahName
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** الحفظ كلمة بكلمة: يقول الطفل كل كلمة وحدها، فتُعتمد الكلمة إذا قالها صحيحة */
@Composable
fun WordsScreen(state: AppState, s: Screen.Words, go: (Screen) -> Unit) {
    val back: () -> Unit = { go(Screen.Learn(s.surah)) }
    SurahLoader(s.surah, onBack = back) { ayahs -> WordsContent(state, s, ayahs, go, back) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordsContent(
    state: AppState,
    s: Screen.Words,
    ayahs: List<Ayah>,
    go: (Screen) -> Unit,
    back: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val k = s.ayah.coerceIn(1, ayahs.size)
    val ayah = ayahs[k - 1]
    val words = ayah.words
    val n = words.size

    var idx by remember(k) { mutableIntStateOf(0) }
    var doneSet by remember(k) { mutableStateOf(setOf<Int>()) }
    var msg by remember(k) { mutableStateOf<String?>(null) }
    var audioJob by remember { mutableStateOf<Job?>(null) }

    val listener = remember { Listener(context) }
    val player = remember { AyahPlayer() }
    DisposableEffect(Unit) { onDispose { listener.stop(); player.stop() } }

    fun check(heard: String) {
        if (n == 0 || idx >= n) return
        val r = Recite.compare(listOf(words[idx]), heard)
        if (r.matched.firstOrNull() == true) {
            doneSet = doneSet + idx
            msg = "أحسنت! الكلمة صحيحة"
            if (idx < n - 1) idx++
        } else {
            msg = "حاول مرة أخرى، أو اسمع الآية من القارئ"
        }
    }

    fun listen() {
        msg = null
        audioJob?.cancel(); player.stop()
        listener.start(
            onResult = { heard -> check(heard.joinToString(" ")) },
            onError = { err ->
                val partial = listener.partial
                if (partial.isNotBlank()) check(partial) else msg = err
            },
        )
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listen() else msg = "يحتاج التسميع إلى إذن الميكروفون"
    }

    fun startMic() {
        val ok = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (ok) listen() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun playAyah() {
        listener.stop(); audioJob?.cancel(); player.stop()
        audioJob = scope.launch {
            try {
                val f = AudioCache.file(context, state.reciter, ayah.global)
                player.playOnce(listOf(f.absolutePath), state.speed)
            } catch (e: Exception) {
                msg = "تعذّر تحميل الصوت، تأكد من الإنترنت"
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(
            title = "كلمة بكلمة",
            subtitle = "سورة ${surahName(s.surah)} · الآية ${arabicDigits(k)}",
            onBack = { listener.stop(); back() },
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProgressBar(if (n == 0) 0f else doneSet.size.toFloat() / n)

            msg?.let { Text(it, color = C.Ink, fontWeight = FontWeight.Bold) }

            if (n == 0) {
                Text("لا توجد كلمات في هذه الآية", color = C.Muted)
            } else if (doneSet.size == n) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.Mint).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("أتممت الآية كلها كلمة بكلمة", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = C.Green)
                    Button(
                        onClick = { go(Screen.Recite(s.surah, 1, -1, k)) },
                        colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) { Text("ارجع للتسميع الكامل", fontWeight = FontWeight.ExtraBold) }
                }
            } else {
                // الكلمة الحالية كبيرة، والكلمات المعتمدة تظهر في الصف
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(C.White).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "الكلمة ${arabicDigits(idx + 1)} من ${arabicDigits(n)}",
                        fontSize = 14.sp, color = C.Muted, fontWeight = FontWeight.Bold,
                    )
                    QuranWord(words[idx], 44.sp, color = C.Ink)
                    Text("اقرأها وحدها، ثم اضغط الميكروفون", fontSize = 14.sp, color = C.Muted, textAlign = TextAlign.Center)
                }

                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    words.forEachIndexed { i, w ->
                        val ok = doneSet.contains(i)
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(if (ok) C.Mint else C.Ground)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            if (ok) QuranWord(w, 22.sp, color = C.Green) else Text("…", fontSize = 18.sp, color = C.Muted)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Box(
                        Modifier.size(96.dp).clip(CircleShape).background(C.Blue).clickable { startMic() },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Mic, "قلها أنت", tint = C.White, modifier = Modifier.size(44.dp)) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { playAyah() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp),
                    ) { Text("اسمع الآية", color = C.Ink, fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { if (idx < n - 1) idx++ },
                        enabled = idx < n - 1,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp),
                    ) { Text("الكلمة التالية", color = C.Ink, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
