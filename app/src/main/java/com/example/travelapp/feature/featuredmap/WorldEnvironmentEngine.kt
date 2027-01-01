package com.example.travelapp.feature.featuredmap

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

enum class MapTimeOfDay(val labelEn: String, val labelKm: String, val labelZh: String) {
    AUTO("Auto", "ស្វ័យប្រវត្តិ", "自动"),
    DAY("Day", "ថ្ងៃ", "白天"),
    SUNSET("Sunset", "ថ្ងៃលិច", "日落"),
    NIGHT("Night", "យប់", "夜晚"),
}

enum class MapWeatherMode(val labelEn: String, val labelKm: String, val labelZh: String) {
    AUTO("Auto", "ស្វ័យប្រវត្តិ", "自动"),
    CLEAR("Clear", "ស្រឡះ", "晴朗"),
    CLOUDY("Cloudy", "មានពពក", "多云"),
    RAIN("Rain", "ភ្លៀង", "降雨"),
}

enum class EffectiveLighting { DAY, SUNSET, NIGHT }
enum class EffectiveWeather { CLEAR, CLOUDY, RAIN }

data class StreetLampPoint(
    val lat: Double,
    val lng: Double,
    val tier: Int,
)

data class CurbTrafficSignal(
    val lat: Double,
    val lng: Double,
    val headLat: Double,
    val headLng: Double,
    val armLat: Double,
    val armLng: Double,
    val armLenM: Double,
    val armAngleDeg: Float,
)

data class WorldEnvironmentData(
    val streetLamps: List<StreetLampPoint> = emptyList(),
    val trafficSignals: List<CurbTrafficSignal> = emptyList(),
    val streetLampsGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
    val cityDetailsGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
)

internal object WorldEnvironmentEngine {

    fun currentCambodiaHour(): Float {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        return cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
    }

    fun resolveLighting(mode: MapTimeOfDay, hour24: Float = currentCambodiaHour()): EffectiveLighting =
        when (mode) {
            MapTimeOfDay.DAY -> EffectiveLighting.DAY
            MapTimeOfDay.SUNSET -> EffectiveLighting.SUNSET
            MapTimeOfDay.NIGHT -> EffectiveLighting.NIGHT
            MapTimeOfDay.AUTO -> when {
                hour24 in 6.5f..16.9f -> EffectiveLighting.DAY
                hour24 in 16.9f..18.75f || hour24 in 5.25f..6.5f -> EffectiveLighting.SUNSET
                else -> EffectiveLighting.NIGHT
            }
        }

    fun resolveWeather(mode: MapWeatherMode, liveWeather: EffectiveWeather?): EffectiveWeather =
        when (mode) {
            MapWeatherMode.CLEAR -> EffectiveWeather.CLEAR
            MapWeatherMode.CLOUDY -> EffectiveWeather.CLOUDY
            MapWeatherMode.RAIN -> EffectiveWeather.RAIN
            MapWeatherMode.AUTO -> liveWeather ?: EffectiveWeather.CLEAR
        }

