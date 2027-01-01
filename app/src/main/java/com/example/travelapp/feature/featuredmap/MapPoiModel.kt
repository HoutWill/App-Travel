package com.example.travelapp.feature.featuredmap

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class MapPoiCategory(
    val key: String,
    val labelEn: String,
    val labelKm: String,
    val labelZh: String,
    val colorHex: String,
    val composeColor: Color,
) {
    FOOD("food", "Food", "អាហារ", "美食", "#EA580C", Color(0xFFEA580C)),
    CAFE("cafe", "Coffee", "កាហ្វេ", "咖啡", "#92400E", Color(0xFF92400E)),
    HOTEL("hotel", "Hotels", "សណ្ឋាគារ", "酒店", "#7C3AED", Color(0xFF7C3AED)),
    GAS("gas", "Gas", "សាំង", "加油站", "#DC2626", Color(0xFFDC2626)),
    ATM("atm", "ATM", "ATM", "ATM", "#0E7490", Color(0xFF0E7490)),
    PHARMACY("pharmacy", "Pharmacy", "ឱសថស្ថាន", "药店", "#059669", Color(0xFF059669)),
    HOSPITAL("hospital", "Hospital", "មន្ទីរពេទ្យ", "医院", "#E11D48", Color(0xFFE11D48)),
    MARKET("market", "Market", "ផ្សារ", "市场", "#D97706", Color(0xFFD97706)),
    TEMPLE("temple", "Temples", "វត្ត", "寺庙", "#B45309", Color(0xFFB45309)),
    ATTRACTION("attraction", "Sights", "កម្សាន្ត", "景点", "#0284C7", Color(0xFF0284C7)),
    TRANSIT("transit", "Transit", "ស្ថានីយ", "交通", "#4F46E5", Color(0xFF4F46E5)),
    POLICE("police", "Police", "ប៉ូលីស", "警察局", "#1D4ED8", Color(0xFF1D4ED8));

    companion object {
        fun fromKey(key: String): MapPoiCategory? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
data class MapPoiEntry(
    val id: String,
    val n: String,
    val c: String,
    val lat: Double,
    val lng: Double,
    val nk: String? = null,
    val oh: String? = null,
    val ph: String? = null,
) {
    val category: MapPoiCategory?
        get() = MapPoiCategory.fromKey(c)
}

data class CambodiaProvinceEntry(
    val id: String,
    val nameEn: String,
    val nameKm: String,
    val nameZh: String,
    val capitalEn: String,
    val regionEn: String,
    val lat: Double,
    val lng: Double,
    val defaultZoom: Double,
    val builtIn3dAreaId: String? = null,
)

object CambodiaProvincesRegistry {
    /** All 25 provinces & municipalities of Cambodia (real capital coordinates). */
    val all: List<CambodiaProvinceEntry> = listOf(
        CambodiaProvinceEntry("phnom_penh", "Phnom Penh", "ភ្នំពេញ", "金边", "Phnom Penh", "Capital", 11.5564, 104.9282, 12.2, "phnom_penh"),
        CambodiaProvinceEntry("siem_reap", "Siem Reap", "សៀមរាប", "暹粒", "Siem Reap", "Tonle Sap", 13.3633, 103.8564, 12.2, "siem_reap"),
        CambodiaProvinceEntry("sihanoukville", "Preah Sihanouk", "ព្រះសីហនុ", "西哈努克", "Sihanoukville", "Coast", 10.6275, 103.5221, 11.0, "sihanoukville"),
        CambodiaProvinceEntry("battambang", "Battambang", "បាត់ដំបង", "马德望", "Battambang", "Tonle Sap", 13.0957, 103.2022, 10.8, "battambang"),
        CambodiaProvinceEntry("kampot", "Kampot", "កំពត", "贡布", "Kampot", "Coast", 10.6104, 104.1814, 10.8, "kampot"),
        CambodiaProvinceEntry("kep", "Kep", "កែប", "白马", "Kep", "Coast", 10.4833, 104.3167, 12.0, "kep"),
        CambodiaProvinceEntry("koh_kong", "Koh Kong", "កោះកុង", "国公", "Khemarak Phoumin", "Coast", 11.6153, 102.9838, 11.4, "koh_kong"),
        CambodiaProvinceEntry("kampong_cham", "Kampong Cham", "កំពង់ចាម", "磅湛", "Kampong Cham", "Mekong", 11.9934, 105.4635, 11.4, "kampong_cham"),
        CambodiaProvinceEntry("tboung_khmum", "Tboung Khmum", "ត្បូងឃ្មុំ", "特本克蒙", "Suong", "Mekong", 11.9125, 105.6540, 11.4, "tboung_khmum"),
        CambodiaProvinceEntry("kampong_chhnang", "Kampong Chhnang", "កំពង់ឆ្នាំង", "磅清扬", "Kampong Chhnang", "Tonle Sap", 12.2500, 104.6667, 11.4, "kampong_chhnang"),
        CambodiaProvinceEntry("kampong_speu", "Kampong Speu", "កំពង់ស្ពឺ", "磅士卑", "Chbar Mon", "Central", 11.4533, 104.5209, 11.2, "kampong_speu"),
        CambodiaProvinceEntry("kampong_thom", "Kampong Thom", "កំពង់ធំ", "磅通", "Steung Saen", "Tonle Sap", 12.7111, 104.8887, 11.4, "kampong_thom"),
        CambodiaProvinceEntry("kandal", "Kandal", "កណ្តាល", "干拉", "Ta Khmau", "Central", 11.4833, 104.9500, 11.6, "kandal"),
        CambodiaProvinceEntry("takeo", "Takeo", "តាកែវ", "茶胶", "Doun Kaev", "South", 10.9908, 104.7850, 11.4, "takeo"),
        CambodiaProvinceEntry("prey_veng", "Prey Veng", "ព្រៃវែង", "波萝勉", "Prey Veng", "Mekong", 11.4868, 105.3253, 11.4, "prey_veng"),
        CambodiaProvinceEntry("svay_rieng", "Svay Rieng", "ស្វាយរៀង", "柴桢", "Svay Rieng", "Mekong", 11.0879, 105.7993, 11.4, "svay_rieng"),
        CambodiaProvinceEntry("pursat", "Pursat", "ពោធិ៍សាត់", "菩萨", "Pursat", "Tonle Sap", 12.5388, 103.9192, 11.4, "pursat"),
        CambodiaProvinceEntry("pailin", "Pailin", "ប៉ៃលិន", "拜林", "Pailin", "West", 12.8489, 102.6093, 11.6, "pailin"),
        CambodiaProvinceEntry("banteay_meanchey", "Banteay Meanchey", "បន្ទាយមានជ័យ", "班迭棉吉", "Serei Saophoan", "Northwest", 13.5859, 102.9737, 11.4, "banteay_meanchey"),
        CambodiaProvinceEntry("oddar_meanchey", "Oddar Meanchey", "ឧត្តរមានជ័យ", "奥多棉吉", "Samraong", "Northwest", 14.1818, 103.5176, 11.4, "oddar_meanchey"),
        CambodiaProvinceEntry("preah_vihear", "Preah Vihear", "ព្រះវិហារ", "柏威夏", "Tbeng Meanchey", "North", 13.8073, 104.9805, 11.4, "preah_vihear"),
        CambodiaProvinceEntry("kratie", "Kratie", "ក្រចេះ", "桔井", "Kratie", "Northeast", 12.4881, 106.0188, 11.4, "kratie"),
        CambodiaProvinceEntry("stung_treng", "Stung Treng", "ស្ទឹងត្រែង", "上丁", "Stung Treng", "Northeast", 13.5259, 105.9683, 11.4, "stung_treng"),
        CambodiaProvinceEntry("ratanakiri", "Ratanakiri", "រតនគិរី", "拉达那基里", "Banlung", "Northeast", 13.7394, 106.9873, 11.4, "ratanakiri"),
        CambodiaProvinceEntry("mondulkiri", "Mondulkiri", "មណ្ឌលគិរី", "蒙多基里", "Sen Monorom", "Northeast", 12.4558, 107.1881, 11.4, "mondulkiri"),
    )

    fun byId(id: String): CambodiaProvinceEntry? = all.firstOrNull { it.id == id }

    fun provincesGeoJson(): String {
        val sb = StringBuilder(4096)
        sb.append("""{"type":"FeatureCollection","features":[""")
        all.forEachIndexed { idx, p ->
            if (idx > 0) sb.append(',')
            sb.append("""{"type":"Feature","geometry":{"type":"Point","coordinates":[""")
                .append(p.lng).append(',').append(p.lat)
                .append("""]},"properties":{"id":"""").append(p.id)
                .append("""","n":"""").append(escapeJson(p.nameEn))
                .append("""","nk":"""").append(escapeJson(p.nameKm))
                .append("""","b3d":""").append(p.builtIn3dAreaId != null)
                .append("""}}""")
        }
        sb.append("]}")
        return sb.toString()
    }

    private fun escapeJson(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"")
}

data class CambodiaIslandEntry(
    val id: String,
    val nameEn: String,
    val nameKm: String,
    val nameZh: String,
    val provinceEn: String,
    val lat: Double,
    val lng: Double,
    val defaultZoom: Double,
)

object CambodiaIslandsRegistry {
    /** Cambodia's 7 main coastal islands in the Gulf of Thailand. */
    val all: List<CambodiaIslandEntry> = listOf(
        CambodiaIslandEntry("koh_rong", "Koh Rong", "កោះរ៉ុង", "高龙岛", "Preah Sihanouk", 10.7080, 103.2680, 12.6),
        CambodiaIslandEntry("koh_rong_samloem", "Koh Rong Samloem", "កោះរ៉ុងសន្លឹម", "高龙撒冷岛", "Preah Sihanouk", 10.5920, 103.3110, 12.9),
        CambodiaIslandEntry("koh_sdach", "Koh Sdach", "កោះស្ដេច", "国公王岛", "Koh Kong", 10.9235, 103.0410, 13.4),
        CambodiaIslandEntry("koh_tonsay", "Koh Tonsay", "កោះទន្សាយ", "兔子岛", "Kep", 10.4335, 104.3245, 13.8),
        CambodiaIslandEntry("koh_ta_kiev", "Koh Ta Kiev", "កោះតាកៀវ", "高塔基岛", "Preah Sihanouk", 10.4835, 103.5700, 13.4),
        CambodiaIslandEntry("koh_thmei", "Koh Thmei", "កោះថ្មី", "新岛", "Preah Sihanouk", 10.4680, 103.6880, 13.2),
        CambodiaIslandEntry("koh_kong_island", "Koh Kong Island", "កោះកុងក្រៅ", "外高公岛", "Koh Kong", 11.3250, 103.0150, 11.8),
    )

    fun byId(id: String): CambodiaIslandEntry? = all.firstOrNull { it.id == id }
}

internal object MapPoiHelper {
    private const val MAX_RECENT = 10
    private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parsePoisJson(raw: String): List<MapPoiEntry> {
        if (raw.isBlank() || raw.trim() == "[]") return emptyList()
        return runCatching {
            lenientJson.decodeFromString<List<MapPoiEntry>>(raw)
                .filter { it.n.isNotBlank() && it.lat in -85.0..85.0 && it.lng in -180.0..180.0 }
        }.getOrDefault(emptyList())
    }

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        return r * 2 * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
    }

    fun formatDistance(meters: Double): String =
        if (meters < 1000.0) "${meters.toInt().coerceAtLeast(10)} m"
        else String.format(java.util.Locale.US, "%.1f km", meters / 1000.0)

    fun filterPois(
        pois: List<MapPoiEntry>,
        category: MapPoiCategory?,
        query: String,
        refLat: Double,
        refLng: Double,
        limit: Int = 250,
    ): List<Pair<MapPoiEntry, Double>> {
        val q = query.trim().lowercase()
        val out = ArrayList<Pair<MapPoiEntry, Double>>()
        for (poi in pois) {
            if (category != null && poi.c != category.key) continue
            if (q.isNotEmpty()) {
                val match = poi.n.lowercase().contains(q) ||
                    (poi.nk?.contains(q, ignoreCase = true) == true) ||
                    poi.c.contains(q)
                if (!match) continue
            }
            out.add(poi to distanceMeters(refLat, refLng, poi.lat, poi.lng))
        }
        out.sortBy { it.second }
        return if (out.size > limit) out.subList(0, limit) else out
    }

    fun buildPoisGeoJson(pois: List<MapPoiEntry>): String {
        if (pois.isEmpty()) return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
        val sb = StringBuilder(pois.size * 110 + 48)
        sb.append("""{"type":"FeatureCollection","features":[""")
        pois.forEachIndexed { idx, poi ->
            if (idx > 0) sb.append(',')
            val color = poi.category?.colorHex ?: "#0E7490"
            sb.append("""{"type":"Feature","geometry":{"type":"Point","coordinates":[""")
                .append(poi.lng).append(',').append(poi.lat)
                .append("""]},"properties":{"id":"""").append(escape(poi.id))
                .append("""","n":"""").append(escape(poi.n))
                .append("""","c":"""").append(escape(poi.c))
                .append("""","col":"""").append(escape(color))
                .append("""}}""")
        }
        sb.append("]}")
        return sb.toString()
    }

    fun addRecentSearch(existing: List<String>, rawQuery: String): List<String> {
        val q = rawQuery.trim()
        if (q.length < 2) return existing
        return (listOf(q) + existing.filterNot { it.equals(q, ignoreCase = true) }).take(MAX_RECENT)
    }

    private fun escape(s: String): String =
        buildString(s.length) {
            for (ch in s) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n', '\r', '\t' -> append(' ')
                    else -> if (ch.code >= 0x20) append(ch)
                }
            }
        }
}
