package com.judy.ai.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class JudySettings(
    val apiKey: String = "",
    val baseUrl: String = "https://api.openai.com/v1",
    val model: String = "gpt-4o-mini",
    val wakeWords: String = "جودی,جودي,جودو,چودی",
    val onlineEnabled: Boolean = true,
    val voiceName: String = "",
    val pitch: Float = 1.15f,
    val rate: Float = 1.05f,
)

/** تنظیمات با EncryptedSharedPreferences ذخیره می‌شوند (کلید API رمزنگاری می‌شود). */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = try {
        val key = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context, "judy_secure", key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        context.getSharedPreferences("judy_plain", Context.MODE_PRIVATE)
    }

    private val _flow = MutableStateFlow(read())
    val flow: StateFlow<JudySettings> = _flow
    val current: JudySettings get() = _flow.value

    private fun read(): JudySettings {
        val d = JudySettings()
        return JudySettings(
            apiKey = prefs.getString("apiKey", d.apiKey) ?: d.apiKey,
            baseUrl = prefs.getString("baseUrl", d.baseUrl) ?: d.baseUrl,
            model = prefs.getString("model", d.model) ?: d.model,
            wakeWords = prefs.getString("wakeWords", d.wakeWords) ?: d.wakeWords,
            onlineEnabled = prefs.getBoolean("online", d.onlineEnabled),
            voiceName = prefs.getString("voice", d.voiceName) ?: d.voiceName,
            pitch = prefs.getFloat("pitch", d.pitch),
            rate = prefs.getFloat("rate", d.rate),
        )
    }

    fun save(s: JudySettings) {
        prefs.edit()
            .putString("apiKey", s.apiKey.trim())
            .putString("baseUrl", s.baseUrl.trim())
            .putString("model", s.model.trim())
            .putString("wakeWords", s.wakeWords.trim())
            .putBoolean("online", s.onlineEnabled)
            .putString("voice", s.voiceName)
            .putFloat("pitch", s.pitch)
            .putFloat("rate", s.rate)
            .apply()
        _flow.value = s
    }
}
