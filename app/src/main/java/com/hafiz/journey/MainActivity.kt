package com.hafiz.journey

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.hafiz.journey.data.AppState
import com.hafiz.journey.data.Reminder
import com.hafiz.journey.data.Updater
import com.hafiz.journey.ui.C
import com.hafiz.journey.ui.HafizTheme
import com.hafiz.journey.ui.LearnScreen
import com.hafiz.journey.ui.LettersScreen
import com.hafiz.journey.ui.LocalSwitchProfile
import com.hafiz.journey.ui.MapScreen
import com.hafiz.journey.ui.ProfilesScreen
import com.hafiz.journey.ui.QuizScreen
import com.hafiz.journey.ui.ReciteScreen
import com.hafiz.journey.ui.WordsScreen
import com.hafiz.journey.ui.ReviewModesScreen
import com.hafiz.journey.ui.ReviewOrderScreen
import com.hafiz.journey.ui.ReviewScreen
import com.hafiz.journey.ui.SettingsScreen
import com.hafiz.journey.ui.TreasureScreen

sealed interface Screen {
    data object Map : Screen
    data object Review : Screen
    data object Treasure : Screen
    data object Settings : Screen
    /** full = الاستماع للسورة كاملة بدل ورد اليوم */
    data class Learn(val surah: Int, val full: Boolean = false) : Screen
    /** التسميع الذكي لآيات الورد من from إلى to بدءاً من ayah؛ review = من شاشة المراجعة */
    data class Recite(val surah: Int, val from: Int, val to: Int, val ayah: Int, val review: Boolean = false) : Screen
    /** اختيار طريقة المراجعة لسورة: تسميع ذكي أو ترتيب الكلمات */
    data class ReviewModes(val surah: Int) : Screen
    /** ترتيب كلمات الآية في المراجعة */
    data class ReviewOrder(val surah: Int, val ayah: Int) : Screen
    /** اختيار الطفل الذي يحفظ اليوم */
    data object Profiles : Screen
    /** القاعدة النورانية: الحرف رقم index من 0 */
    data class Letters(val index: Int) : Screen
    /** الحفظ كلمة بكلمة لآية في سورة */
    data class Words(val surah: Int, val ayah: Int) : Screen
    /** to = -1 تعني السورة كاملة */
    data class Quiz(val surah: Int, val from: Int, val to: Int, val review: Boolean) : Screen
}

/** حفظ الشاشة الحالية عند تدوير الهاتف أو إغلاق التطبيق مؤقتاً */
private fun Screen.encode(): String = when (this) {
    Screen.Map -> "map"
    Screen.Review -> "review"
    Screen.Treasure -> "treasure"
    Screen.Settings -> "settings"
    is Screen.Learn -> "learn:$surah:$full"
    is Screen.Quiz -> "quiz:$surah:$from:$to:$review"
    is Screen.Recite -> "recite:$surah:$from:$to:$ayah:$review"
    is Screen.ReviewModes -> "rmodes:$surah"
    is Screen.ReviewOrder -> "rorder:$surah:$ayah"
    Screen.Profiles -> "profiles"
    is Screen.Letters -> "letters:$index"
    is Screen.Words -> "words:$surah:$ayah"
}

private fun decode(s: String): Screen {
    val p = s.split(":")
    return try {
        when (p[0]) {
            "review" -> Screen.Review
            "treasure" -> Screen.Treasure
            "settings" -> Screen.Settings
            "learn" -> Screen.Learn(p[1].toInt(), p[2].toBoolean())
            "recite" -> Screen.Recite(p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt(), p.getOrNull(5)?.toBoolean() ?: false)
            "rmodes" -> Screen.ReviewModes(p[1].toInt())
            "rorder" -> Screen.ReviewOrder(p[1].toInt(), p[2].toInt())
            "profiles" -> Screen.Profiles
            "letters" -> Screen.Letters(p[1].toInt())
            "words" -> Screen.Words(p[1].toInt(), p[2].toInt())
            "quiz" -> Screen.Quiz(p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toBoolean())
            else -> Screen.Map
        }
    } catch (e: Exception) {
        Screen.Map
    }
}