    /** Optional online live weather check via free keyless Open-Meteo API (returns null if offline). */
    fun fetchLiveWeather(lat: Double, lng: Double): EffectiveWeather? = runCatching {
        val urlStr = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=weather_code,cloud_cover",
            lat,
            lng,
        )
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3_500
            readTimeout = 3_500
            requestMethod = "GET"
            setRequestProperty("User-Agent", "TovNa/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val current = Json.parseToJsonElement(body).jsonObject["current"]?.jsonObject ?: return@runCatching null
            val code = current["weather_code"]?.jsonPrimitive?.intOrNull ?: 0
            val cloud = current["cloud_cover"]?.jsonPrimitive?.intOrNull ?: 0
            when {
                code >= 51 -> EffectiveWeather.RAIN
                code in 2..48 || cloud >= 55 -> EffectiveWeather.CLOUDY
                else -> EffectiveWeather.CLEAR
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    fun parseWorldEnv(rawJson: String, detailsGeoJson: String): WorldEnvironmentData {
        val root = runCatching { Json.parseToJsonElement(rawJson).jsonObject }.getOrNull()
            ?: return WorldEnvironmentData(cityDetailsGeoJson = detailsGeoJson)

        val lampsArr = root["streetLamps"]?.jsonArray
        val lamps = ArrayList<StreetLampPoint>(lampsArr?.size ?: 0)
        if (lampsArr != null) {
            for (el in lampsArr) {
                val row = el.jsonArray
                if (row.size < 3) continue
                val lat = row[0].jsonPrimitive.doubleOrNull ?: continue
                val lng = row[1].jsonPrimitive.doubleOrNull ?: continue
                val tier = row[2].jsonPrimitive.intOrNull ?: 1
                lamps.add(StreetLampPoint(lat, lng, tier))
            }
        }

        val sigArr = root["trafficSignals"]?.jsonArray
        val signals = ArrayList<CurbTrafficSignal>(sigArr?.size ?: 0)
        if (sigArr != null) {
            for (el in sigArr) {
                val obj = el.jsonObject
                signals.add(
                    CurbTrafficSignal(
                        lat = obj["lat"]?.jsonPrimitive?.doubleOrNull ?: continue,
                        lng = obj["lng"]?.jsonPrimitive?.doubleOrNull ?: continue,
                        headLat = obj["hlat"]?.jsonPrimitive?.doubleOrNull ?: continue,
                        headLng = obj["hlng"]?.jsonPrimitive?.doubleOrNull ?: continue,
                        armLat = obj["alat"]?.jsonPrimitive?.doubleOrNull ?: continue,
                        armLng = obj["alng"]?.jsonPrimitive?.doubleOrNull ?: continue,
                        armLenM = obj["alen"]?.jsonPrimitive?.doubleOrNull ?: 3.5,
                        armAngleDeg = (obj["aang"]?.jsonPrimitive?.doubleOrNull ?: 0.0).toFloat(),
                    ),
                )
            }
        }

        return WorldEnvironmentData(
            streetLamps = lamps,
            trafficSignals = signals,
            streetLampsGeoJson = buildStreetLampsGeoJson(lamps),
            cityDetailsGeoJson = detailsGeoJson,
        )
    }

    fun buildStreetLampsGeoJson(lamps: List<StreetLampPoint>): String {
        if (lamps.isEmpty()) return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
        val sb = StringBuilder(lamps.size * 92 + 64)
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
        lamps.forEachIndexed { idx, l ->
            if (idx > 0) sb.append(',')
            sb.append(
                String.format(
                    Locale.US,
                    "{\"type\":\"Feature\",\"properties\":{\"t\":%d},\"geometry\":{\"type\":\"Point\",\"coordinates\":[%.5f,%.5f]}}",
                    l.tier, l.lng, l.lat,
                ),
            )
        }
        sb.append("]}")
        return sb.toString()
    }

    /** Real curb-side vertical pole + cantilevered arm + 3-color LED housing hovering cleanly over the lane! */
    fun buildCurbTrafficSignalsGeoJson(signals: List<CurbTrafficSignal>, phase: Int): String {
        if (signals.isEmpty()) return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
        val sb = StringBuilder(signals.size * 760 + 64)
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
        var first = true
        fun emitPoly(ring: String, color: String, mh: Double, h: Double) {
            if (!first) sb.append(',')
            first = false
            sb.append("{\"type\":\"Feature\",\"properties\":{\"c\":\"").append(color)
                .append("\",\"mh\":").append(mh).append(",\"h\":").append(h)
                .append("},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[").append(ring).append("]]}}")
        }
        fun rect(cx: Double, cy: Double, angRad: Double, halfLenM: Double, halfWidM: Double): String {
            val cosLat = cos(Math.toRadians(cy)).coerceAtLeast(0.1)
            val ux = cos(angRad); val uy = sin(angRad)
            val vx = -uy; val vy = ux
            val pts = arrayOf(
                -halfLenM to -halfWidM,
                halfLenM to -halfWidM,
                halfLenM to halfWidM,
                -halfLenM to halfWidM,
                -halfLenM to -halfWidM,
            )
            return pts.joinToString(",") { (fl, fw) ->
                val lng = cx + (ux * fl + vx * fw) / (111_320.0 * cosLat)
                val lat = cy + (uy * fl + vy * fw) / 110_540.0
                String.format(Locale.US, "[%.6f,%.6f]", lng, lat)
            }
        }
        val activeIdx = phase.mod(3)
        for ((idx, s) in signals.withIndex()) {
            val ang = Math.toRadians(s.armAngleDeg.toDouble())
            // Sidewalk corner slim steel mast
            emitPoly(rect(s.lng, s.lat, ang, 0.16, 0.16), "#334155", 0.0, 6.2)
            // Cantilevered horizontal arm extending over the lane
            emitPoly(rect(s.armLng, s.armLat, ang, (s.armLenM * 0.5).coerceAtLeast(1.2), 0.13), "#475569", 5.65, 5.95)
            // Dark visor housing over the lane
            emitPoly(rect(s.headLng, s.headLat, ang, 0.44, 0.28), "#0F172A", 5.05, 6.55)
            // Offset active phase per intersection so the city doesn't blink in robotic unison
            val lit = (activeIdx + (idx % 3)) % 3
            val redCol = if (lit == 0) "#FF3B30" else "#4C1D1D"
            val ambCol = if (lit == 1) "#FBBF24" else "#4D3B14"
            val grnCol = if (lit == 2) "#22C55E" else "#163F26"
            emitPoly(rect(s.headLng, s.headLat, ang, 0.30, 0.34), redCol, 6.08, 6.42)
            emitPoly(rect(s.headLng, s.headLat, ang, 0.30, 0.34), ambCol, 5.64, 5.96)
            emitPoly(rect(s.headLng, s.headLat, ang, 0.30, 0.34), grnCol, 5.18, 5.52)
        }
        sb.append("]}")
        return sb.toString()
    }
}
