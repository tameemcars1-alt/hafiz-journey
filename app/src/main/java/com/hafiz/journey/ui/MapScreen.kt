package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.JOURNEY
import com.hafiz.journey.data.SurahInfo
import com.hafiz.journey.data.surahName

private val SoftMint = Color(0xFFBFE3D6)

@Composable
fun MapScreen(state: AppState, go: (Screen) -> Unit) {
    val current = state.currentSurah()
    var chosen by remember { mutableStateOf<SurahInfo?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Header(state, current?.number, go) }
        itemsIndexed(JOURNEY) { i, s ->
            val p = state.progress[s.number]
            val done = p?.mastered == true
            val isCurrent = s == current
            Station(
                name = s.name,
                done = done,
                current = isCurrent,
                progressText = if (isCurrent && p != null && p.total > 0) "${p.memorized} من ${p.total} آية" else null,
                showConnector = i < JOURNEY.size - 1,
                onClick = when {
                    isCurrent -> ({ go(Screen.Learn(s.number)) })
                    done -> ({ chosen = s })
                    else -> null
                },
            )
        }
    }

    chosen?.let { s ->
        AlertDialog(
            onDismissRequest = { chosen = null },
            title = { Text("سورة ${s.name}", fontWeight = FontWeight.ExtraBold) },
            text = { Text("ماذا تريد أن تفعل؟") },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { chosen = null; go(Screen.ReviewModes(s.number)) },
                        colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.History, null)
                        Text("  راجعها الآن", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { chosen = null; go(Screen.Learn(s.number, full = true)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Headphones, null, tint = C.Ink)
                        Text("  استمع للسورة كاملة", color = C.Ink, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { chosen = null }, modifier = Modifier.fillMaxWidth()) { Text("إلغاء", color = C.Muted) }
                }
            },
        )
    }

    if (!state.askedName && state.childName.isBlank()) NameDialog(state)
}

@Composable
private fun NameDialog(state: AppState) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        title = { Text("أهلاً بك في رحلة الحافظ!", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ما اسمك يا بطل؟")
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(20) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                state.childName = name.trim(); state.askedName = true; state.save()
            }) { Text("ابدأ الرحلة") }
        },
        dismissButton = {
            TextButton(onClick = { state.askedName = true; state.save() }) { Text("لاحقاً", color = C.Muted) }
        },
    )
}

@Composable
private fun Header(state: AppState, currentSurah: Int?, go: (Screen) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        UpdateBanner()
        Column {
            Text("خريطة الحفظ", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("رحلتك من الفاتحة إلى الناس، سورة بعد سورة", fontSize = 13.sp, color = C.Muted)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val n = state.childName.trim()
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(C.Green).clickable { go(Screen.Settings) },
                contentAlignment = Alignment.Center,
            ) {
                if (n.isEmpty()) Icon(Icons.Filled.Star, null, tint = C.White)
                else Text(n.first().toString(), color = C.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f)) {
                Text("السلام عليكم", fontSize = 14.sp, color = C.Muted)
                Text(if (n.isEmpty()) "أهلاً يا بطل!" else "أهلاً يا $n!", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Row(
                Modifier.clip(CircleShape).background(C.White).border(1.dp, C.Line, CircleShape)
                    .clickable { go(Screen.Treasure) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Star, null, tint = C.Gold, modifier = Modifier.size(22.dp))
                Text("${state.stars}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // بطاقة ورد اليوم
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Ink).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (state.didToday()) "أنجزت وردك اليوم، أحسنت!" else "وردك اليوم", color = SoftMint, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (state.streak > 0) Text(
                    "${state.streak} أيام متتالية", color = C.White, fontSize = 13.sp,
                    modifier = Modifier.clip(CircleShape).background(C.Green).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (currentSurah == null) {
                Text("ما شاء الله! أتممت الرحلة كلها", color = C.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("استمر في المراجعة حتى يبقى حفظك ثابتاً", color = C.Mint, fontSize = 15.sp)
            } else {
                val p = state.progress[currentSurah]
                val from = (p?.memorized ?: 0) + 1
                val to = if (p != null && p.total > 0) minOf(p.total, from + state.dailyAyahs - 1) else from + state.dailyAyahs - 1
                Text(
                    "سورة ${surahName(currentSurah)} · " + if (from == to) "الآية $from" else "الآيات $from–$to",
                    color = C.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                )
            }
            val due = state.dueReviews()
            if (due.isNotEmpty()) Text(
                "ومعه مراجعة: " + due.take(3).joinToString("، ") { "سورة ${it.name}" },
                color = C.Mint, fontSize = 15.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (currentSurah != null) Button(
                    onClick = { go(Screen.Learn(currentSurah)) },
                    colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Text(" ابدأ الحفظ", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (due.isNotEmpty()) Button(
                    onClick = { go(Screen.Review) },
                    colors = ButtonDefaults.buttonColors(containerColor = C.Green, contentColor = C.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(if (currentSurah != null) 0.8f else 1f).height(52.dp),
                ) { Text("راجع", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = C.Green)
                Text("رحلتي", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text("${state.masteredCount()} من ${JOURNEY.size} سورة", fontSize = 14.sp, color = C.Muted)
        }
    }
}

@Composable
private fun Station(
    name: String,
    done: Boolean,
    current: Boolean,
    progressText: String?,
    showConnector: Boolean,
    onClick: (() -> Unit)?,
) {
    // مسار عمودي: دائرة الحالة على اليمين (RTL) وبطاقة السورة بجانبها
    val cardShape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val size = if (current) 44.dp else 36.dp
            val bg = when { current -> C.Gold; done -> C.Green; else -> C.Locked }
            Box(
                Modifier.size(size).clip(CircleShape).background(bg),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    current -> Icon(Icons.Filled.Star, null, tint = C.Ink, modifier = Modifier.size(22.dp))
                    done -> Icon(Icons.Filled.Check, null, tint = C.White, modifier = Modifier.size(20.dp))
                    else -> Icon(Icons.Filled.Lock, null, tint = C.Muted, modifier = Modifier.size(16.dp))
                }
            }
            if (showConnector) {
                Box(Modifier.width(4.dp).height(28.dp).clip(CircleShape).background(if (done) C.Green else C.Line))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier.weight(1f).padding(bottom = 12.dp)
                .clip(cardShape)
                .background(if (current) C.GoldSoft else C.White)
                .then(if (current) Modifier.border(2.dp, C.Gold, cardShape) else Modifier)
                .then(if (!done && !current) Modifier.alpha(0.6f) else Modifier)
                .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(name, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (current || done) C.Ink else C.Muted)
            when {
                current -> {
                    Text("هنا أنت الآن", fontSize = 12.sp, color = C.GoldInk, fontWeight = FontWeight.Bold)
                    if (progressText != null) Text(progressText, fontSize = 12.sp, color = C.Muted)
                }
                done -> Text("متقنة", fontSize = 12.sp, color = C.Green, fontWeight = FontWeight.Bold)
                else -> Text("تفتح بعد إتقان السورة السابقة", fontSize = 12.sp, color = C.Muted)
            }
        }
    }
}
