package com.example.travelapp.core.common

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

object CurrencyFormatter {
    const val DEFAULT_KHR_RATE = 4100.0

    @Volatile
    var activeKhrRate: Double = DEFAULT_KHR_RATE

    private val usdWholeFormat = ThreadLocal.withInitial {
        DecimalFormat("$#,##0", DecimalFormatSymbols(Locale.US))
    }
    private val usdDecimalFormat = ThreadLocal.withInitial {
        DecimalFormat("$#,##0.00", DecimalFormatSymbols(Locale.US))
    }
    private val khrFormat = ThreadLocal.withInitial {
        NumberFormat.getIntegerInstance(Locale.US)
    }

    fun usdToKhr(usd: Double, rate: Double = activeKhrRate): Long {
        if (usd <= 0.0) return 0L
        // Round to nearest 100 riel for natural Cambodia pricing display.
        return ((usd * rate) / 100.0).roundToLong() * 100L
    }

    fun formatUsd(usd: Double, alwaysShowCents: Boolean = false): String {
        if (usd <= 0.0) return "Free"
        val isWhole = kotlin.math.abs(usd - usd.roundToLong()) < 0.005
        return if (isWhole && !alwaysShowCents) {
            usdWholeFormat.get()!!.format(usd)
        } else {
            usdDecimalFormat.get()!!.format(usd)
        }
    }

    fun formatUsdAmount(usd: Double, alwaysShowCents: Boolean = false): String {
        val safe = usd.coerceAtLeast(0.0)
        val isWhole = kotlin.math.abs(safe - safe.roundToLong()) < 0.005
        return if (isWhole && !alwaysShowCents) {
            usdWholeFormat.get()!!.format(safe)
        } else {
            usdDecimalFormat.get()!!.format(safe)
        }
    }

    fun formatKhr(usd: Double, rate: Double = activeKhrRate): String {
        if (usd <= 0.0) return "Free"
        return "${khrFormat.get()!!.format(usdToKhr(usd, rate))}៛"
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
