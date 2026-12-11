package com.hafiz.journey.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.Certificate
import com.hafiz.journey.data.JOURNEY

private const val GIFT_EVERY = 50

@Composable
fun TreasureScreen(state: AppState) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("كنزي", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)

        val next = (state.stars / GIFT_EVERY + 1) * GIFT_EVERY
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Ink).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Filled.Star, null, tint = C.Gold, modifier = Modifier.size(56.dp))
                Column {
                    Text("${state.stars} نجمة", color = C.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Text("باقي ${next - state.stars} نجمة على الهدية القادمة", color = C.Mint, fontSize = 14.sp)
                }
            }
            ProgressBar((state.stars % GIFT_EVERY) / GIFT_EVERY.toFloat(), color = C.Gold, track = Color(0xFF2B5A4E))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat("${state.masteredCount()}", "سورة", Modifier.weight(1f))
            Stat("${state.memorizedAyahs()}", "آية", Modifier.weight(1f))
            Stat("${state.bestStreak}", "أطول سلسلة", Modifier.weight(1f))
        }

        Text("أوسمتي", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        state.badges().chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { b ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                            .background(if (b.earned) C.White else C.Locked)
                            .border(1.dp, C.Line, RoundedCornerShape(18.dp))
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            Modifier.size(56.dp).clip(CircleShape).background(if (b.earned) C.GoldSoft else C.Ground),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (b.earned) Icons.Filled.MilitaryTech else Icons.Filled.Lock, null,
                                tint = if (b.earned) C.GoldInk else C.Muted, modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            b.title, fontSize = 13.sp, textAlign = TextAlign.Center,
                            fontWeight = if (b.earned) FontWeight.Bold else FontWeight.Normal,
                            color = if (b.earned) C.Ink else C.Muted,
                        )
                    }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }

        Text("شهاداتي", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        val mastered = JOURNEY.filter { state.progress[it.number]?.mastered == true }
        if (mastered.isEmpty()) {
            Card(bg = C.Mint, border = null) { Text("أتمم أول سورة لتحصل على أول شهادة!", fontWeight = FontWeight.Bold) }
        }
        mastered.forEach { s ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFFDF6))
                    .border(2.dp, Color(0xFFC98A12), RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.MilitaryTech, null, tint = C.GoldInk)
                Text("شهادة حفظ سورة ${s.name}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Chip("مشاركة") {
                    try {
                        Certificate.share(context, s.name, state.childName)
                    } catch (e: Exception) {
                        Toast.makeText(context, "تعذّر إنشاء الشهادة", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Share, null, tint = C.Muted, modifier = Modifier.size(16.dp))
            Text("المشاركة تصنع صورة للشهادة يمكن إرسالها أو طباعتها", fontSize = 12.sp, color = C.Muted)
        }
    }
}

@Composable
fun Stat(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(C.White).border(1.dp, C.Line, RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = C.Green)
        Text(label, fontSize = 13.sp, color = C.Muted)
    }
}
