package com.judy.ai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.judy.ai.ai.JudyBrain
import com.judy.ai.data.HistoryStore
import com.judy.ai.data.SettingsStore
import com.judy.ai.speech.Speaker

class JudyApp : Application() {
    val settings by lazy { SettingsStore(this) }
    val history by lazy { HistoryStore(this) }
    val speaker by lazy { Speaker(this, settings) }
    val brain by lazy { JudyBrain(this) }

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_LISTEN, "گوش دادن جودی", NotificationManager.IMPORTANCE_LOW)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ACTION, "اقدام‌های جودی", NotificationManager.IMPORTANCE_HIGH)
        )
        speaker // شروع زودهنگام موتور TTS
    }

    companion object {
        const val CH_LISTEN = "judy_listen"
        const val CH_ACTION = "judy_action"
    }
}

val Context.judy: JudyApp get() = applicationContext as JudyApp
