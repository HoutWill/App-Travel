package com.example.travelapp.core.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * MinSdk-24-safe UTC epoch-day helpers for Trip & Calendar dates.
 */
object TripDateFormatter {
    private const val DAY_MILLIS = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return epochDayOf(
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun epochDayOf(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth)
        }
        return utc.timeInMillis / DAY_MILLIS
    }

    fun yearMonthDay(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDayToMillis(epochDay)
        }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return utc.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 = Sunday .. 6 = Saturday for the 1st of the month. */
    fun firstDayOfWeekOffset(year: Int, monthZeroBased: Int): Int {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        return utc.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun monthTitle(year: Int, monthZeroBased: Int): String {
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val millis = epochDayToMillis(epochDayOf(year, monthZeroBased, 1))
        return fmt.format(Date(millis))
    }

    fun millisToEpochDay(utcMillis: Long): Long = utcMillis / DAY_MILLIS

    fun epochDayToMillis(epochDay: Long): Long = epochDay * DAY_MILLIS

    fun formatShort(epochDay: Long): String {
        val fmt = SimpleDateFormat("MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatFull(epochDay: Long): String {
        val fmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatInputDate(epochDay: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochDayToMillis(epochDay)))
    }

    /** Parses YYYY-MM-DD strictly, returning epochDay or null if invalid. */
    fun parseInputDateOrNull(text: String): Long? {
        val trimmed = text.trim()
        val parts = trimmed.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 2024..2035 || m !in 1..12) return null
        val maxDay = daysInMonth(y, m - 1)
        if (d !in 1..maxDay) return null
        return epochDayOf(y, m - 1, d)
    }

    fun formatDayChip(startEpochDay: Long?, dayNumber: Int): String {
        if (startEpochDay == null) return "Day $dayNumber"
        val dateStr = formatShort(startEpochDay + (dayNumber - 1))
        return "Day $dayNumber  $dateStr"
    }

    fun formatRange(startEpochDay: Long?, days: Int): String? {
        if (startEpochDay == null) return null
        val start = formatShort(startEpochDay)
        if (days <= 1) return start
        val end = formatShort(startEpochDay + (days - 1))
        return "$start to $end"
    }
}
