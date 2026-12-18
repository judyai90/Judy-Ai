package com.judy.ai.ui

import com.judy.ai.AssistantState
import com.judy.ai.JudyApp
import com.judy.ai.Phase
import com.judy.ai.ai.Net
import com.judy.ai.speech.SpeechInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** تعامل مستقیم داخل برنامه: متن تایپ‌شده یا دکمه میکروفون (تشخیص گفتار سیستم). */
class Interactor(private val app: JudyApp, private val scope: CoroutineScope) {
    private val input = SpeechInput(app)

    private fun idlePhase() =
        if (AssistantState.serviceRunning.value) Phase.LISTENING_WAKE else Phase.IDLE

    fun sendText(text: String) {
        if (text.isBlank()) return
        scope.launch {
            AssistantState.micBusy = true
            AssistantState.phase.value = Phase.THINKING
            val reply = app.brain.respond(text)
            AssistantState.phase.value = Phase.SPEAKING
            app.speaker.speak(reply)
            AssistantState.micBusy = false
            AssistantState.phase.value = idlePhase()
        }
    }

    fun pushToTalk() {
        scope.launch {
            AssistantState.error.value = null
            AssistantState.micBusy = true        // سرویس بیدارباش میکروفون را آزاد کند
            AssistantState.phase.value = Phase.LISTENING_COMMAND
            delay(450)
            input.listen(preferOffline = !Net.isOnline(app)) { text, err ->
                AssistantState.micBusy = false
                AssistantState.phase.value = idlePhase()
                if (text != null) sendText(text) else AssistantState.error.value = err
            }
        }
    }
}
