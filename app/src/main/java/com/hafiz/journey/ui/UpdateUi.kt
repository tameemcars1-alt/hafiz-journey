package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.data.Updater
import kotlinx.coroutines.launch

/** شريط يظهر في الخريطة عند توفر نسخة جديدة */
@Composable
fun UpdateBanner() {
    val st = Updater.status
    if (st != Updater.Status.Available && st != Updater.Status.Downloading && st != Updater.Status.Ready &&
        !(st == Updater.Status.Error && Updater.info != null)
    ) return
    UpdateCard(compact = true)
}

/** قسم التحديثات في الإعدادات */
@Composable
fun UpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Card {
        Text("النسخة الحالية: ${Updater.currentVersionName(context)}", fontWeight = FontWeight.Bold)
        when (Updater.status) {
            Updater.Status.Checking -> Text("جارٍ البحث عن تحديث…", color = C.Muted)
            Updater.Status.UpToDate -> Text("عندك آخر نسخة ✓", color = C.Green, fontWeight = FontWeight.Bold)
            else -> {}
        }
        if (Updater.info != null) UpdateCard(compact = false)
        else OutlinedButton(
            onClick = { scope.launch { Updater.check(context) } },
            enabled = Updater.status != Updater.Status.Checking,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("ابحث عن تحديث", color = C.Ink) }
        Updater.error?.let { Text(it, color = C.Red, fontSize = 14.sp) }
    }
}

@Composable
private fun UpdateCard(compact: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val info = Updater.info ?: return
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.BlueSoft).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.SystemUpdate, null, tint = C.Blue)
            Text("تحديث جديد: ${info.name}", fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        }
        if (!compact && info.notes.isNotBlank()) Text(info.notes, fontSize = 13.sp, color = C.Muted)
        when (Updater.status) {
            Updater.Status.Downloading -> {
                ProgressBar(Updater.progress, color = C.Blue)
                Text("جارٍ التنزيل ${(Updater.progress * 100).toInt()}%", fontSize = 13.sp, color = C.Muted)
            }
            Updater.Status.Ready -> Button(
                onClick = { Updater.install(context) },
                colors = ButtonDefaults.buttonColors(containerColor = C.Blue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("تثبيت التحديث", fontWeight = FontWeight.ExtraBold) }
            else -> Button(
                onClick = { scope.launch { Updater.download(context) } },
                colors = ButtonDefaults.buttonColors(containerColor = C.Blue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text("حدّث الآن", fontWeight = FontWeight.ExtraBold) }
        }
        if (compact) Updater.error?.let { Text(it, color = C.Red, fontSize = 13.sp) }
        Text("يبقى تقدّم الطفل ونجومه محفوظة بعد التحديث", fontSize = 12.sp, color = C.Muted)
    }
}
