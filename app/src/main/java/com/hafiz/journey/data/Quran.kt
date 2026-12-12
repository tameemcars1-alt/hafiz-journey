package com.hafiz.journey.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class SurahInfo(val number: Int, val name: String)

/** ترتيب الرحلة: الفاتحة ثم جزء عمّ من الناس إلى النبأ */
val JOURNEY: List<SurahInfo> = listOf(
    SurahInfo(1, "الفاتحة"),
    SurahInfo(114, "الناس"), SurahInfo(113, "الفلق"), SurahInfo(112, "الإخلاص"),
    SurahInfo(111, "المسد"), SurahInfo(110, "النصر"), SurahInfo(109, "الكافرون"),
    SurahInfo(108, "الكوثر"), SurahInfo(107, "الماعون"), SurahInfo(106, "قريش"),
    SurahInfo(105, "الفيل"), SurahInfo(104, "الهمزة"), SurahInfo(103, "العصر"),
    SurahInfo(102, "التكاثر"), SurahInfo(101, "القارعة"), SurahInfo(100, "العاديات"),
    SurahInfo(99, "الزلزلة"), SurahInfo(98, "البينة"), SurahInfo(97, "القدر"),
    SurahInfo(96, "العلق"), SurahInfo(95, "التين"), SurahInfo(94, "الشرح"),
    SurahInfo(93, "الضحى"), SurahInfo(92, "الليل"), SurahInfo(91, "الشمس"),
    SurahInfo(90, "البلد"), SurahInfo(89, "الفجر"), SurahInfo(88, "الغاشية"),
    SurahInfo(87, "الأعلى"), SurahInfo(86, "الطارق"), SurahInfo(85, "البروج"),
    SurahInfo(84, "الانشقاق"), SurahInfo(83, "المطففين"), SurahInfo(82, "الانفطار"),
    SurahInfo(81, "التكوير"), SurahInfo(80, "عبس"), SurahInfo(79, "النازعات"),
    SurahInfo(78, "النبأ"),
)

fun surahName(n: Int): String = JOURNEY.firstOrNull { it.number == n }?.name ?: "سورة $n"

data class Ayah(val global: Int, val inSurah: Int, val text: String, val meaning: String?) {
    /** كلمات الآية بدون علامات الوقف المنفصلة */
    val words: List<String> by lazy {
        text.split(Regex("\\s+")).filter { Quran.plain(it).isNotBlank() }
    }
}

data class Reciter(val id: String, val name: String, val note: String)

val RECITERS = listOf(
    Reciter("ar.husary", "محمود خليل الحصري", "بطيء وواضح، الأنسب للحفظ"),
    Reciter("ar.minshawi", "محمد صديق المنشاوي", "خاشع وواضح"),
    Reciter("ar.alafasy", "مشاري العفاسي", "صوت محبوب، أسرع قليلاً"),
    Reciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد", "مرتّل"),
    Reciter("ar.mahermuaiqly", "ماهر المعيقلي", "إمام الحرم المكي"),
)

fun reciterName(id: String): String = RECITERS.firstOrNull { it.id == id }?.name ?: id

internal fun httpGet(url: String): ByteArray {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 15000
    c.readTimeout = 30000
    c.instanceFollowRedirects = true
    try {
        if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
        return c.inputStream.use { it.readBytes() }
    } finally {
        c.disconnect()
    }
}

/**
 * نص القرآن يُجلب من مصدر موثّق (رسم المصحف العثماني) مع التفسير الميسر عبر api.alquran.cloud
 * ويُحفظ في الجهاز ليعمل بعدها بدون إنترنت. لا يوجد أي نص قرآني مكتوب يدوياً في الكود.
 */
object Quran {
    private val memory = mutableMapOf<Int, List<Ayah>>()
    private const val API = "https://api.alquran.cloud/v1/surah"

