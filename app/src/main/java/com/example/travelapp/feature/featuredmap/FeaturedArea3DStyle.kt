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
    val worldEnv: WorldEnvironmentData = WorldEnvironmentData(),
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
    val lightPosition: Triple<Double, Int, Int>,
    val greenFill: String,
    val greenOutline: String,
    val greenCanopyDark: String,
    val greenCanopyLight: String,
    val parkFill: String,
    val parkOutline: String,
    val cropFill: String,
    val forestFill: String,
    val pitchFill: String,
    val clayPitchFill: String,
    val sandFill: String,
    val sandOutline: String,
    val dirtFill: String,
    val siteFill: String,
    val siteOutline: String,
    val waterShallow: String,
    val waterFill: String,
    val waterDeep: String,
    val waterOutline: String,
    val waterBankShadow: String,
    val waterFlowHex: String,
    val roadMinor: String,
    val roadSecondary: String,
    val roadPrimary: String,
    val roadCasing: String,
    val roadSidewalk: String,
    val roadLaneMark: String,
    val roadMedianYellow: String,
    val walkwayFill: String,
    val walkwayEdge: String,
    val walkwayLine: String,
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
    val streetLampGlow: String,
    val streetLampCore: String,
    val cityGlowIntensity: Float,
)

internal object FeaturedArea3DStyle {
    val json = Json { ignoreUnknownKeys = true }

    val lightPalette = FeaturedMapPalette(
        background = "#D8E5E3",
        skyTopHex = 0xFF1D6FA5,
        skyHorizonHex = 0xFF9ED5F0,
        fogMistHex = 0xFFD8E5E3,
        lightColor = "#FFF6E8",
        lightIntensity = 0.80,
        lightPosition = Triple(1.5, 225, 36),
        greenFill = "#63B866",
        greenOutline = "#3D8E44",
        greenCanopyDark = "#276B31",
        greenCanopyLight = "#58B35B",
        parkFill = "#4CB862",
        parkOutline = "#2E8A45",
        cropFill = "#91C45C",
        forestFill = "#338A47",
        pitchFill = "#2EA65A",
        clayPitchFill = "#D87E52",
        sandFill = "#E6C792",
        sandOutline = "#C7A46B",
        dirtFill = "#C9AD89",
        siteFill = "#DDE3E6",
        siteOutline = "#BFCAD0",
        waterShallow = "#5BC4E2",
        waterFill = "#2CA2CF",
        waterDeep = "#146E9E",
        waterOutline = "#0E7490",
        waterBankShadow = "#0C4A6E",
        waterFlowHex = "#E0F7FF",
        roadMinor = "#8E98A4",
        roadSecondary = "#464F59",
        roadPrimary = "#2D333B",
        roadCasing = "#9DAAB8",
        roadSidewalk = "#DCE3EB",
        roadLaneMark = "#F8FAFC",
        roadMedianYellow = "#F59E0B",
        walkwayFill = "#E5EBEF",
        walkwayEdge = "#BAC7D4",
        walkwayLine = "#0E7490",
        buildingShadow = "#475B70",
        hotelBase = "#426582",
        hotelTowerLow = "#4C82A6",
        hotelTowerHigh = "#86C2DE",
        hotelCrown = "#E0F2FE",
        aptBody = "#CBD6E2",
        aptPenthouse = "#5E758A",
        shopAwning = "#E06B38",
        shopBody = "#E9EFF3",
        shopRoof = "#BA6947",
        commercialBody = "#B6C5D3",
        commercialRoof = "#5B7690",
        civicBody = "#DCE6EC",
        civicRoof = "#3C728F",
        houseLow = "#D9E3EA",
        houseMid = "#E6EDF2",
        houseTall = "#F1F5F9",
        houseRoof = "#B87255",
        templeLow = "#CC7238",
        templeHigh = "#F2B879",
        buildingOutline2d = "#94A3B8",
        highlightFill = "#2DD4BF",
        highlightStroke = "#0E7490",
        bridgeDeck = "#353B42",
        bridgeRail = "#CBD5E1",
        bridgePillar = "#7C8794",
        pinStroke = "#FFFFFF",
        streetLampGlow = "#FBBF24",
        streetLampCore = "#FEF9C3",
        cityGlowIntensity = 0.0f,
    )

