package com.example.travelapp.feature.featuredmap

import com.example.travelapp.domain.model.Place
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject

@Serializable
data class FeaturedSpot(
    val id: Long,
    val name: String,
    val nameKm: String = "",
    val lat: Double,
    val lng: Double,
    val zoom: Double = 16.4,
    val tilt: Double = 54.0,
    val bearing: Double = 0.0,
)

@Serializable
data class FeaturedBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
)

@Serializable
data class FeaturedCameraDefault(
    val lat: Double,
    val lng: Double,
    val zoom: Double,
    val tilt: Double,
    val bearing: Double,
)

@Serializable
data class FeaturedAreaManifest(
    val id: String,
    val name: String,
    val nameKm: String = "",
    val bounds: FeaturedBounds,
    val defaultCenter: FeaturedCameraDefault,
    val spots: List<FeaturedSpot> = emptyList(),
)

@Serializable
data class NamedBuildingEntry(
    val bid: String,
    val n: String,
    val k: String = "building",
    val h: Double = 6.5,
    val fl: Int = 2,
    val hs: String = "est",
    val lat: Double,
    val lng: Double,
)

data class FeaturedAreaGeoData(
    val manifest: FeaturedAreaManifest,
    val mbtilesPath: String,
    val namedBuildings: List<NamedBuildingEntry>,
    val roadRouter: FeaturedRoadRouter,
    val roadSigns: List<RoadSignPoint> = emptyList(),
    val drivingSigns: List<DrivingSignPoint> = emptyList(),
    val trafficLightsGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
    val crosswalksGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
    val treesGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
    val bridgesMeshBytes: ByteArray? = null,
)

enum class FeaturedCameraMode {
    VIEW_3D,
    FIRST_PERSON,
    VIEW_2D,
}

enum class FeaturedMapStyleMode {
    VECTOR,
    SATELLITE_3D,
    SATELLITE,
}

enum class MapGraphicsQuality {
    LOW,
    BALANCED,
    HIGH,
    CUSTOM,
}

enum class MapBridgeHeight(val labelEn: String, val scale: Float) {
    LOW("4m", 0.62f),
    REAL("6m", 1.0f),
    TALL("9m", 1.45f),
}

internal data class FeaturedMapPalette(
    val background: String,
    val skyTopHex: Long,
    val skyHorizonHex: Long,
    val fogMistHex: Long,
    val lightColor: String,
    val lightIntensity: Double,
    val greenFill: String,
    val greenOutline: String,
    val greenCanopyDark: String,
    val greenCanopyLight: String,
    val siteFill: String,
    val siteOutline: String,
    val waterFill: String,
    val waterDeep: String,
    val waterOutline: String,
    val roadMinor: String,
    val roadSecondary: String,
    val roadPrimary: String,
    val roadCasing: String,
    val roadLaneMark: String,
    val buildingShadow: String,
    val hotelBase: String,
    val hotelTowerLow: String,
    val hotelTowerHigh: String,
    val hotelCrown: String,
    val aptBody: String,
    val aptPenthouse: String,
    val shopAwning: String,
    val shopBody: String,
    val shopRoof: String,
    val commercialBody: String,
    val commercialRoof: String,
    val civicBody: String,
    val civicRoof: String,
    val houseLow: String,
    val houseMid: String,
    val houseTall: String,
    val houseRoof: String,
    val templeLow: String,
    val templeHigh: String,
    val buildingOutline2d: String,
    val highlightFill: String,
    val highlightStroke: String,
    val bridgeDeck: String,
    val bridgeRail: String,
    val bridgePillar: String,
    val pinStroke: String,
)

internal object FeaturedArea3DStyle {
    val json = Json { ignoreUnknownKeys = true }

