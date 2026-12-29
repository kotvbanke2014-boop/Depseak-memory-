package ru.kotvbanke.deepseekmemory

import android.content.Context

object MemoryStore {
    private const val PREFS = "memory_store"
    private const val KEY = "captured_text"

    fun add(context: Context, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val old = prefs.getString(KEY, "") ?: ""
        if (old.endsWith(clean)) return
        val updated = (old + "\n\n" + clean).takeLast(100_000)
        prefs.edit().putString(KEY, updated).apply()
    }

    fun read(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
