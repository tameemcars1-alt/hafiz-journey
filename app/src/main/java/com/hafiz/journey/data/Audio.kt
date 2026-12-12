package com.hafiz.journey.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume

/** مشغّل تلاوة: يشغّل رابطاً واحداً حتى نهايته ويمكن إلغاؤه */
class AyahPlayer {
    private var mp: MediaPlayer? = null

    /** يجرّب الروابط بالترتيب، ويرجع true إذا اكتمل التشغيل */
    suspend fun playOnce(sources: List<String>, speed: Float = 1f): Boolean {
        for (s in sources) if (play(s, speed)) return true
        return false
    }

    private suspend fun play(source: String, speed: Float): Boolean = suspendCancellableCoroutine { cont ->
        val p = MediaPlayer()
        mp = p
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        p.setOnPreparedListener { player ->
            try {
                if (speed != 1f) player.playbackParams = player.playbackParams.setSpeed(speed)
                player.start()
            } catch (e: Exception) {
                player.start()
            }
        }
        p.setOnCompletionListener { player ->
            safeRelease(player)
            if (cont.isActive) cont.resume(true)
        }
        p.setOnErrorListener { player, _, _ ->
            safeRelease(player)
            if (cont.isActive) cont.resume(false)
            true
        }
        cont.invokeOnCancellation { safeRelease(p) }
        try {
            p.setDataSource(source)
            p.prepareAsync()
        } catch (e: Exception) {
            safeRelease(p)
            if (cont.isActive) cont.resume(false)
        }
    }

    private fun safeRelease(p: MediaPlayer) {
        try { p.release() } catch (_: Exception) { }
        if (mp === p) mp = null
    }

    fun stop() {
        mp?.let { safeRelease(it) }
    }
}

/** مشغّل السورة كاملة (للقرّاء مع ترديد الأطفال) مع إمكانية الإيقاف المؤقت والتقديم */
class SurahPlayer {
    private var mp: MediaPlayer? = null
    private var loadedPath: String? = null

    var playing by mutableStateOf(false)
        private set
    var position by mutableIntStateOf(0)
        private set
    var duration by mutableIntStateOf(0)
        private set

    fun isLoaded(path: String): Boolean = mp != null && loadedPath == path

    suspend fun load(path: String): Boolean = suspendCancellableCoroutine { cont ->
        release()
        val p = MediaPlayer()
        mp = p
        p.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        p.setOnPreparedListener {
            loadedPath = path
            duration = it.duration.coerceAtLeast(0)
            position = 0
            if (cont.isActive) cont.resume(true)
        }
        p.setOnCompletionListener {
            playing = false
            position = duration
        }
        p.setOnErrorListener { _, _, _ ->
            playing = false
            release()
            if (cont.isActive) cont.resume(false)
            true
        }
        cont.invokeOnCancellation { if (loadedPath == null) release() }
        try {
            p.setDataSource(path)
            p.prepareAsync()
        } catch (e: Exception) {
            release()
            if (cont.isActive) cont.resume(false)
        }
    }

    fun play(speed: Float) {
        val p = mp ?: return
        try {
            if (position >= duration && duration > 0) p.seekTo(0)
            if (speed != 1f) p.playbackParams = p.playbackParams.setSpeed(speed)
            p.start()
            playing = true
        } catch (e: Exception) {
            playing = false
        }
    }

    fun pause() {
        try { mp?.let { if (it.isPlaying) it.pause() } } catch (_: Exception) { }
        playing = false
    }

    fun seekBy(ms: Int) {
        val p = mp ?: return
        val target = (p.currentPosition + ms).coerceIn(0, duration.coerceAtLeast(0))
        p.seekTo(target)
        position = target
    }

    fun tick() {
        try { mp?.let { position = it.currentPosition } } catch (_: Exception) { }
    }

    fun release() {
        try { mp?.release() } catch (_: Exception) { }
        mp = null
        loadedPath = null
        playing = false
        position = 0
        duration = 0
    }
}

/** مسجّل صوت الطفل */
class VoiceRecorder(private val context: Context) {
    private var rec: MediaRecorder? = null
    private var file: File? = null

    val isRecording: Boolean get() = rec != null

    fun start(out: File): Boolean {
        return try {
            out.parentFile?.mkdirs()
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context)
            else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(96000)
            r.setOutputFile(out.absolutePath)
            r.prepare()
            r.start()
            rec = r
            file = out
            true
        } catch (e: Exception) {
            rec = null
            false
        }
    }

    fun stop(): File? {
        val r = rec ?: return null
        rec = null
        return try {
            r.stop(); r.release(); file
        } catch (e: Exception) {
            r.release(); file?.delete(); null
        }
    }
}
