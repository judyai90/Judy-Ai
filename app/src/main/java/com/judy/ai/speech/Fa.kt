package com.judy.ai.speech

/** ابزارهای نرمال‌سازی متن فارسی و تبدیل اعداد */
object Fa {
    fun normalize(s: String): String {
        val sb = StringBuilder()
        for (ch in s.lowercase()) {
            sb.append(
                when (ch) {
                    'ي', 'ى' -> 'ی'
                    'ك' -> 'ک'
                    'ۀ', 'ة' -> 'ه'
                    'آ', 'أ', 'إ' -> 'ا'
                    '\u200c', '\u200f', '\u200e' -> ' '
                    in '۰'..'۹' -> '0' + (ch - '۰')
                    in '٠'..'٩' -> '0' + (ch - '٠')
                    else -> ch
                }
            )
        }
        return sb.toString()
            .replace(Regex("[\u064B-\u065F]"), "")
            .replace(Regex("[^\\p{L}\\p{N}\\s:]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun hasAny(text: String, vararg keys: String) = keys.any { text.contains(it) }

    private val units = mapOf(
        "صفر" to 0, "یک" to 1, "یه" to 1, "دو" to 2, "سه" to 3, "چهار" to 4, "پنج" to 5,
        "شش" to 6, "شیش" to 6, "هفت" to 7, "هشت" to 8, "نه" to 9
    )
    private val teens = mapOf(
        "ده" to 10, "یازده" to 11, "دوازده" to 12, "سیزده" to 13, "چهارده" to 14,
        "پانزده" to 15, "شانزده" to 16, "هفده" to 17, "هجده" to 18, "نوزده" to 19
    )
    private val tens = mapOf("بیست" to 20, "سی" to 30, "چهل" to 40, "پنجاه" to 50)

    private fun single(tok: String?): Int? =
        if (tok == null) null else tok.toIntOrNull() ?: units[tok] ?: teens[tok] ?: tens[tok]

    /** عدد را از توکن‌ها می‌خواند؛ خروجی: (مقدار، اندیس توکن بعدی) */
    fun readNumber(t: List<String>, start: Int): Pair<Int, Int>? {
        var i = start
        val first = single(t.getOrNull(i)) ?: return null
        var v = first
        i++
        if (first in 20..50 && first % 10 == 0 && t.getOrNull(i) == "و") {
            val u = units[t.getOrNull(i + 1)]
            if (u != null && u > 0) { v += u; i += 2 }
        }
        return v to i
    }
}

object WakeWord {
    fun words(csv: String): Set<String> =
        csv.split(",", "،").map { Fa.normalize(it).replace(" ", "") }.filter { it.isNotBlank() }.toSet()

    /** اگر کلمه بیدارباش در جمله باشد، باقی جمله را برمی‌گرداند؛ وگرنه null */
    fun strip(text: String, csv: String): String? {
        val w = words(csv)
        val tokens = Fa.normalize(text).split(" ").filter { it.isNotEmpty() }
        for (i in tokens.indices) {
            if (tokens[i] in w) return (tokens.take(i) + tokens.drop(i + 1)).joinToString(" ")
            if (i + 1 < tokens.size && (tokens[i] + tokens[i + 1]) in w)
                return (tokens.take(i) + tokens.drop(i + 2)).joinToString(" ")
        }
        return null
    }
}
