package com.hafiz.journey.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

data class SurahProgress(
    val memorized: Int = 0,      // عدد الآيات المحفوظة من أول السورة
    val total: Int = 0,          // عدد آيات السورة
    val mastered: Boolean = false,
    val strength: Int = 0,       // قوة الحفظ 1..5
    val nextReview: Long = 0,    // يوم المراجعة القادمة (epochDay)
)

data class Badge(val title: String, val earned: Boolean)

class AppState(context: Context, profileId: String = "") {
    // كل طفل له ملف إعدادات وتقدّم منفصل؛ الملف الأول يبقى باسم "hafiz" كما كان
    private val prefs = context.getSharedPreferences(
        if (profileId.isEmpty()) "hafiz" else "hafiz_$profileId", Context.MODE_PRIVATE,
    )
    val recDir = File(context.filesDir, if (profileId.isEmpty()) "rec" else "rec_$profileId")

    /** عدد الحروف التي تعلّمها الطفل من القاعدة النورانية */
    var lettersDone by mutableIntStateOf(prefs.getInt("lettersDone", 0))

    companion object {
        private const val REGISTRY_PREFS = "hafiz"

        /** قائمة الأطفال: المعرّف والاسم؛ المعرّف الفارغ هو الملف الأول */
        fun profiles(context: Context): List<Pair<String, String>> {
            val raw = context.getSharedPreferences(REGISTRY_PREFS, Context.MODE_PRIVATE).getString("profiles", null)
                ?: return listOf("" to "")
            val arr = org.json.JSONArray(raw)
            return (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                o.getString("id") to o.getString("name")
            }
        }

        fun addProfile(context: Context, name: String): String {
            val id = System.currentTimeMillis().toString(36)
            val list = profiles(context) + (id to name.trim().take(20))
            val arr = org.json.JSONArray()
            list.forEach { (pid, pname) -> arr.put(JSONObject().put("id", pid).put("name", pname)) }
            context.getSharedPreferences(REGISTRY_PREFS, Context.MODE_PRIVATE).edit().putString("profiles", arr.toString()).apply()
            return id
        }

        fun activeId(context: Context): String =
            context.getSharedPreferences(REGISTRY_PREFS, Context.MODE_PRIVATE).getString("active", "") ?: ""

        fun setActive(context: Context, id: String) {
            context.getSharedPreferences(REGISTRY_PREFS, Context.MODE_PRIVATE).edit().putString("active", id).apply()
        }
    }

    // الطفل والإنجاز
    var childName by mutableStateOf(prefs.getString("childName", "") ?: "")
    var parentPhone by mutableStateOf(prefs.getString("parentPhone", "") ?: "")
    var askedName by mutableStateOf(prefs.getBoolean("askedName", false))
    var stars by mutableIntStateOf(prefs.getInt("stars", 0))
    var streak by mutableIntStateOf(prefs.getInt("streak", 0))
    var bestStreak by mutableIntStateOf(prefs.getInt("bestStreak", 0))
    private var lastActiveDay by mutableLongStateOf(prefs.getLong("lastActive", -1))
    val activeDays = mutableStateListOf<Long>()

    // الإعدادات
    var dailyAyahs by mutableIntStateOf(prefs.getInt("dailyAyahs", 3))
    var repeatCount by mutableIntStateOf(prefs.getInt("repeat", 5))
    var reciter by mutableStateOf(prefs.getString("reciter2", "ar.husary") ?: "ar.husary")
    var speed by mutableFloatStateOf(prefs.getFloat("speed", 1f))
    var textScale by mutableFloatStateOf(prefs.getFloat("textScale", 1f))
    var showMeaning by mutableStateOf(prefs.getBoolean("showMeaning", false))
    var autoContinue by mutableStateOf(prefs.getBoolean("autoContinue", true))
    var reminderOn by mutableStateOf(prefs.getBoolean("reminderOn", false))
    var reminderHour by mutableIntStateOf(prefs.getInt("reminderHour", 17))

    val progress = mutableStateMapOf<Int, SurahProgress>()

    init {
        prefs.getString("activeDays", "")!!.split(",").mapNotNull { it.toLongOrNull() }
            .let { activeDays.addAll(it) }
        try {
            val pj = JSONObject(prefs.getString("progress", "{}")!!)
            for (key in pj.keys()) {
                val o = pj.getJSONObject(key)
                progress[key.toInt()] = SurahProgress(
                    o.optInt("m"), o.optInt("t"), o.optBoolean("ms"), o.optInt("s"), o.optLong("r"),
                )
            }
        } catch (_: Exception) { }
        // إن كان القارئ المختار قد حُذف من التطبيق نرجع إلى الحصري ونحذف صوته المحفوظ
        if (RECITERS.none { it.id == reciter }) {
            reciter = "ar.husary"
            prefs.edit().putString("reciter2", reciter).apply()
        }
        File(context.filesDir, "audio").listFiles()?.filter { it.name.startsWith("kids.") }?.forEach { it.deleteRecursively() }
        // إن انقطعت الأيام المتتالية نعيد العدّاد
        if (lastActiveDay >= 0 && lastActiveDay < today() - 1) streak = 0
    }

    fun today(): Long = LocalDate.now().toEpochDay()

