package com.judy.ai.commands

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import com.judy.ai.speech.Fa
import java.util.Calendar

/** فرمان‌های آفلاین. اگر فرمان شناخته نشود null برمی‌گرداند تا سراغ هوش مصنوعی برود. */
class CommandProcessor(private val ctx: Context) {

    fun handle(raw: String): String? {
        val t = Fa.normalize(raw)
        if (t.isBlank()) return null
        val tokens = t.split(" ")

        if (Fa.hasAny(t, "الارم", "بیدارم کن")) return alarm(tokens)
        if (Fa.hasAny(t, "باز کن", "بازکن", "اجرا کن")) return openApp(t)
        if (t.contains("ساعت") && Fa.hasAny(t, "چنده", "چند", "چه ساعتی")) return timeReply()
        if (Fa.hasAny(t, "تاریخ", "چندمه", "چندم", "چه روزیه", "چه روزی")) return dateReply()
        if (Fa.hasAny(t, "اسمت چیه", "کی هستی", "تو کی", "اسمت چی")) return "من جودی هستم، دستیار صوتی شما!"
        if (Fa.hasAny(t, "چه کاری", "چیکار می تونی", "چه کار می تونی", "کمک")) return CAPS
        if (Fa.hasAny(t, "ممنون", "مرسی", "تشکر")) return "خواهش می‌کنم! هر وقت خواستی صدام کن."
        if (Fa.hasAny(t, "حالت چطوره", "چطوری", "خوبی")) return "من عالی‌ام، ممنون که پرسیدی! تو چطوری؟"
        if (tokens.size <= 2 && Fa.hasAny(t, "سلام")) return "سلام! من جودی‌ام. چه کمکی از دستم برمیاد؟"
        return null
    }

    // ---------- ساعت و تاریخ ----------
    private fun timeReply(): String {
        val c = Calendar.getInstance()
        val h = c.get(Calendar.HOUR_OF_DAY); val m = c.get(Calendar.MINUTE)
        return if (m == 0) "الان ساعت $h است." else "الان ساعت $h و $m دقیقه است."
    }

    private fun dateReply(): String = try {
        val loc = android.icu.util.ULocale("fa_IR@calendar=persian")
        val df = android.icu.text.SimpleDateFormat("EEEE d MMMM y", loc)
        "امروز ${df.format(java.util.Date())} است."
    } catch (e: Exception) {
        "نتونستم تاریخ شمسی رو بگیرم."
    }

    // ---------- آلارم ----------
    private fun alarm(tokens: List<String>): String {
        val hi = tokens.indexOf("ساعت")
        var hour: Int? = null
        var minute = 0
        var next = -1
        if (hi >= 0 && hi + 1 < tokens.size) {
            val tk = tokens[hi + 1]
            if (tk.contains(":")) {
                val p = tk.split(":")
                hour = p[0].toIntOrNull(); minute = p.getOrNull(1)?.toIntOrNull() ?: 0; next = hi + 2
            } else {
                val r = Fa.readNumber(tokens, hi + 1)
                if (r != null) { hour = r.first; next = r.second }
            }
        }
        if (hour == null) return "ساعت آلارم رو نگفتی. مثلاً بگو: آلارم بذار ساعت هفت و نیم صبح."
        if (next in 0 until tokens.size) {
            when {
                tokens[next] == "نیم" -> minute = 30
                tokens[next] == "و" && tokens.getOrNull(next + 1) == "نیم" -> minute = 30
                tokens[next] == "و" && tokens.getOrNull(next + 1) == "ربع" -> minute = 15
                tokens[next] == "و" -> Fa.readNumber(tokens, next + 1)?.let { minute = it.first }
            }
        }
        val full = tokens.joinToString(" ")
        val pm = full.contains("عصر") || full.contains("بعد از ظهر") || full.contains("بعدازظهر")
        val night = tokens.contains("شب")
        var h: Int = hour
        if (pm && h < 12) h += 12
        if (night && h in 6..11) h += 12
        if (night && h == 12) h = 0
        if (h !in 0..23 || minute !in 0..59) return "این ساعت درست به نظر نمیاد. دوباره بگو."

        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, h)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "جودی")
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        val label = if (minute == 0) "$h" else "$h و $minute دقیقه"
        val direct = ActionLauncher.launch(ctx, i, "برای تنظیم آلارم ساعت $h:%02d اینجا بزن".format(minute))
        return if (direct) "باشه، آلارم ساعت $label رو تنظیم کردم."
        else "اعلان رو ببین و بزن تا آلارم ساعت $label تنظیم بشه."
    }

    // ---------- باز کردن برنامه ----------
    private val stopWords = setOf(
        "باز", "کن", "کنید", "را", "رو", "برنامه", "ی", "اپ", "اپلیکیشن", "لطفا", "جودی",
        "اجرا", "برو", "به", "توی", "تو", "یه", "بازکن", "بزن"
    )
    private val alias = mapOf(
        "واتساپ" to "whatsapp", "واتس اپ" to "whatsapp", "تلگرام" to "telegram",
        "اینستاگرام" to "instagram", "دوربین" to "camera", "تنظیمات" to "settings",
        "کروم" to "chrome", "یوتیوب" to "youtube", "ایتا" to "eitaa", "روبیکا" to "rubika",
        "بله" to "bale", "نقشه" to "maps", "گوگل مپ" to "maps", "ماشین حساب" to "calculator",
        "ساعت" to "clock", "مخاطبین" to "contacts", "پیام" to "messag", "گالری" to "gallery"
    )

    private fun openApp(t: String): String {
        val name = t.split(" ").filter { it !in stopWords }.joinToString(" ").trim()
        if (name.isBlank()) return "کدوم برنامه رو باز کنم؟"
        val al = alias[name]
        val pm = ctx.packageManager
        val apps = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        val hit = apps.firstOrNull {
            val label = Fa.normalize(it.loadLabel(pm).toString())
            val pkg = it.activityInfo.packageName.lowercase()
            label.contains(name) || (label.length >= 3 && name.contains(label)) ||
                (al != null && (label.contains(al) || pkg.contains(al)))
        } ?: return "برنامه‌ای به اسم $name پیدا نکردم."
        val i = pm.getLaunchIntentForPackage(hit.activityInfo.packageName)
            ?: return "نتونستم $name رو اجرا کنم."
        val direct = ActionLauncher.launch(ctx, i, "برای باز کردن $name اینجا بزن")
        return if (direct) "باشه، $name رو باز می‌کنم." else "اعلان رو ببین و بزن تا $name باز بشه."
    }

    companion object {
        const val CAPS = "ساعت و تاریخ رو بهت می‌گم، برنامه‌ها رو باز می‌کنم، آلارم تنظیم می‌کنم، " +
            "و وقتی اینترنت وصل باشه می‌تونیم درباره هر چیزی حرف بزنیم."
    }
}
