package com.example.travelapp.data.local.travel

import android.content.Context
import org.json.JSONArray

/**
 * Lightweight offline store for the user's recently viewed place IDs.
 */
object RecentlyViewedStore {
    private const val PREFS_NAME = "recently_viewed_prefs"
    private const val KEY_PLACE_IDS = "recent_place_ids"
    private const val MAX_ITEMS = 6

    fun load(context: Context): List<Long> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PLACE_IDS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optLong(i, -1L)
                    if (id > 0L) add(id)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun record(context: Context, placeId: Long): List<Long> {
        if (placeId <= 0L) return load(context)
        val updated = buildList {
            add(placeId)
            load(context).forEach { existing ->
                if (existing != placeId) add(existing)
            }
        }.take(MAX_ITEMS)
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLACE_IDS, arr.toString())
            .apply()
        return updated
    }
}
