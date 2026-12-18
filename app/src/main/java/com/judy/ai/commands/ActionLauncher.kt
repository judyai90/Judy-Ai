package com.judy.ai.commands

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.judy.ai.AssistantState
import com.judy.ai.JudyApp
import com.judy.ai.R

/**
 * اندروید ۱۰+ شروع Activity از پس‌زمینه را محدود می‌کند.
 * اگر برنامه روی صفحه باشد یا مجوز «نمایش روی سایر برنامه‌ها» داده شده باشد مستقیم اجرا می‌شود؛
 * در غیر این صورت یک اعلان با دکمه اجرا نمایش می‌دهیم. خروجی true یعنی مستقیم اجرا شد.
 */
object ActionLauncher {
    @SuppressLint("MissingPermission")
    fun launch(ctx: Context, intent: Intent, title: String): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (AssistantState.appInForeground || Settings.canDrawOverlays(ctx)) {
            try { ctx.startActivity(intent); return true } catch (_: Exception) { }
        }
        val pi = PendingIntent.getActivity(
            ctx, intent.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, JudyApp.CH_ACTION)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("جودی")
            .setContentText(title)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(ctx).notify(2001, n)
        return false
    }
}
