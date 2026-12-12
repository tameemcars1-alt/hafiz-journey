package com.hafiz.journey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hafiz.journey.Screen
import com.hafiz.journey.data.AppState

/** تبديل الطفل النشط؛ يوفّره MainActivity */
val LocalSwitchProfile = staticCompositionLocalOf<(String) -> Unit> { {} }

/** اختيار الطفل الذي يحفظ اليوم، أو إضافة طفل جديد */
@Composable
fun ProfilesScreen(state: AppState, go: (Screen) -> Unit) {
    val context = LocalContext.current
    val switchTo = LocalSwitchProfile.current
    val active = AppState.activeId(context)
    var list by remember { mutableStateOf(AppState.profiles(context)) }
    var adding by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("من يحفظ اليوم؟", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text("لكل طفل تقدّمه ونجومه وخريطته الخاصة", fontSize = 15.sp, color = C.Muted)

        list.forEach { (pid, pname) ->
            val s2 = if (pid == active) state else AppState(context, pid)
            val display = if (pname.isNotBlank()) pname else s2.childName.ifBlank { "الطفل الأول" }
            val isActive = pid == active
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.White)
                    .border(if (isActive) 2.dp else 1.dp, if (isActive) C.Green else C.Line, RoundedCornerShape(20.dp))
                    .clickable(enabled = !isActive) { switchTo(pid); go(Screen.Map) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(if (isActive) C.Green else C.Gold),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(display.take(1), color = if (isActive) C.White else C.Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f)) {
                    Text(display, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${s2.masteredCount()} سورة · ${s2.stars} نجمة", fontSize = 13.sp, color = C.Muted)
                }
                if (isActive) Text("نشط الآن", color = C.Green, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (adding) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.White).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it.take(20) },
                    label = { Text("اسم الطفل") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        val name = newName.trim().ifBlank { "طفل جديد" }
                        val id = AppState.addProfile(context, name)
                        val fresh = AppState(context, id)
                        fresh.childName = name
                        fresh.askedName = true
                        fresh.save()
                        list = AppState.profiles(context)
                        adding = false
                        newName = ""
                        switchTo(id)
                        go(Screen.Map)
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = C.Green),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text("أضف وابدأ", fontWeight = FontWeight.ExtraBold) }
            }
        } else {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).border(2.dp, C.Line, RoundedCornerShape(20.dp))
                    .clickable { adding = true }.padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("+ أضف طفلاً آخر", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = C.Muted)
            }
        }

        Text(
            "كل طفل له تقدّم ونجوم وصوت وخريطة خاصة به.",
            fontSize = 13.sp, color = C.Muted,
        )
    }
}
