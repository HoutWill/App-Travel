package com.example.travelapp.data.local.travel

import android.content.Context
import org.json.JSONArray

/**
 * Lightweight offline store for the user's recent place searches.
 */
object SearchHistoryStore {
    private const val PREFS_NAME = "search_history_prefs"
    private const val KEY_RECENT = "recent_queries"
    private const val MAX_ITEMS = 6

    fun load(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, query: String): List<String> {
        val clean = query.trim()
        if (clean.length < 2) return load(context)
        val updated = buildList {
            add(clean)
            load(context).forEach { existing ->
                if (!existing.equals(clean, ignoreCase = true)) add(existing)
            }
        }.take(MAX_ITEMS)
        save(context, updated)
        return updated
    }

    fun remove(context: Context, query: String): List<String> {
        val updated = load(context).filterNot { it.equals(query, ignoreCase = true) }
        save(context, updated)
        return updated
    }

    fun clear(context: Context): List<String> {
        save(context, emptyList())
        return emptyList()
    }

    private fun save(context: Context, items: List<String>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT, arr.toString())
            .apply()
    }
}
