package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.hafiz.journey.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val Ground = Color(0xFFF3F7F2)
    val Ink = Color(0xFF10332B)
    val Muted = Color(0xFF4F665F)
    val Green = Color(0xFF1E6B57)
    val Mint = Color(0xFFDFF3EA)
    val Gold = Color(0xFFF2B544)
    val GoldSoft = Color(0xFFFCE7B8)
    val GoldInk = Color(0xFF8A5A00)
    val Line = Color(0xFFDCE7E1)
    val Locked = Color(0xFFE4ECE7)
    val Blue = Color(0xFF2F6FD1)
    val BlueSoft = Color(0xFFE7F0FB)
    val Red = Color(0xFFE0605A)
    val RedSoft = Color(0xFFFBE3E1)
    val White = Color.White
}

/** خط أميري قرآن: مصمم خصيصاً لرسم المصحف العثماني (رخصة OFL) */
val QuranFont: FontFamily = FontFamily(Font(R.font.amiri_quran))
val TitleFont: FontFamily = FontFamily(Font(R.font.amiri_bold, FontWeight.Bold))

@Composable
fun HafizTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = C.Green, onPrimary = C.White, secondary = C.Gold, onSecondary = C.Ink,
            background = C.Ground, onBackground = C.Ink, surface = C.White, onSurface = C.Ink,
        ),
        content = content,
    )
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    bg: Color = C.White,
    border: Color? = C.Line,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    var m = modifier.fillMaxWidth().clip(shape).background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    Column(m.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun TopBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(C.White)
                    .border(1.dp, C.Line, RoundedCornerShape(14.dp)),
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = C.Ink) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = C.Ink)
            if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = C.Muted)
        }
        trailing()
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color = C.Green, track: Color = C.Line, height: Int = 10) {
    Box(Modifier.fillMaxWidth().height(height.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height.dp).clip(CircleShape).background(color))
    }
}

@Composable
fun Dots(done: Int, total: Int, color: Color = C.Green) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { i ->
            Box(Modifier.size(12.dp).clip(CircleShape).background(if (i < done) color else C.Line))
        }
    }
}

@Composable
fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))

/**
 * كلمة أو نص قصير بخط المصحف في منتصف مربعه.
 * خط أميري قرآن يحجز مساحة كبيرة فوق الحروف لعلامات التشكيل فتظهر الكلمة أسفل مربعها،
 * فنضبط ارتفاع السطر ونرفع الكلمة بمقدار هذا الفرق.
 */
@Composable
fun QuranWord(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    lineMul: Float = 1.6f,
) {
    val shift = with(LocalDensity.current) { (size.value * 0.24f).sp.toDp() }
    Text(
        text,
        modifier = modifier.offset(y = -shift),
        color = color,
        textAlign = textAlign,
        // لا نقص أطراف الحروف النازلة تحت السطر (ر، ى، س، ن…) إذا كان المربع أقصر من ارتفاع الخط
        overflow = TextOverflow.Visible,
        style = TextStyle(
            fontFamily = QuranFont,
            fontSize = size,
            lineHeight = size * lineMul,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}
