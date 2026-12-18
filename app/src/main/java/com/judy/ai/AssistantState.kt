package com.judy.ai

import kotlinx.coroutines.flow.MutableStateFlow

enum class Phase { IDLE, LOADING, LISTENING_WAKE, LISTENING_COMMAND, THINKING, SPEAKING, ERROR }

/** وضعیت مشترک بین سرویس پس‌زمینه و رابط کاربری */
object AssistantState {
    val phase = MutableStateFlow(Phase.IDLE)
    val serviceRunning = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    /** وقتی true است سرویس بیدارباش میکروفون را آزاد می‌کند (TTS یا فرمان دستی) */
    @Volatile var micBusy = false
    @Volatile var appInForeground = false
}