    val lightPalette = FeaturedMapPalette(
        background = "#D8E4DA",
        skyTopHex = 0xFF2E6F9E,
        skyHorizonHex = 0xFFBFDDF0,
        fogMistHex = 0xFFD8E4DA,
        // Warm low-angle late-afternoon sunlight (SW 225 deg, 34 deg elevation) for crisp sunlit vs shaded walls
        lightColor = "#FFF6E8",
        lightIntensity = 0.78,
        // Lush natural botanical park & forest greens
        greenFill = "#62B366",
        greenOutline = "#3D8E44",
        greenCanopyDark = "#2B6E32",
        greenCanopyLight = "#54AA58",
        siteFill = "#DDE3E6",
        siteOutline = "#BFCAD0",
        waterFill = "#4FAFD9",
        waterDeep = "#247EB0",
        waterOutline = "#318AB8",
        // Matte charcoal asphalt vs brushed concrete curbs
        roadMinor = "#B1B9C2",
        roadSecondary = "#525A63",
        roadPrimary = "#353B42",
        roadCasing = "#8B95A0",
        roadLaneMark = "#F8FAFC",
        buildingShadow = "#5B6E82",
        // Architectural materials: reflective glass towers, concrete apartments, plaster + terracotta shophouses, steel commercial
        hotelBase = "#4A667D",
        hotelTowerLow = "#5B819E",
        hotelTowerHigh = "#98BED6",
        hotelCrown = "#E4F1F8",
        aptBody = "#CFD8E1",
        aptPenthouse = "#6E8091",
        shopAwning = "#DE7140",
        shopBody = "#EAEFF2",
        shopRoof = "#B46B4C",
        commercialBody = "#BCC6D1",
        commercialRoof = "#6B7E91",
        civicBody = "#DCE4EA",
        civicRoof = "#4F758D",
        houseLow = "#DCE2E8",
        houseMid = "#E8EEF2",
        houseTall = "#F3F6F9",
        houseRoof = "#9F745E",
        templeLow = "#CC7238",
        templeHigh = "#F2B879",
        buildingOutline2d = "#94A3B8",
        highlightFill = "#2DD4BF",
        highlightStroke = "#0E7490",
        bridgeDeck = "#353B42",
        bridgeRail = "#BCC5CE",
        bridgePillar = "#7C8794",
        pinStroke = "#FFFFFF",
    )

    val darkPalette = FeaturedMapPalette(
        background = "#08101A",
        skyTopHex = 0xFF030811,
        skyHorizonHex = 0xFF12334C,
        fogMistHex = 0xFF08101A,
        lightColor = "#BFD8FF",
        lightIntensity = 0.74,
        greenFill = "#144730",
        greenOutline = "#1E6647",
        greenCanopyDark = "#103B28",
        greenCanopyLight = "#266E4C",
        siteFill = "#18222F",
        siteOutline = "#2C3B4F",
        waterFill = "#0D4A70",
        waterDeep = "#072842",
        waterOutline = "#186796",
        roadMinor = "#29323D",
        roadSecondary = "#1C232C",
        roadPrimary = "#12171E",
        roadCasing = "#3A4554",
        roadLaneMark = "#E2E8F0",
        buildingShadow = "#03070D",
        hotelBase = "#21384F",
        hotelTowerLow = "#2B4D6B",
        hotelTowerHigh = "#5482A8",
        hotelCrown = "#A8C8E3",
        aptBody = "#223449",
        aptPenthouse = "#3A5A78",
        shopAwning = "#FB923C",
        shopBody = "#283546",
        shopRoof = "#8A533C",
        commercialBody = "#1D2C3F",
        commercialRoof = "#334A63",
        civicBody = "#1C3043",
        civicRoof = "#466E8E",
        houseLow = "#152335",
        houseMid = "#1E3048",
        houseTall = "#294160",
        houseRoof = "#5B4A46",
        templeLow = "#B8531E",
        templeHigh = "#FDBA74",
        buildingOutline2d = "#334D6B",
        highlightFill = "#FB923C",
        highlightStroke = "#FED7AA",
        bridgeDeck = "#1F2630",
        bridgeRail = "#6C7987",
        bridgePillar = "#333D4A",
        pinStroke = "#09111C",
    )

    fun palette(isDark: Boolean): FeaturedMapPalette = if (isDark) darkPalette else lightPalette

    fun baseStyleJson(isDark: Boolean): String {
        val p = palette(isDark)
        return """
        {
          "version": 8,
          "name": "TovNa-Featured-MBTiles-Vector",
          "light": {
            "anchor": "map",
            "color": "${p.lightColor}",
            "intensity": ${p.lightIntensity},
            "position": [1.5, 225, 34]
          },
          "sources": {},
          "layers": [
            {
              "id": "bg",
              "type": "background",
              "paint": {
                "background-color": "${p.background}"
              }
            }
          ]
        }
        """.trimIndent()
    }

    fun placesToGeoJson(places: List<Place>, isKhmer: Boolean): String {
        val features = JSONArray()
        for (place in places) {
            val geom = JSONObject()
                .put("type", "Point")
                .put("coordinates", JSONArray().put(place.longitude).put(place.latitude))
            val props = JSONObject()
                .put("id", place.id)
                .put("name", if (isKhmer && !place.nameKm.isNullOrBlank()) place.nameKm else place.name)
                .put("category", place.category.name)
            features.put(
                JSONObject()
                    .put("type", "Feature")
                    .put("geometry", geom)
                    .put("properties", props),
            )
        }
        return JSONObject()
            .put("type", "FeatureCollection")
            .put("features", features)
            .toString()
    }

    const val EMPTY_FEATURE_COLLECTION = """{"type":"FeatureCollection","features":[]}"""
}
