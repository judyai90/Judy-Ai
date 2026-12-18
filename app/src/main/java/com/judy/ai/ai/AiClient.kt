package com.judy.ai.ai

import com.judy.ai.data.ChatMessage
import com.judy.ai.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/** کلاینت سرویس سازگار با OpenAI (/chat/completions). آدرس، مدل و کلید از تنظیمات می‌آید. */
class AiClient(private val settings: SettingsStore) {

    suspend fun chat(history: List<ChatMessage>, userText: String): Result<String> =
        withContext(Dispatchers.IO) {
            val s = settings.current
            if (s.apiKey.isBlank()) {
                return@withContext Result.failure(Exception("کلید API هنوز در تنظیمات وارد نشده."))
            }
            try {
                val msgs = JSONArray()
                msgs.put(JSONObject().put("role", "system").put("content", SYSTEM))
                history.takeLast(10).forEach {
                    msgs.put(JSONObject().put("role", if (it.role == "user") "user" else "assistant").put("content", it.text))
                }
                msgs.put(JSONObject().put("role", "user").put("content", userText))
                val body = JSONObject()
                    .put("model", s.model).put("messages", msgs)
                    .put("temperature", 0.8).put("max_tokens", 400)

                val conn = URL(s.baseUrl.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 10_000
                conn.readTimeout = 40_000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.setRequestProperty("Authorization", "Bearer ${s.apiKey}")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                conn.disconnect()

                if (code !in 200..299) {
                    val msg = when (code) {
                        401, 403 -> "کلید API معتبر نیست."
                        404 -> "آدرس سرویس یا نام مدل درست نیست."
                        429 -> "سقف درخواست یا اعتبار حساب تموم شده."
                        else -> "سرویس هوش مصنوعی خطا داد (کد $code)."
                    }
                    return@withContext Result.failure(Exception(msg))
                }
                val out = JSONObject(text).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content").trim()
                Result.success(out)
            } catch (e: UnknownHostException) {
                Result.failure(Exception("به سرویس هوش مصنوعی وصل نشدم؛ اینترنت رو بررسی کن."))
            } catch (e: ConnectException) {
                Result.failure(Exception("به سرویس هوش مصنوعی وصل نشدم؛ اینترنت رو بررسی کن."))
            } catch (e: SocketTimeoutException) {
                Result.failure(Exception("جواب دیر رسید؛ دوباره امتحان کن."))
            } catch (e: Exception) {
                Result.failure(Exception("خطای غیرمنتظره: ${e.message}"))
            }
        }

    companion object {
        const val SYSTEM =
            "تو «جودی» هستی، یک دستیار صوتی دختر، جوان، شاد و صمیمی که فارسی ایرانی محاوره‌ای و مودبانه حرف می‌زند. " +
                "جواب‌ها کوتاه باشند (حداکثر سه جمله) و برای خوانده شدن با صدا مناسب باشند؛ " +
                "از ایموجی، لیست، مارک‌داون و نمادهای اضافی استفاده نکن. اگر چیزی را نمی‌دانی صادقانه بگو."
    }
}
