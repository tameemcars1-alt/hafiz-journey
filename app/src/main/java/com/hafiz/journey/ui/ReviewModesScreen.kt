package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.surahName

/** اختيار طريقة المراجعة لسورة: التسميع الذكي أو ترتيب الكلمات */
@Composable
fun ReviewModesScreen(s: Screen.ReviewModes, go: (Screen) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopBar(
            title = "مراجعة سورة ${surahName(s.surah)}",
            subtitle = "اختر طريقة المراجعة",
            onBack = { go(Screen.Review) },
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ModeCard(
                title = "سمّع من حفظك",
                body = "التسميع الذكي: تظهر الكلمة حين يقولها الطفل صحيحة، ولا تنتقل للآية التالية قبل إتقانها.",
                tag = "🎙 ابدأ",
                filled = true,
            ) { go(Screen.Recite(s.surah, 1, -1, 1, review = true)) }
            ModeCard(
                title = "رتّب الكلمات",
                body = "الطفل يضغط كلمات الآية بترتيبها الصحيح، من اليمين إلى اليسار.",
                tag = "🧩 ابدأ",
                filled = false,
            ) { go(Screen.ReviewOrder(s.surah, 1)) }
        }
    }
}

@Composable
private fun ModeCard(title: String, body: String, tag: String, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val fg = if (filled) C.White else C.Ink
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (filled) C.Green else C.White)
            .then(if (filled) Modifier else Modifier.border(2.dp, C.Gold, shape))
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = fg, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Text(body, color = if (filled) C.Mint else C.Muted, fontSize = 14.sp, lineHeight = 21.sp)
        Row(Modifier.height(34.dp).clip(RoundedCornerShape(10.dp))
            .background(if (filled) C.White.copy(alpha = 0.18f) else C.GoldSoft)
            .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(tag, color = if (filled) C.White else C.GoldInk, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
