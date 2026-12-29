package com.example.travelapp.data.local.travel

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class RentHistoryAction(val label: String) {
    RENTED("Rented"),
    CALLED("Called"),
    DIRECTIONS("Directions"),
}

data class RentHistoryEntry(
    val id: String,
    val shopName: String,
    val province: String,
    val bikes: String,
    val dailyPriceLabel: String,
    val dailyRateUsd: Double? = null,
    val days: Int = 1,
    val note: String = "",
    val phone: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val action: RentHistoryAction,
    val timestampMillis: Long = System.currentTimeMillis(),
) {
    val estimatedTotalUsd: Double?
        get() = dailyRateUsd?.takeIf { it > 0.0 }?.let { it * days.coerceAtLeast(1) }
}

/**
 * Lightweight offline JSON store for motorbike rental history (saved rentals, calls, and map lookups).
 */
object RentHistoryStore {
    private const val PREFS_NAME = "rent_history_prefs"
    private const val KEY_ENTRIES = "entries_json"
    private const val MAX_ENTRIES = 60

    fun load(context: Context): List<RentHistoryEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RentHistoryEntry(
                            id = o.optString("id"),
                            shopName = o.optString("shopName"),
                            province = o.optString("province"),
                            bikes = o.optString("bikes"),
                            dailyPriceLabel = o.optString("dailyPriceLabel"),
                            dailyRateUsd = if (o.has("dailyRateUsd") && !o.isNull("dailyRateUsd")) {
                                o.optDouble("dailyRateUsd")
                            } else {
                                null
                            },
                            days = o.optInt("days", 1),
                            note = o.optString("note"),
                            phone = o.optString("phone").ifBlank { null },
                            latitude = if (o.has("latitude") && !o.isNull("latitude")) o.optDouble("latitude") else null,
                            longitude = if (o.has("longitude") && !o.isNull("longitude")) o.optDouble("longitude") else null,
                            action = runCatching {
                                RentHistoryAction.valueOf(o.optString("action"))
                            }.getOrDefault(RentHistoryAction.RENTED),
                            timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                        ),
                    )
                }
            }.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, entry: RentHistoryEntry): List<RentHistoryEntry> {
        val current = load(context).toMutableList()
        // Deduplicate rapid repeated Call/Directions taps on the same shop+action within 2 minutes.
        if (entry.action != RentHistoryAction.RENTED) {
            current.removeAll {
                it.shopName == entry.shopName &&
                    it.action == entry.action &&
                    (entry.timestampMillis - it.timestampMillis) < 120_000L
            }
        }
        current.add(0, entry)
        val trimmed = current.take(MAX_ENTRIES)
        save(context, trimmed)
        return trimmed
    }

    fun delete(context: Context, id: String): List<RentHistoryEntry> {
        val updated = load(context).filterNot { it.id == id }
        save(context, updated)
        return updated
    }

    fun clear(context: Context): List<RentHistoryEntry> {
        save(context, emptyList())
        return emptyList()
    }

    private fun save(context: Context, entries: List<RentHistoryEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            val o = JSONObject().apply {
                put("id", e.id)
                put("shopName", e.shopName)
                put("province", e.province)
                put("bikes", e.bikes)
                put("dailyPriceLabel", e.dailyPriceLabel)
                if (e.dailyRateUsd != null) put("dailyRateUsd", e.dailyRateUsd)
                put("days", e.days)
                put("note", e.note)
                put("phone", e.phone ?: "")
                if (e.latitude != null) put("latitude", e.latitude)
                if (e.longitude != null) put("longitude", e.longitude)
                put("action", e.action.name)
                put("timestampMillis", e.timestampMillis)
            }
            arr.put(o)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ENTRIES, arr.toString())
            .apply()
    }
}
