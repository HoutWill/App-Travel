package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Test

class DevicePerformanceDetectorTest {

    @Test
    fun classify_selectsExpectedTierFromHardwareAndBatterySignals() {
        assertEquals(
            MapGraphicsQuality.LOW,
            DevicePerformanceDetector.classify(totalRamGb = 3.0f, cpuCores = 8, isLowRam = false, isBatterySaver = false, isThermalThrottled = false),
        )
        assertEquals(
            MapGraphicsQuality.LOW,
            DevicePerformanceDetector.classify(totalRamGb = 8.0f, cpuCores = 8, isLowRam = false, isBatterySaver = true, isThermalThrottled = false),
        )
        assertEquals(
            MapGraphicsQuality.BALANCED,
            DevicePerformanceDetector.classify(totalRamGb = 4.5f, cpuCores = 8, isLowRam = false, isBatterySaver = false, isThermalThrottled = false),
        )
        assertEquals(
            MapGraphicsQuality.BALANCED,
            DevicePerformanceDetector.classify(totalRamGb = 8.0f, cpuCores = 8, isLowRam = false, isBatterySaver = false, isThermalThrottled = true),
        )
        assertEquals(
            MapGraphicsQuality.HIGH,
            DevicePerformanceDetector.classify(totalRamGb = 8.0f, cpuCores = 8, isLowRam = false, isBatterySaver = false, isThermalThrottled = false),
        )
    }
}
