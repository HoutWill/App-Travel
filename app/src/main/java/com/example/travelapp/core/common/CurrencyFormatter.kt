package com.example.travelapp.core.common

import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

object CurrencyFormatter {
    const val DEFAULT_KHR_RATE = 4100.0

    private val usdWholeFormat = DecimalFormat("$#,##0")
    private val usdDecimalFormat = DecimalFormat("$#,##0.00")
    private val khrFormat = NumberFormat.getIntegerInstance(Locale.US)

    fun usdToKhr(usd: Double, rate: Double = DEFAULT_KHR_RATE): Long {
        if (usd <= 0.0) return 0L
        // Round to nearest 100 riel for natural Cambodia pricing display.
        return ((usd * rate) / 100.0).roundToLong() * 100L
    }

    fun formatUsd(usd: Double, alwaysShowCents: Boolean = false): String {
        if (usd <= 0.0) return "Free"
        val isWhole = kotlin.math.abs(usd - usd.roundToLong()) < 0.005
        return if (isWhole && !alwaysShowCents) {
            usdWholeFormat.format(usd)
        } else {
            usdDecimalFormat.format(usd)
        }
    }

    fun formatKhr(usd: Double, rate: Double = DEFAULT_KHR_RATE): String {
        if (usd <= 0.0) return "Free"
        return "${khrFormat.format(usdToKhr(usd, rate))}៛"
    }

    fun formatPrimary(usd: Double, showKhrPrimary: Boolean): String {
        if (usd <= 0.0) return "Free"
        return if (showKhrPrimary) formatKhr(usd) else formatUsd(usd)
    }

    fun formatSecondary(usd: Double, showKhrPrimary: Boolean): String {
        if (usd <= 0.0) return ""
        return if (showKhrPrimary) formatUsd(usd, alwaysShowCents = true) else formatKhr(usd)
    }
}
