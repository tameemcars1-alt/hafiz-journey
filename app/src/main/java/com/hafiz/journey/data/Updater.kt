package com.hafiz.journey.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(val versionCode: Long, val name: String, val notes: String, val apkUrl: String)

/**
 * التحديث من داخل التطبيق: يبحث عن آخر نسخة منشورة في GitHub، ينزّلها، ثم يفتح شاشة التثبيت.
 * التثبيت فوق النسخة الحالية يحفظ تقدّم الطفل ونجومه.
 */
object Updater {
    private const val REPO = "tameemcars1-alt/hafiz-journey"
    private const val CHECK_EVERY_MS = 3 * 60 * 60 * 1000L

    enum class Status { Idle, Checking, UpToDate, Available, Downloading, Ready, Error }

    var status by mutableStateOf(Status.Idle)
    var info by mutableStateOf<UpdateInfo?>(null)
    var progress by mutableFloatStateOf(0f)
    var error by mutableStateOf<String?>(null)
    private var apk: File? = null

    fun currentVersion(context: Context): Long {
        val pi = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
    }

    fun currentVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""

    /** فحص تلقائي هادئ عند فتح التطبيق، مرة كل بضع ساعات */
    suspend fun autoCheck(context: Context) {
        val prefs = context.getSharedPreferences("hafiz", Context.MODE_PRIVATE)
        val last = prefs.getLong("lastUpdateCheck", 0)
        if (System.currentTimeMillis() - last < CHECK_EVERY_MS && status != Status.Available) return
        prefs.edit().putLong("lastUpdateCheck", System.currentTimeMillis()).apply()
        check(context, quiet = true)
    }

    suspend fun check(context: Context, quiet: Boolean = false) {
        if (status == Status.Downloading) return
        status = Status.Checking
        error = null
        try {
            val found = withContext(Dispatchers.IO) { fetchLatest() }
            if (found != null && found.versionCode > currentVersion(context)) {
                info = found
                status = Status.Available
            } else {
                info = null
                status = Status.UpToDate
            }
        } catch (e: Exception) {
            status = if (quiet) Status.Idle else Status.Error
            error = "تعذّر البحث عن تحديث، تأكد من الإنترنت"
        }
    }

    private fun fetchLatest(): UpdateInfo? {
        val raw = String(httpGetApi("https://api.github.com/repos/$REPO/releases/latest"), Charsets.UTF_8)
        val j = JSONObject(raw)
        val tag = j.optString("tag_name")
        val build = tag.removePrefix("build-").toLongOrNull() ?: return null
        val assets = j.optJSONArray("assets") ?: return null
        var url: String? = null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.optString("name").endsWith(".apk")) url = a.optString("browser_download_url")
        }
        if (url.isNullOrBlank()) return null
        return UpdateInfo(
            versionCode = 100 + build,
            name = j.optString("name").ifBlank { "نسخة $build" },
            notes = j.optString("body").trim(),
            apkUrl = url,
        )
    }

    private fun httpGetApi(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "HafizJourney-Android")
        try {
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    suspend fun download(context: Context) {
        val i = info ?: return
        status = Status.Downloading
        progress = 0f
        error = null
        try {
            val file = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val out = File(dir, "HafizJourney-${i.versionCode}.apk")
                var url = URL(i.apkUrl)
                var c: HttpURLConnection
                var redirects = 0
                while (true) {
                    c = url.openConnection() as HttpURLConnection
                    c.connectTimeout = 15000
                    c.readTimeout = 30000
                    c.instanceFollowRedirects = false
                    c.setRequestProperty("User-Agent", "HafizJourney-Android")
                    val code = c.responseCode
                    if (code in 300..399 && redirects < 5) {
                        val loc = c.getHeaderField("Location") ?: throw IOException("redirect")
                        c.disconnect()
                        url = URL(url, loc)
                        redirects++
                        continue
                    }
                    if (code != 200) throw IOException("HTTP $code")
                    break
                }
                try {
                    val total = c.contentLengthLong
                    c.inputStream.use { input ->
                        out.outputStream().use { output ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            var lastPct = -1
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                output.write(buf, 0, n)
                                done += n
                                if (total > 0) {
                                    val pct = (done * 100 / total).toInt()
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        withContext(Dispatchers.Main) { progress = pct / 100f }
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    c.disconnect()
                }
                if (out.length() < 100_000) throw IOException("file too small")
                out
            }
            apk = file
            progress = 1f
            status = Status.Ready
            install(context)
        } catch (e: Exception) {
            status = Status.Error
            error = "تعذّر تنزيل التحديث، حاول مرة أخرى"
        }
    }

    /** يرجع false إذا احتاج المستخدم أن يسمح بتثبيت التطبيقات أولاً */
    fun install(context: Context): Boolean {
        val file = apk ?: return false
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { context.startActivity(i) } catch (_: Exception) { }
            error = "اسمح لرحلة الحافظ بتثبيت التحديثات، ثم ارجع واضغط تثبيت"
            return false
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
        error = null
        return true
    }
}
