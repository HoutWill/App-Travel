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
    val medianSignsGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
    val heroBridgesMeshBytes: ByteArray? = null,
    val worldEnv: WorldEnvironmentData = WorldEnvironmentData(),
    val pois: List<MapPoiEntry> = emptyList(),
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
        background = "#BACBBC",
        skyTopHex = 0xFF1A5E8C,
        skyHorizonHex = 0xFF83B9D6,
        fogMistHex = 0xFFBACBBC,
        lightColor = "#EDE7DC",
        lightIntensity = 0.46,
        lightPosition = Triple(1.5, 225, 36),
        greenFill = "#57A35A",
        greenOutline = "#367D3C",
        greenCanopyDark = "#225E2B",
        greenCanopyLight = "#4C9C4F",
        parkFill = "#43A357",
        parkOutline = "#2A7A3E",
        cropFill = "#7FAF51",
        forestFill = "#2D7A3F",
        pitchFill = "#299450",
        clayPitchFill = "#C27048",
        sandFill = "#D1B584",
        sandOutline = "#B0915D",
        dirtFill = "#B59A78",
        siteFill = "#C6D0D6",
        siteOutline = "#A8B5BD",
        waterShallow = "#49A8C7",
        waterFill = "#268EB8",
        waterDeep = "#125F8A",
        waterOutline = "#0E7490",
        waterBankShadow = "#0C4A6E",
        waterFlowHex = "#C4E6F5",
        roadMinor = "#7D8794",
        roadSecondary = "#3F4852",
        roadPrimary = "#282E36",
        roadCasing = "#8E9BA8",
        roadSidewalk = "#C6D0DB",
        roadLaneMark = "#E2E8F0",
        roadMedianYellow = "#D98A09",
        walkwayFill = "#CED8DF",
        walkwayEdge = "#A6B5C4",
        walkwayLine = "#0E7490",
        buildingShadow = "#3B4D61",
        hotelBase = "#3B5A75",
        hotelTowerLow = "#427394",
        hotelTowerHigh = "#6FA8C7",
        hotelCrown = "#BFDDF0",
        aptBody = "#B6C4D2",
        aptPenthouse = "#52687D",
        shopAwning = "#C95E30",
        shopBody = "#CED8E0",
        shopRoof = "#A65E3F",
        commercialBody = "#9FB2C4",
        commercialRoof = "#506A82",
        civicBody = "#C2D0DA",
        civicRoof = "#34637D",
        houseLow = "#C2CFD9",
        houseMid = "#CFD9E2",
        houseTall = "#DCE4EC",
        houseRoof = "#A3644B",
        templeLow = "#B86532",
        templeHigh = "#D9A46A",
        buildingOutline2d = "#8494A6",
        highlightFill = "#2DD4BF",
        highlightStroke = "#0E7490",
        bridgeDeck = "#2F353C",
        bridgeRail = "#B4C0CE",
        bridgePillar = "#6B7682",
        pinStroke = "#FFFFFF",
        streetLampGlow = "#EAB308",
        streetLampCore = "#FEF08A",
        cityGlowIntensity = 0.0f,
    )

    val darkPalette = FeaturedMapPalette(
        // High-contrast, OLED-friendly midnight-navy palette designed for effortless night driving
        background = "#09121F",
        skyTopHex = 0xFF030814,
        skyHorizonHex = 0xFF0D2642,
        fogMistHex = 0xFF091424,
        lightColor = "#93B4D8",
        lightIntensity = 0.48,
        lightPosition = Triple(1.25, 45, 42),
        greenFill = "#155238",
        greenOutline = "#21744F",
        greenCanopyDark = "#0E3926",
        greenCanopyLight = "#267A54",
        parkFill = "#186140",
        parkOutline = "#288B5D",
        cropFill = "#1E4631",
        forestFill = "#10402B",
        pitchFill = "#176E44",
        clayPitchFill = "#8F4830",
        sandFill = "#5C4D3A",
        sandOutline = "#7A664D",
        dirtFill = "#42372C",
        siteFill = "#1A283B",
        siteOutline = "#334A66",
        waterShallow = "#1875A8",
        waterFill = "#115884",
        waterDeep = "#08304D",
        waterOutline = "#38BDF8",
        waterBankShadow = "#020A14",
        waterFlowHex = "#38BDF8",
        // Distinct, easy-to-scan road hierarchy with bright casings & crisp markings
        roadMinor = "#2E3F56",
        roadSecondary = "#253449",
        roadPrimary = "#192434",
        roadCasing = "#5D7899",
        roadSidewalk = "#2A3A4F",
        roadLaneMark = "#F1F5F9",
        roadMedianYellow = "#FBBF24",
        walkwayFill = "#24354B",
        walkwayEdge = "#405875",
        walkwayLine = "#2DD4BF",
        buildingShadow = "#02060D",
        // Layered indigo-slate blocks with bright cyan/gold landmark accents
        hotelBase = "#213E59",
        hotelTowerLow = "#25577D",
        hotelTowerHigh = "#4CC2F0",
        hotelCrown = "#FDE68A",
        aptBody = "#263C57",
        aptPenthouse = "#4B7399",
        shopAwning = "#FB923C",
        shopBody = "#2A3C54",
        shopRoof = "#94573E",
        commercialBody = "#1F334C",
        commercialRoof = "#3E6287",
        civicBody = "#203952",
        civicRoof = "#2DD4BF",
        houseLow = "#1A2B40",
        houseMid = "#233954",
        houseTall = "#314D70",
        houseRoof = "#765140",
        templeLow = "#D97706",
        templeHigh = "#FDE68A",
        buildingOutline2d = "#47658A",
        highlightFill = "#FB923C",
        highlightStroke = "#FED7AA",
        bridgeDeck = "#222E3E",
        bridgeRail = "#94A3B8",
        bridgePillar = "#475569",
        pinStroke = "#0A1422",
        streetLampGlow = "#EAB308",
        streetLampCore = "#FEF08A",
        cityGlowIntensity = 0.62f,
    )

    fun palette(isDark: Boolean): FeaturedMapPalette = if (isDark) darkPalette else lightPalette

    fun paletteForLighting(lighting: EffectiveLighting): FeaturedMapPalette = when (lighting) {
        EffectiveLighting.DAY -> lightPalette
        EffectiveLighting.NIGHT -> darkPalette
    }

    fun baseStyleJson(isDark: Boolean): String = baseStyleJson(palette(isDark))

    fun baseStyleJson(
        p: FeaturedMapPalette,
        cambodiaDemPath: String? = null,
        isDark: Boolean = false,
    ): String {
        val (rad, azi, pol) = p.lightPosition
        val demSourceJson = if (!cambodiaDemPath.isNullOrBlank()) {
            val esc = cambodiaDemPath.replace("\\", "\\\\").replace("\"", "\\\"")
            """"src-cambodia-dem":{"type":"raster-dem","url":"mbtiles://$esc","tileSize":256,"encoding":"terrarium"}"""
        } else ""
        val hillshadeLayerJson = if (!cambodiaDemPath.isNullOrBlank()) {
            val shadow = if (isDark) "#040A12" else "#3B5266"
            val highlight = if (isDark) "#263B52" else "#DCE6DE"
            """,{"id":"lyr-cambodia-hillshade","type":"hillshade","source":"src-cambodia-dem","maxzoom":15,"paint":{"hillshade-exaggeration":${if (isDark) 0.32 else 0.28},"hillshade-shadow-color":"$shadow","hillshade-highlight-color":"$highlight"}}"""
        } else ""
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
          "sources": {$demSourceJson},
          "layers": [
            {
              "id": "bg",
              "type": "background",
              "paint": {
                "background-color": "${p.background}"
              }
            }$hillshadeLayerJson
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
