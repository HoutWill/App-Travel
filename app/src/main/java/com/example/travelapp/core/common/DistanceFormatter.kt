package com.example.travelapp.core.common

import java.util.Locale
import kotlin.math.roundToInt

object DistanceFormatter {
    private const val KM_TO_MILES = 0.621371

    @Volatile
    var useMiles: Boolean = false

    fun formatKm(km: Int, miles: Boolean = useMiles): String {
        val safeKm = km.coerceAtLeast(0)
        return if (miles) {
            "${(safeKm * KM_TO_MILES).roundToInt()} mi"
        } else {
            "$safeKm km"
        }
    }

    fun formatKm(km: Double, miles: Boolean = useMiles): String {
        val safeKm = km.coerceAtLeast(0.0)
        return if (miles) {
            val mi = safeKm * KM_TO_MILES
            if (mi >= 10.0) "${mi.roundToInt()} mi"
            else String.format(Locale.US, "%.1f mi", mi)
        } else {
            if (safeKm >= 10.0) "${safeKm.roundToInt()} km"
            else String.format(Locale.US, "%.1f km", safeKm)
        }
    }
}
