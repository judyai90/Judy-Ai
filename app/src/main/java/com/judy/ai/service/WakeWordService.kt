package com.judy.ai.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.judy.ai.AssistantState
import com.judy.ai.JudyApp
import com.judy.ai.MainActivity
import com.judy.ai.Phase
import com.judy.ai.R
import com.judy.ai.speech.Fa
import com.judy.ai.speech.VoskModel
import com.judy.ai.speech.WakeWord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Recognizer

/**
 * سرویس پیش‌زمینه (نوع microphone): میکروفون را باز نگه می‌دارد، با Vosk آفلاین گوش می‌دهد،
 * با شنیدن «جودی» فرمان بعدی را می‌گیرد، جواب می‌دهد و دوباره به حالت انتظار برمی‌گردد.
 */
class WakeWordService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val app get() = application as JudyApp

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        if (!goForeground()) { stopSelf(); return START_NOT_STICKY }
        if (job == null) {
            AssistantState.error.value = null
            AssistantState.serviceRunning.value = true
            wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "judy:listen").also { it.acquire() }
            job = scope.launch { listenLoop() }
        }
        return START_STICKY
    }

    private fun goForeground(): Boolean {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            AssistantState.error.value = "مجوز میکروفون داده نشده."
            return false
        }
        return try {
            ServiceCompat.startForeground(
                this, NOTIF_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
            true
        } catch (e: Exception) {
            AssistantState.error.value = "اندروید اجازه شروع سرویس میکروفون را نداد: ${e.message}"
            false
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, WakeWordService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, JudyApp.CH_LISTEN)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("جودی در حال گوش دادن است")
            .setContentText("بگو «جودی» تا صدات کنم")
            .setContentIntent(open)
            .addAction(0, "توقف", stop)
            .setOngoing(true)
            .build()
    }

    @SuppressLint("MissingPermission")
    private suspend fun listenLoop() = withContext(Dispatchers.IO) {
        AssistantState.phase.value = Phase.LOADING
        val recognizer = try {
            Recognizer(VoskModel.get(this@WakeWordService), 16000f)
        } catch (e: Throwable) {
            AssistantState.error.value = "مدل تشخیص گفتار فارسی بارگذاری نشد: ${e.message}"
            AssistantState.phase.value = Phase.ERROR
            stopSelf()
            return@withContext
        }
        val bufSize = maxOf(
            AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), 16000
        )
        val buf = ShortArray(2048)
        var audio: AudioRecord? = null
        var commandDeadline = 0L
        AssistantState.phase.value = Phase.LISTENING_WAKE

        try {
            while (isActive) {
                if (AssistantState.micBusy) { audio?.release(); audio = null; delay(150); continue }
                if (audio == null) {
                    val n = AudioRecord(
                        MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
                        AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize
                    )
                    if (n.state != AudioRecord.STATE_INITIALIZED) {
                        n.release()
                        AssistantState.error.value = "میکروفون در دسترس نیست (شاید برنامه دیگری از آن استفاده می‌کند)."
                        delay(2000); continue
                    }
                    n.startRecording(); recognizer.reset(); audio = n
                }
                val a = audio ?: continue
                val n = a.read(buf, 0, buf.size)
                if (n < 0) { a.release(); audio = null; delay(300); continue }
                if (n == 0) continue

                val now = System.currentTimeMillis()
                if (commandDeadline != 0L && now > commandDeadline) {
                    commandDeadline = 0; AssistantState.phase.value = Phase.LISTENING_WAKE
                }
                if (!recognizer.acceptWaveForm(buf, n)) continue

                val text = JSONObject(recognizer.result).optString("text").trim()
                if (text.isEmpty()) continue

                val command: String
                if (commandDeadline == 0L) {
                    val rest = WakeWord.strip(text, app.settings.current.wakeWords) ?: continue
                    if (rest.isBlank()) {
                        AssistantState.phase.value = Phase.LISTENING_COMMAND
                        commandDeadline = now + 8000
                        beep(); recognizer.reset()
                        continue
                    }
                    command = rest
                } else {
                    commandDeadline = 0
                    command = text
                }

                // پردازش فرمان؛ میکروفون در این مدت آزاد می‌شود تا جودی صدای خودش را نشنود
                AssistantState.micBusy = true
                a.release(); audio = null
                try { handleCommand(command) } finally { AssistantState.micBusy = false }
                recognizer.reset()
                if (isActive) AssistantState.phase.value = Phase.LISTENING_WAKE
            }
        } finally {
            audio?.release()
            recognizer.close()
        }
    }

    private suspend fun handleCommand(text: String) {
        val norm = Fa.normalize(text)
        AssistantState.phase.value = Phase.THINKING
        val stop = Fa.hasAny(norm, "خاموش شو", "خداحافظ", "متوقف شو")
        val reply = if (stop) "باشه، خداحافظ! هر وقت خواستی دوباره روشنم کن." else app.brain.respond(text)
        AssistantState.phase.value = Phase.SPEAKING
        app.speaker.speak(reply)
        if (stop) stopSelf()
    }

    private suspend fun beep() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 150)
            delay(300)
            tg.release()
        } catch (_: Exception) { }
    }

    override fun onDestroy() {
        scope.cancel()
        try { wakeLock?.takeIf { it.isHeld }?.release() } catch (_: Exception) { }
        AssistantState.micBusy = false
        AssistantState.serviceRunning.value = false
        if (AssistantState.phase.value != Phase.ERROR) AssistantState.phase.value = Phase.IDLE
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.judy.ai.STOP"
        const val NOTIF_ID = 1001
    }
}
