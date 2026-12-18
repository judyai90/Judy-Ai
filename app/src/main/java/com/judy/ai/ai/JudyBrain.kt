package com.judy.ai.ai

import com.judy.ai.JudyApp
import com.judy.ai.commands.CommandProcessor

/** مغز جودی: اول فرمان‌های آفلاین، بعد هوش مصنوعی آنلاین. تاریخچه را هم ذخیره می‌کند. */
class JudyBrain(private val app: JudyApp) {
    private val commands by lazy { CommandProcessor(app) }
    private val ai by lazy { AiClient(app.settings) }

    suspend fun respond(raw: String): String {
        val text = raw.trim()
        val past = app.history.items.value
        app.history.add("user", text)
        val reply = decide(text, past)
        app.history.add("assistant", reply)
        return reply
    }

    private suspend fun decide(text: String, past: List<com.judy.ai.data.ChatMessage>): String {
        commands.handle(text)?.let { return it }
        val s = app.settings.current
        if (!s.onlineEnabled) return "حالت آنلاین خاموشه. فقط فرمان‌های آفلاین رو بلدم."
        if (!Net.isOnline(app)) {
            return "اینترنت وصل نیست. الان فقط ساعت، تاریخ، باز کردن برنامه و آلارم رو بلدم."
        }
        return ai.chat(past, text).fold(
            onSuccess = { it.replace(Regex("[*#`_]"), "").ifBlank { "جوابی نگرفتم." } },
            onFailure = { it.message ?: "یه مشکلی پیش اومد." }
        )
    }
}
