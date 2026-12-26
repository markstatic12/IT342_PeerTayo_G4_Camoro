package com.example.peertayo_mobile.data.local

import android.content.Context
import com.google.gson.Gson

/** Answers that aren't sent yet, kept on this phone until they are sent, thrown away or the person signs out. */
class DraftStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("peertayo_drafts", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun has(key: String): Boolean = prefs.contains(key)

    fun <T> read(key: String, type: Class<T>): T? =
        prefs.getString(key, null)?.let { runCatching { gson.fromJson(it, type) }.getOrNull() }

    fun write(key: String, value: Any) = prefs.edit().putString(key, gson.toJson(value)).apply()

    fun clear(key: String) = prefs.edit().remove(key).apply()

    fun clearAll() = prefs.edit().clear().apply()

    companion object {
        fun rating(assignmentId: Long) = "rate:$assignmentId"
        const val NEW_FORM = "new-form"
    }
}
