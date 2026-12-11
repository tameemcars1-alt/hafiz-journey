package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ReviewScreen(state: AppState, go: (Screen) -> Unit) {
    val today = state.today()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text("المراجعة الذكية", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("حتى يبقى ما حفظته ثابتاً", fontSize = 15.sp, color = C.Muted)
        }

        // آخر 7 أيام
        Card {
            val last7 = (6 downTo 0).map { today - it }
            val activeCount = last7.count { state.activeDays.contains(it) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("آخر 7 أيام", fontWeight = FontWeight.ExtraBold)
                Text("$activeCount أيام من 7", color = C.Muted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                last7.forEach { d ->
                    val active = state.activeDays.contains(d)
                    val isToday = d == today
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(if (active) C.Green else if (isToday) C.GoldSoft else C.White)
                                .border(2.dp, if (active) C.Green else if (isToday) C.Gold else C.Line, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { if (active) Icon(Icons.Filled.Check, null, tint = C.White, modifier = Modifier.size(18.dp)) }
                        val name = if (isToday) "اليوم"
                        else LocalDate.ofEpochDay(d).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ar"))
                        Text(name, fontSize = 12.sp, color = if (isToday) C.Ink else C.Muted,
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Normal, maxLines = 1)
                    }
                }
            }
        }

        val due = state.dueReviews()
        val upcoming = state.upcomingReviews()

        Text("مراجعة اليوم", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        if (due.isEmpty()) {
            Card(bg = C.Mint, border = null) {
                Text(
                    if (upcoming.isEmpty()) "احفظ أول سورة وستظهر مراجعاتها هنا." else "لا توجد مراجعة اليوم، أحسنت!",
                    color = C.Ink, fontWeight = FontWeight.Bold,
                )
            }
        }
        due.forEach { s ->
            val p = state.progress[s.number]!!
            Card(border = C.Gold) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("سورة ${s.name}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("موعدها اليوم", fontSize = 14.sp, color = C.GoldInk, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { go(Screen.Quiz(s.number, 1, -1, review = true)) },
                        colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp),
                    ) { Text("راجع الآن", fontWeight = FontWeight.ExtraBold) }
                }
                Strength(p.strength, C.Gold)
            }
        }

        if (upcoming.isNotEmpty()) {
            Text("القادمة", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            upcoming.forEach { s ->
                val p = state.progress[s.number]!!
                val days = (p.nextReview - today).toInt()
                Card {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("سورة ${s.name}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                            Text(if (days == 1) "المراجعة غداً" else "المراجعة بعد $days أيام", fontSize = 14.sp, color = C.Muted)
                        }
                        if (p.strength >= 4) Text(
                            "ثابتة", color = C.Green, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clip(CircleShape).background(C.Mint).padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Chip("راجع الآن") { go(Screen.Quiz(s.number, 1, -1, review = true)) }
                    }
                    Strength(p.strength, C.Green)
                }
            }
        }

        Card(bg = C.BlueSoft, border = null) {
            Text("كيف تعمل المراجعة؟", fontWeight = FontWeight.ExtraBold)
            Text(
                "بعد يوم  ←  3 أيام  ←  أسبوع  ←  أسبوعين  ←  شهر",
                fontSize = 14.sp, color = Color(0xFF1F4E96), fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.White)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
            Text("كلما أتقن الطفل السورة طالت المدة قبل مراجعتها التالية، وإذا أخطأ كثيراً قصُرت.",
                fontSize = 13.sp, color = C.Muted)
        }
    }
}

@Composable
private fun Strength(value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("قوة الحفظ", fontSize = 14.sp, color = C.Muted)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(5) { i ->
                Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (i < value) color else C.Locked))
            }
        }
        Text("$value من 5", fontSize = 14.sp, color = C.Muted)
    }
}
