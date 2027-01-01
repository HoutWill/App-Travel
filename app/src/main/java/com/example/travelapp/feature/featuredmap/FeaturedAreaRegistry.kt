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
        AreaInfo(
            areaId = "sihanoukville",
            provinceId = 3L,
            name = "Sihanoukville",
            nameKm = "ព្រះសីហនុ",
            nameZh = "西哈努克",
            south = 10.57,
            west = 103.47,
            north = 10.68,
            east = 103.59,
            fallbackStartLat = 10.6275,
            fallbackStartLng = 103.5221,
        ),
        AreaInfo(
            areaId = "battambang",
            provinceId = 6L,
            name = "Battambang",
            nameKm = "បាត់ដំបង",
            nameZh = "马德望",
            south = 13.04,
            west = 103.14,
            north = 13.16,
            east = 103.26,
            fallbackStartLat = 13.0957,
            fallbackStartLng = 103.2022,
        ),
        AreaInfo(
            areaId = "kampot",
            provinceId = 4L,
            name = "Kampot",
            nameKm = "កំពត",
            nameZh = "贡布",
            south = 10.55,
            west = 104.12,
            north = 10.66,
            east = 104.23,
            fallbackStartLat = 10.6104,
            fallbackStartLng = 104.1814,
        ),
        AreaInfo(
            areaId = "kep",
            provinceId = 5L,
            name = "Kep",
            nameKm = "កែប",
            nameZh = "白马",
            south = 10.44,
            west = 104.26,
            north = 10.53,
            east = 104.36,
            fallbackStartLat = 10.4833,
            fallbackStartLng = 104.3167,
        ),
        AreaInfo(
            areaId = "kampong_speu",
            provinceId = 11L,
            name = "Kampong Speu",
            nameKm = "កំពង់ស្ពឺ",
            nameZh = "磅士卑",
            south = 11.40,
            west = 104.44,
            north = 11.54,
            east = 104.60,
            fallbackStartLat = 11.4533,
            fallbackStartLng = 104.5209,
        ),
        AreaInfo("koh_kong",         12L, "Koh Kong",         "កោះកុង",         "国公",       11.58, 102.94, 11.66, 103.03, 11.62, 102.98),
        AreaInfo("kampong_cham",     13L, "Kampong Cham",     "កំពង់ចាម",       "磅湛",       11.96, 105.42, 12.03, 105.50, 11.995, 105.46),
        AreaInfo("tboung_khmum",     14L, "Tboung Khmum",     "ត្បូងឃ្មុំ",      "特本克蒙",   11.88, 105.61, 11.95, 105.69, 11.915, 105.65),
        AreaInfo("kampong_chhnang",  15L, "Kampong Chhnang",  "កំពង់ឆ្នាំង",     "磅清扬",     12.22, 104.63, 12.29, 104.71, 12.255, 104.67),
        AreaInfo("kampong_thom",     16L, "Kampong Thom",     "កំពង់ធំ",        "磅通",       12.68, 104.85, 12.75, 104.93, 12.715, 104.89),
        AreaInfo("kandal",           17L, "Kandal",           "កណ្តាល",         "干拉",       11.44, 104.91, 11.51, 104.99, 11.475, 104.95),
        AreaInfo("takeo",            18L, "Takeo",            "តាកែវ",          "茶胶",       10.95, 104.74, 11.03, 104.82, 10.99, 104.78),
        AreaInfo("prey_veng",        19L, "Prey Veng",        "ព្រៃវែង",         "波萝勉",     11.45, 105.28, 11.52, 105.36, 11.485, 105.32),
        AreaInfo("svay_rieng",       20L, "Svay Rieng",       "ស្វាយរៀង",        "柴桢",       11.05, 105.76, 11.13, 105.84, 11.09, 105.80),
        AreaInfo("pursat",           21L, "Pursat",           "ពោធិ៍សាត់",       "菩萨",       12.50, 103.88, 12.58, 103.96, 12.54, 103.92),
        AreaInfo("pailin",           22L, "Pailin",           "ប៉ៃលិន",         "拜林",       12.81, 102.57, 12.89, 102.65, 12.85, 102.61),
        AreaInfo("banteay_meanchey", 23L, "Banteay Meanchey", "បន្ទាយមានជ័យ",    "班迭棉吉",   13.55, 102.93, 13.62, 103.02, 13.585, 102.975),
        AreaInfo("oddar_meanchey",   24L, "Oddar Meanchey",   "ឧត្តរមានជ័យ",     "奥多棉吉",   14.14, 103.48, 14.22, 103.56, 14.18, 103.52),
        AreaInfo("preah_vihear",     25L, "Preah Vihear",     "ព្រះវិហារ",       "柏威夏",     13.77, 104.94, 13.85, 105.02, 13.81, 104.98),
        AreaInfo("kratie",           26L, "Kratie",           "ក្រចេះ",          "桔井",       12.45, 105.98, 12.53, 106.06, 12.49, 106.02),
        AreaInfo("stung_treng",      27L, "Stung Treng",      "ស្ទឹងត្រែង",      "上丁",       13.49, 105.93, 13.56, 106.01, 13.525, 105.97),
        AreaInfo("ratanakiri",       28L, "Ratanakiri",       "រតនគិរី",         "拉达那基里", 13.70, 106.95, 13.78, 107.03, 13.74, 106.99),
        AreaInfo("mondulkiri",       29L, "Mondulkiri",       "មណ្ឌលគិរី",       "蒙多基里",   12.42, 107.15, 12.50, 107.23, 12.46, 107.19),
        // Coastal Islands (Gulf of Thailand)
        AreaInfo("koh_rong",         31L, "Koh Rong",         "កោះរ៉ុង",         "高龙岛",     10.65, 103.17, 10.79, 103.33, 10.7080, 103.2680),
        AreaInfo("koh_rong_samloem", 32L, "Koh Rong Samloem", "កោះរ៉ុងសន្លឹម",    "高龙撒冷岛", 10.54, 103.25, 10.65, 103.36, 10.5920, 103.3110),
        AreaInfo("koh_sdach",        33L, "Koh Sdach",        "កោះស្ដេច",        "国公王岛",   10.89, 103.00, 10.96, 103.08, 10.9235, 103.0410),
        AreaInfo("koh_tonsay",       34L, "Koh Tonsay",       "កោះទន្សាយ",       "兔子岛",     10.41, 104.29, 10.46, 104.36, 10.4335, 104.3245),
        AreaInfo("koh_ta_kiev",      35L, "Koh Ta Kiev",      "កោះតាកៀវ",        "高塔基岛",   10.45, 103.54, 10.51, 103.60, 10.4835, 103.5700),
        AreaInfo("koh_thmei",        36L, "Koh Thmei",        "កោះថ្មី",         "新岛",       10.43, 103.65, 10.51, 103.72, 10.4680, 103.6880),
        AreaInfo("koh_kong_island",  37L, "Koh Kong Island",  "កោះកុងក្រៅ",      "外高公岛",   11.20, 102.97, 11.45, 103.07, 11.3250, 103.0150),
    )

    fun getArea(areaId: String): AreaInfo? = areas.firstOrNull { it.areaId == areaId }

    fun areaFor(lat: Double, lng: Double): String? {
        return areas.firstOrNull { lat in it.south..it.north && lng in it.west..it.east }?.areaId
    }

    fun supports3D(lat: Double, lng: Double): Boolean = areaFor(lat, lng) != null
}