    fun save() {
        val pj = JSONObject()
        progress.forEach { (k, p) ->
            pj.put(k.toString(), JSONObject().put("m", p.memorized).put("t", p.total)
                .put("ms", p.mastered).put("s", p.strength).put("r", p.nextReview))
        }
        prefs.edit()
            .putString("childName", childName)
            .putString("parentPhone", parentPhone)
            .putInt("lettersDone", lettersDone)
            .putBoolean("askedName", askedName)
            .putInt("stars", stars)
            .putInt("streak", streak)
            .putInt("bestStreak", bestStreak)
            .putLong("lastActive", lastActiveDay)
            .putString("activeDays", activeDays.takeLast(60).joinToString(","))
            .putInt("dailyAyahs", dailyAyahs)
            .putInt("repeat", repeatCount)
            .putString("reciter2", reciter)
            .putFloat("speed", speed)
            .putFloat("textScale", textScale)
            .putBoolean("showMeaning", showMeaning)
            .putBoolean("autoContinue", autoContinue)
            .putBoolean("reminderOn", reminderOn)
            .putInt("reminderHour", reminderHour)
            .putString("progress", pj.toString())
            .apply()
    }

    // ---------- التقدم ----------
    private fun markActive() {
        val t = today()
        if (lastActiveDay != t) {
            streak = if (lastActiveDay == t - 1) streak + 1 else 1
            if (streak > bestStreak) bestStreak = streak
            lastActiveDay = t
            if (!activeDays.contains(t)) activeDays.add(t)
        }
    }

    fun didToday(): Boolean = lastActiveDay == today()

    fun currentSurah(): SurahInfo? = JOURNEY.firstOrNull { progress[it.number]?.mastered != true }

    fun masteredCount(): Int = progress.values.count { it.mastered }

    fun memorizedAyahs(): Int = progress.values.sumOf { if (it.mastered) it.total else it.memorized }

    fun setTotal(n: Int, total: Int) {
        val p = progress[n] ?: SurahProgress()
        if (p.total != total) {
            progress[n] = p.copy(total = total); save()
        }
    }

    fun addStars(k: Int) {
        stars += k; save()
    }

    /** يرجع true إذا أتمّ الطفل السورة كاملة بهذا الورد */
    fun completeLearning(n: Int, total: Int, upTo: Int): Boolean {
        val p = progress[n] ?: SurahProgress()
        val mem = maxOf(p.memorized, upTo)
        val finishedNow = mem >= total && !p.mastered
        progress[n] = if (finishedNow) {
            stars += 10
            p.copy(memorized = total, total = total, mastered = true, strength = 1, nextReview = today() + 1)
        } else p.copy(memorized = minOf(mem, total), total = total)
        markActive(); save()
        return finishedNow
    }

    fun completeReview(n: Int, mistakes: Int) {
        val p = progress[n] ?: return
        val s = if (mistakes <= 1) minOf(5, p.strength + 1) else maxOf(1, p.strength - 1)
        progress[n] = p.copy(strength = s, nextReview = today() + interval(s))
        stars += 5
        markActive(); save()
    }

    fun interval(strength: Int): Int = when (strength) {
        1 -> 1; 2 -> 3; 3 -> 7; 4 -> 14; else -> 30
    }

    fun dueReviews(): List<SurahInfo> = JOURNEY.filter {
        val p = progress[it.number]; p != null && p.mastered && p.nextReview <= today()
    }

    fun upcomingReviews(): List<SurahInfo> = JOURNEY.filter {
        val p = progress[it.number]; p != null && p.mastered && p.nextReview > today()
    }.sortedBy { progress[it.number]!!.nextReview }

    fun badges(): List<Badge> {
        val m = masteredCount()
        return listOf(
            Badge("أول سورة", m >= 1),
            Badge("حافظ الفاتحة", progress[1]?.mastered == true),
            Badge("7 أيام متتالية", bestStreak >= 7),
            Badge("5 سور", m >= 5),
            Badge("100 نجمة", stars >= 100),
            Badge("10 سور", m >= 10),
            Badge("30 يوماً متتالية", bestStreak >= 30),
            Badge("500 نجمة", stars >= 500),
            Badge("20 سورة", m >= 20),
            Badge("100 آية", memorizedAyahs() >= 100),
            Badge("300 آية", memorizedAyahs() >= 300),
            Badge("إتمام جزء عمّ", m >= JOURNEY.size),
        )
    }

    // ---------- تسجيلات الطفل ----------
    fun recordingsFor(surah: Int, ayah: Int): List<File> =
        (recDir.listFiles()?.filter { it.name.startsWith("${surah}_${ayah}_") && it.extension == "m4a" } ?: emptyList())
            .sortedByDescending { it.lastModified() }

    /** نُبقي آخر 3 تسجيلات لكل آية فقط حتى لا تمتلئ الذاكرة */
    fun trimRecordings(surah: Int, ayah: Int) {
        recordingsFor(surah, ayah).drop(3).forEach { it.delete() }
    }

    fun resetProgress() {
        progress.clear()
        stars = 0; streak = 0; bestStreak = 0; lastActiveDay = -1
        activeDays.clear()
        recDir.deleteRecursively()
        save()
    }
}
