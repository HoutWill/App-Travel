package com.example.travelapp.feature.featuredmap

import com.example.travelapp.BuildConfig
import java.util.Calendar

enum class TrafficCongestion(val colorHex: String) {
    FREE("#16A34A"),
    MODERATE("#F59E0B"),
    HEAVY("#DC2626"),
}

data class TrafficCorridor(
    val name: String,
    val peakHeavy: Boolean,
    val coords: List<Pair<Double, Double>>, // (lat, lng)
)

/**
 * Traffic layer provider for Tov Na Map.
 * - When TOMTOM_API_KEY is configured in local.properties, uses live TomTom Traffic Flow PNG tiles
 *   across all of Cambodia (true real-time red/yellow/green congestion).
 * - Otherwise shows an honest time-of-day estimated traffic overlay on major Phnom Penh and
 *   Siem Reap corridors (clearly labeled "Estimated traffic" in the UI).
 */
object TrafficLayerHelper {
    val hasLiveTrafficKey: Boolean
        get() = BuildConfig.TOMTOM_API_KEY.trim().isNotEmpty()

    fun liveTomTomTileUrl(): String? {
        val key = BuildConfig.TOMTOM_API_KEY.trim()
        if (key.isEmpty()) return null
        return "https://api.tomtom.com/traffic/map/4/tile/flow/relative0/{z}/{x}/{y}.png?key=$key"
    }

    fun congestionForTime(hour24: Int, isWeekend: Boolean, peakHeavy: Boolean): TrafficCongestion {
        val morningPeak = hour24 in 7..9
        val eveningPeak = hour24 in 16..19
        val middayBusy = hour24 in 11..13
        return when {
            !isWeekend && (morningPeak || eveningPeak) && peakHeavy -> TrafficCongestion.HEAVY
            !isWeekend && (morningPeak || eveningPeak) -> TrafficCongestion.MODERATE
            isWeekend && hour24 in 17..20 && peakHeavy -> TrafficCongestion.MODERATE
            middayBusy && peakHeavy -> TrafficCongestion.MODERATE
            else -> TrafficCongestion.FREE
        }
    }

    fun currentStatusLabel(hour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
        if (hasLiveTrafficKey) return "Live traffic"
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val isWeekend = day == Calendar.SATURDAY || day == Calendar.SUNDAY
        return when {
            !isWeekend && (hour24 in 7..9 || hour24 in 16..19) -> "Peak rush hour (est.)"
            hour24 in 11..13 -> "Moderate midday (est.)"
            else -> "Light traffic (est.)"
        }
    }

    private val majorCorridors: List<TrafficCorridor> = listOf(
        // Phnom Penh — real key corridors
        TrafficCorridor("Monivong Blvd", true, listOf(11.5865 to 104.9182, 11.5680 to 104.9209, 11.5522 to 104.9219, 11.5315 to 104.9242)),
        TrafficCorridor("Norodom Blvd", true, listOf(11.5760 to 104.9225, 11.5564 to 104.9282, 11.5390 to 104.9302, 11.5290 to 104.9310)),
        TrafficCorridor("Russian Blvd", true, listOf(11.5745 to 104.9165, 11.5695 to 104.8905, 11.5595 to 104.8645, 11.5475 to 104.8440)),
        TrafficCorridor("Mao Tse Toung Blvd", true, listOf(11.5540 to 104.8980, 11.5498 to 104.9125, 11.5442 to 104.9280)),
        TrafficCorridor("Veng Sreng Blvd", true, listOf(11.5345 to 104.8905, 11.5285 to 104.8680, 11.5225 to 104.8455)),
        TrafficCorridor("Hun Sen Blvd", false, listOf(11.5190 to 104.9255, 11.4945 to 104.9248, 11.4660 to 104.9235)),
        TrafficCorridor("Chroy Changvar Bridge", true, listOf(11.5845 to 104.9215, 11.5845 to 104.9330)),
        TrafficCorridor("Monivong Bridge", true, listOf(11.5298 to 104.9308, 11.5260 to 104.9395)),
        TrafficCorridor("Sisowath Quay", false, listOf(11.5810 to 104.9265, 11.5690 to 104.9310, 11.5570 to 104.9348)),
        TrafficCorridor("National Road 1", false, listOf(11.5260 to 104.9395, 11.5195 to 104.9620, 11.5130 to 104.9890)),
        // Siem Reap — real key corridors
        TrafficCorridor("National Road 6 (Siem Reap)", true, listOf(13.3680 to 103.8160, 13.3635 to 103.8565, 13.3610 to 103.8920)),
        TrafficCorridor("Sivutha Blvd", true, listOf(13.3640 to 103.8555, 13.3548 to 103.8548)),
        TrafficCorridor("Charles de Gaulle (Angkor Way)", false, listOf(13.3635 to 103.8605, 13.3880 to 103.8635, 13.4090 to 103.8655)),
        TrafficCorridor("National Road 67 (to Kulen)", false, listOf(13.3650 to 103.8920, 13.4350 to 103.9300, 13.5200 to 103.9800, 13.5680 to 104.0600)),
    )

    fun buildEstimatedTrafficGeoJson(
        hour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        isWeekend: Boolean = Calendar.getInstance().get(Calendar.DAY_OF_WEEK).let {
            it == Calendar.SATURDAY || it == Calendar.SUNDAY
        },
    ): String {
        val sb = StringBuilder(majorCorridors.size * 180 + 64)
        sb.append("""{"type":"FeatureCollection","features":[""")
        majorCorridors.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            val level = congestionForTime(hour24, isWeekend, c.peakHeavy)
            sb.append("""{"type":"Feature","properties":{"n":"""").append(c.name)
                .append("""","col":"""").append(level.colorHex)
                .append(""""},"geometry":{"type":"LineString","coordinates":[""")
            c.coords.forEachIndexed { pIdx, (lat, lng) ->
                if (pIdx > 0) sb.append(',')
                sb.append('[').append(lng).append(',').append(lat).append(']')
            }
            sb.append("]}}")
        }
        sb.append("]}")
        return sb.toString()
    }
}
