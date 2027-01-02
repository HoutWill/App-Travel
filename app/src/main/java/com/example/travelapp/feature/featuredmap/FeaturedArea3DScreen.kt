package com.example.travelapp.feature.featuredmap

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import android.location.LocationListener
import android.location.LocationManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewInAr
import android.speech.tts.TextToSpeech
import java.util.Locale
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.os.CancellationSignal
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.LocalAppLanguage
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.feature.map.MapControlButton
import com.example.travelapp.feature.map.fetchFreshLocation
import com.example.travelapp.feature.map.hasLocationPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.android.style.sources.VectorSource
import kotlin.math.cos
import kotlin.math.sin

// Single native C++ binary MBTiles VectorSource + Cambodia nationwide base + lightweight dynamic overlay sources
private const val SRC_CAMBODIA_BASE = "src-cambodia-base"
private const val LYR_KH_COUNTRY = "lyr-kh-country"
private const val LYR_KH_PARKS = "lyr-kh-parks"
private const val LYR_KH_WATER = "lyr-kh-water"
private const val LYR_KH_WATER_LINES = "lyr-kh-water-lines"
private const val LYR_KH_BORDERS = "lyr-kh-borders"
private const val LYR_KH_ROADS_SEC = "lyr-kh-roads-sec"
private const val LYR_KH_ROADS_PRI = "lyr-kh-roads-pri"
private const val LYR_KH_ROADS_TRUNK = "lyr-kh-roads-trunk"
private const val SRC_CAMBODIA_PROVINCES = "src-cambodia-provinces"
private const val LYR_KH_PROV_HALO = "lyr-kh-prov-halo"
private const val LYR_KH_PROV_DOT = "lyr-kh-prov-dot"
private const val LYR_KH_PROV_LABEL = "lyr-kh-prov-label"
private const val SRC_OSM_POIS = "src-osm-pois"
private const val LYR_OSM_POIS_HALO = "lyr-osm-pois-halo"
private const val LYR_OSM_POIS_DOT = "lyr-osm-pois-dot"
private const val SRC_CITY = "src-city-mbtiles"
private const val SRC_HIGHLIGHT = "src-highlight"
private const val SRC_ROUTE = "src-route"
private const val SRC_ROUTE_TRAVELED = "src-route-traveled"
private const val SRC_ROUTE_ALT = "src-route-alt"
private const val SRC_TURN_CHEVRON = "src-turn-chevron"
private const val SRC_USER = "src-user"
private const val SRC_USER_ACCURACY = "src-user-accuracy"
private const val SRC_VEHICLE_3D = "src-vehicle-3d"
private data class ProjectedShopPin(
    val poi: MapPoiEntry,
    val xPx: Float,
    val yPx: Float,
    val showLabel: Boolean,
)

private fun poiPriorityTier(catKey: String): Int = when (catKey) {
    "temple", "attraction", "market", "hospital" -> 1
    "hotel", "gas", "pharmacy", "atm" -> 2
    else -> 3
}

private const val SRC_HOME = "src-home"
private const val SRC_DROPPED_PIN = "src-dropped-pin"
private const val SRC_PLACES = "src-places"
private const val SRC_CROSSWALKS = "src-crosswalks"
private const val SRC_TRAFFIC_LIGHTS = "src-traffic-lights"
private const val SRC_TREES_3D = "src-trees-3d"
private const val SRC_MEDIAN_SIGNS = "src-median-signs"
private const val SRC_CITY_DETAILS = "src-city-details"
private const val SRC_STREET_LAMPS = "src-street-lamps"
private const val SRC_STREET_LAMPS_POLES = "src-street-lamps-poles"
private const val SRC_STREET_LAMPS_BULBS = "src-street-lamps-bulbs"
private const val SRC_HEADLIGHT = "src-headlight"
private const val SRC_SATELLITE = "src-satellite"
private const val LYR_SATELLITE = "lyr-satellite"
private const val SRC_TRAFFIC_LIVE = "src-traffic-live"
private const val LYR_TRAFFIC_LIVE = "lyr-traffic-live"
private const val SRC_TRAFFIC_EST = "src-traffic-est"
private const val LYR_TRAFFIC_EST = "lyr-traffic-est"

private const val LYR_ROUTE_ALT = "lyr-route-alt"
private const val LYR_ROUTE_TRAVELED = "lyr-route-traveled"
private const val LYR_TURN_CHEVRON = "lyr-turn-chevron"
private const val LYR_TURN_CHEVRON_CASING = "lyr-turn-chevron-casing"
private const val LYR_USER_ACCURACY = "lyr-user-accuracy"
private const val LYR_DROPPED_PIN = "lyr-dropped-pin"
private const val IMG_HOME_PIN = "img-home-pin"
private const val IMG_DROPPED_PIN = "img-dropped-pin"
private const val IMG_MEDIAN_SIGN = "img-median-sign"
private const val LYR_MEDIANS_AO = "lyr-medians-ao"
private const val LYR_MEDIANS_BASE = "lyr-medians-base"
private const val LYR_MEDIANS_CAP = "lyr-medians-cap"
private const val LYR_MEDIANS_STRIPE = "lyr-medians-stripe"
private const val LYR_MEDIAN_SIGNS = "lyr-median-signs"

private const val LYR_GREEN_FILL = "lyr-green-fill"
private const val LYR_GREEN_CANOPY = "lyr-green-canopy"
private const val LYR_CITY_DETAILS = "lyr-city-details"
private const val LYR_WATER_SAND_BANK = "lyr-water-sand-bank"
private const val LYR_WATER_BANK_SHADOW = "lyr-water-bank-shadow"
private const val LYR_STREET_LAMPS_GLOW = "lyr-street-lamps-glow"
private const val LYR_STREET_LAMPS_CORE = "lyr-street-lamps-core"
private const val LYR_STREET_LAMPS_POLES = "lyr-street-lamps-poles-3d"
private const val LYR_STREET_LAMPS_BULBS = "lyr-street-lamps-bulbs-3d"
private const val LYR_HEADLIGHT = "lyr-headlight"
private const val IMG_PARK_CANOPY = "img-park-canopy"
private const val LYR_SITE_FILL = "lyr-site-fill"
private const val LYR_SITE_OUTLINE = "lyr-site-outline"
private const val LYR_WATER_FILL = "lyr-water-fill"
private const val LYR_WATER_OUTLINE = "lyr-water-outline"
private const val LYR_WATER_LINES = "lyr-water-lines"
private const val LYR_WALKWAY_PLAZAS = "lyr-walkway-plazas"
private const val LYR_WALKWAY_CASING = "lyr-walkway-casing"
private const val LYR_WALKWAY_LINE = "lyr-walkway-line"
private const val LYR_WALKWAY_STEPS = "lyr-walkway-steps"
private const val LYR_WALKWAY_BRIDGE = "lyr-walkway-bridge"
private const val LYR_ROAD_SIDEWALK = "lyr-road-sidewalk"
private const val LYR_ROAD_CASING = "lyr-road-casing"
private const val LYR_ROAD_MINOR = "lyr-road-minor"
private const val LYR_ROAD_SECONDARY = "lyr-road-secondary"
private const val LYR_ROAD_PRIMARY = "lyr-road-primary"
private const val LYR_ROAD_LANE_SEC = "lyr-road-lane-sec"
private const val LYR_ROAD_SEC_EDGE_LEFT = "lyr-road-sec-edge-left"
private const val LYR_ROAD_SEC_EDGE_RIGHT = "lyr-road-sec-edge-right"
private const val LYR_ROAD_MEDIAN = "lyr-road-median"
private const val LYR_ROAD_MEDIAN_RIGHT = "lyr-road-median-right"
private const val LYR_ROAD_LANE_LEFT = "lyr-road-lane-left"
private const val LYR_ROAD_LANE_RIGHT = "lyr-road-lane-right"
private const val LYR_ROAD_EDGE_LEFT = "lyr-road-edge-left"
private const val LYR_ROAD_EDGE_RIGHT = "lyr-road-edge-right"
private const val LYR_ROAD_OW_EDGE_LEFT = "lyr-road-ow-edge-left"
private const val LYR_ROAD_OW_EDGE_RIGHT = "lyr-road-ow-edge-right"
private const val LYR_ROAD_ARROWS = "lyr-road-arrows"
private const val LYR_CROSSWALKS = "lyr-crosswalks"
private const val LYR_STOP_BARS = "lyr-stop-bars"
private const val LYR_TRAFFIC_LIGHTS_3D = "lyr-traffic-lights-3d"
private const val LYR_TREES_3D = "lyr-trees-3d"
private const val LYR_BRIDGE_SHADOW = "lyr-bridge-shadow"
private const val LYR_BRIDGES_3D = "lyr-bridges-3d"
private const val LYR_HERO_BRIDGES_GL = "lyr-hero-bridges-gl"

private const val IMG_ARROW_S = "img-arrow-s"
private const val IMG_ARROW_L = "img-arrow-l"
private const val IMG_ARROW_R = "img-arrow-r"
private const val IMG_ARROW_SL = "img-arrow-sl"
private const val IMG_ARROW_SR = "img-arrow-sr"
private const val IMG_ARROW_LR = "img-arrow-lr"

private val GOOGLE_BRIDGE_SHADOW_IDS = listOf(
    "lyr-bridge-l1-ao", "lyr-bridge-l1-shadow",
    "lyr-bridge-l2-ao", "lyr-bridge-l2-shadow",
)
private val GOOGLE_BRIDGE_DECK_IDS = listOf(
    "lyr-bridge-l1-skirt-3", "lyr-bridge-l1-skirt-2", "lyr-bridge-l1-skirt-1", "lyr-bridge-l1-casing", "lyr-bridge-l1-deck",
    "lyr-bridge-l1-sec-dash", "lyr-bridge-l1-sec-edge-l", "lyr-bridge-l1-sec-edge-r",
    "lyr-bridge-l1-med-l", "lyr-bridge-l1-med-r",
    "lyr-bridge-l1-ow-dash", "lyr-bridge-l1-ow3-l", "lyr-bridge-l1-ow3-r",
    "lyr-bridge-l1-ow-edge-l", "lyr-bridge-l1-ow-edge-r",
    "lyr-bridge-l1-lane-l", "lyr-bridge-l1-lane-r",
    "lyr-bridge-l1-edge-l", "lyr-bridge-l1-edge-r",
    "lyr-bridge-l1-arrows",
    "lyr-bridge-l2-skirt-3", "lyr-bridge-l2-skirt-2", "lyr-bridge-l2-skirt-1", "lyr-bridge-l2-casing", "lyr-bridge-l2-deck",
    "lyr-bridge-l2-sec-dash", "lyr-bridge-l2-sec-edge-l", "lyr-bridge-l2-sec-edge-r",
    "lyr-bridge-l2-med-l", "lyr-bridge-l2-med-r",
    "lyr-bridge-l2-ow-dash", "lyr-bridge-l2-ow3-l", "lyr-bridge-l2-ow3-r",
    "lyr-bridge-l2-ow-edge-l", "lyr-bridge-l2-ow-edge-r",
    "lyr-bridge-l2-lane-l", "lyr-bridge-l2-lane-r",
    "lyr-bridge-l2-edge-l", "lyr-bridge-l2-edge-r",
    "lyr-bridge-l2-arrows",
)
private val GROUND_ROAD_IDS = listOf(
    LYR_WALKWAY_PLAZAS, LYR_WALKWAY_CASING, LYR_WALKWAY_LINE, LYR_WALKWAY_STEPS, LYR_WALKWAY_BRIDGE,
    LYR_ROAD_SIDEWALK, LYR_ROAD_CASING, LYR_ROAD_MINOR, LYR_ROAD_SECONDARY, LYR_ROAD_PRIMARY, "lyr-road-primary-ow",
    LYR_ROAD_LANE_SEC, LYR_ROAD_SEC_EDGE_LEFT, LYR_ROAD_SEC_EDGE_RIGHT,
    LYR_ROAD_MEDIAN, LYR_ROAD_MEDIAN_RIGHT,
    "lyr-road-lane-oneway", "lyr-road-ow3-l", "lyr-road-ow3-r",
    LYR_ROAD_OW_EDGE_LEFT, LYR_ROAD_OW_EDGE_RIGHT,
    LYR_ROAD_LANE_LEFT, LYR_ROAD_LANE_RIGHT, LYR_ROAD_EDGE_LEFT, LYR_ROAD_EDGE_RIGHT,
    LYR_CROSSWALKS, LYR_STOP_BARS, LYR_ROAD_ARROWS,
    LYR_MEDIANS_AO, LYR_MEDIANS_BASE, "lyr-medians-3d", LYR_MEDIANS_CAP, LYR_MEDIANS_STRIPE,
)
private const val LYR_BUILDINGS_SHADOW = "lyr-buildings-shadow"
private const val LYR_BUILDINGS_2D = "lyr-buildings-2d"
private const val LYR_BUILDINGS_2D_OUTLINE = "lyr-buildings-2d-outline"
private const val LYR_BUILDINGS_3D = "lyr-buildings-3d"
private const val LYR_HIGHLIGHT_3D = "lyr-highlight-3d"
private const val LYR_HIGHLIGHT_OUTLINE = "lyr-highlight-outline"
private const val LYR_ROUTE_LANE_RIBBON = "lyr-route-lane-ribbon"
private const val LYR_ROUTE_CASING = "lyr-route-casing"
private const val LYR_ROUTE_LINE = "lyr-route-line"
private const val LYR_ROUTE_LINE_WALK = "lyr-route-line-walk"
private const val LYR_HOME_PIN = "lyr-home-pin"
private const val LYR_USER_HALO = "lyr-user-halo"
private const val LYR_VEHICLE_3D = "lyr-vehicle-3d"
private const val LYR_PLACES_HALO = "lyr-places-halo"
private const val LYR_PLACES_PIN = "lyr-places-pin"

private fun pointGeoJson(lat: Double, lng: Double, bearing: Float = 0f): String =
    """{"type":"FeatureCollection","features":[{"type":"Feature","properties":{"bearing":$bearing},"geometry":{"type":"Point","coordinates":[$lng,$lat]}}]}"""

// Tiny tileable tree-canopy pattern rendered on the GPU across parks & green strips (zero extra geometry)
private fun createParkCanopyBitmap(baseHex: String, darkHex: String, lightHex: String): Bitmap {
    val size = 128
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.parseColor(baseHex))
    val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor(darkHex); alpha = 75 }
    val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor(lightHex); alpha = 85 }
    val trees = arrayOf(
        floatArrayOf(20f, 22f, 11f), floatArrayOf(62f, 16f, 9f), floatArrayOf(102f, 26f, 12f),
        floatArrayOf(40f, 56f, 13f), floatArrayOf(84f, 60f, 10f), floatArrayOf(14f, 88f, 10f),
        floatArrayOf(58f, 96f, 12f), floatArrayOf(104f, 92f, 11f), floatArrayOf(26f, 118f, 8f),
        floatArrayOf(92f, 118f, 9f),
    )
    for (t in trees) {
        canvas.drawCircle(t[0] + 2f, t[1] + 2.5f, t[2], darkPaint)
        canvas.drawCircle(t[0] - 1.5f, t[1] - 1.5f, t[2] * 0.72f, lightPaint)
    }
    return bmp
}

// Crisp anti-aliased painted pavement lane arrows (64x64 @ 160 dpi = exact 1:1 logical px, UP = travel direction)
private fun createLaneArrowBitmap(kind: String, colorHex: String): Bitmap {
    val size = 64
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bmp.density = DisplayMetrics.DENSITY_DEFAULT
    val c = Canvas(bmp)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(colorHex)
        style = Paint.Style.FILL
    }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor(colorHex)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
        strokeJoin = Paint.Join.ROUND
    }

    fun drawStraight(cx: Float = 32f, shaftW: Float = 9.5f, headHalfW: Float = 16.5f, headLen: Float = 19f, topY: Float = 5f, botY: Float = 59f) {
        val hw = shaftW * 0.5f
        val p = Path().apply {
            moveTo(cx - hw, botY)
            lineTo(cx - hw, topY + headLen)
            lineTo(cx - headHalfW, topY + headLen)
            lineTo(cx, topY)
            lineTo(cx + headHalfW, topY + headLen)
            lineTo(cx + hw, topY + headLen)
            lineTo(cx + hw, botY)
            close()
        }
        c.drawPath(p, fill)
    }

    fun drawTurnHead(tipX: Float, tipY: Float, dirSign: Float, headHalfW: Float = 10.5f, headLen: Float = 13f) {
        val p = Path().apply {
            moveTo(tipX, tipY)
            lineTo(tipX - dirSign * headLen, tipY - headHalfW)
            lineTo(tipX - dirSign * headLen, tipY + headHalfW)
            close()
        }
        c.drawPath(p, fill)
    }

    fun drawTurnBranch(dirSign: Float, stemX: Float, turnY: Float, botY: Float, tipX: Float, shaftW: Float = 6.8f) {
        stroke.strokeWidth = shaftW
        val elbowR = 11f
        val path = Path().apply {
            moveTo(stemX, botY)
            lineTo(stemX, turnY + elbowR)
            quadTo(stemX, turnY, stemX + dirSign * elbowR, turnY)
            lineTo(tipX - dirSign * 11f, turnY)
        }
        c.drawPath(path, stroke)
        drawTurnHead(tipX, turnY, dirSign)
    }

    when (kind) {
        "s" -> drawStraight()
        "l" -> drawTurnBranch(dirSign = -1f, stemX = 41f, turnY = 23f, botY = 59f, tipX = 6f, shaftW = 9.0f)
        "r" -> drawTurnBranch(dirSign = 1f, stemX = 23f, turnY = 23f, botY = 59f, tipX = 58f, shaftW = 9.0f)
        "sl" -> {
            drawStraight(cx = 40f, shaftW = 8.0f, headHalfW = 13.0f, headLen = 17f, topY = 5f, botY = 59f)
            drawTurnBranch(dirSign = -1f, stemX = 40f, turnY = 30f, botY = 59f, tipX = 6f, shaftW = 7.6f)
        }
        "sr" -> {
            drawStraight(cx = 24f, shaftW = 8.0f, headHalfW = 13.0f, headLen = 17f, topY = 5f, botY = 59f)
            drawTurnBranch(dirSign = 1f, stemX = 24f, turnY = 30f, botY = 59f, tipX = 58f, shaftW = 7.6f)
        }
        "lr" -> {
            drawTurnBranch(dirSign = -1f, stemX = 32f, turnY = 25f, botY = 59f, tipX = 6f, shaftW = 7.6f)
            drawTurnBranch(dirSign = 1f, stemX = 32f, turnY = 25f, botY = 59f, tipX = 58f, shaftW = 7.6f)
        }
        else -> drawStraight()
    }
    return bmp
}

private fun createHomePinBitmap(): Bitmap {
    val size = 64
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    bmp.density = DisplayMetrics.DENSITY_DEFAULT
    val c = Canvas(bmp)
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#F97316") }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    val house = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = Paint.Style.FILL }
    c.drawCircle(32f, 32f, 24f, bg)
    c.drawCircle(32f, 32f, 24f, ring)
    val roof = Path().apply { moveTo(32f, 16f); lineTo(47f, 30f); lineTo(17f, 30f); close() }
    c.drawPath(roof, house)
    c.drawRect(22f, 29f, 42f, 44f, house)
    val door = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#F97316") }
    c.drawRect(29f, 35f, 35f, 44f, door)
    return bmp
}

private fun createDroppedPinBitmap(): Bitmap {
    val w = 56
    val h = 72
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    bmp.density = DisplayMetrics.DENSITY_DEFAULT
    val c = Canvas(bmp)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#EA4335") }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val pin = Path().apply {
        moveTo(28f, 66f)
        cubicTo(16f, 46f, 6f, 38f, 6f, 24f)
        arcTo(RectF(6f, 4f, 50f, 48f), 180f, 180f, false)
        cubicTo(50f, 38f, 40f, 46f, 28f, 66f)
        close()
    }
    c.drawPath(pin, fill)
    c.drawPath(pin, stroke)
    c.drawCircle(28f, 25f, 8.5f, dot)
    return bmp
}

private fun createMedianSignBitmap(): Bitmap {
    val w = 48
    val h = 68
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    bmp.density = DisplayMetrics.DENSITY_DEFAULT
    val c = Canvas(bmp)
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(95, 15, 23, 42) }
    val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#0F172A") }
    val yellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FACC15") }
    val hiYellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FEF08A") }
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#0F172A")
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
    // Ground shadow + dark steel post + amber collar
    c.drawOval(RectF(12f, 60f, 36f, 67f), shadow)
    c.drawRect(21f, 46f, 27f, 64f, dark)
    c.drawRoundRect(RectF(18f, 58f, 30f, 64f), 2f, 2f, yellow)
    // Yellow signboard with crisp black border + subtle reflective top glint
    val board = RectF(6f, 4f, 42f, 48f)
    c.drawRoundRect(board, 6f, 6f, yellow)
    c.drawRoundRect(RectF(9f, 7f, 39f, 12f), 2f, 2f, hiYellow)
    // Three stacked black hazard chevron bars (Cambodian keep-right median nose sign)
    c.save()
    c.clipRect(RectF(8f, 6f, 40f, 46f))
    val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#0F172A") }
    for (yOff in listOf(10f, 23f, 36f)) {
        val chev = Path().apply {
            moveTo(6f, yOff - 2f)
            lineTo(24f, yOff + 6f)
            lineTo(42f, yOff - 2f)
            lineTo(42f, yOff + 5f)
            lineTo(24f, yOff + 13f)
            lineTo(6f, yOff + 5f)
            close()
        }
        c.drawPath(chev, stripe)
    }
    c.restore()
    c.drawRoundRect(board, 6f, 6f, border)
    return bmp
}

