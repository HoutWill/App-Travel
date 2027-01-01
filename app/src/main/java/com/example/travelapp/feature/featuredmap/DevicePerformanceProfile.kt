package com.example.travelapp.feature.featuredmap

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

data class DevicePerformanceProfile(
    val recommendedQuality: MapGraphicsQuality,
    val totalRamGb: Float,
    val cpuCores: Int,
    val isLowRam: Boolean,
    val isBatterySaver: Boolean,
    val isThermalThrottled: Boolean,
    val idleGpsIntervalMs: Long,
    val idleGpsMinMeters: Float,
    val navGpsIntervalMs: Long,
    val navGpsMinMeters: Float,
)

/**
 * Picks an optimal graphics & GPS battery preset from real device hardware signals
 * (RAM, CPU cores, Android low-RAM flag, Battery Saver, and API 29+ thermal status).
 */
internal object DevicePerformanceDetector {

    fun detect(context: Context): DevicePerformanceProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamGb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024f * 1024f * 1024f) else 4f
        val isLowRam = am?.isLowRamDevice == true
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val isBatterySaver = pm?.isPowerSaveMode == true
        val isThermalThrottled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE) >= PowerManager.THERMAL_STATUS_MODERATE
        } else {
            false
        }

        val recommended = classify(
            totalRamGb = totalRamGb,
            cpuCores = cpuCores,
            isLowRam = isLowRam,
            isBatterySaver = isBatterySaver,
            isThermalThrottled = isThermalThrottled,
        )

        val idleMs: Long
        val idleM: Float
        val navMs: Long
        val navM: Float
        when (recommended) {
            MapGraphicsQuality.LOW -> {
                idleMs = 8_000L; idleM = 20f; navMs = 1_500L; navM = 3f
            }
            MapGraphicsQuality.BALANCED -> {
                idleMs = 5_000L; idleM = 12f; navMs = 1_200L; navM = 2f
            }
            else -> {
                idleMs = 4_000L; idleM = 10f; navMs = 1_000L; navM = 2f
            }
        }

        return DevicePerformanceProfile(
            recommendedQuality = recommended,
            totalRamGb = totalRamGb,
            cpuCores = cpuCores,
            isLowRam = isLowRam,
            isBatterySaver = isBatterySaver,
            isThermalThrottled = isThermalThrottled,
            idleGpsIntervalMs = idleMs,
            idleGpsMinMeters = idleM,
            navGpsIntervalMs = navMs,
            navGpsMinMeters = navM,
        )
    }

    internal fun classify(
        totalRamGb: Float,
        cpuCores: Int,
        isLowRam: Boolean,
        isBatterySaver: Boolean,
        isThermalThrottled: Boolean,
    ): MapGraphicsQuality = when {
        isLowRam || isBatterySaver || totalRamGb < 3.6f || cpuCores <= 4 -> MapGraphicsQuality.LOW
        isThermalThrottled || totalRamGb < 5.6f || cpuCores < 8 -> MapGraphicsQuality.BALANCED
        else -> MapGraphicsQuality.HIGH
    }
}
