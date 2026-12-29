package com.example.travelapp

import com.example.travelapp.core.common.CurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyFormatterTest {
    @Test
    fun zeroUsdFormatsAsFree() {
        assertEquals("Free", CurrencyFormatter.formatUsd(0.0))
        assertEquals("Free", CurrencyFormatter.formatKhr(0.0))
        assertEquals("Free", CurrencyFormatter.formatPrimary(0.0, showKhrPrimary = false))
        assertEquals("Free", CurrencyFormatter.formatPrimary(0.0, showKhrPrimary = true))
    }

    @Test
    fun angkorPassConvertsToRiel() {
        assertEquals(151700L, CurrencyFormatter.usdToKhr(37.0))
        assertEquals("$37", CurrencyFormatter.formatUsd(37.0))
        assertEquals("$37.00", CurrencyFormatter.formatUsd(37.0, alwaysShowCents = true))
        assertEquals("151,700៛", CurrencyFormatter.formatKhr(37.0))
    }

    @Test
    fun halfDollarFormatsWithCents() {
        assertEquals("$0.50", CurrencyFormatter.formatUsd(0.5))
        assertEquals("2,100៛", CurrencyFormatter.formatKhr(0.5))
    }
}
