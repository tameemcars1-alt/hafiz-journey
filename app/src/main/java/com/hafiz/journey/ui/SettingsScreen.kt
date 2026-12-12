package com.hafiz.journey.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.AudioCache
import com.hafiz.journey.data.AyahPlayer
import com.hafiz.journey.data.RECITERS
import com.hafiz.journey.data.Reminder
import com.hafiz.journey.data.formatSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(state: AppState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { AyahPlayer() }
    var sampling by remember { mutableStateOf<String?>(null) }
    var loadingSample by remember { mutableStateOf(false) }
    var sampleJob by remember { mutableStateOf<Job?>(null) }
    var audioSize by remember { mutableLongStateOf(AudioCache.sizeBytes(context)) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { player.stop() } }

    fun enableReminder() {
        state.reminderOn = true; state.save()
        Reminder.schedule(context, state.reminderHour)
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) enableReminder() else note = "لن تظهر التذكيرات بدون إذن الإشعارات"
    }

    fun playSample(id: String) {
        sampleJob?.cancel(); player.stop()
        if (sampling == id) { sampling = null; return }
        sampling = id
        sampleJob = scope.launch {
            try {
                loadingSample = true
                // الآية الأولى من سورة الفاتحة كعيّنة لصوت القارئ
                val f = AudioCache.file(context, id, 1)
                loadingSample = false
                player.playOnce(listOf(f.absolutePath))
            } catch (e: Exception) {
                note = "تعذّر تشغيل العيّنة، تأكد من الإنترنت"
            } finally {
                loadingSample = false
                sampling = null
                audioSize = AudioCache.sizeBytes(context)
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("الإعدادات", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        note?.let { Text(it, color = C.Red, fontWeight = FontWeight.Bold) }

        Card {
            OutlinedTextField(
                value = state.childName,
                onValueChange = { state.childName = it.take(20); state.askedName = true; state.save() },
                label = { Text("اسم الطفل") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        val waCtx = LocalContext.current
        Section("تقرير الوالد على واتساب")
        Card {
            OutlinedTextField(
                value = state.parentPhone,
                onValueChange = { state.parentPhone = it.filter { c -> c.isDigit() || c == '+' }.take(20); state.save() },
                label = { Text("رقم واتساب الوالد (مع رمز الدولة)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val digits = state.parentPhone.filter { it.isDigit() }
                    val who = state.childName.ifBlank { "الطفل" }
                    val msg = "السلام عليكم، تقرير اليوم لـ$who في رحلة الحافظ:\n" +
                        "• الآيات المحفوظة: ${state.memorizedAyahs()}\n" +
                        "• النجوم: ${state.stars}\n" +
                        "• سلسلة الأيام: ${state.streak} يوم"
                    waCtx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=${Uri.encode(msg)}")))
                },
                enabled = state.parentPhone.count { it.isDigit() } >= 8,
                colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("أرسل تقرير اليوم لوالدي", fontWeight = FontWeight.ExtraBold) }
            Text(
                "يفتح واتساب برسالة جاهزة، وتضغط أنت زر الإرسال.",
                fontSize = 12.sp, color = C.Muted,
            )
        }

        Section("القارئ")
        Card {
            RECITERS.forEach { r ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable { state.reciter = r.id; state.save() }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = state.reciter == r.id,
                        onClick = { state.reciter = r.id; state.save() },
                        colors = RadioButtonDefaults.colors(selectedColor = C.Green),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(r.name, fontWeight = FontWeight.Bold)
                        Text(r.note, fontSize = 13.sp, color = C.Muted)
                    }
                    IconButton(onClick = { playSample(r.id) }) {
                        if (sampling == r.id && loadingSample) CircularProgressIndicator(Modifier.size(22.dp), color = C.Green, strokeWidth = 2.dp)
                        else Icon(
                            if (sampling == r.id) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            "استمع لعيّنة", tint = C.Green,
                        )
                    }
                }
            }
        }

        Section("الحفظ")
        Card {
            Stepper("الحفظ اليومي", "${state.dailyAyahs} آيات",
                onPlus = { if (state.dailyAyahs < 15) { state.dailyAyahs++; state.save() } },
                onMinus = { if (state.dailyAyahs > 1) { state.dailyAyahs-- ; state.save() } })
            Stepper("تكرار كل آية", "${state.repeatCount} مرات",
                onPlus = { if (state.repeatCount < 20) { state.repeatCount++; state.save() } },
                onMinus = { if (state.repeatCount > 1) { state.repeatCount--; state.save() } })
            Toggle("تشغيل الآيات متتابعة", state.autoContinue) { state.autoContinue = it; state.save() }
            Toggle("قراءة أبطأ (×0.75)", state.speed < 1f) { state.speed = if (it) 0.75f else 1f; state.save() }
            Toggle("إظهار المعنى تحت الآيات", state.showMeaning) { state.showMeaning = it; state.save() }
        }

        Section("حجم خط الآيات")
        Card {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.85f to "صغير", 1f to "متوسط", 1.2f to "كبير").forEach { (v, label) ->
                    Box(Modifier.weight(1f)) {
                        Chip(label, state.textScale == v) { state.textScale = v; state.save() }
                    }
                }
            }
            Text(
                "معاينة حجم خط الآيات ﴿١﴾",
                fontFamily = QuranFont, fontSize = (28 * state.textScale).sp, lineHeight = (56 * state.textScale).sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }

        Section("التذكير اليومي")
        Card {
            Toggle("ذكّرني بوقت الحفظ كل يوم", state.reminderOn) { on ->
                if (on) {
                    val needs = Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    if (needs) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) else enableReminder()
                } else {
                    state.reminderOn = false; state.save(); Reminder.cancel(context)
                }
            }
            if (state.reminderOn) Stepper("وقت التذكير", hourLabel(state.reminderHour),
                onPlus = { state.reminderHour = (state.reminderHour + 1) % 24; state.save(); Reminder.schedule(context, state.reminderHour) },
                onMinus = { state.reminderHour = (state.reminderHour + 23) % 24; state.save(); Reminder.schedule(context, state.reminderHour) })
        }

        Section("التحديثات")
        UpdateSection()

        Section("التخزين")
        Card {
            Text("الصوت المحفوظ في الهاتف: ${formatSize(audioSize)}")
            Text("يُحفظ صوت كل آية بعد أول استماع لتعمل بدون إنترنت.", fontSize = 13.sp, color = C.Muted)
            OutlinedButton(onClick = { confirmClear = true }, enabled = audioSize > 0, modifier = Modifier.fillMaxWidth()) {
                Text("حذف الصوت المحفوظ", color = C.Ink)
            }
        }

        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
            Text("البدء من جديد (مسح التقدم)", color = C.Red)
        }

        Text(
            "التسميع الذكي يستخدم خدمة التعرّف على الكلام في الهاتف ويكشف الكلمات المنسية فقط، لا أخطاء التجويد. نص القرآن برسم المصحف العثماني والتفسير الميسر من api.alquran.cloud، والصوت من cdn.islamic.network، وخط أميري قرآن برخصة OFL.",
            fontSize = 12.sp, color = C.Muted,
        )
    }

    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        title = { Text("حذف الصوت المحفوظ؟") },
        text = { Text("سيُحمَّل الصوت من الإنترنت مرة أخرى عند الاستماع.") },
        confirmButton = {
            TextButton(onClick = {
                AudioCache.clear(context); audioSize = AudioCache.sizeBytes(context); confirmClear = false
            }) { Text("حذف", color = C.Red) }
        },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("إلغاء") } },
    )

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("مسح كل التقدم؟") },
        text = { Text("ستُحذف السور المحفوظة والنجوم والأوسمة والتسجيلات، ولا يمكن التراجع.") },
        confirmButton = {
            TextButton(onClick = { state.resetProgress(); confirmReset = false }) { Text("نعم، امسح", color = C.Red) }
        },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("إلغاء") } },
    )
}

private fun hourLabel(h: Int): String {
    val period = if (h < 12) "صباحاً" else "مساءً"
    val hh = when { h == 0 -> 12; h > 12 -> h - 12; else -> h }
    return "$hh:00 $period"
}

@Composable
private fun Section(title: String) {
    Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = C.Green))
    }
}

@Composable
private fun Stepper(label: String, value: String, onPlus: () -> Unit, onMinus: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        SmallBtn("+", "زيادة", onPlus)
        Text(value, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 92.dp))
        SmallBtn("−", "إنقاص", onMinus)
    }
}

@Composable
private fun SmallBtn(t: String, desc: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = C.Ground, contentColor = C.Ink),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        modifier = Modifier.size(44.dp).border(1.dp, C.Line, RoundedCornerShape(10.dp))
            .semantics { contentDescription = desc },
    ) { Text(t, fontSize = 22.sp) }
}
