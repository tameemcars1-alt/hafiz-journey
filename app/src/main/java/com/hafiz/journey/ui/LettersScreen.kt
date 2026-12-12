package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.arabicDigits

/** حروف الهجاء الثمانية والعشرون بترتيب القاعدة */
val QAIDA_LETTERS: List<Pair<String, String>> = listOf(
    "ا" to "ألف", "ب" to "باء", "ت" to "تاء", "ث" to "ثاء",
    "ج" to "جيم", "ح" to "حاء", "خ" to "خاء", "د" to "دال",
    "ذ" to "ذال", "ر" to "راء", "ز" to "زاي", "س" to "سين",
    "ش" to "شين", "ص" to "صاد", "ض" to "ضاد", "ط" to "طاء",
    "ظ" to "ظاء", "ع" to "عين", "غ" to "غين", "ف" to "فاء",
    "ق" to "قاف", "ك" to "كاف", "ل" to "لام", "م" to "ميم",
    "ن" to "نون", "ه" to "هاء", "و" to "واو", "ي" to "ياء",
)

/**
 * القاعدة النورانية: حرف بعد حرف. لا يُفتح الحرف التالي إلا بعد أن يقرأ الطفل الحالي.
 * ملاحظة: لا يوجد صوت لكل حرف بعد، فيقرأه الطفل بصوته.
 */
@Composable
fun LettersScreen(state: AppState, s: Screen.Letters, go: (Screen) -> Unit) {
    val total = QAIDA_LETTERS.size
    val i = s.index.coerceIn(0, total - 1)
    val (letter, name) = QAIDA_LETTERS[i]
    val learned = i < state.lettersDone

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        TopBar(
            title = "القاعدة النورانية",
            subtitle = "الحرف ${arabicDigits(i + 1)} من ${arabicDigits(total)}",
            onBack = { go(Screen.Map) },
        )
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProgressBar(state.lettersDone.coerceAtMost(total).toFloat() / total)

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(C.White).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("اقرأ الحرف بصوت واضح", fontSize = 14.sp, color = C.Muted, fontWeight = FontWeight.Bold)
                QuranWord(letter, 120.sp, color = C.Green)
                Text(name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (learned) "قرأته، أحسنت ✓" else "اضغط «تم» بعد أن تقرأه",
                    fontSize = 14.sp,
                    color = if (learned) C.Green else C.Muted,
                    fontWeight = FontWeight.Bold,
                )
            }

            Button(
                onClick = {
                    state.lettersDone = maxOf(state.lettersDone, i + 1)
                    state.save()
                },
                enabled = !learned,
                colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) { Text("تم، قرأته", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { go(Screen.Letters(i - 1)) },
                    enabled = i > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) { Text("السابق", color = C.Ink, fontWeight = FontWeight.Bold) }
                Button(
                    onClick = { if (i + 1 < total) go(Screen.Letters(i + 1)) else go(Screen.Map) },
                    enabled = learned,
                    colors = ButtonDefaults.buttonColors(containerColor = C.Gold, contentColor = C.Ink),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) { Text(if (i + 1 < total) "الحرف التالي" else "أنهيت القاعدة", fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}
