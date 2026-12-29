package com.example.travelapp

import com.example.travelapp.core.common.DistanceFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class DistanceFormatterTest {

    @Test
    fun formatKm_respectsKilometersAndMiles() {
        assertEquals("320 km", DistanceFormatter.formatKm(320, miles = false))
        assertEquals("199 mi", DistanceFormatter.formatKm(320, miles = true))
        assertEquals("0 km", DistanceFormatter.formatKm(-5, miles = false))
    }

    @Test
    fun formatKmDouble_handlesShortAndLongDistances() {
        assertEquals("4.2 km", DistanceFormatter.formatKm(4.2, miles = false))
        assertEquals("2.6 mi", DistanceFormatter.formatKm(4.2, miles = true))
        assertEquals("15 km", DistanceFormatter.formatKm(15.4, miles = false))
        assertEquals("10 mi", DistanceFormatter.formatKm(16.1, miles = true))
    }
}
