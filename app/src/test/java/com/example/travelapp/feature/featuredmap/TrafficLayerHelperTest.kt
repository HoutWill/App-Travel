package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrafficLayerHelperTest {

    @Test
    fun congestionForTime_detectsWeekdayRushHour() {
        assertEquals(TrafficCongestion.HEAVY, TrafficLayerHelper.congestionForTime(8, isWeekend = false, peakHeavy = true))
        assertEquals(TrafficCongestion.HEAVY, TrafficLayerHelper.congestionForTime(17, isWeekend = false, peakHeavy = true))
        assertEquals(TrafficCongestion.MODERATE, TrafficLayerHelper.congestionForTime(8, isWeekend = false, peakHeavy = false))
        assertEquals(TrafficCongestion.FREE, TrafficLayerHelper.congestionForTime(22, isWeekend = false, peakHeavy = true))
    }

    @Test
    fun congestionForTime_softerOnWeekends() {
        assertEquals(TrafficCongestion.FREE, TrafficLayerHelper.congestionForTime(8, isWeekend = true, peakHeavy = true))
        assertEquals(TrafficCongestion.MODERATE, TrafficLayerHelper.congestionForTime(18, isWeekend = true, peakHeavy = true))
    }

    @Test
    fun buildEstimatedTrafficGeoJson_returnsValidFeatureCollection() {
        val gj = TrafficLayerHelper.buildEstimatedTrafficGeoJson(hour24 = 18, isWeekend = false)
        assertTrue(gj.contains("FeatureCollection"))
        assertTrue(gj.contains("Monivong Blvd"))
        assertTrue(gj.contains("#DC2626"))
        assertTrue(gj.contains("National Road 67"))
    }
}
