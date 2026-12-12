package com.hafiz.journey.data

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * الاستماع لقراءة الطفل داخل التطبيق نفسه، بدون نافذة Google المنبثقة.
 * يستخدم خدمة التعرّف على الكلام الموجودة في الهاتف في الخلفية.
 */
class Listener(private val context: Context) {
    var listening by mutableStateOf(false)
        private set
    var partial by mutableStateOf("")
        private set
    var level by mutableFloatStateOf(0f)
        private set

    private var recognizer: SpeechRecognizer? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(onResult: (List<String>) -> Unit, onError: (String) -> Unit) {
        stop()
        if (!isAvailable()) {
            onError("التسميع الذكي يحتاج خدمة التعرّف على الكلام (تطبيق Google) على الهاتف")
            return
        }
        val r = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (e: Exception) {
            onError("تعذّر تشغيل التسميع الذكي"); return
        }
        recognizer = r
        partial = ""
        level = 0f
        var lastPartial = ""
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { level = 0f }
            override fun onEvent(eventType: Int, params: Bundle?) {}

            override fun onPartialResults(partialResults: Bundle?) {
                val t = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!t.isNullOrBlank()) { partial = t; lastPartial = t }
            }

            override fun onResults(results: Bundle?) {
                listening = false
                level = 0f
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    .filter { it.isNotBlank() }
                release()
                when {
                    list.isNotEmpty() -> onResult(list)
                    lastPartial.isNotBlank() -> onResult(listOf(lastPartial))
                    else -> onError("لم أسمع شيئاً، اقرأ بصوت واضح وحاول مرة أخرى")
                }
            }

            override fun onError(error: Int) {
                listening = false
                level = 0f
                release()
                // إن انقطع الاستماع بعد أن سمع شيئاً نقيّم ما سمعه
                if (lastPartial.isNotBlank() &&
                    (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH)
                ) {
                    onResult(listOf(lastPartial)); return
                }
                onError(
                    when (error) {
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "التسميع الذكي يحتاج اتصالاً بالإنترنت"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يحتاج التسميع إلى إذن الميكروفون"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "الميكروفون مشغول، حاول بعد لحظة"
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "لم أسمع بوضوح، اقرأ بصوت واضح وحاول مرة أخرى"
                        else -> "تعذّر التسميع، حاول مرة أخرى"
                    }
                )
            }
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        try {
            listening = true
            r.startListening(intent)
        } catch (e: Exception) {
            listening = false
            release()
            onError("تعذّر تشغيل التسميع الذكي")
        }
    }

    /** الطفل أنهى القراءة: نطلب النتيجة الآن */
    fun finish() {
        recognizer?.stopListening()
    }

    /** إلغاء بدون نتيجة */
    fun stop() {
        recognizer?.cancel()
        release()
        listening = false
        level = 0f
    }

    private fun release() {
        try { recognizer?.destroy() } catch (_: Exception) { }
        recognizer = null
    }
}
