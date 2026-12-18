package com.judy.ai.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.judy.ai.data.SettingsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** پوشش TextToSpeech اندروید با تلاش برای صدای فارسی. اگر فارسی نصب نباشد persianOk=false می‌شود. */
class Speaker(ctx: Context, private val settings: SettingsStore) : TextToSpeech.OnInitListener {
    val ready = MutableStateFlow(false)
    val persianOk = MutableStateFlow(false)
    private val pending = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private val tts: TextToSpeech = TextToSpeech(ctx.applicationContext, this)

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) { ready.value = false; return }
        val r = tts.setLanguage(Locale("fa", "IR"))
        persianOk.value = r >= TextToSpeech.LANG_AVAILABLE
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { pending.remove(utteranceId)?.complete(Unit) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { pending.remove(utteranceId)?.complete(Unit) }
            override fun onError(utteranceId: String?, errorCode: Int) { pending.remove(utteranceId)?.complete(Unit) }
        })
        ready.value = true
        applySettings()
    }

    fun persianVoices(): List<Voice> = try {
        tts.voices?.filter { it.locale.language == "fa" }?.sortedBy { it.name } ?: emptyList()
    } catch (_: Exception) { emptyList() }

    fun applySettings() {
        if (!ready.value) return
        val s = settings.current
        tts.setPitch(s.pitch)
        tts.setSpeechRate(s.rate)
        if (s.voiceName.isNotBlank()) {
            persianVoices().firstOrNull { it.name == s.voiceName }?.let { tts.voice = it }
        }
    }

    /** متن را می‌خواند و تا پایان صحبت منتظر می‌ماند. اگر TTS فارسی نباشد چیزی نمی‌گوید. */
    suspend fun speak(text: String) {
        if (!ready.value || !persianOk.value || text.isBlank()) return
        applySettings()
        val id = UUID.randomUUID().toString()
        val d = CompletableDeferred<Unit>()
        pending[id] = d
        val r = tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, id)
        if (r != TextToSpeech.SUCCESS) { pending.remove(id); return }
        withTimeoutOrNull(60_000) { d.await() }
        pending.remove(id)
    }

    fun stop() { tts.stop() }
}
