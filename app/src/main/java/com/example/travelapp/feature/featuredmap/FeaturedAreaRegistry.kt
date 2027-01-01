package com.example.travelapp.feature.featuredmap

/**
 * Lightweight registry of bundled offline 3D featured areas so any screen
 * (e.g. PlaceDetailScreen, MapScreen) can show "See in 3D" without loading GeoJSON.
 */
object FeaturedAreaRegistry {
    data class AreaInfo(
        val areaId: String,
        val provinceId: Long,
        val name: String,
        val nameKm: String,
        val nameZh: String,
        val south: Double,
        val west: Double,
        val north: Double,
        val east: Double,
        val fallbackStartLat: Double,
        val fallbackStartLng: Double,
    )

    val areas: List<AreaInfo> = listOf(
        AreaInfo(
            areaId = "siem_reap",
            provinceId = 1L,
            name = "Siem Reap",
            nameKm = "សៀមរាប",
            nameZh = "暹粒",
            south = 13.305,
            west = 103.780,
            north = 13.465,
            east = 103.940,
            fallbackStartLat = 13.3547,
            fallbackStartLng = 103.8548,
        ),
        AreaInfo(
            areaId = "phnom_penh",
            provinceId = 2L,
            name = "Phnom Penh",
            nameKm = "ភ្នំពេញ",
            nameZh = "金边",
            south = 11.4227,
            west = 104.7127,
            north = 11.7261,
            east = 105.0409,
            fallbackStartLat = 11.5637,
            fallbackStartLng = 104.9313,
        ),
    )

    fun getArea(areaId: String): AreaInfo? = areas.firstOrNull { it.areaId == areaId }

    fun areaFor(lat: Double, lng: Double): String? {
        areas.firstOrNull { lat in it.south..it.north && lng in it.west..it.east }?.let { return it.areaId }
        // Phnom Kulen 3D terrain mesh sits just NE of Siem Reap city tiles (hosted inside siem_reap).
        if (lat in 13.46..13.68 && lng in 103.94..104.25) return "siem_reap"
        return null
    }

    fun supports3D(lat: Double, lng: Double): Boolean = areaFor(lat, lng) != null
}
