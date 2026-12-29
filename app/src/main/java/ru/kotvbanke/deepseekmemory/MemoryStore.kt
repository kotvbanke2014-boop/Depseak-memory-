package ru.kotvbanke.deepseekmemory

import android.content.Context

object MemoryStore {
    private const val PREFS = "memory_store"
    private const val KEY = "captured_text"
    private const val MAX_CHARS = 100_000

    fun add(context: Context, text: String) {
        addPieces(context, listOf(text))
    }

    fun addPieces(context: Context, pieces: List<String>) {
        if (pieces.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val old = prefs.getString(KEY, "") ?: ""
        val known = old.split("\n\n").map { normalize(it) }.filter { it.isNotEmpty() }.toMutableSet()
        val fresh = linkedSetOf<String>()

        for (piece in pieces) {
            val clean = piece.trim()
            val key = normalize(clean)
            if (key.isNotEmpty() && key !in known && key !in fresh) fresh.add(clean)
        }

        if (fresh.isEmpty()) return
        val prefix = if (old.isBlank()) "" else old + "\n\n"
        val updated = (prefix + fresh.joinToString("\n\n")).takeLast(MAX_CHARS)
        prefs.edit().putString(KEY, updated).apply()
    }

    private fun normalize(value: String): String =
        value.replace(Regex("\\s+"), " ").trim().lowercase()

    fun read(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
