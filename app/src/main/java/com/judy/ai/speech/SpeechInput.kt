package com.judy.ai.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** تشخیص گفتار سیستم (آنلاین، یا آفلاین اگر بسته زبان فارسی نصب باشد). فقط روی Main thread. */
class SpeechInput(private val ctx: Context) {
    private var rec: SpeechRecognizer? = null

    fun isAvailable() = SpeechRecognizer.isRecognitionAvailable(ctx)

    fun listen(preferOffline: Boolean, onDone: (text: String?, error: String?) -> Unit) {
        stop()
        if (!isAvailable()) { onDone(null, "سرویس تشخیص گفتار روی این گوشی نیست."); return }
        val r = SpeechRecognizer.createSpeechRecognizer(ctx)
        rec = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) { onDone(null, message(error)); stop() }
            override fun onResults(results: Bundle?) {
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                onDone(t, if (t == null) "چیزی نشنیدم." else null)
                stop()
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, preferOffline)
        }
        r.startListening(i)
    }

    fun stop() { rec?.destroy(); rec = null }

    private fun message(code: Int) = when (code) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "صدایی نشنیدم."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "اینترنت مشکل دارد."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "مجوز میکروفون لازم است."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "تشخیص گفتار مشغول است."
        12, 13 -> "زبان فارسی برای تشخیص گفتار روی گوشی نصب/پشتیبانی نمی‌شود."
        else -> "خطای تشخیص گفتار (کد $code)."
    }
}
