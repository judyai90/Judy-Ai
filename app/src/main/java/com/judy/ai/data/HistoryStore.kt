package com.judy.ai.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ChatMessage(val role: String, val text: String, val time: Long)

/** تاریخچه مکالمه به‌صورت فایل JSON در حافظه داخلی برنامه (محلی). */
class HistoryStore(context: Context) {
    private val file = File(context.filesDir, "history.json")
    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<ChatMessage>> = _items

    private fun load(): List<ChatMessage> = try {
        if (!file.exists()) emptyList() else {
            val a = JSONArray(file.readText())
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                ChatMessage(o.getString("role"), o.getString("text"), o.getLong("time"))
            }
        }
    } catch (e: Exception) { emptyList() }

    @Synchronized
    fun add(role: String, text: String) {
        val list = (_items.value + ChatMessage(role, text, System.currentTimeMillis())).takeLast(500)
        _items.value = list
        persist(list)
    }

    @Synchronized
    fun clear() { _items.value = emptyList(); persist(emptyList()) }

    private fun persist(list: List<ChatMessage>) {
        try {
            val a = JSONArray()
            list.forEach { a.put(JSONObject().put("role", it.role).put("text", it.text).put("time", it.time)) }
            val tmp = File(file.parentFile, "history.tmp")
            tmp.writeText(a.toString())
            tmp.renameTo(file)
        } catch (_: Exception) { }
    }
}