class MainActivity : ComponentActivity() {
    private var active by mutableStateOf<AppState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        active = AppState(applicationContext, AppState.activeId(applicationContext))
        Reminder.restore(applicationContext)
        setContent {
            HafizTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalSwitchProfile provides ::switchProfile,
                ) {
                    active?.let { App(it) }
                }
            }
        }
    }

    /** تبديل الطفل: كل طفل له تقدّم وإعدادات منفصلة */
    private fun switchProfile(id: String) {
        AppState.setActive(applicationContext, id)
        active = AppState(applicationContext, id)
    }
}

@Composable
fun App(state: AppState) {
    var saved by rememberSaveable { mutableStateOf("map") }
    val context = LocalContext.current
    LaunchedEffect(Unit) { Updater.autoCheck(context) }
    val screen = decode(saved)
    val go: (Screen) -> Unit = { saved = it.encode() }

    BackHandler(enabled = screen != Screen.Map) {
        go(
            when (screen) {
                is Screen.Quiz -> if (screen.review) Screen.Review else Screen.Learn(screen.surah)
                is Screen.Recite -> if (screen.review) Screen.ReviewModes(screen.surah) else Screen.Learn(screen.surah)
                is Screen.ReviewModes -> Screen.Review
                is Screen.ReviewOrder -> Screen.ReviewModes(screen.surah)
                is Screen.Words -> Screen.Learn(screen.surah)
                else -> Screen.Map
            }
        )
    }

    val tabs = screen == Screen.Map || screen == Screen.Review || screen == Screen.Treasure || screen == Screen.Settings
    Scaffold(
        containerColor = C.Ground,
        bottomBar = { if (tabs) BottomBar(screen, state.dueReviews().size, go) },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).background(C.Ground)) {
            when (screen) {
                Screen.Map -> MapScreen(state, go)
                Screen.Review -> ReviewScreen(state, go)
                Screen.Treasure -> TreasureScreen(state)
                Screen.Settings -> SettingsScreen(state)
                is Screen.Learn -> LearnScreen(state, screen, go)
                is Screen.Quiz -> QuizScreen(state, screen, go)
                is Screen.Recite -> ReciteScreen(state, screen, go)
                is Screen.ReviewModes -> ReviewModesScreen(screen, go)
                is Screen.ReviewOrder -> ReviewOrderScreen(state, screen, go)
                Screen.Profiles -> ProfilesScreen(state, go)
                is Screen.Letters -> LettersScreen(state, screen, go)
                is Screen.Words -> WordsScreen(state, screen, go)
            }
        }
    }
}

@Composable
private fun BottomBar(current: Screen, dueCount: Int, go: (Screen) -> Unit) {
    NavigationBar(containerColor = C.White) {
        val colors = NavigationBarItemDefaults.colors(
            selectedIconColor = C.Green, selectedTextColor = C.Green, indicatorColor = C.Mint,
            unselectedIconColor = C.Muted, unselectedTextColor = C.Muted,
        )
        NavigationBarItem(current == Screen.Map, { go(Screen.Map) },
            { Icon(Icons.Filled.Map, null) }, label = { Text("الحفظ") }, colors = colors)
        NavigationBarItem(current == Screen.Review, { go(Screen.Review) },
            {
                BadgedBox(badge = { if (dueCount > 0) Badge { Text("$dueCount") } }) {
                    Icon(Icons.Filled.History, null)
                }
            }, label = { Text("المراجعة") }, colors = colors)
        NavigationBarItem(current == Screen.Treasure, { go(Screen.Treasure) },
            { Icon(Icons.Filled.EmojiEvents, null) }, label = { Text("كنزي") }, colors = colors)
        NavigationBarItem(current == Screen.Settings, { go(Screen.Settings) },
            { Icon(Icons.Filled.Settings, null) }, label = { Text("الإعدادات") }, colors = colors)
    }
}