    suspend fun surah(context: Context, n: Int): List<Ayah> = withContext(Dispatchers.IO) {
        memory[n]?.let { return@withContext it }
        val dir = File(context.filesDir, "quran2")
        val cache = File(dir, "surah_$n.json")
        var list: List<Ayah>? = null
        if (cache.exists()) {
            list = try { parse(n, cache.readText()) } catch (e: Exception) { cache.delete(); null }
        }
        if (list == null) {
            val raw = try {
                String(httpGet("$API/$n/editions/quran-uthmani,ar.muyassar"), Charsets.UTF_8)
            } catch (e: Exception) {
                // التفسير اختياري: إن تعذّر نجلب النص وحده
                String(httpGet("$API/$n/editions/quran-uthmani"), Charsets.UTF_8)
            }
            list = parse(n, raw)
            dir.mkdirs()
            cache.writeText(raw)
        }
        memory[n] = list
        list
    }

    private fun parse(n: Int, raw: String): List<Ayah> {
        val data: JSONArray = JSONObject(raw).getJSONArray("data")
        val textAyahs = data.getJSONObject(0).getJSONArray("ayahs")
        val meaningAyahs = if (data.length() > 1) data.getJSONObject(1).optJSONArray("ayahs") else null
        if (textAyahs.length() == 0) throw IOException("empty")
        return (0 until textAyahs.length()).map { i ->
            val a = textAyahs.getJSONObject(i)
            val k = a.getInt("numberInSurah")
            var t = a.getString("text").replace("﻿", "").trim()
            if (k == 1 && n != 1 && n != 9) t = stripBasmala(t)
            val m = meaningAyahs?.optJSONObject(i)?.optString("text")?.takeIf { it.isNotBlank() }
            Ayah(a.getInt("number"), k, t, m)
        }
    }

    /** في هذا المصدر تأتي البسملة ملصقة بأول آية من كل سورة (عدا الفاتحة والتوبة) فنفصلها */
    private fun stripBasmala(t: String): String {
        val words = t.split(Regex("\\s+"))
        return if (words.size > 4 && plain(words[0]) == "بسم") words.drop(4).joinToString(" ") else t
    }

    /** الحروف فقط بدون تشكيل ولا علامات وقف — للمقارنة بين الكلمات */
    fun plain(s: String): String = s.filter { c ->
        !(c in 'ً'..'ٟ' || c == 'ٰ' || c in 'ۖ'..'ۭ' || c == 'ـ')
    }

    fun clearMemory() = memory.clear()
}

/** صوت الآيات: يُحمَّل مرة واحدة ويُحفظ في الجهاز ليعمل بعدها بدون إنترنت */
object AudioCache {
    private val bitrates = listOf(128, 64, 192, 48, 32)

    private fun dir(context: Context) = File(context.filesDir, "audio")

    suspend fun file(context: Context, reciter: String, global: Int): File = withContext(Dispatchers.IO) {
        val f = File(dir(context), "$reciter/$global.mp3")
        if (f.exists() && f.length() > 1000) return@withContext f
        f.parentFile?.mkdirs()
        var last: Exception? = null
        for (b in bitrates) {
            try {
                val bytes = httpGet("https://cdn.islamic.network/quran/audio/$b/$reciter/$global.mp3")
                if (bytes.size < 1000) continue
                val tmp = File(f.parentFile, "$global.tmp")
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(f)) { tmp.copyTo(f, overwrite = true); tmp.delete() }
                return@withContext f
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("audio not found")
    }

    fun sizeBytes(context: Context): Long =
        dir(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clear(context: Context) {
        dir(context).deleteRecursively()
    }
}

fun arabicDigits(n: Int): String =
    n.toString().map { if (it.isDigit()) ('٠' + (it - '0')) else it }.joinToString("")

fun formatSize(bytes: Long): String = when {
    bytes >= 1024L * 1024 -> String.format(java.util.Locale.US, "%.1f ميجابايت", bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "${bytes / 1024} كيلوبايت"
    else -> "$bytes بايت"
}