    val sunsetPalette = FeaturedMapPalette(
        background = "#C9C0C2",
        skyTopHex = 0xFF3E3B6E,
        skyHorizonHex = 0xFFFF9A62,
        fogMistHex = 0xFFE8B49B,
        lightColor = "#FFB980",
        lightIntensity = 0.88,
        lightPosition = Triple(1.75, 258, 18),
        greenFill = "#4F9154",
        greenOutline = "#2D6335",
        greenCanopyDark = "#1E4B27",
        greenCanopyLight = "#5D9E51",
        parkFill = "#418F4D",
        parkOutline = "#276332",
        cropFill = "#98A452",
        forestFill = "#2B6B3B",
        pitchFill = "#2D8A52",
        clayPitchFill = "#C96A44",
        sandFill = "#DFB384",
        sandOutline = "#B88A5D",
        dirtFill = "#B89371",
        siteFill = "#CFD0D4",
        siteOutline = "#A8ACB5",
        waterShallow = "#5DA7BF",
        waterFill = "#2E6D91",
        waterDeep = "#1C4366",
        waterOutline = "#FDBA74",
        waterBankShadow = "#1E293B",
        waterFlowHex = "#FDE68A",
        roadMinor = "#6E7480",
        roadSecondary = "#3B404B",
        roadPrimary = "#252932",
        roadCasing = "#9CA3AF",
        roadSidewalk = "#C6C9D0",
        roadLaneMark = "#F8FAFC",
        roadMedianYellow = "#FB923C",
        walkwayFill = "#D1D4D9",
        walkwayEdge = "#9FA7B2",
        walkwayLine = "#FB923C",
        buildingShadow = "#312E47",
        hotelBase = "#424D6B",
        hotelTowerLow = "#5B6A8C",
        hotelTowerHigh = "#D19D8F",
        hotelCrown = "#FDE68A",
        aptBody = "#C9C8CF",
        aptPenthouse = "#5F5D73",
        shopAwning = "#EA580C",
        shopBody = "#DCD9DE",
        shopRoof = "#A8593E",
        commercialBody = "#B4B5C2",
        commercialRoof = "#5B617A",
        civicBody = "#CED3DC",
        civicRoof = "#465C7A",
        houseLow = "#CFD2D9",
        houseMid = "#DCDCE3",
        houseTall = "#E8E3E6",
        houseRoof = "#9F5B47",
        templeLow = "#C26029",
        templeHigh = "#FDBA74",
        buildingOutline2d = "#7A8291",
        highlightFill = "#FB923C",
        highlightStroke = "#FED7AA",
        bridgeDeck = "#2B313B",
        bridgeRail = "#CBD5E1",
        bridgePillar = "#64748B",
        pinStroke = "#FFFFFF",
        streetLampGlow = "#F59E0B",
        streetLampCore = "#FEF3C7",
        cityGlowIntensity = 0.42f,
    )

    val darkPalette = FeaturedMapPalette(
        background = "#060E18",
        skyTopHex = 0xFF020612,
        skyHorizonHex = 0xFF0E2B47,
        fogMistHex = 0xFF081424,
        lightColor = "#93C5FD",
        lightIntensity = 0.72,
        lightPosition = Triple(1.25, 45, 42),
        greenFill = "#12422E",
        greenOutline = "#1A5F42",
        greenCanopyDark = "#0C2F20",
        greenCanopyLight = "#1F6346",
        parkFill = "#134D34",
        parkOutline = "#1E6F4B",
        cropFill = "#1D3B2A",
        forestFill = "#0D3525",
        pitchFill = "#145A38",
        clayPitchFill = "#6E3A28",
        sandFill = "#42392B",
        sandOutline = "#5C4F3B",
        dirtFill = "#332B23",
        siteFill = "#141F2D",
        siteOutline = "#27374C",
        waterShallow = "#115C85",
        waterFill = "#0B3F63",
        waterDeep = "#052138",
        waterOutline = "#1D6FA5",
        waterBankShadow = "#020A14",
        waterFlowHex = "#38BDF8",
        roadMinor = "#232F3F",
        roadSecondary = "#17202C",
        roadPrimary = "#0E141D",
        roadCasing = "#38485C",
        roadSidewalk = "#1F2B3B",
        roadLaneMark = "#E2E8F0",
        roadMedianYellow = "#FBBF24",
        walkwayFill = "#1A2738",
        walkwayEdge = "#2B3F56",
        walkwayLine = "#2DD4BF",
        buildingShadow = "#02050B",
        hotelBase = "#193047",
        hotelTowerLow = "#1E4566",
        hotelTowerHigh = "#38BDF8",
        hotelCrown = "#FDE68A",
        aptBody = "#1E3046",
        aptPenthouse = "#3B5B7C",
        shopAwning = "#FB923C",
        shopBody = "#223145",
        shopRoof = "#7D4834",
        commercialBody = "#17273B",
        commercialRoof = "#2C4866",
        civicBody = "#182D42",
        civicRoof = "#2DD4BF",
        houseLow = "#122031",
        houseMid = "#1A2D44",
        houseTall = "#26405E",
        houseRoof = "#5E453B",
        templeLow = "#C26029",
        templeHigh = "#FDE68A",
        buildingOutline2d = "#334D6B",
        highlightFill = "#FB923C",
        highlightStroke = "#FED7AA",
        bridgeDeck = "#19222E",
        bridgeRail = "#64748B",
        bridgePillar = "#334155",
        pinStroke = "#09111C",
        streetLampGlow = "#FBBF24",
        streetLampCore = "#FEFCE8",
        cityGlowIntensity = 1.0f,
    )

    fun palette(isDark: Boolean): FeaturedMapPalette = if (isDark) darkPalette else lightPalette

    fun paletteForLighting(lighting: EffectiveLighting): FeaturedMapPalette = when (lighting) {
        EffectiveLighting.DAY -> lightPalette
        EffectiveLighting.SUNSET -> sunsetPalette
        EffectiveLighting.NIGHT -> darkPalette
    }

    fun baseStyleJson(isDark: Boolean): String = baseStyleJson(palette(isDark))

    fun baseStyleJson(p: FeaturedMapPalette): String {
        val (rad, azi, pol) = p.lightPosition
        return """
        {
          "version": 8,
          "name": "TovNa-Featured-MBTiles-Vector",
          "light": {
            "anchor": "map",
            "color": "${p.lightColor}",
            "intensity": ${p.lightIntensity},
            "position": [$rad, $azi, $pol]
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