private fun accuracyCircleGeoJson(lat: Double, lng: Double, radiusMeters: Float): String {
    if (radiusMeters <= 3f) return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
    val r = radiusMeters.coerceIn(4f, 200f).toDouble()
    val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
    val sb = StringBuilder(512)
    sb.append("{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
    val n = 24
    for (i in 0..n) {
        val a = (2.0 * Math.PI * i) / n
        val pLat = lat + (r * cos(a)) / 110_540.0
        val pLng = lng + (r * sin(a)) / (111_320.0 * cosLat)
        if (i > 0) sb.append(',')
        sb.append('[').append(pLng).append(',').append(pLat).append(']')
    }
    sb.append("]]}}]}")
    return sb.toString()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun FeaturedArea3DScreen(
    onBack: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    showBackButton: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
    onFullscreenChange: (Boolean) -> Unit = {},
    viewModel: FeaturedArea3DViewModel = hiltViewModel(),
) {
    val bottomBarInset = contentPadding.calculateBottomPadding()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var isMapFullscreen by rememberSaveable { mutableStateOf(false) }
    val isFullscreenActive = isMapFullscreen || isLandscape
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = TravelAppTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val appLang = LocalAppLanguage.current
    val isKhmer = appLang == AppLanguage.KHMER
    val areaName = FeaturedAreaRegistry.getArea(state.activeAreaId)?.let { tr(it.name, it.nameKm, it.nameZh) } ?: "3D"

    val effectiveLighting = remember(state.timeOfDay) {
        WorldEnvironmentEngine.resolveLighting(state.timeOfDay)
    }
    val isDark = effectiveLighting == EffectiveLighting.NIGHT
    val palette = remember(effectiveLighting) { FeaturedArea3DStyle.paletteForLighting(effectiveLighting) }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var activeStyle by remember { mutableStateOf<Style?>(null) }
    var activeSpotId by remember { mutableStateOf<Long?>(null) }
    var cameraTilt by remember { mutableFloatStateOf(54f) }
    var cameraBearing by remember { mutableFloatStateOf(-22f) }
    var lastHudProjectMs by remember { mutableStateOf(0L) }
    var projectedLabels by remember { mutableStateOf<List<ProjectedSpotLabel>>(emptyList()) }
    var projectedProvinceLabels by remember { mutableStateOf<List<Triple<CambodiaProvinceEntry, Float, Float>>>(emptyList()) }
    var projectedIslandLabels by remember { mutableStateOf<List<Triple<CambodiaIslandEntry, Float, Float>>>(emptyList()) }
    var projectedShopLabels by remember { mutableStateOf<List<ProjectedShopPin>>(emptyList()) }
    var projectedRoadSigns by remember { mutableStateOf<List<ProjectedRoadSignLabel>>(emptyList()) }
    var projectedDrivingSigns by remember { mutableStateOf<List<ProjectedDrivingSign>>(emptyList()) }
    var initialDiveDone by remember { mutableStateOf(false) }
    var lastLoadedAreaId by remember { mutableStateOf<String?>(null) }
    var peerSyncNonce by remember { mutableIntStateOf(0) }
    val mountedPeerAreas = remember { mutableStateListOf<String>() }
    var isLocating by remember { mutableStateOf(false) }
    var locationCancelSignal by remember { mutableStateOf<CancellationSignal?>(null) }
    var hasAutoCenteredOnUser by remember { mutableStateOf(false) }
    var hasAutoRequestedPermission by rememberSaveable { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showRoutePlanner by remember { mutableStateOf(false) }
    var plannerFromLabel by remember { mutableStateOf("") }
    var plannerFromPoint by remember { mutableStateOf<RoutePoint?>(null) }
    var plannerToLabel by remember { mutableStateOf("") }
    var plannerToPoint by remember { mutableStateOf<RoutePoint?>(null) }
    var plannerFromIsMyLocation by remember { mutableStateOf(true) }
    var plannerToIsMyLocation by remember { mutableStateOf(false) }
    var plannerActiveField by remember { mutableStateOf(1) } // 0 = From, 1 = To
    var plannerQuery by remember { mutableStateOf("") }
    var showMapSettingsSheet by remember { mutableStateOf(false) }
    var showMapLayersSheet by remember { mutableStateOf(false) }
    var showOfflineMapsSheet by remember { mutableStateOf(false) }
    var showStepsSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var lastSpokenKey by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    // Offline Android TTS for hands-free navigation prompts
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    val heroBridgeController = remember {
        if (SlopedBridgeCustomLayer.isAvailable) SlopedBridgeLayerController() else null
    }
    DisposableEffect(heroBridgeController) {
        onDispose { heroBridgeController?.close() }
    }
    DisposableEffect(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
            }
        }
        ttsEngine = engine
        onDispose {
            runCatching { engine?.stop(); engine?.shutdown() }
            ttsEngine = null
        }
    }

    val labelTitles = remember(state.places, appLang) {
        state.places.associate { it.id to it.localizedTitle(appLang) }
    }
    val latestState by rememberUpdatedState(state)
    val latestLabelTitles by rememberUpdatedState(labelTitles)
    val latestOnSelectPlace by rememberUpdatedState(viewModel::onSelectPlace)
    val latestOnSelectBuilding by rememberUpdatedState(viewModel::onSelectBuilding)
    val latestOnClearSelection by rememberUpdatedState(viewModel::onClearSelection)

    val msgLocUnavailable = tr("Location unavailable", "រកទីតាំងមិនឃើញ", "无法获取位置")
    val msgOutsideArea = tr("Location is outside Cambodia", "ទីតាំងនៅក្រៅប្រទេសកម្ពុជា", "位置在柬埔寨境外")
    val msgPermNeeded = tr("Location permission needed", "ត្រូវការសិទ្ធិទីតាំង", "需要定位权限")
    val msgHomeSaved = tr("My House saved", "បានរក្សាទុកទីតាំងផ្ទះ", "已保存我的家位置")
    val msgStartSet = tr("Start point updated", "បានកំណត់ចំណុចចាប់ផ្តើម", "已更新起点")

    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }

    fun flyToGoogleEarth(
        map: MapLibreMap,
        lat: Double,
        lng: Double,
        targetZoom: Double = 17.0,
        targetTilt: Double = 58.0,
        targetBearing: Double = -20.0,
    ) {
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(lat, lng))
                    .zoom(targetZoom)
                    .tilt(targetTilt)
                    .bearing(targetBearing)
                    .build(),
            ),
            900,
        )
    }

    fun locateUser(centerIfInside: Boolean, autoSwitchCity: Boolean = false, showOutsideToast: Boolean = false) {
        if (!hasLocationPermission(context)) return
        isLocating = true
        locationCancelSignal?.cancel()
        val signal = CancellationSignal()
        locationCancelSignal = signal
        fetchFreshLocation(context, signal) { pt ->
            isLocating = false
            if (pt == null) {
                if (centerIfInside) Toast.makeText(context, msgLocUnavailable, Toast.LENGTH_SHORT).show()
                return@fetchFreshLocation
            }
            viewModel.onUpdateUserLocation(pt.latitude, pt.longitude)
            val detectedArea = FeaturedAreaRegistry.areaFor(pt.latitude, pt.longitude)
            if (autoSwitchCity && detectedArea != null && detectedArea != latestState.activeAreaId) {
                hasAutoCenteredOnUser = false
                viewModel.onSwitchArea(detectedArea)
                return@fetchFreshLocation
            }
            if (centerIfInside) {
                val insideCity = latestState.geoData?.manifest?.bounds?.let { b ->
                    pt.latitude in b.south..b.north && pt.longitude in b.west..b.east
                } ?: false
                val insideCambodia = pt.latitude in 9.5..15.2 && pt.longitude in 101.9..108.1
                if (insideCity) {
                    hasAutoCenteredOnUser = true
                    mapLibreMap?.let { map ->
                        flyToGoogleEarth(
                            map,
                            pt.latitude,
                            pt.longitude,
                            targetZoom = 17.2,
                            targetTilt = if (latestState.cameraMode == FeaturedCameraMode.VIEW_2D) 0.0 else 58.0,
                            targetBearing = cameraBearing.toDouble(),
                        )
                    }
                } else if (insideCambodia) {
                    hasAutoCenteredOnUser = true
                    mapLibreMap?.let { map ->
                        flyToGoogleEarth(
                            map,
                            pt.latitude,
                            pt.longitude,
                            targetZoom = 11.8,
                            targetTilt = 0.0,
                            targetBearing = 0.0,
                        )
                    }
                } else if (showOutsideToast) {
                    val coordHint = String.format(Locale.US, "%.2f, %.2f", pt.latitude, pt.longitude)
                    Toast.makeText(context, "$msgOutsideArea ($coordHint)", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) {
            val isDeepLink = latestState.initialLat != null && latestState.initialLng != null
            locateUser(centerIfInside = !isDeepLink, autoSwitchCity = !isDeepLink)
        } else {
            Toast.makeText(context, msgPermNeeded, Toast.LENGTH_SHORT).show()
        }
    }

    fun requestMyLocation() {
        if (hasLocationPermission(context)) {
            locateUser(centerIfInside = true, autoSwitchCity = true, showOutsideToast = true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    fun refreshHudFromMap(map: MapLibreMap) {
        val cam = map.cameraPosition
        cameraTilt = cam.tilt.toFloat()
        cameraBearing = cam.bearing.toFloat()
        val places = latestState.places
        val selectedId = latestState.selectedPlaceId
        if (places.isEmpty() || cam.zoom < 11.4) {
            projectedLabels = emptyList()
        } else {
            val items = ArrayList<ProjectedSpotLabel>(places.size)
            for (place in places) {
                val pt = map.projection.toScreenLocation(LatLng(place.latitude, place.longitude))
                items.add(
                    ProjectedSpotLabel(
                        placeId = place.id,
                        title = latestLabelTitles[place.id] ?: place.name,
                        xPx = pt.x,
                        yPx = pt.y,
                        isSelected = place.id == selectedId,
                    ),
                )
            }
            projectedLabels = items
        }

        // Project all 25 Cambodia province name pills when zoomed out (zero offline glyph download!)
        if (cam.zoom < 11.4) {
            val minGapPx = 42f * density
            val minGapSq = minGapPx * minGapPx
            val placed = ArrayList<Triple<CambodiaProvinceEntry, Float, Float>>(25)
            // Prioritize built-in 3D cities + major tourist hubs first so they never get culled
            val priority = CambodiaProvincesRegistry.all.sortedByDescending {
                when (it.id) {
                    "phnom_penh", "siem_reap" -> 3
                    "sihanoukville", "battambang", "kampot", "kep", "koh_kong", "mondulkiri", "ratanakiri", "preah_vihear" -> 2
                    else -> 1
                }
            }
            for (prov in priority) {
                val pt = map.projection.toScreenLocation(LatLng(prov.lat, prov.lng))
                if (pt.x < -40f || pt.y < -40f) continue
                val overlaps = cam.zoom < 8.4 && placed.any { (_, px, py) ->
                    val dx = pt.x - px
                    val dy = pt.y - py
                    dx * dx + dy * dy < minGapSq
                }
                if (!overlaps) placed.add(Triple(prov, pt.x, pt.y))
            }
            projectedProvinceLabels = placed
        } else {
            projectedProvinceLabels = emptyList()
        }

        // Project Cambodia's 7 coastal islands along the Gulf of Thailand (ocean-cyan pills)
        if (cam.zoom in 7.8..12.6) {
            val minGapPx = 36f * density
            val minGapSq = minGapPx * minGapPx
            val placed = ArrayList<Triple<CambodiaIslandEntry, Float, Float>>(7)
            for (island in CambodiaIslandsRegistry.all) {
                val pt = map.projection.toScreenLocation(LatLng(island.lat, island.lng))
                if (pt.x < -40f || pt.y < -40f) continue
                val overlaps = placed.any { (_, px, py) ->
                    val dx = pt.x - px
                    val dy = pt.y - py
                    dx * dx + dy * dy < minGapSq
                }
                if (!overlaps) placed.add(Triple(island, pt.x, pt.y))
            }
            projectedIslandLabels = placed
        } else {
            projectedIslandLabels = emptyList()
        }

        // Priority-ranked GTA/Google-style teardrop glyph pins with collision-culled dark pill labels
        val activeCat = latestState.selectedPoiCategory
        val shopMinZoom = if (activeCat != null) 13.2 else 14.0
        val allPois = latestState.geoData?.pois.orEmpty()
        if (latestState.showShopLabels && allPois.isNotEmpty() && cam.zoom >= shopMinZoom) {
            val visBounds = map.projection.visibleRegion.latLngBounds
            val maxPins = if (activeCat != null) 26 else 18
            val minIconGapPx = if (activeCat != null) 54f * density else 68f * density
            val minIconGapSq = minIconGapPx * minIconGapPx
            val viewW = mapView.width.toFloat().takeIf { it > 0f } ?: 1080f
            val viewH = mapView.height.toFloat().takeIf { it > 0f } ?: 2200f
            val safeTop = 152f * density
            val safeBottom = viewH - 132f * density
            val safeLeft = 34f * density
            val safeRight = viewW - 68f * density

            // Collect visible candidates bucketed by importance tier so major spots always win!
            val curatedHitSq = (72f * density) * (72f * density)
            val candidates = ArrayList<Triple<Int, MapPoiEntry, android.graphics.PointF>>(64)
            for (poi in allPois) {
                if (activeCat != null && poi.c != activeCat.key) continue
                if (poi.lat !in visBounds.latitudeSouth..visBounds.latitudeNorth || poi.lng !in visBounds.longitudeWest..visBounds.longitudeEast) continue
                val pt = map.projection.toScreenLocation(LatLng(poi.lat, poi.lng))
                if (pt.x < safeLeft || pt.x > safeRight || pt.y < safeTop || pt.y > safeBottom) continue
                var hitsCurated = false
                for (i in projectedLabels.indices) {
                    val lbl = projectedLabels[i]
                    val dx = pt.x - lbl.xPx
                    val dy = pt.y - lbl.yPx
                    if (dx * dx + dy * dy < curatedHitSq) {
                        hitsCurated = true
                        break
                    }
                }
                if (hitsCurated) continue
                candidates.add(Triple(poiPriorityTier(poi.c), poi, pt))
                if (candidates.size >= 160) break
            }
            candidates.sortBy { it.first }

            val placed = ArrayList<ProjectedShopPin>(maxPins)
            for ((_, poi, pt) in candidates) {
                val overlapsIcon = placed.any { p ->
                    val dx = pt.x - p.xPx
                    val dy = pt.y - p.yPx
                    dx * dx + dy * dy < minIconGapSq
                }
                if (overlapsIcon) continue

                // Icon-only by default (clean GTA-style map — tap any icon to see full name & details in bottom card!)
                val showLabel = false
                placed.add(ProjectedShopPin(poi = poi, xPx = pt.x, yPx = pt.y, showLabel = showLabel))
                if (placed.size >= maxPins) break
            }
            projectedShopLabels = placed
        } else {
            projectedShopLabels = emptyList()
        }

        // Project collision-culled offline road signs (Khmer + English, zero font download)
        val allSigns = latestState.geoData?.roadSigns.orEmpty()
        if (latestState.showStreetSigns && allSigns.isNotEmpty() && cam.zoom >= 14.5) {
            val allowMinor = cam.zoom >= 16.0
            val visBounds = map.projection.visibleRegion.latLngBounds
            val roadLabels = ArrayList<ProjectedRoadSignLabel>(24)
            for (s in allSigns) {
                if (s.tier >= 3 && !allowMinor) continue
                if (s.lat !in visBounds.latitudeSouth..visBounds.latitudeNorth || s.lng !in visBounds.longitudeWest..visBounds.longitudeEast) continue
                val pt = map.projection.toScreenLocation(LatLng(s.lat, s.lng))
                roadLabels.add(ProjectedRoadSignLabel(name = s.name, tier = s.tier, xPx = pt.x, yPx = pt.y))
                if (roadLabels.size >= 36) break
            }
            projectedRoadSigns = roadLabels
        } else {
            projectedRoadSigns = emptyList()
        }

        // Project REAL OSM driving signs (city + nationwide National Roads: police, checkpoints, tolls, cameras!)
        val cityDriveSigns = latestState.geoData?.drivingSigns.orEmpty()
        val natDriveSigns = latestState.nationalDrivingSigns
        if (latestState.showDrivingSigns && (cityDriveSigns.isNotEmpty() || natDriveSigns.isNotEmpty()) && cam.zoom >= 11.5) {
            val visBounds = map.projection.visibleRegion.latLngBounds
            val driveLabels = ArrayList<ProjectedDrivingSign>(48)
            val seenByKind = ArrayList<DrivingSignPoint>(48)
            fun tryAddSign(s: DrivingSignPoint) {
                if (s.lat !in visBounds.latitudeSouth..visBounds.latitudeNorth || s.lng !in visBounds.longitudeWest..visBounds.longitudeEast) return
                // Deduplicate same-kind signs within ~200m (e.g. city + national road_signs police overlap)
                val dupThresh = if (s.kind == DrivingSignKind.POLICE || s.kind == DrivingSignKind.CHECKPOINT || s.kind == DrivingSignKind.CAMERA || s.kind == DrivingSignKind.TOLL) 0.0022 else 0.0003
                if (seenByKind.any { it.kind == s.kind && kotlin.math.abs(it.lat - s.lat) < dupThresh && kotlin.math.abs(it.lng - s.lng) < dupThresh }) return
                seenByKind.add(s)
                val pt = map.projection.toScreenLocation(LatLng(s.lat, s.lng))
                driveLabels.add(ProjectedDrivingSign(kind = s.kind, xPx = pt.x, yPx = pt.y, value = s.value))
            }
            // Always show priority highway hazards (police, checkpoint, toll, speed camera) from z11.5+
            for (s in natDriveSigns) {
                if (driveLabels.size >= 24) break
                if (s.kind == DrivingSignKind.POLICE || s.kind == DrivingSignKind.CHECKPOINT || s.kind == DrivingSignKind.CAMERA || s.kind == DrivingSignKind.TOLL) {
                    tryAddSign(s)
                }
            }
            if (cam.zoom >= 14.5) {
                var turnCount = 0
                for (s in cityDriveSigns) {
                    if (!s.kind.isTurnSign()) continue
                    if (turnCount >= 24) break
                    val before = driveLabels.size
                    tryAddSign(s)
                    if (driveLabels.size > before) turnCount++
                }
            }
            if (cam.zoom >= 15.2) {
                for (s in cityDriveSigns) {
                    if (driveLabels.size >= 48) break
                    if (!s.kind.isTurnSign()) tryAddSign(s)
                }
                for (s in natDriveSigns) {
                    if (driveLabels.size >= 48) break
                    if (s.kind == DrivingSignKind.SPEED || s.kind == DrivingSignKind.SIGNAL || s.kind == DrivingSignKind.BUMP || s.kind == DrivingSignKind.STOP || s.kind == DrivingSignKind.CROSSWALK) {
                        tryAddSign(s)
                    }
                }
            }
            projectedDrivingSigns = driveLabels
        } else {
            projectedDrivingSigns = emptyList()
        }
    }

    LaunchedEffect(Unit) {
        val isDeepLink = latestState.initialLat != null && latestState.initialLng != null
        if (hasLocationPermission(context)) {
            locateUser(centerIfInside = !isDeepLink, autoSwitchCity = !isDeepLink)
        } else if (!isDeepLink && !hasAutoRequestedPermission) {
            hasAutoRequestedPermission = true
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        }
    }

    LaunchedEffect(mapLibreMap, activeStyle, state.userLocation, state.geoData?.manifest?.id) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val geo = state.geoData ?: return@LaunchedEffect
        val loc = state.userLocation ?: return@LaunchedEffect
        val isDeepLink = state.initialLat != null && state.initialLng != null
        if (isDeepLink || hasAutoCenteredOnUser) return@LaunchedEffect
        val b = geo.manifest.bounds
        if (loc.lat in b.south..b.north && loc.lng in b.west..b.east) {
            hasAutoCenteredOnUser = true
            flyToGoogleEarth(map, loc.lat, loc.lng, targetZoom = 17.2, targetTilt = 58.0, targetBearing = cameraBearing.toDouble())
        }
    }

    val isNavigating = state.activeRoute != null
    val hasLocPerm = hasLocationPermission(context)

    BackHandler(enabled = isMapFullscreen) { isMapFullscreen = false }

    // Hide host bottom navigation bar during active navigation, landscape, or manual fullscreen!
    LaunchedEffect(isFullscreenActive, isNavigating) {
        onFullscreenChange(isFullscreenActive || isNavigating)
    }
    DisposableEffect(Unit) {
        onDispose { onFullscreenChange(false) }
    }

    // True immersive system bars + notch/cutout full-bleed when in map fullscreen or phone landscape
    DisposableEffect(isFullscreenActive, context) {
        val window = context.findActivity()?.window ?: return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val origCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) window.attributes.layoutInDisplayCutoutMode else 0
        if (isFullscreenActive) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        onDispose {
            if (isFullscreenActive) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = origCutout
                    }
                }
            }
        }
    }

    // Keep phone screen awake during active turn-by-turn navigation (like Google Maps!)
    DisposableEffect(isNavigating, context) {
        val window = context.findActivity()?.window
        if (isNavigating) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (isNavigating) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // Rotation-vector compass sensor: active ONLY when navigating, following user, or walking (saves battery while browsing!)
    // Always turn Live Traffic OFF when leaving screen or backgrounding app to save TomTom quota
    DisposableEffect(lifecycleOwner) {
        val trafficObs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> viewModel.syncSignPrefs()
                Lifecycle.Event.ON_STOP -> viewModel.onSetShowTraffic(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(trafficObs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(trafficObs)
            viewModel.onSetShowTraffic(false)
        }
    }

    val needCompass = !state.isSimulating && (state.followUser || isNavigating || state.selectedAvatar == TravelAvatar.HUMAN)
    DisposableEffect(lifecycleOwner, context, needCompass) {
        if (!needCompass) return@DisposableEffect onDispose { }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return@DisposableEffect onDispose { }
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) ?: return@DisposableEffect onDispose { }
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var lastEmitMs = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastEmitMs < 180L) return
                lastEmitMs = now
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                SensorManager.getOrientation(rotMatrix, orientation)
                val az = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                viewModel.onUpdateCompassBearing(az)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        var registered = false
        fun start() {
            if (registered) return
            registered = true
            sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
        }
        fun stop() {
            if (!registered) return
            registered = false
            sm.unregisterListener(listener)
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                start()
            } else if (e == Lifecycle.Event.ON_PAUSE) {
                stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            stop()
        }
    }

    DisposableEffect(lifecycleOwner, isNavigating, state.isSimulating, hasLocPerm, context) {
        if (state.isSimulating || !hasLocPerm) return@DisposableEffect onDispose { }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@DisposableEffect onDispose { }
        val listener = LocationListener { loc ->
            viewModel.onUpdateUserLocation(
                lat = loc.latitude,
                lng = loc.longitude,
                bearingDeg = if (loc.hasBearing()) loc.bearing else null,
                speedMps = if (loc.hasSpeed()) loc.speed else null,
                accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else null,
                fromNetworkProvider = loc.provider == LocationManager.NETWORK_PROVIDER,
            )
        }
        var registered = false
        @SuppressLint("MissingPermission")
        fun startUpdates() {
            if (registered) return
            registered = true
            val prof = latestState.deviceProfile
            val gpsMs = if (isNavigating) (prof?.navGpsIntervalMs ?: 1_000L) else (prof?.idleGpsIntervalMs ?: 5_000L)
            val gpsM = if (isNavigating) (prof?.navGpsMinMeters ?: 2f) else (prof?.idleGpsMinMeters ?: 12f)
            runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, gpsMs, gpsM, listener) }
            // Skip redundant cell/network provider while navigating to cut battery drain!
            if (!isNavigating) {
                runCatching { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10_000L, 25f, listener) }
            }
        }
        fun stopUpdates() {
            if (!registered) return
            registered = false
            runCatching { lm.removeUpdates(listener) }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            startUpdates()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> startUpdates()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> stopUpdates()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopUpdates()
        }
    }

    // Real-time drive simulation along the exact lane-aligned S-curve (slows for turns, roundabouts & signals!)
    LaunchedEffect(state.isSimulating, state.activeRoute?.routeId, state.selectedAvatar) {
        val route = state.activeRoute ?: return@LaunchedEffect
        if (!state.isSimulating || route.points.size < 2) return@LaunchedEffect
        var segIdx = 0
        var t = 0.0
        val dtSec = 0.25
        while (segIdx < route.points.lastIndex) {
            val a = route.points[segIdx]
            val b = route.points[segIdx + 1]
            val segLen = FeaturedRoadRouter.distanceMeters(a.lat, a.lng, b.lat, b.lng).coerceAtLeast(1.0)
            val edge = route.segmentEdges.getOrNull(segIdx)
            val edgeMs = edge?.maxSpeedKmh ?: 0
            val avatar = latestState.selectedAvatar
            val baseSpeedMps = if (edgeMs in 15..90 && avatar != TravelAvatar.HUMAN && avatar != TravelAvatar.BIKE) {
                (edgeMs / 3.6) * 0.72
            } else {
                (avatar.speedMetersPerMin / 60.0).coerceAtLeast(1.4)
            }
            val remOnSeg = segLen * (1.0 - t)
            val slowFactor = when {
                avatar == TravelAvatar.HUMAN -> 1.0
                edge?.isRoundabout == true -> 0.65
                latestState.activeRoute?.nextTurn?.let { it.distanceMeters <= 38.0 && it.maneuver != ManeuverType.STRAIGHT } == true -> 0.60
                edge?.endSignalized == true && edge.isBridge.not() && remOnSeg <= 22.0 -> 0.72
                else -> 1.0
            }
            val speedMps = baseSpeedMps * slowFactor
            t += (speedMps * dtSec) / segLen
            while (t >= 1.0 && segIdx < route.points.lastIndex) {
                t -= 1.0
                segIdx += 1
            }
            if (segIdx >= route.points.lastIndex) break
            val p0 = route.points[segIdx]
            val p1 = route.points[segIdx + 1]
            val curLat = p0.lat + (p1.lat - p0.lat) * t
            val curLng = p0.lng + (p1.lng - p0.lng) * t
            val brg = route.displayBearingAt(segIdx, t).toFloat()
            viewModel.onUpdateUserLocation(curLat, curLng, brg, speedMps.toFloat(), accuracyMeters = 4f)
            delay((dtSec * 1000).toLong())
        }
        viewModel.onStopSimulation()
    }

    // Heading-up forward look-ahead camera (works for BOTH active A->B navigation AND free-driving!)
    var isRouteOverview by remember { mutableStateOf(false) }
    LaunchedEffect(
        state.followUser,
        isRouteOverview,
        state.userDisplayLocation,
        state.userLocation,
        state.userBearingDeg,
        state.activeRoute?.routeId,
        state.activeRoute?.nextTurn?.distanceMeters,
        state.liveSpeedKmh,
        isLandscape,
        isFullscreenActive,
    ) {
        if (!state.followUser || isRouteOverview) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val loc = state.userDisplayLocation ?: state.userLocation ?: return@LaunchedEffect
        val hasRoute = state.activeRoute != null
        val turnDist = state.activeRoute?.nextTurn?.distanceMeters ?: 999.0
        val nearTurn = hasRoute && turnDist <= 145.0 && state.activeRoute?.nextTurn?.maneuver != ManeuverType.STRAIGHT
        val targetZoom = when {
            nearTurn -> 17.9
            state.liveSpeedKmh >= 60.0 -> 16.2
            state.liveSpeedKmh >= 35.0 -> 16.7
            state.liveSpeedKmh >= 15.0 -> 17.2
            else -> 17.5
        }
        val targetTilt = when {
            state.cameraMode == FeaturedCameraMode.VIEW_2D -> 0.0
            nearTurn -> 66.0
            else -> 63.0
        }
        // True geographic forward look-ahead along driver's facing direction (keeps driver in lower ~28% in ANY screen mode!)
        val lookAheadM = when {
            state.cameraMode == FeaturedCameraMode.VIEW_2D -> 45.0
            isLandscape -> 80.0
            nearTurn -> 75.0
            state.liveSpeedKmh >= 60.0 -> 240.0
            state.liveSpeedKmh >= 35.0 -> 175.0
            state.liveSpeedKmh >= 15.0 -> 130.0
            else -> 95.0
        }
        val brgRad = Math.toRadians(state.userBearingDeg.toDouble())
        val cosLat = cos(Math.toRadians(loc.lat)).coerceAtLeast(0.1)
        val aheadLat = loc.lat + (lookAheadM * cos(brgRad)) / 110_540.0
        val aheadLng = loc.lng + (lookAheadM * sin(brgRad)) / (111_320.0 * cosLat)
        val targetBearing = if (state.cameraMode == FeaturedCameraMode.VIEW_2D) 0.0 else state.userBearingDeg.toDouble()
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(aheadLat, aheadLng))
                    .zoom(targetZoom)
                    .tilt(targetTilt)
                    .bearing(targetBearing)
                    .padding(0.0, 0.0, 0.0, 0.0)
                    .build(),
            ),
            if (state.isSimulating) 160 else 220,
        )
    }

    // Distance-tiered EN / KM / ZH offline voice prompts (500 m, 200 m + lane hint, 50 m, arrive — zero spam!)
    LaunchedEffect(state.activeRoute?.nextTurn, state.voiceEnabled) {
        val hint = state.activeRoute?.nextTurn ?: run {
            lastSpokenKey = null
            return@LaunchedEffect
        }
        if (!state.voiceEnabled) return@LaunchedEffect
        val bucket = when {
            hint.maneuver == ManeuverType.ARRIVE && hint.distanceMeters <= 35.0 -> "arrive"
            hint.distanceMeters <= 60.0 -> "50"
            hint.distanceMeters <= 210.0 -> "200"
            hint.distanceMeters <= 520.0 -> "500"
            else -> return@LaunchedEffect
        }
        val key = "${hint.maneuver}_${hint.streetName}_$bucket"
        if (key == lastSpokenKey) return@LaunchedEffect
        lastSpokenKey = key
        val laneNote = if (bucket == "200" && hint.lanes.size >= 2) {
            when (hint.targetLaneIdx) {
                0 -> "Use the left lane to "
                hint.lanes.lastIndex -> "Use the right lane to "
                else -> "Keep center lane to "
            }
        } else ""
        val phrase = when {
            bucket == "arrive" -> hint.instruction
            laneNote.isNotEmpty() -> "$laneNote${hint.instruction.replaceFirstChar { it.lowercase() }}"
            else -> "In ${bucket} meters, ${hint.instruction.replaceFirstChar { it.lowercase() }}"
        }
        ttsEngine?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "tovna_nav")
    }

    val lastAlertSpokenAt = remember { mutableMapOf<DrivingSignKind, Long>() }
    // Cooldown voice alert for real upcoming OSM hazards/speed limit (never spams!)
    LaunchedEffect(state.upcomingAlert?.kind, state.voiceEnabled) {
        val alert = state.upcomingAlert ?: return@LaunchedEffect
        if (!state.voiceEnabled) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val prev = lastAlertSpokenAt[alert.kind] ?: 0L
        if (now - prev < 20_000L) return@LaunchedEffect
        val phrase = when (alert.kind) {
            DrivingSignKind.SPEED -> "Slow down, speed limit ${alert.speedKmh}"
            DrivingSignKind.CAMERA -> "Speed camera ahead"
            DrivingSignKind.POLICE -> "Police ahead"
            DrivingSignKind.CHECKPOINT -> "Checkpoint ahead"
            DrivingSignKind.TOLL -> "Toll booth ahead"
            DrivingSignKind.BUMP -> "Speed bump ahead"
            DrivingSignKind.SIGNAL -> "Traffic light ahead"
            DrivingSignKind.STOP -> "Stop sign ahead"
            DrivingSignKind.CROSSWALK -> "Crosswalk ahead"
            else -> return@LaunchedEffect
        }
        lastAlertSpokenAt[alert.kind] = now
        ttsEngine?.speak(phrase, TextToSpeech.QUEUE_ADD, null, "tovna_alert")
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var destroyed = false
        val observer = LifecycleEventObserver { _, event ->
            if (destroyed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    locationCancelSignal?.cancel()
                    isLocating = false
                    mapView.onPause()
                }
                Lifecycle.Event.ON_STOP -> {
                    locationCancelSignal?.cancel()
                    isLocating = false
                    mapView.onStop()
                }
                Lifecycle.Event.ON_DESTROY -> {
                    destroyed = true
                    locationCancelSignal?.cancel()
                    mapView.onDestroy()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            locationCancelSignal?.cancel()
            if (!destroyed) {
                destroyed = true
                mapView.onPause()
                mapView.onStop()
                mapView.onDestroy()
            }
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
                isRotateGesturesEnabled = true
                isTiltGesturesEnabled = true
                isZoomGesturesEnabled = true
                isScrollGesturesEnabled = true
            }
            map.setMinZoomPreference(5.6)
            map.setMaxZoomPreference(19.0)
            map.setMaxPitchPreference(60.0)

            map.addOnCameraMoveListener {
                val now = System.currentTimeMillis()
                cameraTilt = map.cameraPosition.tilt.toFloat()
                cameraBearing = map.cameraPosition.bearing.toFloat()
                if (now - lastHudProjectMs >= 90L) {
                    lastHudProjectMs = now
                    refreshHudFromMap(map)
                }
            }
            map.addOnCameraIdleListener {
                lastHudProjectMs = System.currentTimeMillis()
                refreshHudFromMap(map)
                val c = map.cameraPosition
                val qRect = android.graphics.RectF(0f, 0f, mapView.width.toFloat(), mapView.height.toFloat())
                val khHits = map.queryRenderedFeatures(qRect, LYR_KH_ROADS_TRUNK, LYR_KH_ROADS_PRI)
                val khMinor = map.queryRenderedFeatures(qRect, "lyr-kh-roads-minor")
                val khWater = map.queryRenderedFeatures(qRect, LYR_KH_WATER)
                val ppHits = map.queryRenderedFeatures(qRect, LYR_ROAD_PRIMARY, LYR_ROAD_MINOR)
                val src = map.style?.getSourceAs<VectorSource>(SRC_CAMBODIA_BASE)
                val srcFeats = src?.querySourceFeatures(arrayOf("kh_roads"), null)?.size ?: -1
                val khSample = khHits.take(6).joinToString { "${it.getStringProperty("c")}:${it.getStringProperty("n")}" }
                android.util.Log.i("TovNaDiag", "IDLE zoom=${"%.2f".format(c.zoom)} lat=${"%.5f".format(c.target?.latitude ?: 0.0)} lng=${"%.5f".format(c.target?.longitude ?: 0.0)} pp=${ppHits.size} srcFeats=$srcFeats tp=${khHits.size} min=${khMinor.size} w=${khWater.size} [$khSample]")
                if (c.zoom >= 10.0) {
                    peerSyncNonce++
                }
            }
            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE && latestState.followUser) {
                    viewModel.onSetFollowUser(false)
                }
            }

            map.addOnMapLongClickListener { latLng ->
                if (latestState.isPickingHomeOnMap) {
                    viewModel.onSetHomeLocation(latLng.latitude, latLng.longitude)
                    Toast.makeText(context, msgHomeSaved, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.onDropPin(latLng.latitude, latLng.longitude)
                }
                true
            }

            // Tap empty map while in "Pick Home" mode saves Home immediately!
            map.addOnMapClickListener { latLng ->
                if (latestState.isPickingHomeOnMap) {
                    viewModel.onSetHomeLocation(latLng.latitude, latLng.longitude)
                    Toast.makeText(context, msgHomeSaved, Toast.LENGTH_SHORT).show()
                    return@addOnMapClickListener true
                }
                val sp = map.projection.toScreenLocation(latLng)
                val tol = 22f * density
                val tapBox = RectF(sp.x - tol, sp.y - tol, sp.x + tol, sp.y + tol)

                val pinHits = map.queryRenderedFeatures(tapBox, LYR_PLACES_PIN, LYR_PLACES_HALO)
                val placeId = pinHits.firstOrNull()?.getNumberProperty("id")?.toLong()
                if (placeId != null) {
                    latestOnSelectPlace(placeId)
                    return@addOnMapClickListener true
                }

                val poiHits = map.queryRenderedFeatures(tapBox, LYR_OSM_POIS_DOT, LYR_OSM_POIS_HALO)
                val poiId = poiHits.firstOrNull()?.getStringProperty("id")
                if (!poiId.isNullOrBlank()) {
                    latestState.geoData?.pois?.firstOrNull { it.id == poiId }?.let { poi ->
                        viewModel.onSelectPoi(poi)
                        return@addOnMapClickListener true
                    }
                }

                val provHits = map.queryRenderedFeatures(tapBox, LYR_KH_PROV_DOT, LYR_KH_PROV_HALO, LYR_KH_PROV_LABEL)
                val provId = provHits.firstOrNull()?.getStringProperty("id")
                if (!provId.isNullOrBlank()) {
                    CambodiaProvincesRegistry.byId(provId)?.let { prov ->
                        viewModel.onSelectProvince(prov)
                        return@addOnMapClickListener true
                    }
                }

                val bldgHits = map.queryRenderedFeatures(tapBox, LYR_BUILDINGS_3D, LYR_BUILDINGS_2D)
                val hit = bldgHits.firstOrNull()
                if (hit != null) {
                    val bid = hit.getStringProperty("bid").orEmpty()
                    val name = hit.getStringProperty("n").orEmpty()
                    val arch = hit.getStringProperty("k").orEmpty().ifBlank { "house" }
                    val h = hit.getNumberProperty("h")?.toDouble() ?: 6.5
                    val fl = hit.getNumberProperty("fl")?.toInt() ?: (h / 3.6).toInt().coerceAtLeast(1)
                    val hs = hit.getStringProperty("hs").orEmpty()
                    val highlightJson = """{"type":"FeatureCollection","features":[${hit.toJson()}]}"""
                    latestOnSelectBuilding(
                        SelectedBuildingInfo(
                            bid = bid.ifBlank { "v_${latLng.latitude}_${latLng.longitude}" },
                            name = name,
                            archetype = arch,
                            heightMeters = h,
                            floors = fl,
                            isMeasuredHeight = hs == "osm",
                            lat = latLng.latitude,
                            lng = latLng.longitude,
                            highlightGeoJson = highlightJson,
                        ),
                    )
                    true
                } else {
                    latestOnClearSelection()
                    false
                }
            }
            mapLibreMap = map
        }
    }

    // Load native C++ MBTiles VectorSource once per city/lighting mode (never reload when Phase-2 binary graph finishes in background!)
    LaunchedEffect(mapLibreMap, state.geoData?.manifest?.id, state.geoData?.mbtilesPath, effectiveLighting) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val geo = state.geoData ?: return@LaunchedEffect
        val p = palette

        val b = geo.manifest.bounds
        // Unlock camera target to ALL of Cambodia (25 provinces) instead of locking to 1 city box!
        map.setLatLngBoundsForCameraTarget(
            LatLngBounds.Builder()
                .include(LatLng(9.5, 101.9))
                .include(LatLng(15.2, 108.1))
                .build(),
        )

        val areaChanged = lastLoadedAreaId != null && lastLoadedAreaId != geo.manifest.id
        val focusLat = if (areaChanged) geo.manifest.defaultCenter.lat else (latestState.initialLat ?: geo.manifest.defaultCenter.lat)
        val focusLng = if (areaChanged) geo.manifest.defaultCenter.lng else (latestState.initialLng ?: geo.manifest.defaultCenter.lng)
        val hasDeepLink = !areaChanged && latestState.initialLat != null && latestState.initialLng != null
        val isFirstLoad = activeStyle == null
        // Clear old style reference immediately so city-switch updates never push onto the previous city's style
        activeStyle = null
        mountedPeerAreas.clear()

        map.setStyle(Style.Builder().fromJson(FeaturedArea3DStyle.baseStyleJson(p, latestState.cambodiaDemPath, isDark))) { style ->
            latestState.cambodiaBasePath?.let { khPath ->
                attachCambodiaBaseLayers(style, khPath, p, isDark)
            }
            style.addSource(VectorSource(SRC_CITY, "mbtiles://${geo.mbtilesPath}"))
            style.addSource(
                RasterSource(
                    SRC_SATELLITE,
                    TileSet(
                        "2.2.0",
                        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
                    ),
                    256,
                ),
            )
            style.addSource(
                GeoJsonSource(SRC_HIGHLIGHT, latestState.selectedBuilding?.highlightGeoJson ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addSource(
                GeoJsonSource(SRC_ROUTE, latestState.activeRoute?.geoJson ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addSource(
                GeoJsonSource(SRC_ROUTE_TRAVELED, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addSource(
                GeoJsonSource(SRC_ROUTE_ALT, latestState.activeRoute?.alternateRoute?.geoJson ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addSource(
                GeoJsonSource(SRC_TURN_CHEVRON, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            val initPt = latestState.userDisplayLocation ?: latestState.userLocation ?: latestState.activeRoute?.displayPoints?.firstOrNull()
            style.addSource(
                GeoJsonSource(SRC_USER, initPt?.let { pointGeoJson(it.lat, it.lng, latestState.userBearingDeg) } ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addSource(
                GeoJsonSource(
                    SRC_USER_ACCURACY,
                    latestState.userLocation?.let { accuracyCircleGeoJson(it.lat, it.lng, latestState.userAccuracyMeters) }
                        ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
                ),
            )
            style.addSource(
                GeoJsonSource(
                    SRC_VEHICLE_3D,
                    initPt?.let { createVehicle3DGeoJson(it.lat, it.lng, latestState.userBearingDeg, latestState.selectedAvatar) }
                        ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
                ),
            )
            style.addSource(
                GeoJsonSource(SRC_HOME, latestState.homeLocation?.let { pointGeoJson(it.lat, it.lng) } ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addSource(
                GeoJsonSource(SRC_DROPPED_PIN, latestState.droppedPin?.let { pointGeoJson(it.lat, it.lng) } ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )
            style.addImage(IMG_HOME_PIN, createHomePinBitmap())
            style.addImage(IMG_DROPPED_PIN, createDroppedPinBitmap())
            style.addImage(IMG_MEDIAN_SIGN, createMedianSignBitmap())
            style.addSource(
                GeoJsonSource(SRC_MEDIAN_SIGNS, geo.medianSignsGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_PLACES, FeaturedArea3DStyle.placesToGeoJson(latestState.places, isKhmer)),
            )
            style.addSource(
                GeoJsonSource(SRC_CROSSWALKS, geo.crosswalksGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_TRAFFIC_LIGHTS, geo.trafficLightsGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_TREES_3D, geo.treesGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_CITY_DETAILS, geo.worldEnv.cityDetailsGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_STREET_LAMPS, geo.worldEnv.streetLampsGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_STREET_LAMPS_POLES, geo.worldEnv.streetLampsPolesGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_STREET_LAMPS_BULBS, geo.worldEnv.streetLampsBulbsGeoJson),
            )
            style.addSource(
                GeoJsonSource(SRC_HEADLIGHT, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
            )

            // Real Esri World Imagery satellite layer (hidden in offline Vector 3D mode, visible in Sat 3D & Satellite!)
            style.addLayer(
                RasterLayer(LYR_SATELLITE, SRC_SATELLITE).apply {
                    setProperties(
                        PropertyFactory.visibility(
                            if (latestState.mapStyleMode != FeaturedMapStyleMode.VECTOR) Property.VISIBLE else Property.NONE,
                        ),
                    )
                },
            )
            // Multi-tone natural land classes (deep forest, manicured park, sunlit golden-lime farmland)
            style.addImage(
                IMG_PARK_CANOPY,
                createParkCanopyBitmap(p.forestFill, p.greenCanopyDark, p.greenCanopyLight),
            )
            style.addLayer(
                FillLayer(LYR_GREEN_FILL, SRC_CITY).apply {
                    sourceLayer = "green"
                    setProperties(
                        PropertyFactory.fillColor(
                            Expression.match(
                                Expression.get("k"),
                                Expression.literal("forest"), Expression.literal(p.forestFill),
                                Expression.literal("wood"), Expression.literal(p.forestFill),
                                Expression.literal("crop"), Expression.literal(p.cropFill),
                                Expression.literal("park"), Expression.literal(p.parkFill),
                                Expression.literal("beach"), Expression.literal(p.sandFill),
                                Expression.literal(p.greenFill),
                            ),
                        ),
                        // No hard outline along clipped city pack edges so green blends seamlessly into cambodia_base
                        PropertyFactory.fillOpacity(0.72f),
                    )
                },
            )
            // Canopy dot pattern strictly on forest/parks (never on open rice crops!)
            style.addLayer(
                FillLayer(LYR_GREEN_CANOPY, SRC_CITY).apply {
                    sourceLayer = "green"
                    minZoom = 13.0f
                    setFilter(Expression.neq(Expression.get("k"), Expression.literal("crop")))
                    setProperties(PropertyFactory.fillPattern(IMG_PARK_CANOPY), PropertyFactory.fillOpacity(0.58f))
                },
            )
            // Real OSM city surface color layer: placed BELOW kh water & roads so parks/meadows never hide rivers or streets!
            val cityDetailsLayer = FillLayer(LYR_CITY_DETAILS, SRC_CITY_DETAILS).apply {
                setProperties(
                    PropertyFactory.fillColor(
                        Expression.match(
                            Expression.get("k"),
                            Expression.literal("sand"), Expression.literal(p.sandFill),
                            Expression.literal("dirt"), Expression.literal(p.dirtFill),
                            Expression.literal("park"), Expression.literal(p.parkFill),
                            Expression.literal("wood"), Expression.literal(p.forestFill),
                            Expression.literal("pitch"), Expression.literal(p.pitchFill),
                            Expression.literal("clay_pitch"), Expression.literal(p.clayPitchFill),
                            Expression.literal("meadow"), Expression.literal(p.cropFill),
                            Expression.literal(p.greenFill),
                        ),
                    ),
                    PropertyFactory.fillOpacity(0.88f),
                )
            }
            if (style.getLayer(LYR_KH_WATER) != null) {
                style.addLayerBelow(cityDetailsLayer, LYR_KH_WATER)
            } else if (style.getLayer("lyr-kh-roads-track") != null) {
                style.addLayerBelow(cityDetailsLayer, "lyr-kh-roads-track")
            } else {
                style.addLayer(cityDetailsLayer)
            }
            // Archaeological grounds (below water & roads)
            val siteFillLayer = FillLayer(LYR_SITE_FILL, SRC_CITY).apply {
                sourceLayer = "sites"
                setProperties(PropertyFactory.fillColor(p.siteFill), PropertyFactory.fillOpacity(0.88f))
            }
            val siteOutlineLayer = LineLayer(LYR_SITE_OUTLINE, SRC_CITY).apply {
                sourceLayer = "sites"
                setProperties(PropertyFactory.lineColor(p.siteOutline), PropertyFactory.lineWidth(1.4f))
            }
            if (style.getLayer(LYR_KH_WATER) != null) {
                style.addLayerBelow(siteFillLayer, LYR_KH_WATER)
                style.addLayerBelow(siteOutlineLayer, LYR_KH_WATER)
            } else {
                style.addLayer(siteFillLayer)
                style.addLayer(siteOutlineLayer)
            }
            // Sandy riverbank shoreline rim underneath water edges (only close up to avoid clipped bbox edges)
            val waterBelowAnchor = if (style.getLayer(LYR_KH_BORDERS) != null) LYR_KH_BORDERS else null
            fun addWaterLayer(layer: org.maplibre.android.style.layers.Layer) {
                if (waterBelowAnchor != null && style.getLayer(waterBelowAnchor) != null) {
                    style.addLayerBelow(layer, waterBelowAnchor)
                } else {
                    style.addLayer(layer)
                }
            }
            val unifiedWaterColor = Expression.interpolate(
                Expression.linear(),
                Expression.zoom(),
                Expression.stop(13.5, p.waterFill),
                Expression.stop(17.5, p.waterShallow),
            )
            addWaterLayer(
                LineLayer(LYR_WATER_SAND_BANK, SRC_CITY).apply {
                    sourceLayer = "water_polys"
                    minZoom = 14.2f
                    setProperties(
                        PropertyFactory.lineColor(p.sandFill),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11, 2.5f), Expression.stop(15, 7.5f), Expression.stop(18, 16.0f)),
                        ),
                        PropertyFactory.lineOpacity(0.90f),
                    )
                },
            )
            // Water moats, rivers & lakes (consistent color with cambodia_base kh_water so city borders never show color seams!)
            addWaterLayer(
                FillLayer(LYR_WATER_FILL, SRC_CITY).apply {
                    sourceLayer = "water_polys"
                    setProperties(
                        PropertyFactory.fillColor(unifiedWaterColor),
                        PropertyFactory.fillOpacity(0.97f),
                    )
                },
            )
            // Embankment inner drop shadow along river/moat shorelines
            addWaterLayer(
                LineLayer(LYR_WATER_BANK_SHADOW, SRC_CITY).apply {
                    sourceLayer = "water_polys"
                    minZoom = 12.0f
                    setProperties(
                        PropertyFactory.lineColor(p.waterBankShadow),
                        PropertyFactory.lineBlur(4.0f),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12, 3.0f), Expression.stop(16, 10.0f), Expression.stop(18, 18.0f)),
                        ),
                        PropertyFactory.lineTranslate(arrayOf(2.5f, 3.0f)),
                        PropertyFactory.lineTranslateAnchor(Property.LINE_TRANSLATE_ANCHOR_MAP),
                        PropertyFactory.lineOpacity(if (isDark) 0.56f else 0.30f),
                    )
                },
            )
            addWaterLayer(
                LineLayer(LYR_WATER_OUTLINE, SRC_CITY).apply {
                    sourceLayer = "water_polys"
                    minZoom = 15.0f
                    setProperties(PropertyFactory.lineColor(p.waterOutline), PropertyFactory.lineWidth(1.0f), PropertyFactory.lineOpacity(0.42f))
                },
            )
            addWaterLayer(
                LineLayer(LYR_WATER_LINES, SRC_CITY).apply {
                    sourceLayer = "water_lines"
                    setFilter(Expression.eq(Expression.get("w"), Expression.literal("river")))
                    setProperties(
                        PropertyFactory.lineColor(unifiedWaterColor),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(11, 2.2f),
                                Expression.stop(14, 5.5f),
                                Expression.stop(16, 10.0f),
                                Expression.stop(18, 16.0f),
                            ),
                        ),
                    )
                },
            )
            addWaterLayer(
                LineLayer("lyr-water-canals", SRC_CITY).apply {
                    sourceLayer = "water_lines"
                    minZoom = 13.0f
                    setFilter(Expression.neq(Expression.get("w"), Expression.literal("river")))
                    setProperties(
                        PropertyFactory.lineColor(unifiedWaterColor),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(13, 1.2f),
                                Expression.stop(16, 3.0f),
                                Expression.stop(18, 5.5f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.88f),
                    )
                },
            )
            // Register crisp painted lane arrow images (right-hand traffic arrows flat on asphalt!)
            style.addImage(IMG_ARROW_S, createLaneArrowBitmap("s", p.roadLaneMark))
            style.addImage(IMG_ARROW_L, createLaneArrowBitmap("l", p.roadLaneMark))
            style.addImage(IMG_ARROW_R, createLaneArrowBitmap("r", p.roadLaneMark))
            style.addImage(IMG_ARROW_SL, createLaneArrowBitmap("sl", p.roadLaneMark))
            style.addImage(IMG_ARROW_SR, createLaneArrowBitmap("sr", p.roadLaneMark))
            style.addImage(IMG_ARROW_LR, createLaneArrowBitmap("lr", p.roadLaneMark))

            // Pedestrian walkways, riverfront promenades, Angkor trails & plazas (real OSM walkways)
            style.addLayer(
                FillLayer(LYR_WALKWAY_PLAZAS, SRC_CITY).apply {
                    sourceLayer = "walkways"
                    minZoom = 13.5f
                    setFilter(Expression.eq(Expression.geometryType(), Expression.literal("Polygon")))
                    setProperties(
                        PropertyFactory.fillColor(p.walkwayFill),
                        PropertyFactory.fillOutlineColor(p.walkwayEdge),
                        PropertyFactory.fillOpacity(0.92f),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_WALKWAY_CASING, SRC_CITY).apply {
                    sourceLayer = "walkways"
                    minZoom = 14.0f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.geometryType(), Expression.literal("LineString")),
                            Expression.neq(Expression.get("k"), Expression.literal("steps")),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.walkwayFill),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(14, 1.4f),
                                Expression.stop(16, 2.8f),
                                Expression.stop(19, 14.5f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.88f),
                    )
                },
            )
            // Crisp dashed walking line (footway / path / pedestrian / living_street)
            style.addLayer(
                LineLayer(LYR_WALKWAY_LINE, SRC_CITY).apply {
                    sourceLayer = "walkways"
                    minZoom = 14.2f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.geometryType(), Expression.literal("LineString")),
                            Expression.neq(Expression.get("k"), Expression.literal("steps")),
                            Expression.neq(Expression.get("br"), Expression.literal(1)),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.walkwayLine),
                        PropertyFactory.lineDasharray(arrayOf(1.6f, 1.9f)),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(14.2, 0.7f),
                                Expression.stop(16.5, 1.25f),
                                Expression.stop(19, 2.1f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.76f),
                    )
                },
            )
            // Footbridge walkways crossing rivers/moats stay visible over water
            style.addLayer(
                LineLayer(LYR_WALKWAY_BRIDGE, SRC_CITY).apply {
                    sourceLayer = "walkways"
                    minZoom = 13.8f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.geometryType(), Expression.literal("LineString")),
                            Expression.eq(Expression.get("br"), Expression.literal(1)),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.walkwayLine),
                        PropertyFactory.lineDasharray(arrayOf(1.4f, 1.4f)),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(14, 1.0f),
                                Expression.stop(17, 2.0f),
                                Expression.stop(19, 3.0f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.92f),
                    )
                },
            )
            // Steps rendered as tight stair-tick dashes
            style.addLayer(
                LineLayer(LYR_WALKWAY_STEPS, SRC_CITY).apply {
                    sourceLayer = "walkways"
                    minZoom = 15.0f
                    setFilter(Expression.eq(Expression.get("k"), Expression.literal("steps")))
                    setProperties(
                        PropertyFactory.lineColor(p.walkwayLine),
                        PropertyFactory.lineDasharray(arrayOf(0.55f, 0.75f)),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(15, 1.8f),
                                Expression.stop(18, 3.8f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.85f),
                    )
                },
            )

            // Exact real-life 1 / 2 / 3-lane meter-locked Web Mercator widths (shared by Ground, Layer 1 & Layer 2 bridges!)
            val lnNum = Expression.coalesce(Expression.toNumber(Expression.get("ln")), Expression.literal(2.0))
            val isTwoWay = Expression.all(
                Expression.neq(Expression.get("ow"), Expression.literal(1)),
                Expression.neq(Expression.get("ow"), Expression.literal(-1)),
            )
            val isOneWay = Expression.any(
                Expression.eq(Expression.get("ow"), Expression.literal(1)),
                Expression.eq(Expression.get("ow"), Expression.literal(-1)),
            )
            fun deckWidthExpr(pad11: Float, pad15: Float, pad19: Float) = Expression.interpolate(
                Expression.exponential(2.0f),
                Expression.zoom(),
                Expression.stop(
                    11,
                    Expression.switchCase(
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), isTwoWay), Expression.literal(2.5f + pad11),
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.eq(lnNum, Expression.literal(1.0))), Expression.literal(1.4f + pad11),
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.gte(lnNum, Expression.literal(3.0))), Expression.literal(2.6f + pad11),
                        Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.literal(2.1f + pad11),
                        Expression.eq(Expression.get("t"), Expression.literal(2)), Expression.literal(1.8f + pad11),
                        Expression.literal(1.2f + pad11),
                    ),
                ),
                Expression.stop(
                    15,
                    Expression.switchCase(
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), isTwoWay), Expression.literal(5.98f + pad15),
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.eq(lnNum, Expression.literal(1.0))), Expression.literal(2.22f + pad15),
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.gte(lnNum, Expression.literal(3.0))), Expression.literal(5.55f + pad15),
                        Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.literal(4.06f + pad15),
                        Expression.eq(Expression.get("t"), Expression.literal(2)), Expression.literal(3.85f + pad15),
                        Expression.literal(2.35f + pad15),
                    ),
                ),
                Expression.stop(
                    19,
                    Expression.switchCase(
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), isTwoWay), Expression.literal(95.7f + pad19),
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.eq(lnNum, Expression.literal(1.0))), Expression.literal(35.5f + pad19),
                        Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.gte(lnNum, Expression.literal(3.0))), Expression.literal(88.9f + pad19),
                        Expression.eq(Expression.get("t"), Expression.literal(1)), Expression.literal(65.0f + pad19),
                        Expression.eq(Expression.get("t"), Expression.literal(2)), Expression.literal(61.5f + pad19),
                        Expression.literal(37.6f + pad19),
                    ),
                ),
            )

            // Junction-cleared lane markings helper (reads `lane_lines` filtered by lv=0/1/2 — stops cleanly before every junction!)
            fun addLaneMarkingsForLevel(lv: Int, prefix: String) {
                val lvExpr = Expression.eq(Expression.get("lv"), Expression.literal(lv))
                val secF = Expression.all(lvExpr, Expression.eq(Expression.get("t"), Expression.literal(2)))
                val twoWayF = Expression.all(lvExpr, Expression.eq(Expression.get("t"), Expression.literal(1)), isTwoWay)
                val ow2F = Expression.all(lvExpr, Expression.eq(Expression.get("t"), Expression.literal(1)), isOneWay, Expression.eq(lnNum, Expression.literal(2.0)))
                val ow3F = Expression.all(lvExpr, Expression.eq(Expression.get("t"), Expression.literal(1)), isOneWay, Expression.gte(lnNum, Expression.literal(3.0)))
                val owMultiF = Expression.all(lvExpr, Expression.eq(Expression.get("t"), Expression.literal(1)), isOneWay, Expression.neq(lnNum, Expression.literal(1.0)))

                fun mOff(z15: Float, z19: Float) = Expression.interpolate(
                    Expression.exponential(2.0f), Expression.zoom(), Expression.stop(15, z15), Expression.stop(19, z19),
                )
                fun owEdgeOff(sign: Float) = Expression.interpolate(
                    Expression.exponential(2.0f),
                    Expression.zoom(),
                    Expression.stop(15, Expression.switchCase(Expression.gte(lnNum, Expression.literal(3.0)), Expression.literal(sign * 2.45f), Expression.literal(sign * 1.75f))),
                    Expression.stop(19, Expression.switchCase(Expression.gte(lnNum, Expression.literal(3.0)), Expression.literal(sign * 39.2f), Expression.literal(sign * 28.0f))),
                )

                val idSec = if (lv == 0) LYR_ROAD_LANE_SEC else "$prefix-sec-dash"
                val idSecEL = if (lv == 0) LYR_ROAD_SEC_EDGE_LEFT else "$prefix-sec-edge-l"
                val idSecER = if (lv == 0) LYR_ROAD_SEC_EDGE_RIGHT else "$prefix-sec-edge-r"
                val idMedL = if (lv == 0) LYR_ROAD_MEDIAN else "$prefix-med-l"
                val idMedR = if (lv == 0) LYR_ROAD_MEDIAN_RIGHT else "$prefix-med-r"
                val idOw = if (lv == 0) "lyr-road-lane-oneway" else "$prefix-ow-dash"
                val idOw3L = if (lv == 0) "lyr-road-ow3-l" else "$prefix-ow3-l"
                val idOw3R = if (lv == 0) "lyr-road-ow3-r" else "$prefix-ow3-r"
                val idOwEL = if (lv == 0) LYR_ROAD_OW_EDGE_LEFT else "$prefix-ow-edge-l"
                val idOwER = if (lv == 0) LYR_ROAD_OW_EDGE_RIGHT else "$prefix-ow-edge-r"
                val idLnL = if (lv == 0) LYR_ROAD_LANE_LEFT else "$prefix-lane-l"
                val idLnR = if (lv == 0) LYR_ROAD_LANE_RIGHT else "$prefix-lane-r"
                val idEdL = if (lv == 0) LYR_ROAD_EDGE_LEFT else "$prefix-edge-l"
                val idEdR = if (lv == 0) LYR_ROAD_EDGE_RIGHT else "$prefix-edge-r"
                val secDashF = Expression.all(secF, Expression.any(isTwoWay, Expression.neq(lnNum, Expression.literal(1.0))))

                // Secondary 2-lane center dash (skip single-lane one-way)
                style.addLayer(LineLayer(idSec, SRC_CITY).apply {
                    sourceLayer = "lane_lines"; minZoom = 15.0f; setFilter(secDashF)
                    setProperties(PropertyFactory.lineColor(p.roadLaneMark), PropertyFactory.lineDasharray(arrayOf(2.8f, 3.6f)), PropertyFactory.lineWidth(0.95f), PropertyFactory.lineOpacity(0.76f))
                })
                // Secondary 2-lane crisp white outer shoulder lines (+/-3.95 m)
                listOf(idSecEL to -1f, idSecER to 1f).forEach { (id, sgn) ->
                    style.addLayer(LineLayer(id, SRC_CITY).apply {
                        sourceLayer = "lane_lines"; minZoom = 15.4f; setFilter(secDashF)
                        setProperties(
                            PropertyFactory.lineColor(p.roadLaneMark),
                            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(15.4, 0.55f), Expression.stop(19, 1.35f))),
                            PropertyFactory.lineOffset(mOff(sgn * 1.69f, sgn * 27.0f)),
                            PropertyFactory.lineOpacity(0.68f),
                        )
                    })
                }
                // Two-way primary: double solid amber-yellow center (+/-0.42 m)
                listOf(idMedL to -1f, idMedR to 1f).forEach { (id, sgn) ->
                    style.addLayer(LineLayer(id, SRC_CITY).apply {
                        sourceLayer = "lane_lines"; minZoom = 14.8f; setFilter(twoWayF)
                        setProperties(
                            PropertyFactory.lineColor(p.roadMedianYellow),
                            PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(15, 0.72f), Expression.stop(18, 1.4f), Expression.stop(19, 1.85f))),
                            PropertyFactory.lineOffset(mOff(sgn * 0.18f, sgn * 2.87f)),
                            PropertyFactory.lineOpacity(0.96f),
                        )
                    })
                }
                // One-way 2-lane center white dash
                style.addLayer(LineLayer(idOw, SRC_CITY).apply {
                    sourceLayer = "lane_lines"; minZoom = 15.0f; setFilter(ow2F)
                    setProperties(PropertyFactory.lineColor(p.roadLaneMark), PropertyFactory.lineDasharray(arrayOf(3.2f, 3.6f)), PropertyFactory.lineWidth(1.05f), PropertyFactory.lineOpacity(0.84f))
                })
                // One-way 3-lane twin white dashes (+/-2.15 m — Hun Sen Blvd & Morodok Techo roundabout!)
                listOf(idOw3L to -1f, idOw3R to 1f).forEach { (id, sgn) ->
                    style.addLayer(LineLayer(id, SRC_CITY).apply {
                        sourceLayer = "lane_lines"; minZoom = 15.0f; setFilter(ow3F)
                        setProperties(PropertyFactory.lineColor(p.roadLaneMark), PropertyFactory.lineDasharray(arrayOf(3.2f, 3.6f)), PropertyFactory.lineWidth(1.05f), PropertyFactory.lineOffset(mOff(sgn * 0.92f, sgn * 14.7f)), PropertyFactory.lineOpacity(0.86f))
                    })
                }
                // One-way multi-lane crisp subtle solid white outer shoulder lines
                listOf(idOwEL to -1f, idOwER to 1f).forEach { (id, sgn) ->
                    style.addLayer(LineLayer(id, SRC_CITY).apply {
                        sourceLayer = "lane_lines"; minZoom = 15.2f; setFilter(owMultiF)
                        setProperties(PropertyFactory.lineColor(p.roadLaneMark), PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(15, 0.55f), Expression.stop(19, 1.15f))), PropertyFactory.lineOffset(owEdgeOff(sgn)), PropertyFactory.lineOpacity(0.62f))
                    })
                }
                // Two-way primary: inner dashed white lane dividers (+/-3.35 m) & outer white shoulder lines (+/-6.25 m)
                listOf(idLnL to -1f, idLnR to 1f).forEach { (id, sgn) ->
                    style.addLayer(LineLayer(id, SRC_CITY).apply {
                        sourceLayer = "lane_lines"; minZoom = 15.0f; setFilter(twoWayF)
                        setProperties(PropertyFactory.lineColor(p.roadLaneMark), PropertyFactory.lineDasharray(arrayOf(3.2f, 3.6f)), PropertyFactory.lineWidth(1.1f), PropertyFactory.lineOffset(mOff(sgn * 1.43f, sgn * 22.9f)), PropertyFactory.lineOpacity(0.88f))
                    })
                }
                listOf(idEdL to -1f, idEdR to 1f).forEach { (id, sgn) ->
                    style.addLayer(LineLayer(id, SRC_CITY).apply {
                        sourceLayer = "lane_lines"; minZoom = 15.0f; setFilter(twoWayF)
                        setProperties(PropertyFactory.lineColor(p.roadLaneMark), PropertyFactory.lineWidth(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(15, 0.8f), Expression.stop(19, 1.65f))), PropertyFactory.lineOffset(mOff(sgn * 2.67f, sgn * 42.7f)), PropertyFactory.lineOpacity(0.88f))
                    })
                }
            }

            // Painted right-hand-traffic directional & turn lane arrows (flat on road asphalt!)
            fun addLaneArrowsForLevel(lv: Int, layerId: String) {
                style.addLayer(
                    SymbolLayer(layerId, SRC_CITY).apply {
                        sourceLayer = "lane_arrows"
                        minZoom = 15.2f
                        setFilter(Expression.eq(Expression.get("lv"), Expression.literal(lv)))
                        setProperties(
                            PropertyFactory.iconImage(
                                Expression.match(
                                    Expression.get("ak"),
                                    Expression.literal("l"), Expression.literal(IMG_ARROW_L),
                                    Expression.literal("r"), Expression.literal(IMG_ARROW_R),
                                    Expression.literal("sl"), Expression.literal(IMG_ARROW_SL),
                                    Expression.literal("sr"), Expression.literal(IMG_ARROW_SR),
                                    Expression.literal("lr"), Expression.literal(IMG_ARROW_LR),
                                    Expression.literal(IMG_ARROW_S),
                                ),
                            ),
                            PropertyFactory.iconRotate(Expression.toNumber(Expression.get("rot"))),
                            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                            PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_CENTER),
                            PropertyFactory.iconAllowOverlap(true),
                            PropertyFactory.iconIgnorePlacement(true),
                            PropertyFactory.iconSize(
                                Expression.interpolate(
                                    Expression.exponential(2.0f),
                                    Expression.zoom(),
                                    Expression.stop(15, 0.052f),
                                    Expression.stop(19, 0.83f),
                                ),
                            ),
                            PropertyFactory.iconOpacity(
                                Expression.interpolate(
                                    Expression.linear(),
                                    Expression.zoom(),
                                    Expression.stop(15.2, 0.0f),
                                    Expression.stop(16.0, 0.86f),
                                    Expression.stop(18.5, 0.92f),
                                ),
                            ),
                        )
                    },
                )
            }

            // LAYER 0: Ground roads (sidewalk rim -> curb hairline -> 1/2/3-lane meter-locked asphalt!)
            style.addLayer(
                LineLayer(LYR_ROAD_SIDEWALK, SRC_CITY).apply {
                    sourceLayer = "roads"
                    minZoom = 14.0f
                    setProperties(
                        PropertyFactory.lineColor(p.roadSidewalk),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(deckWidthExpr(pad11 = 1.4f, pad15 = 2.4f, pad19 = 26.0f)),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_ROAD_CASING, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setProperties(
                        PropertyFactory.lineColor(p.roadCasing),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(deckWidthExpr(pad11 = 0.7f, pad15 = 0.95f, pad19 = 9.0f)),
                    )
                },
            )
            // Minor streets (5.5 m) + ochre-brown dirt/sand roads
            style.addLayer(
                LineLayer(LYR_ROAD_MINOR, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(Expression.eq(Expression.get("t"), Expression.literal(3)))
                    setProperties(
                        PropertyFactory.lineColor(Expression.switchCase(Expression.eq(Expression.get("sf"), Expression.literal("dirt")), Expression.literal("#A67B5B"), Expression.literal(p.roadMinor))),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(deckWidthExpr(0f, 0f, 0f)),
                    )
                },
            )
            // Secondary roads (9.0 m)
            style.addLayer(
                LineLayer(LYR_ROAD_SECONDARY, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(Expression.eq(Expression.get("t"), Expression.literal(2)))
                    setProperties(
                        PropertyFactory.lineColor(p.roadSecondary),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(deckWidthExpr(0f, 0f, 0f)),
                    )
                },
            )
            // Primary TWO-WAY boulevards (14.0 m)
            style.addLayer(
                LineLayer(LYR_ROAD_PRIMARY, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), isTwoWay))
                    setProperties(
                        PropertyFactory.lineColor(p.roadPrimary),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(deckWidthExpr(0f, 0f, 0f)),
                    )
                },
            )
            // Primary ONE-WAY carriageways (1-lane 5.2 m, 2-lane 9.5 m, 3-lane 13.0 m!)
            style.addLayer(
                LineLayer("lyr-road-primary-ow", SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(Expression.all(Expression.eq(Expression.get("t"), Expression.literal(1)), isOneWay))
                    setProperties(
                        PropertyFactory.lineColor(p.roadPrimary),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(deckWidthExpr(0f, 0f, 0f)),
                    )
                },
            )
            // Ground-level junction-cleared lane markings, zebra crosswalks, stop bars & directional arrows (lv = 0)
            addLaneMarkingsForLevel(lv = 0, prefix = "lyr-road")
            style.addLayer(
                FillLayer(LYR_CROSSWALKS, SRC_CITY).apply {
                    sourceLayer = "crosswalks"
                    minZoom = 14.8f
                    setProperties(
                        PropertyFactory.fillColor(p.roadLaneMark),
                        PropertyFactory.fillOpacity(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(14.8, 0.0f),
                                Expression.stop(15.6, 0.90f),
                            ),
                        ),
                    )
                },
            )
            style.addLayer(
                FillLayer(LYR_STOP_BARS, SRC_CITY).apply {
                    sourceLayer = "stop_bars"
                    minZoom = 15.0f
                    setProperties(
                        PropertyFactory.fillColor(p.roadLaneMark),
                        PropertyFactory.fillOpacity(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(15.0, 0.0f),
                                Expression.stop(15.8, 0.92f),
                            ),
                        ),
                    )
                },
            )
            addLaneArrowsForLevel(lv = 0, layerId = LYR_ROAD_ARROWS)

            // Option A+ (Bold 2.5D Viaducts):
            // Viewport-locked tapered 3-step concrete side walls + ground contact AO + strong SW-sun NE cast shadows!
            // 100% connected everywhere (zero cliffs, zero floating ends, zero broken curves!).
            fun addLayeredBridge(
                lv: Int,
                sourceLayerName: String,
                aoOffset: Array<Float>,
                aoBlur: Float,
                aoOpacity: Float,
                shadowOffset: Array<Float>,
                shadowBlur: Float,
                shadowOpacity: Float,
                skirtStepPx: Float,
                skirtColors: Triple<String, String, String>,
                casingHex: String,
                deckHex: String,
            ) {
                val prefix = "lyr-bridge-l$lv"
                val shadowColor = if (isDark) "#00040A" else "#0F172A"
                // 1) Bold sun-locked NE cast shadow (map-anchored opposite the SW 225 deg sun!)
                style.addLayer(
                    LineLayer("$prefix-shadow", SRC_CITY).apply {
                        sourceLayer = sourceLayerName
                        minZoom = 12.0f
                        setProperties(
                            PropertyFactory.lineColor(shadowColor),
                            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                            PropertyFactory.lineWidth(deckWidthExpr(pad11 = 1.8f, pad15 = 3.2f, pad19 = 20.0f)),
                            PropertyFactory.lineBlur(shadowBlur),
                            PropertyFactory.lineOpacity(shadowOpacity),
                            PropertyFactory.lineTranslate(shadowOffset),
                            PropertyFactory.lineTranslateAnchor(Property.LINE_TRANSLATE_ANCHOR_MAP),
                        )
                    },
                )
                // 2) Tight dark contact AO directly beneath the concrete viaduct wall (viewport-downward!)
                style.addLayer(
                    LineLayer("$prefix-ao", SRC_CITY).apply {
                        sourceLayer = sourceLayerName
                        minZoom = 13.2f
                        setProperties(
                            PropertyFactory.lineColor(shadowColor),
                            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                            PropertyFactory.lineWidth(deckWidthExpr(pad11 = 1.6f, pad15 = 2.8f, pad19 = 19.0f)),
                            PropertyFactory.lineBlur(aoBlur),
                            PropertyFactory.lineOpacity(aoOpacity),
                            PropertyFactory.lineTranslate(aoOffset),
                            PropertyFactory.lineTranslateAnchor(Property.LINE_TRANSLATE_ANCHOR_VIEWPORT),
                        )
                    },
                )
                // 3) Tapered 3-step concrete box-girder side walls (always drop straight downward on screen!)
                val skirtSpecs = listOf(
                    Triple("$prefix-skirt-3", skirtColors.first, Triple(0.8f, 1.4f, 15.2f) to (skirtStepPx * 3f)),
                    Triple("$prefix-skirt-2", skirtColors.second, Triple(1.0f, 1.7f, 16.4f) to (skirtStepPx * 2f)),
                    Triple("$prefix-skirt-1", skirtColors.third, Triple(1.1f, 1.9f, 17.2f) to skirtStepPx),
                )
                for ((layerId, hex, widthAndDrop) in skirtSpecs) {
                    val (pads, dropPx) = widthAndDrop
                    style.addLayer(
                        LineLayer(layerId, SRC_CITY).apply {
                            sourceLayer = sourceLayerName
                            minZoom = 13.2f
                            setProperties(
                                PropertyFactory.lineColor(hex),
                                PropertyFactory.lineCap(Property.LINE_CAP_BUTT),
                                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                                PropertyFactory.lineWidth(deckWidthExpr(pad11 = pads.first, pad15 = pads.second, pad19 = pads.third)),
                                PropertyFactory.lineTranslate(arrayOf(0.0f, dropPx)),
                                PropertyFactory.lineTranslateAnchor(Property.LINE_TRANSLATE_ANCHOR_VIEWPORT),
                            )
                        },
                    )
                }
                // 4) Crisp sunlit concrete parapet rim
                style.addLayer(
                    LineLayer("$prefix-casing", SRC_CITY).apply {
                        sourceLayer = sourceLayerName
                        minZoom = 11.5f
                        setProperties(
                            PropertyFactory.lineColor(casingHex),
                            PropertyFactory.lineCap(Property.LINE_CAP_BUTT),
                            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                            PropertyFactory.lineWidth(deckWidthExpr(pad11 = 1.2f, pad15 = 2.0f, pad19 = 17.5f)),
                        )
                    },
                )
                // 5) Altitude-lit asphalt bridge deck (higher decks catch slightly more skylight!)
                style.addLayer(
                    LineLayer("$prefix-deck", SRC_CITY).apply {
                        sourceLayer = sourceLayerName
                        minZoom = 11.5f
                        setProperties(
                            PropertyFactory.lineColor(deckHex),
                            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                            PropertyFactory.lineWidth(deckWidthExpr(0f, 0f, 0f)),
                        )
                    },
                )
                addLaneMarkingsForLevel(lv = lv, prefix = prefix)
                addLaneArrowsForLevel(lv = lv, layerId = "$prefix-arrows")
            }

            addLayeredBridge(
                lv = 1,
                sourceLayerName = "bridge_l1",
                aoOffset = arrayOf(2.0f, 16.0f),
                aoBlur = 4.2f,
                aoOpacity = if (isDark) 0.72f else 0.44f,
                shadowOffset = arrayOf(22.0f, -18.0f),
                shadowBlur = 3.8f,
                shadowOpacity = if (isDark) 0.86f else 0.64f,
                skirtStepPx = 4.6f,
                skirtColors = if (isDark) {
                    Triple("#1F2833", "#344150", "#4A596A")
                } else {
                    Triple("#586675", "#8896A6", "#B8C3CF")
                },
                casingHex = if (isDark) "#62778E" else "#E2E8F0",
                deckHex = if (isDark) "#1D2631" else "#404954",
            )
            addLayeredBridge(
                lv = 2,
                sourceLayerName = "bridge_l2",
                aoOffset = arrayOf(3.0f, 27.0f),
                aoBlur = 5.4f,
                aoOpacity = if (isDark) 0.78f else 0.52f,
                shadowOffset = arrayOf(38.0f, -31.0f),
                shadowBlur = 4.6f,
                shadowOpacity = if (isDark) 0.88f else 0.72f,
                skirtStepPx = 8.0f,
                skirtColors = if (isDark) {
                    Triple("#25303D", "#3D4C5E", "#56687C")
                } else {
                    Triple("#607080", "#96A4B3", "#C6D0DA")
                },
                casingHex = if (isDark) "#758CA5" else "#F1F5F9",
                deckHex = if (isDark) "#24303E" else "#4A5461",
            )
            // Glowing warm boulevard street lamps (road light pools directly beneath lamp heads!)
            style.addLayer(
                CircleLayer(LYR_STREET_LAMPS_GLOW, SRC_STREET_LAMPS).apply {
                    minZoom = 12.0f
                    setProperties(
                        PropertyFactory.circleColor(p.streetLampGlow),
                        PropertyFactory.circleBlur(0.92f),
                        PropertyFactory.circleRadius(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(12, 10.0f),
                                Expression.stop(15, 22.0f),
                                Expression.stop(18, 42.0f),
                            ),
                        ),
                        PropertyFactory.circleOpacity(0.32f * p.cityGlowIntensity),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP),
                        PropertyFactory.visibility(if (p.cityGlowIntensity > 0.05f && latestState.showCityLights) Property.VISIBLE else Property.NONE),
                    )
                },
            )
            style.addLayer(
                CircleLayer(LYR_STREET_LAMPS_CORE, SRC_STREET_LAMPS).apply {
                    minZoom = 13.0f
                    setProperties(
                        PropertyFactory.circleColor(p.streetLampCore),
                        PropertyFactory.circleBlur(0.45f),
                        PropertyFactory.circleRadius(
                            Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(13, 2.0f), Expression.stop(17, 5.5f)),
                        ),
                        PropertyFactory.circleOpacity(0.76f * p.cityGlowIntensity),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP),
                        PropertyFactory.visibility(if (p.cityGlowIntensity > 0.05f && latestState.showCityLights) Property.VISIBLE else Property.NONE),
                    )
                },
            )
            // 3D curb-side street lamp poles, road-facing cantilever arms & lit/unlit LED bulbs!
            style.addLayer(
                FillExtrusionLayer(LYR_STREET_LAMPS_POLES, SRC_STREET_LAMPS_POLES).apply {
                    minZoom = 14.5f
                    setProperties(
                        PropertyFactory.fillExtrusionColor(Expression.get("c")),
                        PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
                        PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("mh"))),
                        PropertyFactory.fillExtrusionOpacity(0.98f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            style.addLayer(
                FillExtrusionLayer(LYR_STREET_LAMPS_BULBS, SRC_STREET_LAMPS_BULBS).apply {
                    minZoom = 14.5f
                    setProperties(
                        PropertyFactory.fillExtrusionColor(if (isDark && latestState.showCityLights) "#FEF08A" else "#CBD5E1"),
                        PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
                        PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("mh"))),
                        PropertyFactory.fillExtrusionOpacity(0.99f),
                    )
                },
            )
            // Warm vehicle headlight beam cone at night
            style.addLayer(
                FillLayer(LYR_HEADLIGHT, SRC_HEADLIGHT).apply {
                    setProperties(
                        PropertyFactory.fillColor("#FEF08A"),
                        PropertyFactory.fillOpacity(0.24f * p.cityGlowIntensity),
                        PropertyFactory.visibility(if (effectiveLighting != EffectiveLighting.DAY && latestState.showCityLights) Property.VISIBLE else Property.NONE),
                    )
                },
            )
            // 3D curb-snapped cantilevered traffic light poles & animated Red/Amber/Green signal heads!
            style.addLayer(
                FillExtrusionLayer(LYR_TRAFFIC_LIGHTS_3D, SRC_TRAFFIC_LIGHTS).apply {
                    minZoom = 14.8f
                    setProperties(
                        PropertyFactory.fillExtrusionColor(Expression.get("c")),
                        PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
                        PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("mh"))),
                        PropertyFactory.fillExtrusionOpacity(0.98f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            // Strictly off-road 3D park & forest trees (low-poly hexagonal bark trunk + 2-tier sunlit green canopy)
            style.addLayer(
                FillExtrusionLayer(LYR_TREES_3D, SRC_TREES_3D).apply {
                    minZoom = 13.8f
                    setProperties(
                        PropertyFactory.fillExtrusionColor(Expression.get("c")),
                        PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
                        PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("mh"))),
                        PropertyFactory.fillExtrusionOpacity(0.97f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            // Raised thin outer concrete parapet walls ONLY (bold 2.6 m silhouette + road asphalt stays 100% continuous inside!)
            style.addLayer(
                FillExtrusionLayer(LYR_BRIDGES_3D, SRC_CITY).apply {
                    sourceLayer = "bridges"
                    minZoom = 12.0f
                    setFilter(Expression.eq(Expression.get("p"), Expression.literal("rail")))
                    setProperties(
                        PropertyFactory.fillExtrusionColor(p.bridgeRail),
                        PropertyFactory.fillExtrusionHeight(Expression.literal(2.6)),
                        PropertyFactory.fillExtrusionBase(Expression.literal(0.0)),
                        PropertyFactory.fillExtrusionOpacity(0.98f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            // Designed multi-tier Cambodian yellow median barriers (AO skirt -> concrete curb -> safety yellow -> reflective cap -> black/yellow stripes!)
            style.addLayer(
                FillLayer(LYR_MEDIANS_AO, SRC_CITY).apply {
                    sourceLayer = "medians"
                    minZoom = 14.2f
                    setProperties(
                        PropertyFactory.fillColor("#0F172A"),
                        PropertyFactory.fillOpacity(0.28f),
                        PropertyFactory.fillOutlineColor("#0F172A"),
                    )
                },
            )
            style.addLayer(
                FillExtrusionLayer(LYR_MEDIANS_BASE, SRC_CITY).apply {
                    sourceLayer = "medians"
                    minZoom = 14.4f
                    setProperties(
                        PropertyFactory.fillExtrusionColor("#1E293B"),
                        PropertyFactory.fillExtrusionHeight(Expression.literal(0.26)),
                        PropertyFactory.fillExtrusionBase(Expression.literal(0.0)),
                        PropertyFactory.fillExtrusionOpacity(0.98f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            style.addLayer(
                FillExtrusionLayer("lyr-medians-3d", SRC_CITY).apply {
                    sourceLayer = "medians"
                    minZoom = 14.4f
                    setProperties(
                        PropertyFactory.fillExtrusionColor(if (isDark) "#FACC15" else "#F59E0B"),
                        PropertyFactory.fillExtrusionHeight(
                            Expression.max(
                                Expression.literal(0.45),
                                Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(0.68)),
                            ),
                        ),
                        PropertyFactory.fillExtrusionBase(Expression.literal(0.26)),
                        PropertyFactory.fillExtrusionOpacity(0.99f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            style.addLayer(
                FillExtrusionLayer(LYR_MEDIANS_CAP, SRC_CITY).apply {
                    sourceLayer = "medians"
                    minZoom = 14.5f
                    setProperties(
                        PropertyFactory.fillExtrusionColor("#FEF08A"),
                        PropertyFactory.fillExtrusionHeight(Expression.literal(0.84)),
                        PropertyFactory.fillExtrusionBase(Expression.literal(0.68)),
                        PropertyFactory.fillExtrusionOpacity(0.98f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_MEDIANS_STRIPE, SRC_CITY).apply {
                    sourceLayer = "medians"
                    minZoom = 14.8f
                    setProperties(
                        PropertyFactory.lineColor("#0F172A"),
                        PropertyFactory.lineDasharray(arrayOf(2.2f, 2.2f)),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(14.8, 0.9f), Expression.stop(18.5, 2.1f)),
                        ),
                        PropertyFactory.lineOpacity(0.75f),
                    )
                },
            )
            // Upright black-and-yellow hazard chevron bollard signs mounted on every median nose!
            style.addLayer(
                SymbolLayer(LYR_MEDIAN_SIGNS, SRC_MEDIAN_SIGNS).apply {
                    minZoom = 14.8f
                    setProperties(
                        PropertyFactory.iconImage(IMG_MEDIAN_SIGN),
                        PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                        PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
                        PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                        PropertyFactory.iconSize(
                            Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(14.8, 0.34f), Expression.stop(17.5, 0.50f), Expression.stop(19.0, 0.62f)),
                        ),
                    )
                },
            )
            // Alternate route (translucent slate-teal behind active lane-guided route)
            style.addLayer(
                LineLayer(LYR_ROUTE_ALT, SRC_ROUTE_ALT).apply {
                    setProperties(
                        PropertyFactory.lineColor(if (isDark) "#64748B" else "#94A3B8"),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(5.5f),
                        PropertyFactory.lineOpacity(0.72f),
                    )
                },
            )
            // Traveled progress trail (muted gray behind vehicle)
            style.addLayer(
                LineLayer(LYR_ROUTE_TRAVELED, SRC_ROUTE_TRAVELED).apply {
                    setProperties(
                        PropertyFactory.lineColor(if (isDark) "#475569" else "#94A3B8"),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(5.8f),
                        PropertyFactory.lineOpacity(0.75f),
                    )
                },
            )
            // Active traffic overlay: real TomTom live tiles when TOMTOM_API_KEY is set,
            // otherwise honest time-of-day estimated congestion on major PP/SR corridors.
            val trafficVis = if (latestState.showTraffic) Property.VISIBLE else Property.NONE
            val tomTomUrl = TrafficLayerHelper.liveTomTomTileUrl()
            if (tomTomUrl != null) {
                style.addSource(
                    RasterSource(SRC_TRAFFIC_LIVE, TileSet("2.2.0", tomTomUrl), 256),
                )
                style.addLayer(
                    RasterLayer(LYR_TRAFFIC_LIVE, SRC_TRAFFIC_LIVE).apply {
                        setProperties(
                            PropertyFactory.rasterOpacity(0.88f),
                            PropertyFactory.visibility(trafficVis),
                        )
                    },
                )
            } else {
                style.addSource(GeoJsonSource(SRC_TRAFFIC_EST, TrafficLayerHelper.buildEstimatedTrafficGeoJson()))
                style.addLayer(
                    LineLayer(LYR_TRAFFIC_EST, SRC_TRAFFIC_EST).apply {
                        setProperties(
                            PropertyFactory.lineColor(Expression.get("col")),
                            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                            PropertyFactory.lineWidth(
                                Expression.interpolate(
                                    Expression.linear(),
                                    Expression.zoom(),
                                    Expression.stop(10, 2.8f),
                                    Expression.stop(13, 4.4f),
                                    Expression.stop(16, 6.2f),
                                ),
                            ),
                            PropertyFactory.lineOpacity(0.82f),
                            PropertyFactory.visibility(trafficVis),
                        )
                    },
                )
            }
            // High-contrast Google Maps-style electric blue navigation ribbon (never clashes with orange rural roads!)
            val routeFillHex = if (isDark) "#38BDF8" else "#1A73E8"
            val routeCasingHex = if (isDark) "#082F49" else "#FFFFFF"
            style.addLayer(
                LineLayer(LYR_ROUTE_LANE_RIBBON, SRC_ROUTE).apply {
                    setProperties(
                        PropertyFactory.lineColor(routeFillHex),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(11, 5.0f),
                                Expression.stop(13, 6.5f),
                                Expression.stop(15, 9.5f),
                                Expression.stop(19, 44.0f),
                            ),
                        ),
                        PropertyFactory.lineBlur(1.2f),
                        PropertyFactory.lineOpacity(0.28f),
                        PropertyFactory.visibility(if (latestState.selectedAvatar == TravelAvatar.HUMAN) Property.NONE else Property.VISIBLE),
                    )
                },
            )
            // Active lane-aligned navigation route (zoom-scaled so A->B overview stays crystal clear!)
            style.addLayer(
                LineLayer(LYR_ROUTE_CASING, SRC_ROUTE).apply {
                    setProperties(
                        PropertyFactory.lineColor(routeCasingHex),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(9, 7.5f),
                                Expression.stop(12, 9.5f),
                                Expression.stop(15, 11.2f),
                                Expression.stop(18, 13.0f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.96f),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_ROUTE_LINE, SRC_ROUTE).apply {
                    setProperties(
                        PropertyFactory.lineColor(routeFillHex),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(9, 4.8f),
                                Expression.stop(12, 6.4f),
                                Expression.stop(15, 7.4f),
                                Expression.stop(18, 8.8f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.99f),
                        PropertyFactory.visibility(if (latestState.selectedAvatar == TravelAvatar.HUMAN) Property.NONE else Property.VISIBLE),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_ROUTE_LINE_WALK, SRC_ROUTE).apply {
                    setProperties(
                        PropertyFactory.lineColor(routeFillHex),
                        PropertyFactory.lineDasharray(arrayOf(1.1f, 1.8f)),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(5.8f),
                        PropertyFactory.lineOpacity(0.99f),
                        PropertyFactory.visibility(if (latestState.selectedAvatar == TravelAvatar.HUMAN) Property.VISIBLE else Property.NONE),
                    )
                },
            )
            // Bold upcoming-turn exit chevron pointing right into the exit way!
            style.addLayer(
                LineLayer(LYR_TURN_CHEVRON_CASING, SRC_TURN_CHEVRON).apply {
                    setProperties(
                        PropertyFactory.lineColor("#0F172A"),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(7.2f),
                        PropertyFactory.lineOpacity(0.65f),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_TURN_CHEVRON, SRC_TURN_CHEVRON).apply {
                    setProperties(
                        PropertyFactory.lineColor("#FFFFFF"),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(4.4f),
                        PropertyFactory.lineOpacity(0.98f),
                    )
                },
            )

            val multiPartColorExpr = Expression.switchCase(
                Expression.eq(Expression.get("p"), Expression.literal("awning")), Expression.literal(p.shopAwning),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("hotel")), Expression.eq(Expression.get("p"), Expression.literal("base"))), Expression.literal(p.hotelBase),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("hotel")), Expression.any(Expression.eq(Expression.get("p"), Expression.literal("penthouse")), Expression.eq(Expression.get("p"), Expression.literal("crown")))), Expression.literal(p.hotelCrown),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("apartment")), Expression.any(Expression.eq(Expression.get("p"), Expression.literal("penthouse")), Expression.eq(Expression.get("p"), Expression.literal("crown")))), Expression.literal(p.aptPenthouse),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("shophouse")), Expression.eq(Expression.get("p"), Expression.literal("roof"))), Expression.literal(p.shopRoof),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("commercial")), Expression.eq(Expression.get("p"), Expression.literal("roof"))), Expression.literal(p.commercialRoof),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("civic")), Expression.eq(Expression.get("p"), Expression.literal("roof"))), Expression.literal(p.civicRoof),
                Expression.eq(Expression.get("p"), Expression.literal("roof")), Expression.literal(p.houseRoof),
                Expression.eq(Expression.get("k"), Expression.literal("hotel")),
                Expression.interpolate(Expression.linear(), Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(14.0)), Expression.stop(10, p.hotelTowerLow), Expression.stop(22, p.hotelTowerHigh)),
                Expression.eq(Expression.get("k"), Expression.literal("temple")),
                Expression.interpolate(Expression.linear(), Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(14.0)), Expression.stop(6, p.templeLow), Expression.stop(34, p.templeHigh)),
                Expression.eq(Expression.get("k"), Expression.literal("shophouse")), Expression.literal(p.shopBody),
                Expression.eq(Expression.get("k"), Expression.literal("apartment")), Expression.literal(p.aptBody),
                Expression.eq(Expression.get("k"), Expression.literal("commercial")), Expression.literal(p.commercialBody),
                Expression.eq(Expression.get("k"), Expression.literal("civic")), Expression.literal(p.civicBody),
                // Material shading: reflective glass skyscrapers (h >= 30m) + height-varied plaster/concrete houses
                Expression.gte(Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(6.5)), Expression.literal(30.0)),
                Expression.interpolate(
                    Expression.linear(),
                    Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(30.0)),
                    Expression.stop(30.0, p.hotelTowerLow),
                    Expression.stop(65.0, p.hotelTowerHigh),
                ),
                Expression.interpolate(
                    Expression.linear(),
                    Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(6.5)),
                    Expression.stop(3.5, p.houseLow),
                    Expression.stop(7.2, p.houseMid),
                    Expression.stop(12.0, p.houseTall),
                ),
            )

            val visible3D = if (latestState.is3DEnabled) Property.VISIBLE else Property.NONE
            val visible2D = if (latestState.is3DEnabled) Property.NONE else Property.VISIBLE

            // Sun-aligned cast shadows (SW 225 deg sun -> NE cast shadow [+X, -Y], stretched naturally with zoom!)
            style.addLayer(
                FillLayer(LYR_BUILDINGS_SHADOW, SRC_CITY).apply {
                    sourceLayer = "buildings"
                    minZoom = 13.5f
                    setFilter(Expression.any(Expression.eq(Expression.get("p"), Expression.literal("body")), Expression.eq(Expression.get("p"), Expression.literal("base"))))
                    setProperties(
                        PropertyFactory.fillColor(p.buildingShadow),
                        PropertyFactory.fillOpacity(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(13.5, 0.0f),
                                Expression.stop(16.0, if (isDark) 0.54f else 0.34f),
                                Expression.stop(18.5, if (isDark) 0.62f else 0.40f),
                            ),
                        ),
                        PropertyFactory.fillTranslate(arrayOf(6.5f, -5.5f)),
                        PropertyFactory.visibility(visible3D),
                    )
                },
            )
            style.addLayer(
                FillLayer(LYR_BUILDINGS_2D, SRC_CITY).apply {
                    sourceLayer = "buildings"
                    setFilter(Expression.any(Expression.eq(Expression.get("p"), Expression.literal("body")), Expression.eq(Expression.get("p"), Expression.literal("base")), Expression.eq(Expression.get("k"), Expression.literal("temple"))))
                    setProperties(PropertyFactory.fillColor(multiPartColorExpr), PropertyFactory.fillOpacity(0.92f), PropertyFactory.visibility(visible2D))
                },
            )
            style.addLayer(
                LineLayer(LYR_BUILDINGS_2D_OUTLINE, SRC_CITY).apply {
                    sourceLayer = "buildings"
                    setFilter(Expression.any(Expression.eq(Expression.get("p"), Expression.literal("body")), Expression.eq(Expression.get("p"), Expression.literal("base"))))
                    setProperties(PropertyFactory.lineColor(p.buildingOutline2d), PropertyFactory.lineWidth(0.5f), PropertyFactory.visibility(visible2D))
                },
            )
            // ALL 100,740+ Phnom Penh & 8,500+ Siem Reap 3D buildings rendered natively in C++!
            style.addLayer(
                FillExtrusionLayer(LYR_BUILDINGS_3D, SRC_CITY).apply {
                    sourceLayer = "buildings"
                    minZoom = 11.0f
                    setProperties(
                        PropertyFactory.fillExtrusionColor(multiPartColorExpr),
                        PropertyFactory.fillExtrusionHeight(Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(6.5))),
                        PropertyFactory.fillExtrusionBase(Expression.coalesce(Expression.toNumber(Expression.get("mh")), Expression.literal(0.0))),
                        PropertyFactory.fillExtrusionOpacity(0.95f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                        PropertyFactory.visibility(visible3D),
                    )
                },
            )
            // Tapped building highlight wrap
            style.addLayer(
                LineLayer(LYR_HIGHLIGHT_OUTLINE, SRC_HIGHLIGHT).apply {
                    setProperties(PropertyFactory.lineColor(p.highlightStroke), PropertyFactory.lineWidth(3.2f), PropertyFactory.lineOpacity(0.96f))
                },
            )
            // Dedicated always-on architectural landmark bridges (Koh Pich - Koh Norea cable-stayed pylons & Bayon crowns!)
            if (heroBridgeController != null) {
                runCatching {
                    style.addLayer(heroBridgeController.createLayer(LYR_HERO_BRIDGES_GL))
                }
            }
            style.addLayer(
                FillExtrusionLayer(LYR_HIGHLIGHT_3D, SRC_HIGHLIGHT).apply {
                    setProperties(
                        PropertyFactory.fillExtrusionColor(p.highlightFill),
                        PropertyFactory.fillExtrusionHeight(Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(6.5))),
                        PropertyFactory.fillExtrusionBase(Expression.coalesce(Expression.toNumber(Expression.get("mh")), Expression.literal(0.0))),
                        PropertyFactory.fillExtrusionOpacity(0.56f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            // My House crisp coral house pin badge
            style.addLayer(
                SymbolLayer(LYR_HOME_PIN, SRC_HOME).apply {
                    setProperties(
                        PropertyFactory.iconImage(IMG_HOME_PIN),
                        PropertyFactory.iconSize(0.58f),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                        PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            // Dropped Pin (long-press anywhere to navigate!)
            style.addLayer(
                SymbolLayer(LYR_DROPPED_PIN, SRC_DROPPED_PIN).apply {
                    setProperties(
                        PropertyFactory.iconImage(IMG_DROPPED_PIN),
                        PropertyFactory.iconSize(0.68f),
                        PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                        PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            // Live GPS uncertainty radius ring (meters)
            style.addLayer(
                FillLayer(LYR_USER_ACCURACY, SRC_USER_ACCURACY).apply {
                    setProperties(
                        PropertyFactory.fillColor(latestState.selectedAvatar.accentHex),
                        PropertyFactory.fillOpacity(0.14f),
                        PropertyFactory.fillOutlineColor(latestState.selectedAvatar.accentHex),
                    )
                },
            )
            // Real 3D extruded Motor / Car / Bike / Walk model (right-sized to fit inside ONE lane!)
            style.addLayer(
                CircleLayer(LYR_USER_HALO, SRC_USER).apply {
                    setProperties(
                        PropertyFactory.circleRadius(18f),
                        PropertyFactory.circleColor(latestState.selectedAvatar.accentHex),
                        PropertyFactory.circleOpacity(0.24f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP),
                    )
                },
            )
            style.addLayer(
                FillExtrusionLayer(LYR_VEHICLE_3D, SRC_VEHICLE_3D).apply {
                    setProperties(
                        PropertyFactory.fillExtrusionColor(Expression.get("c")),
                        PropertyFactory.fillExtrusionHeight(Expression.toNumber(Expression.get("h"))),
                        PropertyFactory.fillExtrusionBase(Expression.toNumber(Expression.get("mh"))),
                        PropertyFactory.fillExtrusionOpacity(1.0f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            // Live OSM POI pins (filtered by Google Maps-style category chip!)
            style.addSource(GeoJsonSource(SRC_OSM_POIS, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION))
            style.addLayer(
                CircleLayer(LYR_OSM_POIS_HALO, SRC_OSM_POIS).apply {
                    setProperties(
                        PropertyFactory.circleRadius(13f),
                        PropertyFactory.circleColor(Expression.get("col")),
                        PropertyFactory.circleOpacity(0.24f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            style.addLayer(
                CircleLayer(LYR_OSM_POIS_DOT, SRC_OSM_POIS).apply {
                    setProperties(
                        PropertyFactory.circleRadius(6.5f),
                        PropertyFactory.circleColor(Expression.get("col")),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(2.0f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            // All 25 Cambodia province capital pins & labels (shown when zoomed out past city tiles)
            style.addSource(GeoJsonSource(SRC_CAMBODIA_PROVINCES, CambodiaProvincesRegistry.provincesGeoJson()))
            style.addLayer(
                CircleLayer(LYR_KH_PROV_HALO, SRC_CAMBODIA_PROVINCES).apply {
                    maxZoom = 11.4f
                    setProperties(
                        PropertyFactory.circleRadius(12f),
                        PropertyFactory.circleColor(Expression.switchCase(Expression.get("b3d"), Expression.literal("#0E7490"), Expression.literal("#F97316"))),
                        PropertyFactory.circleOpacity(0.22f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            style.addLayer(
                CircleLayer(LYR_KH_PROV_DOT, SRC_CAMBODIA_PROVINCES).apply {
                    maxZoom = 11.4f
                    setProperties(
                        PropertyFactory.circleRadius(5.5f),
                        PropertyFactory.circleColor(Expression.switchCase(Expression.get("b3d"), Expression.literal("#0E7490"), Expression.literal("#F97316"))),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(2.0f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            style.addLayer(
                SymbolLayer(LYR_KH_PROV_LABEL, SRC_CAMBODIA_PROVINCES).apply {
                    maxZoom = 11.4f
                    setProperties(
                        PropertyFactory.textField(if (isKhmer) Expression.coalesce(Expression.get("nk"), Expression.get("n")) else Expression.get("n")),
                        PropertyFactory.textSize(12.5f),
                        PropertyFactory.textOffset(arrayOf(0f, 1.15f)),
                        PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                        PropertyFactory.textColor(if (isDark) "#F1F5F9" else "#0F172A"),
                        PropertyFactory.textHaloColor(if (isDark) "#09111C" else "#FFFFFF"),
                        PropertyFactory.textHaloWidth(1.6f),
                        PropertyFactory.textAllowOverlap(false),
                        PropertyFactory.textOptional(true),
                    )
                },
            )
            // POI pins
            style.addLayer(
                CircleLayer(LYR_PLACES_HALO, SRC_PLACES).apply {
                    setProperties(PropertyFactory.circleRadius(16f), PropertyFactory.circleColor(secondaryColor.toArgb()), PropertyFactory.circleOpacity(0.28f), PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT))
                },
            )
            style.addLayer(
                CircleLayer(LYR_PLACES_PIN, SRC_PLACES).apply {
                    setProperties(PropertyFactory.circleRadius(7.5f), PropertyFactory.circleColor(primaryColor.toArgb()), PropertyFactory.circleStrokeColor(p.pinStroke), PropertyFactory.circleStrokeWidth(2.4f), PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT))
                },
            )

            activeStyle = style
            val shouldMoveCamera = isFirstLoad || areaChanged
            lastLoadedAreaId = geo.manifest.id

            if (shouldMoveCamera) {
                val c = geo.manifest.defaultCenter
                val curUser = latestState.userDisplayLocation ?: latestState.userLocation
                val keepOnNav = areaChanged && latestState.activeRoute != null && latestState.followUser && curUser != null
                val userInside = curUser != null && curUser.lat in b.south..b.north && curUser.lng in b.west..b.east
                if (keepOnNav) {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(curUser!!.lat, curUser.lng))
                        .zoom(map.cameraPosition.zoom.coerceAtLeast(16.0))
                        .tilt(if (latestState.is3DEnabled) map.cameraPosition.tilt.coerceAtLeast(52.0) else 0.0)
                        .bearing(latestState.userBearingDeg.toDouble())
                        .build()
                } else if (hasDeepLink && !initialDiveDone) {
                    initialDiveDone = true
                    map.cameraPosition = CameraPosition.Builder().target(LatLng(focusLat, focusLng)).zoom(14.0).tilt(22.0).bearing(-36.0).build()
                    activeSpotId = latestState.initialPlaceId
                    coroutineScope.launch {
                        delay(180)
                        flyToGoogleEarth(map, focusLat, focusLng, targetZoom = 17.0, targetTilt = 58.0, targetBearing = -18.0)
                    }
                } else if (userInside && !areaChanged) {
                    hasAutoCenteredOnUser = true
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(curUser.lat, curUser.lng))
                        .zoom(17.0)
                        .tilt(if (latestState.is3DEnabled) 58.0 else 0.0)
                        .bearing(latestState.userBearingDeg.toDouble())
                        .build()
                } else {
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(c.lat, c.lng))
                        .zoom(c.zoom)
                        .tilt(if (latestState.is3DEnabled) c.tilt else 0.0)
                        .bearing(c.bearing)
                        .build()
                    activeSpotId = geo.manifest.spots.firstOrNull()?.id
                }
            }
            refreshHudFromMap(map)
        }
    }

    LaunchedEffect(
        activeStyle,
        state.mapStyleMode,
        state.cameraMode,
        state.showParkTrees,
        state.showShadows,
        state.showAtmosphere,
        state.showDrivingSigns,
        state.showCityLights,
        state.showSandAndDetails,
        state.showTraffic,
        state.geoData?.heroBridgesMeshBytes != null,
        effectiveLighting,
    ) {
        val style = activeStyle ?: return@LaunchedEffect
        val isSat = state.mapStyleMode != FeaturedMapStyleMode.VECTOR
        val show3DBuildings = when {
            state.mapStyleMode == FeaturedMapStyleMode.SATELLITE -> false
            state.cameraMode == FeaturedCameraMode.VIEW_2D -> false
            else -> true
        }
        val showTrafficVis = if (state.showTraffic) Property.VISIBLE else Property.NONE
        style.getLayer(LYR_TRAFFIC_LIVE)?.setProperties(PropertyFactory.visibility(showTrafficVis))
        style.getLayer(LYR_TRAFFIC_EST)?.setProperties(PropertyFactory.visibility(showTrafficVis))
        if (state.showTraffic && !TrafficLayerHelper.hasLiveTrafficKey) {
            style.getSourceAs<GeoJsonSource>(SRC_TRAFFIC_EST)?.setGeoJson(TrafficLayerHelper.buildEstimatedTrafficGeoJson())
        }
        val showVectorGround = if (isSat) Property.NONE else Property.VISIBLE
        style.getLayer(LYR_SATELLITE)?.setProperties(PropertyFactory.visibility(if (isSat) Property.VISIBLE else Property.NONE))
        listOf(
            LYR_KH_COUNTRY, LYR_KH_PARKS, LYR_KH_WATER, LYR_KH_WATER_LINES, "lyr-kh-canals",
            LYR_SITE_FILL, LYR_SITE_OUTLINE,
        ).forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(showVectorGround))
        }
        // Keep clipped per-city green hidden (unified cambodia_base kh_parks gives seamless olive-sage land),
        // while keeping active city crisp z14 roads, bridges, lane markings, water & Overture 3D buildings!
        listOf(LYR_GREEN_FILL, LYR_GREEN_CANOPY, LYR_WATER_SAND_BANK).forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(Property.NONE))
        }
        listOf(LYR_WATER_FILL, LYR_WATER_BANK_SHADOW, LYR_WATER_OUTLINE, LYR_WATER_LINES, "lyr-water-canals").forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(showVectorGround))
        }
        val khRoadVis = if (state.mapStyleMode == FeaturedMapStyleMode.SATELLITE) Property.NONE else Property.VISIBLE
        listOf(
            "lyr-kh-roads-track", "lyr-kh-roads-minor-casing", "lyr-kh-roads-minor",
            "lyr-kh-roads-tertiary-casing", "lyr-kh-roads-tertiary",
            "lyr-kh-roads-sec-casing", LYR_KH_ROADS_SEC,
            "lyr-kh-roads-pri-casing", LYR_KH_ROADS_PRI,
            "lyr-kh-roads-trunk-casing", LYR_KH_ROADS_TRUNK,
            "lyr-kh-motorway-casing", "lyr-kh-motorway",
        ).forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(khRoadVis))
        }
        val showDetailsVis = if (!isSat && state.showSandAndDetails) Property.VISIBLE else Property.NONE
        style.getLayer(LYR_CITY_DETAILS)?.setProperties(PropertyFactory.visibility(showDetailsVis))
        val showLampsVis = if (!isSat && state.showCityLights && palette.cityGlowIntensity > 0.05f) Property.VISIBLE else Property.NONE
        val showLampPolesVis = if (show3DBuildings && !isSat && state.showCityLights) Property.VISIBLE else Property.NONE
        style.getLayer(LYR_STREET_LAMPS_GLOW)?.setProperties(PropertyFactory.visibility(showLampsVis))
        style.getLayer(LYR_STREET_LAMPS_CORE)?.setProperties(PropertyFactory.visibility(showLampsVis))
        style.getLayer(LYR_STREET_LAMPS_POLES)?.setProperties(PropertyFactory.visibility(showLampPolesVis))
        style.getLayer(LYR_STREET_LAMPS_BULBS)?.setProperties(
            PropertyFactory.visibility(showLampPolesVis),
            PropertyFactory.fillExtrusionColor(if (isDark && state.showCityLights) "#FEF08A" else "#CBD5E1"),
        )
        style.getLayer(LYR_HEADLIGHT)?.setProperties(PropertyFactory.visibility(showLampsVis))
        style.getLayer(LYR_TRAFFIC_LIGHTS_3D)?.setProperties(
            PropertyFactory.visibility(if (show3DBuildings && !isSat && state.showDrivingSigns) Property.VISIBLE else Property.NONE),
        )
        style.getLayer(LYR_MEDIAN_SIGNS)?.setProperties(
            PropertyFactory.visibility(if (!isSat && state.showDrivingSigns) Property.VISIBLE else Property.NONE),
        )
        // Active city renders crisp z14 roads, sidewalks, lane markings, bridges & Overture 3D buildings!
        val roadVis = if (state.mapStyleMode == FeaturedMapStyleMode.SATELLITE) Property.NONE else Property.VISIBLE
        GROUND_ROAD_IDS.forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(roadVis))
        }
        val googleBridgeVis = if (roadVis == Property.VISIBLE) Property.VISIBLE else Property.NONE
        GOOGLE_BRIDGE_DECK_IDS.forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(googleBridgeVis))
        }
        val googleShadowVis = if (googleBridgeVis == Property.VISIBLE && state.showShadows) Property.VISIBLE else Property.NONE
        GOOGLE_BRIDGE_SHADOW_IDS.forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(googleShadowVis))
        }
        // Legacy polygon bridge fallback hidden (superseded by clean bridge_l1 / bridge_l2 vectors)
        listOf("lyr-bridge-deck-pad", LYR_BRIDGES_3D, LYR_BRIDGE_SHADOW).forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(Property.NONE))
        }
        style.getLayer(LYR_BUILDINGS_3D)?.setProperties(
            PropertyFactory.visibility(if (show3DBuildings) Property.VISIBLE else Property.NONE),
            PropertyFactory.fillExtrusionOpacity(if (state.mapStyleMode == FeaturedMapStyleMode.SATELLITE_3D) 0.62f else 0.95f),
        )
        style.getLayer(LYR_BUILDINGS_SHADOW)?.setProperties(
            PropertyFactory.visibility(if (show3DBuildings && !isSat && state.showShadows) Property.VISIBLE else Property.NONE),
        )
        style.getLayer(LYR_TREES_3D)?.setProperties(
            PropertyFactory.visibility(if (show3DBuildings && !isSat && state.showParkTrees) Property.VISIBLE else Property.NONE),
        )
        val poiLayerVis = if (state.showShopLabels) Property.VISIBLE else Property.NONE
        style.getLayer(LYR_OSM_POIS_HALO)?.setProperties(PropertyFactory.visibility(poiLayerVis))
        style.getLayer(LYR_OSM_POIS_DOT)?.setProperties(PropertyFactory.visibility(poiLayerVis))
        val show2D = state.mapStyleMode == FeaturedMapStyleMode.VECTOR && state.cameraMode == FeaturedCameraMode.VIEW_2D
        style.getLayer(LYR_BUILDINGS_2D)?.setProperties(PropertyFactory.visibility(if (show2D) Property.VISIBLE else Property.NONE))
        style.getLayer(LYR_BUILDINGS_2D_OUTLINE)?.setProperties(PropertyFactory.visibility(if (show2D) Property.VISIBLE else Property.NONE))
        val peerBldg3DVis = if (show3DBuildings) Property.VISIBLE else Property.NONE
        val peerBldg2DVis = if (show2D) Property.VISIBLE else Property.NONE
        val peerRoadVis = if (roadVis == Property.VISIBLE) Property.VISIBLE else Property.NONE
        mountedPeerAreas.forEach { pid ->
            style.getLayer("lyr-peer-$pid-bldg3d")?.setProperties(
                PropertyFactory.visibility(peerBldg3DVis),
                PropertyFactory.fillExtrusionOpacity(if (state.mapStyleMode == FeaturedMapStyleMode.SATELLITE_3D) 0.62f else 0.94f),
            )
            style.getLayer("lyr-peer-$pid-bldg2d")?.setProperties(PropertyFactory.visibility(peerBldg2DVis))
            style.getLayer("lyr-peer-$pid-road-c")?.setProperties(PropertyFactory.visibility(peerRoadVis))
            style.getLayer("lyr-peer-$pid-road")?.setProperties(PropertyFactory.visibility(peerRoadVis))
            style.getLayer("lyr-peer-$pid-green")?.setProperties(PropertyFactory.visibility(Property.NONE))
            style.getLayer("lyr-peer-$pid-water")?.setProperties(PropertyFactory.visibility(Property.NONE))
            style.getLayer("lyr-peer-$pid-water-l")?.setProperties(PropertyFactory.visibility(Property.NONE))
        }

        heroBridgeController?.updateParams(
            visible = show3DBuildings && state.geoData?.heroBridgesMeshBytes != null,
            heightScale = 0.0f,
            showShadows = state.showShadows && !isSat,
            showAtmosphere = state.showAtmosphere && !isSat,
            darkMode = isDark,
        )
        mapLibreMap?.triggerRepaint()
    }

    // Attach Cambodia 25-province base layers if copied right after first style load
    LaunchedEffect(activeStyle, state.cambodiaBasePath, palette, isDark) {
        val style = activeStyle ?: return@LaunchedEffect
        val khPath = state.cambodiaBasePath ?: return@LaunchedEffect
        if (style.getSource(SRC_CAMBODIA_BASE) == null) {
            attachCambodiaBaseLayers(
                style = style,
                mbtilesPath = khPath,
                p = palette,
                isDark = isDark,
                groundBelowLayerId = LYR_CITY_DETAILS,
                waterBelowLayerId = LYR_WATER_FILL,
                roadsBelowLayerId = LYR_WALKWAY_PLAZAS,
            )
        }
    }

    // Attach peer city pack overlays near viewport or along active cross-province route
    LaunchedEffect(activeStyle, mapLibreMap, peerSyncNonce, state.activeAreaId, state.activeRoute?.routeId, palette, isDark) {
        val style = activeStyle ?: return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val activeId = state.activeAreaId
        val zoom = map.cameraPosition.zoom
        val wanted = LinkedHashSet<String>(3)

        // Always keep route start/end city packs warm when navigating cross-province
        state.activeRoute?.let { r ->
            r.points.firstOrNull()?.let { s ->
                FeaturedAreaRegistry.areaFor(s.lat, s.lng)?.takeIf { it != activeId }?.let { wanted.add(it) }
            }
            FeaturedAreaRegistry.areaFor(r.destLat, r.destLng)?.takeIf { it != activeId }?.let { wanted.add(it) }
        }

        if (zoom >= 10.0 && wanted.size < 3) {
            val vb = map.projection.visibleRegion.latLngBounds
            val center = map.cameraPosition.target
            val cLat = center?.latitude ?: 11.5564
            val cLng = center?.longitude ?: 104.9282
            FeaturedAreaRegistry.areas
                .asSequence()
                .filter { area ->
                    area.areaId != activeId &&
                        area.areaId !in wanted &&
                        area.south <= vb.latitudeNorth &&
                        area.north >= vb.latitudeSouth &&
                        area.west <= vb.longitudeEast &&
                        area.east >= vb.longitudeWest
                }
                .sortedBy { area ->
                    val mLat = (area.south + area.north) * 0.5
                    val mLng = (area.west + area.east) * 0.5
                    (mLat - cLat) * (mLat - cLat) + (mLng - cLng) * (mLng - cLng)
                }
                .take(3 - wanted.size)
                .forEach { wanted.add(it.areaId) }
        }

        // Unmount stale peers that left the viewport
        val toRemove = mountedPeerAreas.filter { it !in wanted }
        for (pid in toRemove) {
            removePeerCityLayers(style, pid)
            mountedPeerAreas.remove(pid)
        }

        // Mount newly visible peers below the active city's detailed stack
        val show3D = state.mapStyleMode != FeaturedMapStyleMode.SATELLITE && state.cameraMode != FeaturedCameraMode.VIEW_2D
        val show2D = state.mapStyleMode == FeaturedMapStyleMode.VECTOR && state.cameraMode == FeaturedCameraMode.VIEW_2D
        val showRoads = state.mapStyleMode != FeaturedMapStyleMode.SATELLITE
        for (pid in wanted) {
            if (pid in mountedPeerAreas) continue
            val mbtilesPath = viewModel.ensurePeerMbtilesPath(pid) ?: continue
            // Guard against style swap while copying MBTiles on IO thread
            if (activeStyle !== style) return@LaunchedEffect
            attachPeerCityLayers(
                style = style,
                areaId = pid,
                mbtilesPath = mbtilesPath,
                p = palette,
                isDark = isDark,
                belowLayerId = LYR_GREEN_FILL,
                show3D = show3D,
                show2D = show2D,
                showRoads = showRoads,
                sat3D = state.mapStyleMode == FeaturedMapStyleMode.SATELLITE_3D,
            )
            mountedPeerAreas.add(pid)
        }
    }

    // Refresh projected shop labels instantly when category chip, toggle, or POIs update!
    LaunchedEffect(mapLibreMap, state.selectedPoiCategory, state.showShopLabels, state.geoData?.pois) {
        mapLibreMap?.let { refreshHudFromMap(it) }
    }

    // Push filtered real OSM POIs onto the map when category chip changes!
    LaunchedEffect(activeStyle, state.geoData?.pois, state.selectedPoiCategory, state.userLocation) {
        val style = activeStyle ?: return@LaunchedEffect
        val src = style.getSourceAs<GeoJsonSource>(SRC_OSM_POIS) ?: return@LaunchedEffect
        val cat = state.selectedPoiCategory
        val pois = state.geoData?.pois.orEmpty()
        if (cat == null || pois.isEmpty()) {
            src.setGeoJson(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
        } else {
            val refLat = state.userLocation?.lat ?: state.geoData?.manifest?.defaultCenter?.lat ?: 11.5564
            val refLng = state.userLocation?.lng ?: state.geoData?.manifest?.defaultCenter?.lng ?: 104.9282
            val filtered = withContext(Dispatchers.Default) {
                val top = MapPoiHelper.filterPois(pois, cat, "", refLat, refLng, limit = 220).map { it.first }
                MapPoiHelper.buildPoisGeoJson(top)
            }
            src.setGeoJson(filtered)
        }
    }

    // Pop in background-loaded off-road 3D park trees & real OSM world details without reloading map style!
    LaunchedEffect(activeStyle, state.geoData?.treesGeoJson) {
        val trees = state.geoData?.treesGeoJson ?: return@LaunchedEffect
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_TREES_3D)?.setGeoJson(trees)
    }

    LaunchedEffect(activeStyle, state.geoData?.worldEnv) {
        val env = state.geoData?.worldEnv ?: return@LaunchedEffect
        val style = activeStyle ?: return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(SRC_CITY_DETAILS)?.setGeoJson(env.cityDetailsGeoJson)
        style.getSourceAs<GeoJsonSource>(SRC_STREET_LAMPS)?.setGeoJson(env.streetLampsGeoJson)
        style.getSourceAs<GeoJsonSource>(SRC_STREET_LAMPS_POLES)?.setGeoJson(env.streetLampsPolesGeoJson)
        style.getSourceAs<GeoJsonSource>(SRC_STREET_LAMPS_BULBS)?.setGeoJson(env.streetLampsBulbsGeoJson)
    }

    // Static real OSM curb-side traffic lights (no fake cycling/countdown; 0% ongoing CPU!)
    LaunchedEffect(activeStyle, state.geoData?.worldEnv, state.showDrivingSigns) {
        val style = activeStyle ?: return@LaunchedEffect
        val signals = state.geoData?.worldEnv?.trafficSignals.orEmpty()
        if (!state.showDrivingSigns || signals.isEmpty()) return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(SRC_TRAFFIC_LIGHTS)
            ?.setGeoJson(WorldEnvironmentEngine.buildCurbTrafficSignalsGeoJson(signals))
    }

    // Push background-loaded binary TNB3 hero bridge meshes once per byte array (C++ re-uploads on GL context reset automatically!)
    LaunchedEffect(heroBridgeController, state.geoData?.heroBridgesMeshBytes) {
        val bytes = state.geoData?.heroBridgesMeshBytes ?: return@LaunchedEffect
        if (heroBridgeController?.uploadMesh(bytes) == true) {
            mapLibreMap?.triggerRepaint()
        }
    }
    LaunchedEffect(activeStyle, state.geoData?.medianSignsGeoJson) {
        val json = state.geoData?.medianSignsGeoJson ?: return@LaunchedEffect
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_MEDIAN_SIGNS)?.setGeoJson(json)
    }

    LaunchedEffect(activeStyle, state.selectedBuilding) {
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_HIGHLIGHT)?.setGeoJson(
            state.selectedBuilding?.highlightGeoJson ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    // Split lightweight vehicle updates from heavy route-progress/chevron updates (saves tons of GC & GPU uploads!)
    val quantizedT = (state.lastSnappedT * 16.0).toInt()
    LaunchedEffect(activeStyle, state.selectedAvatar, state.userDisplayLocation, state.userLocation, state.userBearingDeg, state.activeRoute?.routeId, palette.cityGlowIntensity, state.showCityLights) {
        val style = activeStyle ?: return@LaunchedEffect
        val avatar = state.selectedAvatar
        val route = state.activeRoute
        val pt = state.userDisplayLocation ?: state.userLocation ?: route?.displayPoints?.firstOrNull()
        style.getLayer(LYR_USER_HALO)?.setProperties(PropertyFactory.circleColor(avatar.accentHex))
        style.getLayer(LYR_USER_ACCURACY)?.setProperties(PropertyFactory.fillColor(avatar.accentHex))
        val routeFillHex = if (isDark) "#38BDF8" else "#1A73E8"
        val routeCasingHex = if (isDark) "#082F49" else "#FFFFFF"
        style.getLayer(LYR_ROUTE_CASING)?.setProperties(PropertyFactory.lineColor(routeCasingHex))
        style.getLayer(LYR_ROUTE_LANE_RIBBON)?.setProperties(
            PropertyFactory.lineColor(routeFillHex),
            PropertyFactory.visibility(if (avatar == TravelAvatar.HUMAN) Property.NONE else Property.VISIBLE),
        )
        style.getLayer(LYR_ROUTE_LINE)?.setProperties(
            PropertyFactory.lineColor(routeFillHex),
            PropertyFactory.visibility(if (avatar == TravelAvatar.HUMAN) Property.NONE else Property.VISIBLE),
        )
        style.getLayer(LYR_ROUTE_LINE_WALK)?.setProperties(
            PropertyFactory.lineColor(routeFillHex),
            PropertyFactory.visibility(if (avatar == TravelAvatar.HUMAN) Property.VISIBLE else Property.NONE),
        )
        style.getSourceAs<GeoJsonSource>(SRC_USER)?.setGeoJson(
            if (pt != null) pointGeoJson(pt.lat, pt.lng, state.userBearingDeg) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
        style.getSourceAs<GeoJsonSource>(SRC_VEHICLE_3D)?.setGeoJson(
            if (pt != null) createVehicle3DGeoJson(pt.lat, pt.lng, state.userBearingDeg, avatar) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
        style.getSourceAs<GeoJsonSource>(SRC_HEADLIGHT)?.setGeoJson(
            if (pt != null && palette.cityGlowIntensity > 0.05f && state.showCityLights) {
                val brgRad = Math.toRadians(state.userBearingDeg.toDouble())
                val fx = sin(brgRad); val fy = cos(brgRad)
                val rx = fy; val ry = -fx
                val cosLat = cos(Math.toRadians(pt.lat)).coerceAtLeast(0.1)
                fun hpt(fwd: Double, side: Double): String = String.format(
                    Locale.US, "[%.6f,%.6f]",
                    pt.lng + (fx * fwd + rx * side) / (111_320.0 * cosLat),
                    pt.lat + (fy * fwd + ry * side) / 110_540.0,
                )
                "{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[${hpt(1.4, -0.6)},${hpt(1.4, 0.6)},${hpt(16.0, 4.8)},${hpt(16.0, -4.8)},${hpt(1.4, -0.6)}]]}}]}"
            } else {
                FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
            },
        )
    }

    LaunchedEffect(activeStyle, state.userLocation, state.userAccuracyMeters, state.activeRoute?.routeId) {
        val style = activeStyle ?: return@LaunchedEffect
        val userLoc = state.userLocation
        style.getSourceAs<GeoJsonSource>(SRC_USER_ACCURACY)?.setGeoJson(
            if (userLoc != null && state.activeRoute == null) accuracyCircleGeoJson(userLoc.lat, userLoc.lng, state.userAccuracyMeters)
            else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    LaunchedEffect(activeStyle, state.activeRoute?.routeId, state.lastSnappedSegIndex, quantizedT) {
        val style = activeStyle ?: return@LaunchedEffect
        val route = state.activeRoute ?: return@LaunchedEffect
        val (travJson, remJson) = route.splitProgressGeoJson(state.lastSnappedSegIndex, quantizedT / 16.0)
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE_TRAVELED)?.setGeoJson(travJson)
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE)?.setGeoJson(remJson)
    }

    LaunchedEffect(activeStyle, state.activeRoute?.routeId, state.lastSnappedSegIndex) {
        val style = activeStyle ?: return@LaunchedEffect
        val route = state.activeRoute ?: return@LaunchedEffect
        style.getSourceAs<GeoJsonSource>(SRC_TURN_CHEVRON)?.setGeoJson(route.nextTurnChevronGeoJson(state.lastSnappedSegIndex))
    }

    LaunchedEffect(activeStyle, state.homeLocation) {
        val home = state.homeLocation
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_HOME)?.setGeoJson(
            if (home != null) pointGeoJson(home.lat, home.lng) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    LaunchedEffect(activeStyle, state.droppedPin) {
        val pin = state.droppedPin
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_DROPPED_PIN)?.setGeoJson(
            if (pin != null) pointGeoJson(pin.lat, pin.lng) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    fun fitFullRouteOverview(map: MapLibreMap, route: ActiveRoadRoute) {
        if (route.points.size < 2) return
        val builder = LatLngBounds.Builder()
        var minLat = Double.POSITIVE_INFINITY
        var maxLat = Double.NEGATIVE_INFINITY
        var minLng = Double.POSITIVE_INFINITY
        var maxLng = Double.NEGATIVE_INFINITY
        route.points.forEach {
            builder.include(LatLng(it.lat, it.lng))
            if (it.lat < minLat) minLat = it.lat
            if (it.lat > maxLat) maxLat = it.lat
            if (it.lng < minLng) minLng = it.lng
            if (it.lng > maxLng) maxLng = it.lng
        }
        // Guard tiny routes so newLatLngBounds never throws/overzooms
        if (maxLat - minLat < 0.0006 && maxLng - minLng < 0.0006) {
            builder.include(LatLng(minLat - 0.0008, minLng - 0.0008))
            builder.include(LatLng(maxLat + 0.0008, maxLng + 0.0008))
        }
        val padSide = (56f * density).toInt()
        val padTop = (if (isLandscape) 86f else 155f).let { (it * density).toInt() }
        val padBottom = (if (isLandscape) 145f else 235f).let { (it * density).toInt() }
        // Clean flat north-up overview so the ENTIRE A -> B route is crystal clear!
        map.animateCamera(
            CameraUpdateFactory.newLatLngBounds(builder.build(), padSide, padTop, padSide, padBottom),
            650,
            object : MapLibreMap.CancelableCallback {
                override fun onFinish() {
                    map.animateCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder(map.cameraPosition).tilt(0.0).bearing(0.0).build(),
                        ),
                        250,
                    )
                }
                override fun onCancel() = Unit
            },
        )
    }

    LaunchedEffect(activeStyle, mapLibreMap, state.activeRoute?.routeId) {
        val style = activeStyle ?: return@LaunchedEffect
        val src = style.getSourceAs<GeoJsonSource>(SRC_ROUTE) ?: return@LaunchedEffect
        val route = state.activeRoute ?: run {
            isRouteOverview = false
            src.setGeoJson(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
            style.getSourceAs<GeoJsonSource>(SRC_ROUTE_TRAVELED)?.setGeoJson(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
            style.getSourceAs<GeoJsonSource>(SRC_ROUTE_ALT)?.setGeoJson(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
            style.getSourceAs<GeoJsonSource>(SRC_TURN_CHEVRON)?.setGeoJson(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
            return@LaunchedEffect
        }
        src.setGeoJson(route.geoJson)
        style.getSourceAs<GeoJsonSource>(SRC_ROUTE_ALT)?.setGeoJson(
            route.alternateRoute?.geoJson ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
        style.getSourceAs<GeoJsonSource>(SRC_TURN_CHEVRON)?.setGeoJson(route.nextTurnChevronGeoJson(0))
        val map = mapLibreMap ?: return@LaunchedEffect
        if (isRouteOverview || !state.followUser) {
            fitFullRouteOverview(map, route)
        }
    }

    LaunchedEffect(activeStyle, state.places, state.selectedPlaceId, isKhmer) {
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_PLACES)?.setGeoJson(FeaturedArea3DStyle.placesToGeoJson(state.places, isKhmer))
        mapLibreMap?.let { refreshHudFromMap(it) }
    }

    LaunchedEffect(activeStyle, mapLibreMap, state.cameraMode) {
        activeStyle ?: return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val cur = map.cameraPosition
        if (cur.target != null) {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder(cur)
                        .zoom(when (state.cameraMode) {
                            FeaturedCameraMode.VIEW_2D -> cur.zoom.coerceAtMost(16.2)
                            FeaturedCameraMode.VIEW_3D -> cur.zoom.coerceIn(15.2, 17.0)
                            FeaturedCameraMode.FIRST_PERSON -> cur.zoom.coerceAtLeast(17.7)
                        })
                        .tilt(when (state.cameraMode) {
                            FeaturedCameraMode.VIEW_2D -> 0.0
                            FeaturedCameraMode.VIEW_3D -> 54.0
                            FeaturedCameraMode.FIRST_PERSON -> 74.0
                        })
                        .bearing(if (state.cameraMode == FeaturedCameraMode.VIEW_2D) 0.0 else cur.bearing)
                        .build(),
                ),
                600,
            )
        }
    }

    fun stepCameraAlongHeading(distanceMeters: Double) {
        val map = mapLibreMap ?: return
        val cur = map.cameraPosition
        val target = cur.target ?: return
        val rad = Math.toRadians(cur.bearing)
        val dLat = (distanceMeters * cos(rad)) / 111_320.0
        val dLng = (distanceMeters * sin(rad)) / (111_320.0 * cos(Math.toRadians(target.latitude)))
        val b = state.geoData?.manifest?.bounds
        val nextLat = if (b != null) (target.latitude + dLat).coerceIn(b.south, b.north) else target.latitude + dLat
        val nextLng = if (b != null) (target.longitude + dLng).coerceIn(b.west, b.east) else target.longitude + dLng
        map.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(cur).target(LatLng(nextLat, nextLng)).build()), 260)
    }

    fun turnCamera(deltaDegrees: Double) {
        val map = mapLibreMap ?: return
        val cur = map.cameraPosition
        map.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(cur).bearing((cur.bearing + deltaDegrees) % 360.0).build()), 260)
    }

    fun flyToSpot(spot: FeaturedSpot) {
        activeSpotId = spot.id
        val map = mapLibreMap ?: return
        flyToGoogleEarth(
            map = map,
            lat = spot.lat,
            lng = spot.lng,
            targetZoom = when (state.cameraMode) {
                FeaturedCameraMode.FIRST_PERSON -> 17.8
                FeaturedCameraMode.VIEW_2D -> spot.zoom - 0.6
                FeaturedCameraMode.VIEW_3D -> spot.zoom
            },
            targetTilt = when (state.cameraMode) {
                FeaturedCameraMode.VIEW_2D -> 0.0
                FeaturedCameraMode.VIEW_3D -> spot.tilt
                FeaturedCameraMode.FIRST_PERSON -> 74.0
            },
            targetBearing = if (state.cameraMode == FeaturedCameraMode.VIEW_2D) 0.0 else spot.bearing,
        )
        if (state.places.any { it.id == spot.id }) viewModel.onSelectPlace(spot.id) else viewModel.onClearSelection()
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        if (state.showAtmosphere && state.mapStyleMode != FeaturedMapStyleMode.SATELLITE) {
            SkyHorizonOverlay(
                tilt = cameraTilt,
                palette = palette,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            WorldAtmosphereOverlay(
                lighting = effectiveLighting,
                tilt = cameraTilt,
                showClouds = state.showClouds,
            )
        }

        if (projectedRoadSigns.isNotEmpty() || projectedDrivingSigns.isNotEmpty()) {
            ProjectedMapSignsOverlay(
                roadSigns = projectedRoadSigns,
                drivingSigns = projectedDrivingSigns,
            )
        }

        if (projectedProvinceLabels.isNotEmpty()) {
            val curDensity = LocalDensity.current
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                for ((prov, px, py) in projectedProvinceLabels) {
                    if (px < 10f || px > maxW - 10f || py < 120f || py > maxH - 80f) continue
                    val has3d = prov.builtIn3dAreaId != null
                    val xDp = with(curDensity) { px.toDp() }
                    val yDp = with(curDensity) { py.toDp() }
                    Surface(
                        onClick = { viewModel.onSelectProvince(prov) },
                        shape = RoundedCornerShape(50),
                        color = if (has3d) primaryColor.copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, if (has3d) Color.White.copy(alpha = 0.8f) else colors.border),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .androidxOffsetCentered(xDp, yDp),
                    ) {
                        Text(
                            text = tr(prov.nameEn, prov.nameKm, prov.nameZh),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (has3d) FontWeight.Bold else FontWeight.Medium,
                            color = if (has3d) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        if (projectedIslandLabels.isNotEmpty()) {
            val curDensity = LocalDensity.current
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                for ((island, px, py) in projectedIslandLabels) {
                    if (px < 10f || px > maxW - 10f || py < 120f || py > maxH - 80f) continue
                    val xDp = with(curDensity) { px.toDp() }
                    val yDp = with(curDensity) { py.toDp() }
                    Surface(
                        onClick = {
                            viewModel.onSwitchArea(island.id)
                            mapLibreMap?.animateCamera(
                                CameraUpdateFactory.newCameraPosition(
                                    CameraPosition.Builder()
                                        .target(LatLng(island.lat, island.lng))
                                        .zoom(island.defaultZoom)
                                        .tilt(48.0)
                                        .bearing(-18.0)
                                        .build(),
                                ),
                                750,
                            )
                        },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0284C7).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier.androidxOffsetCentered(xDp, yDp),
                    ) {
                        Text(
                            text = tr(island.nameEn, island.nameKm, island.nameZh),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        if (projectedShopLabels.isNotEmpty()) {
            val curDensity = LocalDensity.current
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                for (pin in projectedShopLabels) {
                    if (pin.xPx < 30f * curDensity.density || pin.xPx > maxW - 64f * curDensity.density || pin.yPx < 148f * curDensity.density || pin.yPx > maxH - 128f * curDensity.density) continue
                    val xDp = with(curDensity) { pin.xPx.toDp() }
                    val yDp = with(curDensity) { pin.yPx.toDp() }
                    val shortName = (if (isKhmer && !pin.poi.nk.isNullOrBlank()) pin.poi.nk else pin.poi.n).let {
                        if (it.length > 18) it.take(17) + "…" else it
                    }
                    GtaMapShopPin(
                        poi = pin.poi,
                        shortName = shortName,
                        showLabel = pin.showLabel,
                        isDark = isDark,
                        onClick = { viewModel.onSelectPoi(pin.poi) },
                        modifier = Modifier.androidxOffsetCentered(xDp, yDp),
                    )
                }
            }
        }

        if (projectedLabels.isNotEmpty()) {
            ProjectedLabelsOverlay(
                labels = projectedLabels,
                onSelect = { placeId ->
                    viewModel.onSelectPlace(placeId)
                    state.places.firstOrNull { it.id == placeId }?.let { place ->
                        mapLibreMap?.let { map ->
                            flyToGoogleEarth(
                                map = map,
                                lat = place.latitude,
                                lng = place.longitude,
                                targetZoom = if (state.cameraMode == FeaturedCameraMode.FIRST_PERSON) 17.8 else 16.8,
                                targetTilt = when (state.cameraMode) {
                                    FeaturedCameraMode.VIEW_2D -> 0.0
                                    FeaturedCameraMode.VIEW_3D -> 56.0
                                    FeaturedCameraMode.FIRST_PERSON -> 74.0
                                },
                                targetBearing = cameraBearing.toDouble(),
                            )
                        }
                    }
                },
            )
        }

        if (state.isLoading) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp, color = primaryColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = tr("Loading $areaName 3D", "កំពុងផ្ទុក 3D", "正在加载 3D"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        state.errorMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            ) {
                Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
        }

        // Top bar: hidden automatically in fullscreen/landscape browse mode; shows crisp TurnHintBanner when navigating!
        val topChromeMod = if (isFullscreenActive) {
            Modifier.fillMaxWidth().align(Alignment.TopCenter).displayCutoutPadding().padding(top = 8.dp)
        } else {
            Modifier.fillMaxWidth().align(Alignment.TopCenter).statusBarsPadding().padding(top = 10.dp)
        }
        val showSearchRow = !isFullscreenActive && !(isNavigating && isLandscape)
        Column(
            modifier = topChromeMod,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showSearchRow) Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showBackButton) {
                    MapControlButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "ត្រឡប់", "返回"), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                // Google Maps-style floating search bar (taps open full search + 25 provinces + POIs!)
                Surface(
                    onClick = { showSearchSheet = true },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).shadow(6.dp, RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = state.selectedPoiCategory?.let { cat ->
                                "${tr(cat.labelEn, cat.labelKm, cat.labelZh)} in $areaName"
                            } ?: tr("Search $areaName & 25 provinces", "ស្វែងរក $areaName និងខេត្តទាំង២៥", "搜索 $areaName 及 25 省市"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = { showMapSettingsSheet = true },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Tune, contentDescription = tr("Map settings", "ការកំណត់ផែនទី", "地图设置"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
                // 1-tap "Go where to where" A -> B Route Planner button
                val myLocBtnLabel = tr("My Location", "ទីតាំងខ្ញុំ", "我的位置")
                Surface(
                    onClick = {
                        if (plannerFromLabel.isBlank()) {
                            plannerFromLabel = myLocBtnLabel
                            plannerFromPoint = state.userLocation
                            plannerFromIsMyLocation = true
                        }
                        plannerActiveField = 1
                        plannerQuery = ""
                        showRoutePlanner = true
                    },
                    shape = CircleShape,
                    color = primaryColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = tr("Plan route A to B", "រៀបចំផ្លូវ", "规划路线"),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            val activeNavHint = state.activeRoute?.nextTurn
            if (state.isPickingHomeOnMap) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = secondaryColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = tr("Tap map to set your Home", "ចុចលើផែនទីដើម្បីកំណត់ផ្ទះ", "点击地图设置您的家"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondary,
                        )
                        Surface(
                            onClick = { viewModel.onCancelPickHome() },
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = tr("Cancel", "បោះបង់", "取消"),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            } else if (activeNavHint != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TurnHintBanner(
                        hint = activeNavHint,
                        accentColor = state.selectedAvatar.accentColor,
                        onClick = { showStepsSheet = true },
                    )
                    state.upcomingAlert?.let { alert ->
                        UpcomingRoadAlertChip(alert = alert)
                    }
                }
            } else if (!isFullscreenActive) {
                // Google Maps-style horizontal category chips + All 25 Provinces overview chip
                LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "cambodia_all_chip", contentType = "cat_chip") {
                        Surface(
                            onClick = {
                                mapLibreMap?.animateCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(12.55, 104.90))
                                            .zoom(6.85)
                                            .tilt(0.0)
                                            .bearing(0.0)
                                            .build(),
                                    ),
                                    700,
                                )
                            },
                            shape = RoundedCornerShape(50),
                            color = primaryColor,
                            shadowElevation = 3.dp,
                            modifier = Modifier.heightIn(min = 34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(15.dp))
                                Text(text = tr("Cambodia (25)", "កម្ពុជា (២៥)", "柬埔寨 (25)"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                            }
                        }
                    }
                    item(key = "cambodia_islands_chip", contentType = "cat_chip") {
                        Surface(
                            onClick = {
                                mapLibreMap?.animateCamera(
                                    CameraUpdateFactory.newCameraPosition(
                                        CameraPosition.Builder()
                                            .target(LatLng(10.67, 103.30))
                                            .zoom(9.9)
                                            .tilt(0.0)
                                            .bearing(0.0)
                                            .build(),
                                    ),
                                    700,
                                )
                            },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF0284C7),
                            shadowElevation = 3.dp,
                            modifier = Modifier.heightIn(min = 34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(text = tr("Islands (7)", "កោះ (៧)", "海岛 (7)"), style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                    items(items = MapPoiCategory.entries.take(9), key = { it.key }, contentType = { "cat_chip" }) { cat ->
                        val active = state.selectedPoiCategory == cat
                        val catColor = cat.composeColor
                        Surface(
                            onClick = { viewModel.onTogglePoiCategory(cat) },
                            shape = RoundedCornerShape(50),
                            color = if (active) catColor else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, if (active) catColor else colors.border),
                            shadowElevation = 2.dp,
                            modifier = Modifier.heightIn(min = 34.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = poiCategoryIcon(cat),
                                    contentDescription = null,
                                    tint = if (active) Color.White else catColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = tr(cat.labelEn, cat.labelKm, cat.labelZh),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    val savedHome = state.homePlace
                    if (savedHome != null) {
                        item(key = "home_chip", contentType = "spot_chip") {
                            Surface(
                                onClick = { viewModel.onNavigateHome() },
                                shape = RoundedCornerShape(50),
                                color = secondaryColor,
                                border = BorderStroke(1.dp, secondaryColor),
                                modifier = Modifier.heightIn(min = 34.dp),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(15.dp))
                                    Text(text = savedHome.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        val hasBottomCard = state.selectedPlace != null || state.selectedBuilding != null || state.selectedPoi != null || state.selectedProvince != null || state.droppedPin != null || state.activeRoute != null
        val effectiveBottomInset = if (isFullscreenActive || isNavigating) 0.dp else bottomBarInset
        val bottomPadOffset = (if (hasBottomCard) (if (isLandscape) 144.dp else 176.dp) else 18.dp) + effectiveBottomInset
        val navBarMod = if (effectiveBottomInset > 0.dp) {
            Modifier.padding(bottom = effectiveBottomInset)
        } else if (isFullscreenActive) {
            Modifier.displayCutoutPadding()
        } else {
            Modifier.navigationBarsPadding()
        }

        if (state.cameraMode == FeaturedCameraMode.FIRST_PERSON) {
            FirstPersonWalkPad(
                onStepForward = { stepCameraAlongHeading(55.0) },
                onStepBackward = { stepCameraAlongHeading(-55.0) },
                onTurnLeft = { turnCamera(-28.0) },
                onTurnRight = { turnCamera(28.0) },
                modifier = Modifier.align(Alignment.BottomStart).then(if (effectiveBottomInset > 0.dp || isFullscreenActive) Modifier.displayCutoutPadding() else Modifier.navigationBarsPadding()).padding(start = 14.dp, bottom = bottomPadOffset),
            )
        }

        val mapControlsModifier = Modifier
            .align(Alignment.BottomEnd)
            .then(if (effectiveBottomInset > 0.dp || isFullscreenActive) Modifier.displayCutoutPadding() else Modifier.navigationBarsPadding())
            .padding(end = 14.dp, bottom = bottomPadOffset)
        val mapControlButtons: @Composable () -> Unit = {
            // Front 2D / 3D quick toggle directly on the map screen (high-contrast in Light & Dark!)
            val is3dActive = state.cameraMode != FeaturedCameraMode.VIEW_2D
            Surface(
                onClick = {
                    viewModel.onSetCameraMode(if (is3dActive) FeaturedCameraMode.VIEW_2D else FeaturedCameraMode.VIEW_3D)
                },
                shape = CircleShape,
                color = if (is3dActive) primaryColor else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, if (is3dActive) primaryColor else colors.border),
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (is3dActive) "3D" else "2D",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (is3dActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
            CompassControlButton(
                bearing = cameraBearing,
                onResetNorth = {
                    mapLibreMap?.let { map ->
                        map.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(map.cameraPosition).bearing(0.0).build()), 450)
                    }
                },
            )
            MapControlButton(onClick = { showMapLayersSheet = true }) {
                Icon(Icons.Rounded.Layers, contentDescription = tr("Map type & layers", "ប្រភេទផែនទី និងស្រទាប់", "地图类型与图层"), tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(onClick = { requestMyLocation() }) {
                if (isLocating) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = primaryColor, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Rounded.MyLocation, contentDescription = tr("My location", "ទីតាំងខ្ញុំ", "我的位置"), tint = primaryColor)
                }
            }
        }
        if (isLandscape && hasBottomCard) {
            // In short landscape screens, lay controls horizontally so all 4 buttons clear both top banner & bottom card
            Row(
                modifier = mapControlsModifier,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                mapControlButtons()
            }
        } else {
            Column(
                modifier = mapControlsModifier,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                mapControlButtons()
            }
        }

        val activeRoute = state.activeRoute
        val selectedPlace = state.selectedPlace
        val selectedBuilding = state.selectedBuilding
        val selectedPoi = state.selectedPoi
        val selectedProvince = state.selectedProvince
        val droppedPin = state.droppedPin
        when {
            activeRoute != null -> {
                val loc = state.userLocation
                val remaining = if (loc != null && (activeRoute.usedLiveGps || state.isSimulating)) {
                    activeRoute.snapToRoute(loc.lat, loc.lng, state.userBearingDeg, state.lastSnappedSegIndex, state.liveSpeedKmh / 3.6).remainingMeters
                } else {
                    activeRoute.distanceMeters
                }
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!state.followUser || isRouteOverview) {
                            Surface(
                                onClick = {
                                    isRouteOverview = false
                                    viewModel.onSetFollowUser(true)
                                },
                                shape = RoundedCornerShape(50),
                                color = primaryColor,
                                shadowElevation = 6.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                    Text(text = tr("Recenter", "ត្រឡប់ទីតាំង", "回到定位"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }
                        Surface(
                            onClick = {
                                val next = !isRouteOverview
                                isRouteOverview = next
                                if (next) {
                                    viewModel.onSetFollowUser(false)
                                    mapLibreMap?.let { fitFullRouteOverview(it, activeRoute) }
                                } else {
                                    viewModel.onSetFollowUser(true)
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, colors.border),
                            shadowElevation = 4.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isRouteOverview) Icons.Rounded.MyLocation else Icons.Rounded.CropFree,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (isRouteOverview) tr("Drive View", "មើលបើកបរ", "驾驶视角") else tr("Overview", "ផ្លូវទាំងមូល", "全览路线"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    ActiveNavigationCard(
                        route = activeRoute,
                        selectedAvatar = state.selectedAvatar,
                        remainingMeters = remaining,
                        liveSpeedKmh = state.liveSpeedKmh,
                        speedLimitKmh = state.activeSpeedLimitKmh,
                        isSimulating = state.isSimulating,
                        voiceEnabled = state.voiceEnabled,
                        onToggleSimulate = { viewModel.onToggleSimulate() },
                        onToggleVoice = { viewModel.onSetVoiceEnabled(!state.voiceEnabled) },
                        onSelectAlternate = { viewModel.onSelectAlternateRoute() },
                        onOpenExternalMaps = { MapIntentHelper.openDirections(context, activeRoute.destLat, activeRoute.destLng, activeRoute.destinationName) },
                        onStop = { viewModel.onStopNavigation() },
                    )
                }
            }
            droppedPin != null -> {
                val areaFallback = FeaturedAreaRegistry.getArea(state.activeAreaId)
                DroppedPinCard(
                    pin = droppedPin,
                    onNavigateHere = {
                        viewModel.onStartNavigation(
                            droppedPin.lat,
                            droppedPin.lng,
                            droppedPin.label,
                            areaFallback?.fallbackStartLat ?: 11.5637,
                            areaFallback?.fallbackStartLng ?: 104.9313,
                        )
                    },
                    onSetAsHome = {
                        viewModel.onSetHomeLocation(droppedPin.lat, droppedPin.lng)
                        Toast.makeText(context, msgHomeSaved, Toast.LENGTH_SHORT).show()
                    },
                    onSetAsStart = {
                        viewModel.onSetRouteOriginOverride(RouteOriginOverride(droppedPin.label, RoutePoint(droppedPin.lat, droppedPin.lng)))
                        viewModel.onClearSelection()
                        Toast.makeText(context, msgStartSet, Toast.LENGTH_SHORT).show()
                    },
                    onOpenExternalMaps = { MapIntentHelper.openDirections(context, droppedPin.lat, droppedPin.lng, droppedPin.label) },
                    onDismiss = { viewModel.onClearSelection() },
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
            selectedPlace != null -> {
                val areaFallback = FeaturedAreaRegistry.getArea(state.activeAreaId)
                FeaturedPlacePreviewCard(
                    place = selectedPlace,
                    showKhrPrimary = state.showKhrPrimary,
                    onDetails = { onOpenPlace(selectedPlace.id) },
                    onNavigateHere = {
                        viewModel.onStartNavigation(
                            selectedPlace.latitude,
                            selectedPlace.longitude,
                            selectedPlace.name,
                            areaFallback?.fallbackStartLat ?: 11.5637,
                            areaFallback?.fallbackStartLng ?: 104.9313,
                        )
                    },
                    onDismiss = { viewModel.onClearSelection() },
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
            selectedPoi != null -> {
                val areaFallback = FeaturedAreaRegistry.getArea(state.activeAreaId)
                val b = state.geoData?.manifest?.bounds
                val insideCity = b != null && selectedPoi.lat in b.south..b.north && selectedPoi.lng in b.west..b.east
                val refLat = state.userLocation?.lat ?: areaFallback?.fallbackStartLat ?: 11.5564
                val refLng = state.userLocation?.lng ?: areaFallback?.fallbackStartLng ?: 104.9282
                PoiDetailBottomCard(
                    poi = selectedPoi,
                    distanceLabel = MapPoiHelper.formatDistance(MapPoiHelper.distanceMeters(refLat, refLng, selectedPoi.lat, selectedPoi.lng)),
                    isInsideCity = insideCity,
                    onNavigateHere = {
                        viewModel.onStartNavigation(
                            selectedPoi.lat,
                            selectedPoi.lng,
                            selectedPoi.n,
                            areaFallback?.fallbackStartLat ?: 11.5637,
                            areaFallback?.fallbackStartLng ?: 104.9313,
                        )
                    },
                    onCall = { phone ->
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                        }
                    },
                    onSetAsStart = {
                        viewModel.onSetRouteOriginOverride(RouteOriginOverride(selectedPoi.n, RoutePoint(selectedPoi.lat, selectedPoi.lng)))
                        viewModel.onClearSelection()
                        Toast.makeText(context, msgStartSet, Toast.LENGTH_SHORT).show()
                    },
                    onOpenExternalMaps = { MapIntentHelper.openDirections(context, selectedPoi.lat, selectedPoi.lng, selectedPoi.n) },
                    onDismiss = { viewModel.onClearSelection() },
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
            selectedProvince != null -> {
                val areaFallback = FeaturedAreaRegistry.getArea(state.activeAreaId)
                val refLat = state.userLocation?.lat ?: state.geoData?.manifest?.defaultCenter?.lat ?: 11.5564
                val refLng = state.userLocation?.lng ?: state.geoData?.manifest?.defaultCenter?.lng ?: 104.9282
                ProvinceDetailBottomCard(
                    province = selectedProvince,
                    distanceLabel = MapPoiHelper.formatDistance(MapPoiHelper.distanceMeters(refLat, refLng, selectedProvince.lat, selectedProvince.lng)),
                    isActive3d = selectedProvince.builtIn3dAreaId == state.activeAreaId,
                    onNavigateHere = {
                        viewModel.onStartNavigation(
                            selectedProvince.lat,
                            selectedProvince.lng,
                            selectedProvince.nameEn,
                            areaFallback?.fallbackStartLat ?: 11.5637,
                            areaFallback?.fallbackStartLng ?: 104.9313,
                        )
                    },
                    onOpen3d = { areaId -> viewModel.onSwitchArea(areaId) },
                    onOpenExternalMaps = { MapIntentHelper.openDirections(context, selectedProvince.lat, selectedProvince.lng, selectedProvince.nameEn) },
                    onDismiss = { viewModel.onClearSelection() },
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
            selectedBuilding != null -> {
                val areaFallback = FeaturedAreaRegistry.getArea(state.activeAreaId)
                BuildingInspectCard(
                    info = selectedBuilding,
                    onNavigateHere = {
                        viewModel.onStartNavigation(
                            selectedBuilding.lat,
                            selectedBuilding.lng,
                            selectedBuilding.name.ifBlank { selectedBuilding.archetype },
                            areaFallback?.fallbackStartLat ?: 11.5637,
                            areaFallback?.fallbackStartLng ?: 104.9313,
                        )
                    },
                    onOpenExternalMaps = { MapIntentHelper.openDirections(context, selectedBuilding.lat, selectedBuilding.lng, selectedBuilding.name.ifBlank { selectedBuilding.archetype }) },
                    onDismiss = { viewModel.onClearSelection() },
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
            else -> Unit
        }
    }

    val stepsRoute = state.activeRoute
    if (showStepsSheet && stepsRoute != null) {
        RouteStepsSheet(
            route = stepsRoute,
            accentColor = state.selectedAvatar.accentColor,
            onDismiss = { showStepsSheet = false },
        )
    }

    if (showMapLayersSheet) {
        MapLayersSheet(
            mapStyleMode = state.mapStyleMode,
            cameraMode = state.cameraMode,
            timeOfDay = state.timeOfDay,
            showParkTrees = state.showParkTrees,
            showDrivingSigns = state.showDrivingSigns,
            showCityLights = state.showCityLights,
            showTraffic = state.showTraffic,
            showShopLabels = state.showShopLabels,
            onSelectMapStyleMode = viewModel::onSetMapStyleMode,
            onSelectCameraMode = viewModel::onSetCameraMode,
            onSelectTimeOfDay = viewModel::onSetTimeOfDay,
            onToggleParkTrees = viewModel::onSetShowParkTrees,
            onToggleDrivingSigns = viewModel::onSetShowDrivingSigns,
            onToggleCityLights = viewModel::onSetShowCityLights,
            onToggleTraffic = viewModel::onSetShowTraffic,
            onToggleShopLabels = viewModel::onSetShowShopLabels,
            onOpenOfflineMaps = {
                viewModel.onRefreshPackCatalog()
                showOfflineMapsSheet = true
            },
            onDismiss = { showMapLayersSheet = false },
        )
    }

    if (showOfflineMapsSheet) {
        OfflineMapsSheet(
            catalog = state.packCatalog,
            states = state.packStates,
            activeAreaId = state.activeAreaId,
            onOpenCity = { areaId -> viewModel.onSwitchArea(areaId) },
            onDownload = viewModel::onDownloadPack,
            onDelete = viewModel::onDeletePack,
            onDismiss = { showOfflineMapsSheet = false },
        )
    }

    if (showMapSettingsSheet) {
        MapSettingsSheet(
            selectedAvatar = state.selectedAvatar,
            showStreetSigns = state.showStreetSigns,
            showDrivingSigns = state.showDrivingSigns,
            voiceEnabled = state.voiceEnabled,
            avoidDirtRoads = state.avoidDirtRoads,
            homePlace = state.homePlace,
            graphicsQuality = state.graphicsQuality,
            showParkTrees = state.showParkTrees,
            showShadows = state.showShadows,
            showAtmosphere = state.showAtmosphere,
            timeOfDay = state.timeOfDay,
            showCityLights = state.showCityLights,
            showClouds = state.showClouds,
            showSandAndDetails = state.showSandAndDetails,
            deviceProfile = state.deviceProfile,
            onSelectAvatar = viewModel::onSelectAvatar,
            onToggleStreetSigns = viewModel::onSetShowStreetSigns,
            onToggleDrivingSigns = viewModel::onSetShowDrivingSigns,
            onToggleVoice = viewModel::onSetVoiceEnabled,
            onToggleAvoidDirtRoads = viewModel::onSetAvoidDirtRoads,
            onPickHomeOnMap = viewModel::onStartPickHome,
            onSetHomeToGps = {
                val loc = state.userLocation
                if (loc != null) {
                    viewModel.onSetHomeLocation(loc.lat, loc.lng)
                    Toast.makeText(context, msgHomeSaved, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, msgLocUnavailable, Toast.LENGTH_SHORT).show()
                }
            },
            onClearHome = viewModel::onClearHome,
            onSelectGraphicsQuality = viewModel::onSetGraphicsQuality,
            onToggleParkTrees = viewModel::onSetShowParkTrees,
            onToggleShadows = viewModel::onSetShowShadows,
            onToggleAtmosphere = viewModel::onSetShowAtmosphere,
            onSelectTimeOfDay = viewModel::onSetTimeOfDay,
            onToggleCityLights = viewModel::onSetShowCityLights,
            onToggleClouds = viewModel::onSetShowClouds,
            onToggleSandAndDetails = viewModel::onSetShowSandAndDetails,
            onDismiss = { showMapSettingsSheet = false },
        )
    }

    if (showRoutePlanner) {
        val refLat = state.userLocation?.lat ?: state.geoData?.manifest?.defaultCenter?.lat ?: 11.5564
        val refLng = state.userLocation?.lng ?: state.geoData?.manifest?.defaultCenter?.lng ?: 104.9282
        val offlineRes = remember(plannerQuery, state.places, state.geoData, state.homePlace, state.userLocation) {
            viewModel.search(plannerQuery)
        }
        var onlineRes by remember { mutableStateOf<List<OnlineSearchResult>>(emptyList()) }
        var searchingOnline by remember { mutableStateOf(false) }
        LaunchedEffect(plannerQuery, refLat, refLng) {
            val q = plannerQuery.trim()
            if (q.length < 2) {
                onlineRes = emptyList()
                searchingOnline = false
                return@LaunchedEffect
            }
            delay(350)
            searchingOnline = true
            onlineRes = OnlinePlaceSearchClient.search(q, refLat, refLng, limit = 8)
            searchingOnline = false
        }
        val mergedRes = remember(offlineRes, onlineRes, refLat, refLng) {
            OnlinePlaceSearchClient.mergeWithOffline(offlineRes, onlineRes, refLat, refLng)
        }
        val myLocLabel = tr("My Location", "ទីតាំងខ្ញុំ", "我的位置")
        val defaultDestLabel = tr("Destination", "គោលដៅ", "目的地")
        RoutePlannerSheet(
            fromLabel = plannerFromLabel,
            fromPoint = plannerFromPoint,
            toLabel = plannerToLabel,
            toPoint = plannerToPoint,
            activeField = plannerActiveField,
            onActiveFieldChange = { f ->
                plannerActiveField = f
                plannerQuery = ""
            },
            searchQuery = plannerQuery,
            onSearchQueryChange = { plannerQuery = it },
            results = mergedRes,
            isSearchingOnline = searchingOnline,
            selectedAvatar = state.selectedAvatar,
            onSelectAvatar = viewModel::onSelectAvatar,
            homePlace = state.homePlace,
            onUseMyLocation = {
                val pt = state.userLocation ?: state.geoData?.manifest?.defaultCenter?.let { RoutePoint(it.lat, it.lng) }
                if (plannerActiveField == 0) {
                    plannerFromLabel = myLocLabel
                    plannerFromPoint = pt
                    plannerFromIsMyLocation = true
                    plannerActiveField = 1
                } else {
                    plannerToLabel = myLocLabel
                    plannerToPoint = pt
                    plannerToIsMyLocation = true
                }
                plannerQuery = ""
            },
            onUseHome = { h ->
                val pt = RoutePoint(h.lat, h.lng)
                if (plannerActiveField == 0) {
                    plannerFromLabel = h.label
                    plannerFromPoint = pt
                    plannerFromIsMyLocation = false
                    plannerActiveField = 1
                } else {
                    plannerToLabel = h.label
                    plannerToPoint = pt
                    plannerToIsMyLocation = false
                }
                plannerQuery = ""
            },
            onPickResult = { item ->
                val pt = RoutePoint(item.lat, item.lng)
                if (plannerActiveField == 0) {
                    plannerFromLabel = item.title
                    plannerFromPoint = pt
                    plannerFromIsMyLocation = false
                    plannerActiveField = 1
                } else {
                    plannerToLabel = item.title
                    plannerToPoint = pt
                    plannerToIsMyLocation = false
                }
                plannerQuery = ""
            },
            onSwap = {
                val tl = plannerFromLabel
                val tp = plannerFromPoint
                val tMy = plannerFromIsMyLocation
                plannerFromLabel = plannerToLabel
                plannerFromPoint = plannerToPoint
                plannerFromIsMyLocation = plannerToIsMyLocation
                plannerToLabel = tl
                plannerToPoint = tp
                plannerToIsMyLocation = tMy
            },
            onStartRoute = {
                val dest = plannerToPoint ?: return@RoutePlannerSheet
                val start = plannerFromPoint
                val destName = plannerToLabel.ifBlank { defaultDestLabel }
                if (start != null && !plannerFromIsMyLocation) {
                    viewModel.onSetRouteOriginOverride(RouteOriginOverride(plannerFromLabel, start))
                } else {
                    viewModel.onSetRouteOriginOverride(null)
                }
                showRoutePlanner = false
                isRouteOverview = false
                viewModel.onStartNavigation(
                    destLat = dest.lat,
                    destLng = dest.lng,
                    destName = destName,
                    fallbackStartLat = start?.lat ?: refLat,
                    fallbackStartLng = start?.lng ?: refLng,
                )
            },
            onDismiss = { showRoutePlanner = false },
        )
    }

    if (showSearchSheet) {
        val refLat = state.userLocation?.lat ?: state.geoData?.manifest?.defaultCenter?.lat ?: 11.5564
        val refLng = state.userLocation?.lng ?: state.geoData?.manifest?.defaultCenter?.lng ?: 104.9282
        val offlineResults = remember(searchQuery, state.places, state.geoData, state.homePlace, state.selectedPoiCategory, state.userLocation) {
            viewModel.search(searchQuery)
        }
        var onlineResults by remember { mutableStateOf<List<OnlineSearchResult>>(emptyList()) }
        var isSearchingOnline by remember { mutableStateOf(false) }

        LaunchedEffect(searchQuery, refLat, refLng) {
            val q = searchQuery.trim()
            if (q.length < 2) {
                onlineResults = emptyList()
                isSearchingOnline = false
                return@LaunchedEffect
            }
            delay(350)
            isSearchingOnline = true
            onlineResults = OnlinePlaceSearchClient.search(q, refLat, refLng, limit = 8)
            isSearchingOnline = false
        }

        val searchResults = remember(offlineResults, onlineResults, refLat, refLng) {
            OnlinePlaceSearchClient.mergeWithOffline(offlineResults, onlineResults, refLat, refLng)
        }

        FeaturedSearchSheet(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            results = searchResults,
            isSearchingOnline = isSearchingOnline,
            recentSearches = state.recentSearches,
            selectedCategory = state.selectedPoiCategory,
            onSelectCategory = viewModel::onTogglePoiCategory,
            onSelectRecent = { searchQuery = it },
            onClearRecent = viewModel::onClearRecentSearches,
            onSelectProvince = { prov ->
                showSearchSheet = false
                searchQuery = ""
                mapLibreMap?.animateCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder()
                            .target(LatLng(prov.lat, prov.lng))
                            .zoom(if (prov.builtIn3dAreaId != null) 12.6 else prov.defaultZoom)
                            .tilt(if (prov.builtIn3dAreaId != null) 45.0 else 0.0)
                            .bearing(0.0)
                            .build(),
                    ),
                    700,
                )
                viewModel.onSelectProvince(prov)
            },
            routeOriginOverride = state.routeOriginOverride,
            homePlace = state.homePlace,
            onSetOriginOverride = viewModel::onSetRouteOriginOverride,
            onSearchExternalMaps = { q ->
                viewModel.onRecordRecentSearch(q)
                showSearchSheet = false
                MapIntentHelper.openDirections(context, state.userLocation?.lat ?: 11.5564, state.userLocation?.lng ?: 104.9282, q)
            },
            onSelect = { item ->
                if (searchQuery.trim().length >= 2) viewModel.onRecordRecentSearch(searchQuery.trim())
                showSearchSheet = false
                searchQuery = ""
                mapLibreMap?.let { map ->
                    flyToGoogleEarth(
                        map = map,
                        lat = item.lat,
                        lng = item.lng,
                        targetZoom = when (item.kind) {
                            "province" -> CambodiaProvincesRegistry.byId(item.provinceId.orEmpty())?.defaultZoom ?: 10.5
                            "spot" -> 15.6
                            else -> 17.3
                        },
                        targetTilt = if (item.kind == "province") 0.0 else 58.0,
                        targetBearing = if (item.kind == "province") 0.0 else cameraBearing.toDouble(),
                    )
                }
                when {
                    item.provinceId != null -> {
                        CambodiaProvincesRegistry.byId(item.provinceId)?.let { prov ->
                            viewModel.onSelectProvince(prov)
                        }
                    }
                    item.poiId != null -> {
                        state.geoData?.pois?.firstOrNull { it.id == item.poiId }?.let { viewModel.onSelectPoi(it) }
                    }
                    item.placeId != null -> viewModel.onSelectPlace(item.placeId)
                    item.buildingBid != null -> {
                        state.geoData?.namedBuildings?.firstOrNull { it.bid == item.buildingBid }?.let { entry ->
                            viewModel.onSelectNamedBuilding(entry)
                        }
                    }
                    else -> viewModel.onDropPin(item.lat, item.lng, item.title)
                }
            },
            onDismiss = { showSearchSheet = false },
        )
    }
}

private fun Modifier.androidxOffsetCentered(x: androidx.compose.ui.unit.Dp, y: androidx.compose.ui.unit.Dp): Modifier =
    this.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
        layout(0, 0) {
            placeable.placeRelative(
                x = x.roundToPx() - placeable.width / 2,
                y = y.roundToPx() - placeable.height - 10,
            )
        }
    }

private fun attachCambodiaBaseLayers(
    style: Style,
    mbtilesPath: String,
    p: FeaturedMapPalette,
    isDark: Boolean,
    groundBelowLayerId: String? = null,
    waterBelowLayerId: String? = null,
    roadsBelowLayerId: String? = null,
) {
    fun addLand(layer: org.maplibre.android.style.layers.Layer) {
        val anchor = groundBelowLayerId?.takeIf { style.getLayer(it) != null }
            ?: waterBelowLayerId?.takeIf { style.getLayer(it) != null }
        if (anchor != null) {
            style.addLayerBelow(layer, anchor)
        } else {
            style.addLayer(layer)
        }
    }
    fun addGround(layer: org.maplibre.android.style.layers.Layer) {
        if (waterBelowLayerId != null && style.getLayer(waterBelowLayerId) != null) {
            style.addLayerBelow(layer, waterBelowLayerId)
        } else {
            style.addLayer(layer)
        }
    }
    fun addRoad(layer: org.maplibre.android.style.layers.Layer) {
        if (roadsBelowLayerId != null && style.getLayer(roadsBelowLayerId) != null) {
            style.addLayerBelow(layer, roadsBelowLayerId)
        } else {
            style.addLayer(layer)
        }
    }
    if (style.getSource(SRC_CAMBODIA_BASE) == null) {
        style.addSource(VectorSource(SRC_CAMBODIA_BASE, "mbtiles://$mbtilesPath"))
    }
    val unifiedWaterColor = Expression.interpolate(
        Expression.linear(),
        Expression.zoom(),
        Expression.stop(13.5, p.waterFill),
        Expression.stop(17.5, p.waterShallow),
    )
    addLand(
        FillLayer(LYR_KH_COUNTRY, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "country"
            setProperties(
                PropertyFactory.fillColor(if (isDark) "#0E1A2A" else "#90A47A"),
                PropertyFactory.fillOpacity(if (isDark) 0.55f else 0.72f),
            )
        },
    )
    addLand(
        FillLayer(LYR_KH_PARKS, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_parks"
            setProperties(
                PropertyFactory.fillColor(if (isDark) "#153328" else p.forestFill),
                PropertyFactory.fillOpacity(if (isDark) 0.72f else 0.70f),
            )
        },
    )
    addGround(
        FillLayer(LYR_KH_WATER, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_water"
            setProperties(PropertyFactory.fillColor(unifiedWaterColor))
        },
    )
    addGround(
        LineLayer(LYR_KH_WATER_LINES, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_water_lines"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("river")))
            setProperties(
                PropertyFactory.lineColor(unifiedWaterColor),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 0.8f), Expression.stop(12, 2.2f), Expression.stop(17, 7.0f)),
                ),
            )
        },
    )
    // Keep straight Delta irrigation canals/streams subtle and z12.8+ so they never slash across rural highways
    addGround(
        LineLayer("lyr-kh-canals", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_water_lines"
            minZoom = 12.8f
            setFilter(Expression.neq(Expression.get("c"), Expression.literal("river")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#1D5E82" else "#4A9EC2"),
                PropertyFactory.lineOpacity(0.65f),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(12.8, 0.7f), Expression.stop(16, 2.2f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer(LYR_KH_BORDERS, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "borders"
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#475569" else "#64748B"),
                PropertyFactory.lineWidth(1.0f),
                PropertyFactory.lineDasharray(arrayOf(3f, 2f)),
            )
        },
    )
    // Seamless nationwide roads (all 175,439 OSM roads across Cambodia, exact `kh_roads` schema!)
    val isDirtExpr = Expression.eq(
        Expression.coalesce(Expression.get("sf"), Expression.literal("")),
        Expression.literal("dirt"),
    )
    addRoad(
        LineLayer("lyr-kh-roads-track", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 11.8f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("track")))
            setProperties(
                PropertyFactory.lineColor("#A67B5B"),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11.8, 0.8f), Expression.stop(14, 2.4f), Expression.stop(17, 5.0f)),
                ),
                PropertyFactory.lineDasharray(arrayOf(2.5f, 1.8f)),
                PropertyFactory.lineOpacity(0.90f),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-minor-casing", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 11.5f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("minor")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#1E293B" else "#CBD5E1"),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11.5, 1.4f), Expression.stop(14, 4.4f), Expression.stop(17, 10.2f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-minor", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 11.5f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("minor")))
            setProperties(
                PropertyFactory.lineColor(
                    Expression.switchCase(
                        isDirtExpr,
                        Expression.literal("#A67B5B"),
                        Expression.literal(if (isDark) p.roadMinor else "#55606E"),
                    ),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11.5, 0.9f), Expression.stop(14, 3.0f), Expression.stop(17, 8.0f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-tertiary-casing", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 9.5f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("tertiary")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#334155" else "#CBD5E1"),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9.5, 1.4f), Expression.stop(14, 6.0f), Expression.stop(17, 12.8f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-tertiary", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 9.5f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("tertiary")))
            setProperties(
                PropertyFactory.lineColor(
                    Expression.switchCase(
                        isDirtExpr,
                        Expression.literal("#A67B5B"),
                        Expression.literal(if (isDark) p.roadSecondary else "#3E4752"),
                    ),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(9.5, 0.9f), Expression.stop(14, 4.4f), Expression.stop(17, 10.4f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-sec-casing", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 7.5f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("secondary")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#334155" else "#CBD5E1"),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(7.5, 1.2f), Expression.stop(9.5, 2.0f), Expression.stop(14, 7.6f), Expression.stop(17, 15.6f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer(LYR_KH_ROADS_SEC, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 7.5f
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("secondary")))
            setProperties(
                PropertyFactory.lineColor(p.roadSecondary),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(7.5, 0.7f), Expression.stop(9.5, 1.3f), Expression.stop(14, 5.8f), Expression.stop(17, 12.8f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-pri-casing", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("primary")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#334155" else "#CBD5E1"),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 1.6f), Expression.stop(10, 3.0f), Expression.stop(14, 9.2f), Expression.stop(17, 18.6f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer(LYR_KH_ROADS_PRI, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("primary")))
            setProperties(
                PropertyFactory.lineColor(p.roadPrimary),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 0.9f), Expression.stop(10, 1.8f), Expression.stop(14, 7.2f), Expression.stop(17, 15.2f)),
                ),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-roads-trunk-casing", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("trunk")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#334155" else "#CBD5E1"),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 2.2f), Expression.stop(10, 3.6f), Expression.stop(14, 9.6f), Expression.stop(17, 19.6f)),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )
        },
    )
    addRoad(
        LineLayer(LYR_KH_ROADS_TRUNK, SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("trunk")))
            setProperties(
                PropertyFactory.lineColor(p.roadPrimary),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 1.2f), Expression.stop(10, 2.2f), Expression.stop(14, 7.6f), Expression.stop(17, 16.0f)),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-motorway-casing", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("motorway")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#334155" else "#64748B"),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 2.4f), Expression.stop(10, 4.0f), Expression.stop(14, 10.4f), Expression.stop(17, 20.4f)),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )
        },
    )
    addRoad(
        LineLayer("lyr-kh-motorway", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            setFilter(Expression.eq(Expression.get("c"), Expression.literal("motorway")))
            setProperties(
                PropertyFactory.lineColor(if (isDark) "#94A3B8" else "#F8FAFC"),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(6, 1.3f), Expression.stop(10, 2.4f), Expression.stop(14, 8.2f), Expression.stop(17, 16.6f)),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )
        },
    )
    addRoad(
        SymbolLayer("lyr-kh-roads-label", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_roads"
            minZoom = 10.2f
            setFilter(
                Expression.all(
                    Expression.has("n"),
                    Expression.any(
                        Expression.eq(Expression.get("c"), Expression.literal("motorway")),
                        Expression.eq(Expression.get("c"), Expression.literal("trunk")),
                        Expression.eq(Expression.get("c"), Expression.literal("primary")),
                        Expression.eq(Expression.get("c"), Expression.literal("secondary")),
                        Expression.eq(Expression.get("c"), Expression.literal("tertiary")),
                    ),
                ),
            )
            setProperties(
                PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE),
                PropertyFactory.textField(Expression.get("n")),
                PropertyFactory.textSize(10.5f),
                PropertyFactory.textColor(if (isDark) "#E2E8F0" else "#1E293B"),
                PropertyFactory.textHaloColor(if (isDark) "#0A1422" else "#F8FAFC"),
                PropertyFactory.textHaloWidth(1.4f),
                PropertyFactory.textAllowOverlap(false),
                PropertyFactory.textOptional(true),
            )
        },
    )
    addRoad(
        SymbolLayer("lyr-kh-places-label", SRC_CAMBODIA_BASE).apply {
            sourceLayer = "kh_places"
            minZoom = 7.5f
            setProperties(
                PropertyFactory.textField(Expression.get("n")),
                PropertyFactory.textSize(
                    Expression.match(
                        Expression.get("c"),
                        Expression.literal("city"), Expression.literal(13.0f),
                        Expression.literal("town"), Expression.literal(11.0f),
                        Expression.literal(9.8f),
                    ),
                ),
                PropertyFactory.textColor(if (isDark) "#F1F5F9" else "#182414"),
                PropertyFactory.textHaloColor(if (isDark) "#09111C" else "#F8FAFC"),
                PropertyFactory.textHaloWidth(1.5f),
                PropertyFactory.textAllowOverlap(false),
                PropertyFactory.textOptional(true),
            )
        },
    )
}

private fun peerLayerIds(areaId: String): List<String> = listOf(
    "lyr-peer-$areaId-green",
    "lyr-peer-$areaId-water",
    "lyr-peer-$areaId-water-l",
    "lyr-peer-$areaId-road-c",
    "lyr-peer-$areaId-road",
    "lyr-peer-$areaId-bldg2d",
    "lyr-peer-$areaId-bldg3d",
)

private fun removePeerCityLayers(style: Style, areaId: String) {
    peerLayerIds(areaId).forEach { id -> style.removeLayer(id) }
    style.removeSource("src-peer-$areaId")
}

private fun attachPeerCityLayers(
    style: Style,
    areaId: String,
    mbtilesPath: String,
    p: FeaturedMapPalette,
    isDark: Boolean,
    belowLayerId: String,
    show3D: Boolean,
    show2D: Boolean,
    showRoads: Boolean,
    sat3D: Boolean,
) {
    val srcId = "src-peer-$areaId"
    if (style.getSource(srcId) != null) return
    style.addSource(VectorSource(srcId, "mbtiles://$mbtilesPath"))

    fun add(layer: org.maplibre.android.style.layers.Layer) {
        if (style.getLayer(belowLayerId) != null) {
            style.addLayerBelow(layer, belowLayerId)
        } else {
            style.addLayer(layer)
        }
    }

    val roadVis = if (showRoads) Property.VISIBLE else Property.NONE
    add(
        FillLayer("lyr-peer-$areaId-green", srcId).apply {
            sourceLayer = "green"
            minZoom = 10.5f
            setProperties(
                PropertyFactory.fillColor(
                    Expression.match(
                        Expression.get("k"),
                        Expression.literal("forest"), Expression.literal(p.forestFill),
                        Expression.literal("crop"), Expression.literal(p.cropFill),
                        Expression.literal("park"), Expression.literal(p.parkFill),
                        Expression.literal(p.greenFill),
                    ),
                ),
                PropertyFactory.fillOpacity(0.92f),
            )
        },
    )
    add(
        FillLayer("lyr-peer-$areaId-water", srcId).apply {
            sourceLayer = "water_polys"
            minZoom = 10.5f
            setProperties(PropertyFactory.fillColor(p.waterFill), PropertyFactory.fillOpacity(0.95f))
        },
    )
    add(
        LineLayer("lyr-peer-$areaId-water-l", srcId).apply {
            sourceLayer = "water_lines"
            minZoom = 10.5f
            setProperties(
                PropertyFactory.lineColor(p.waterFill),
                PropertyFactory.lineWidth(
                    Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11, 2.4f), Expression.stop(14, 7.0f), Expression.stop(17, 20.0f)),
                ),
            )
        },
    )
    add(
        LineLayer("lyr-peer-$areaId-road-c", srcId).apply {
            sourceLayer = "roads"
            minZoom = 10.5f
            setProperties(
                PropertyFactory.lineColor(p.roadCasing),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(11, 1.4f),
                        Expression.stop(14, 4.8f),
                        Expression.stop(17, 13.0f),
                    ),
                ),
                PropertyFactory.visibility(roadVis),
            )
        },
    )
    add(
        LineLayer("lyr-peer-$areaId-road", srcId).apply {
            sourceLayer = "roads"
            minZoom = 10.5f
            setProperties(
                PropertyFactory.lineColor(
                    Expression.match(
                        Expression.get("t"),
                        Expression.literal(1), Expression.literal(p.roadPrimary),
                        Expression.literal(2), Expression.literal(p.roadSecondary),
                        Expression.literal(p.roadMinor),
                    ),
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineWidth(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(11, 0.9f),
                        Expression.stop(14, 3.4f),
                        Expression.stop(17, 10.0f),
                    ),
                ),
                PropertyFactory.visibility(roadVis),
            )
        },
    )
    val bldgColor = Expression.switchCase(
        Expression.eq(Expression.get("k"), Expression.literal("temple")), Expression.literal(p.templeHigh),
        Expression.eq(Expression.get("k"), Expression.literal("hotel")), Expression.literal(p.hotelTowerHigh),
        Expression.eq(Expression.get("k"), Expression.literal("commercial")), Expression.literal(p.commercialBody),
        Expression.eq(Expression.get("k"), Expression.literal("civic")), Expression.literal(p.civicBody),
        Expression.literal(if (isDark) p.houseMid else p.houseTall),
    )
    add(
        FillLayer("lyr-peer-$areaId-bldg2d", srcId).apply {
            sourceLayer = "buildings"
            minZoom = 11.5f
            setProperties(
                PropertyFactory.fillColor(bldgColor),
                PropertyFactory.fillOpacity(0.9f),
                PropertyFactory.visibility(if (show2D) Property.VISIBLE else Property.NONE),
            )
        },
    )
    add(
        FillExtrusionLayer("lyr-peer-$areaId-bldg3d", srcId).apply {
            sourceLayer = "buildings"
            minZoom = 11.0f
            setProperties(
                PropertyFactory.fillExtrusionColor(bldgColor),
                PropertyFactory.fillExtrusionHeight(Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(6.5))),
                PropertyFactory.fillExtrusionBase(Expression.coalesce(Expression.toNumber(Expression.get("mh")), Expression.literal(0.0))),
                PropertyFactory.fillExtrusionOpacity(if (sat3D) 0.62f else 0.94f),
                PropertyFactory.fillExtrusionVerticalGradient(true),
                PropertyFactory.visibility(if (show3D) Property.VISIBLE else Property.NONE),
            )
        },
    )
}
