package com.example.travelapp.feature.featuredmap

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.location.LocationListener
import android.location.LocationManager
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OfflinePin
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.os.CancellationSignal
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.android.style.sources.VectorSource
import kotlin.math.cos
import kotlin.math.sin

// Single native C++ binary MBTiles VectorSource + lightweight dynamic overlay sources
private const val SRC_CITY = "src-city-mbtiles"
private const val SRC_HIGHLIGHT = "src-highlight"
private const val SRC_ROUTE = "src-route"
private const val SRC_USER = "src-user"
private const val SRC_VEHICLE_3D = "src-vehicle-3d"
private const val SRC_HOME = "src-home"
private const val SRC_PLACES = "src-places"
private const val SRC_CROSSWALKS = "src-crosswalks"
private const val SRC_TRAFFIC_LIGHTS = "src-traffic-lights"
private const val SRC_TREES_3D = "src-trees-3d"
private const val SRC_SATELLITE = "src-satellite"
private const val LYR_SATELLITE = "lyr-satellite"

private const val LYR_GREEN_FILL = "lyr-green-fill"
private const val LYR_GREEN_CANOPY = "lyr-green-canopy"
private const val IMG_PARK_CANOPY = "img-park-canopy"
private const val LYR_SITE_FILL = "lyr-site-fill"
private const val LYR_SITE_OUTLINE = "lyr-site-outline"
private const val LYR_WATER_FILL = "lyr-water-fill"
private const val LYR_WATER_OUTLINE = "lyr-water-outline"
private const val LYR_WATER_LINES = "lyr-water-lines"
private const val LYR_ROAD_CASING = "lyr-road-casing"
private const val LYR_ROAD_MINOR = "lyr-road-minor"
private const val LYR_ROAD_SECONDARY = "lyr-road-secondary"
private const val LYR_ROAD_PRIMARY = "lyr-road-primary"
private const val LYR_ROAD_LANE_SEC = "lyr-road-lane-sec"
private const val LYR_ROAD_MEDIAN = "lyr-road-median"
private const val LYR_ROAD_LANE_LEFT = "lyr-road-lane-left"
private const val LYR_ROAD_LANE_RIGHT = "lyr-road-lane-right"
private const val LYR_CROSSWALKS = "lyr-crosswalks"
private const val LYR_TRAFFIC_LIGHTS_3D = "lyr-traffic-lights-3d"
private const val LYR_TREES_3D = "lyr-trees-3d"
private const val LYR_BRIDGE_SHADOW = "lyr-bridge-shadow"
private const val LYR_BRIDGES_3D = "lyr-bridges-3d"
private const val LYR_SLOPED_BRIDGES_GL = "lyr-sloped-bridges-gl"
private const val LYR_BUILDINGS_SHADOW = "lyr-buildings-shadow"
private const val LYR_BUILDINGS_2D = "lyr-buildings-2d"
private const val LYR_BUILDINGS_2D_OUTLINE = "lyr-buildings-2d-outline"
private const val LYR_BUILDINGS_3D = "lyr-buildings-3d"
private const val LYR_HIGHLIGHT_3D = "lyr-highlight-3d"
private const val LYR_HIGHLIGHT_OUTLINE = "lyr-highlight-outline"
private const val LYR_ROUTE_CASING = "lyr-route-casing"
private const val LYR_ROUTE_LINE = "lyr-route-line"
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

@Composable
fun FeaturedArea3DScreen(
    onBack: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    showBackButton: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: FeaturedArea3DViewModel = hiltViewModel(),
) {
    val bottomBarInset = contentPadding.calculateBottomPadding()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = TravelAppTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val appLang = LocalAppLanguage.current
    val isKhmer = appLang == AppLanguage.KHMER
    val areaName = FeaturedAreaRegistry.getArea(state.activeAreaId)?.let { tr(it.name, it.nameKm, it.nameZh) } ?: "3D"

    val isDark = when (state.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = remember(isDark) { FeaturedArea3DStyle.palette(isDark) }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var activeStyle by remember { mutableStateOf<Style?>(null) }
    var activeSpotId by remember { mutableStateOf<Long?>(null) }
    var cameraTilt by remember { mutableFloatStateOf(54f) }
    var cameraBearing by remember { mutableFloatStateOf(-22f) }
    var projectedLabels by remember { mutableStateOf<List<ProjectedSpotLabel>>(emptyList()) }
    var projectedRoadSigns by remember { mutableStateOf<List<ProjectedRoadSignLabel>>(emptyList()) }
    var projectedDrivingSigns by remember { mutableStateOf<List<ProjectedDrivingSign>>(emptyList()) }
    var initialDiveDone by remember { mutableStateOf(false) }
    var lastLoadedAreaId by remember { mutableStateOf<String?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var locationCancelSignal by remember { mutableStateOf<CancellationSignal?>(null) }
    var hasAutoCenteredOnUser by remember { mutableStateOf(false) }
    var hasAutoRequestedPermission by rememberSaveable { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showMapSettingsSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var lastSpokenInstruction by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    // Offline Android TTS for hands-free navigation prompts
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    val slopedBridgeController = remember {
        if (SlopedBridgeCustomLayer.isAvailable) SlopedBridgeLayerController() else null
    }
    DisposableEffect(slopedBridgeController) {
        onDispose { slopedBridgeController?.close() }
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

    val labelTitles = state.places.associate { it.id to it.localizedTitle() }
    val latestState by rememberUpdatedState(state)
    val latestLabelTitles by rememberUpdatedState(labelTitles)
    val latestOnSelectPlace by rememberUpdatedState(viewModel::onSelectPlace)
    val latestOnSelectBuilding by rememberUpdatedState(viewModel::onSelectBuilding)
    val latestOnClearSelection by rememberUpdatedState(viewModel::onClearSelection)

    val msgLocUnavailable = tr("Location unavailable", "រកទីតាំងមិនឃើញ", "无法获取位置")
    val msgOutsideArea = tr("You are outside this city map", "អ្នកនៅក្រៅផែនទីទីក្រុងនេះ", "当前位于此城市范围外")
    val msgPermNeeded = tr("Location permission needed", "ត្រូវការសិទ្ធិទីតាំង", "需要定位权限")
    val msgHomeSaved = tr("My House saved", "បានរក្សាទុកទីតាំងផ្ទះ", "已保存我的家位置")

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

    fun locateUser(centerIfInside: Boolean, autoSwitchCity: Boolean = false) {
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
                val b = latestState.geoData?.manifest?.bounds
                val inside = b != null && pt.latitude in b.south..b.north && pt.longitude in b.west..b.east
                if (inside) {
                    hasAutoCenteredOnUser = true
                    mapLibreMap?.let { map ->
                        flyToGoogleEarth(map, pt.latitude, pt.longitude, targetZoom = 17.2, targetTilt = 58.0, targetBearing = cameraBearing.toDouble())
                    }
                } else if (!autoSwitchCity) {
                    Toast.makeText(context, msgOutsideArea, Toast.LENGTH_SHORT).show()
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
            locateUser(centerIfInside = true)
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
        if (places.isEmpty()) {
            projectedLabels = emptyList()
            return
        }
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

        // Project REAL OSM driving signs (Speed limits, Traffic Signals, Crosswalks, Police, Stop)
        val allDriveSigns = latestState.geoData?.drivingSigns.orEmpty()
        if (latestState.showDrivingSigns && allDriveSigns.isNotEmpty() && cam.zoom >= 15.6) {
            val visBounds = map.projection.visibleRegion.latLngBounds
            val driveLabels = ArrayList<ProjectedDrivingSign>(20)
            for (s in allDriveSigns) {
                if (s.lat !in visBounds.latitudeSouth..visBounds.latitudeNorth || s.lng !in visBounds.longitudeWest..visBounds.longitudeEast) continue
                val pt = map.projection.toScreenLocation(LatLng(s.lat, s.lng))
                driveLabels.add(ProjectedDrivingSign(kind = s.kind, xPx = pt.x, yPx = pt.y, value = s.value))
                if (driveLabels.size >= 24) break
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
    DisposableEffect(isNavigating, state.isSimulating, context) {
        if (!isNavigating || state.isSimulating || !hasLocationPermission(context)) return@DisposableEffect onDispose { }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@DisposableEffect onDispose { }
        val listener = LocationListener { loc ->
            viewModel.onUpdateUserLocation(
                loc.latitude,
                loc.longitude,
                if (loc.hasBearing()) loc.bearing else null,
                if (loc.hasSpeed()) loc.speed else null,
            )
        }
        @SuppressLint("MissingPermission")
        fun register() {
            runCatching { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 2f, listener) }
            runCatching { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3_000L, 6f, listener) }
        }
        register()
        onDispose { runCatching { lm.removeUpdates(listener) } }
    }

    // Real-time drive simulation along the active route for testing live speed, ETA & chase camera at home
    LaunchedEffect(state.isSimulating, state.activeRoute?.geoJson, state.selectedAvatar) {
        val route = state.activeRoute ?: return@LaunchedEffect
        if (!state.isSimulating || route.points.size < 2) return@LaunchedEffect
        var segIdx = 0
        var t = 0.0
        val dtSec = 0.25
        while (segIdx < route.points.lastIndex) {
            val a = route.points[segIdx]
            val b = route.points[segIdx + 1]
            val segLen = FeaturedRoadRouter.distanceMeters(a.lat, a.lng, b.lat, b.lng).coerceAtLeast(1.0)
            val speedMps = (latestState.selectedAvatar.speedMetersPerMin / 60.0).coerceAtLeast(1.4)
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
            val brg = FeaturedRoadRouter.bearingDegrees(p0.lat, p0.lng, p1.lat, p1.lng).toFloat()
            viewModel.onUpdateUserLocation(curLat, curLng, brg, speedMps.toFloat())
            delay((dtSec * 1000).toLong())
        }
        viewModel.onToggleSimulate()
    }

    // Apple/Google Maps-style chase camera (heading-up + speed-based zoom)
    LaunchedEffect(state.followUser, state.userLocation, state.userBearingDeg, state.activeRoute?.geoJson, state.liveSpeedKmh) {
        if (!state.followUser || state.activeRoute == null) return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val loc = state.userLocation ?: return@LaunchedEffect
        val speedZoom = when {
            state.liveSpeedKmh >= 50.0 -> 16.8
            state.liveSpeedKmh >= 25.0 -> 17.3
            else -> 17.8
        }
        map.animateCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(LatLng(loc.lat, loc.lng))
                    .zoom(speedZoom)
                    .tilt(64.0)
                    .bearing(state.userBearingDeg.toDouble())
                    .build(),
            ),
            420,
        )
    }

    // Speak new turn instructions offline via Android TTS
    LaunchedEffect(state.activeRoute?.nextTurn?.instruction, state.voiceEnabled) {
        val instr = state.activeRoute?.nextTurn?.instruction ?: run {
            lastSpokenInstruction = null
            return@LaunchedEffect
        }
        if (state.voiceEnabled && instr != lastSpokenInstruction) {
            lastSpokenInstruction = instr
            ttsEngine?.speak(instr, TextToSpeech.QUEUE_FLUSH, null, "tovna_nav")
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        var destroyed = false
        val observer = LifecycleEventObserver { _, event ->
            if (destroyed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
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
            map.setMinZoomPreference(10.8)
            map.setMaxZoomPreference(19.0)
            map.setMaxPitchPreference(78.0)

            map.addOnCameraMoveListener { refreshHudFromMap(map) }
            map.addOnCameraIdleListener { refreshHudFromMap(map) }
            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE && latestState.followUser) {
                    viewModel.onSetFollowUser(false)
                }
            }

            map.addOnMapLongClickListener { latLng ->
                viewModel.onSetHomeLocation(latLng.latitude, latLng.longitude)
                Toast.makeText(context, msgHomeSaved, Toast.LENGTH_SHORT).show()
                true
            }

            // Instant native C++ vector tile hit-testing (no chunk streamer lookup!)
            map.addOnMapClickListener { latLng ->
                val sp = map.projection.toScreenLocation(latLng)
                val tol = 22f * density
                val tapBox = RectF(sp.x - tol, sp.y - tol, sp.x + tol, sp.y + tol)

                val pinHits = map.queryRenderedFeatures(tapBox, LYR_PLACES_PIN, LYR_PLACES_HALO)
                val placeId = pinHits.firstOrNull()?.getNumberProperty("id")?.toLong()
                if (placeId != null) {
                    latestOnSelectPlace(placeId)
                    return@addOnMapClickListener true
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

    // Load native C++ MBTiles VectorSource once per city/theme (never reload when Phase-2 binary graph finishes in background!)
    LaunchedEffect(mapLibreMap, state.geoData?.manifest?.id, state.geoData?.mbtilesPath, isDark) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val geo = state.geoData ?: return@LaunchedEffect
        val p = palette

        val b = geo.manifest.bounds
        map.setLatLngBoundsForCameraTarget(
            LatLngBounds.Builder()
                .include(LatLng(b.south, b.west))
                .include(LatLng(b.north, b.east))
                .build(),
        )

        val areaChanged = lastLoadedAreaId != null && lastLoadedAreaId != geo.manifest.id
        val focusLat = if (areaChanged) geo.manifest.defaultCenter.lat else (latestState.initialLat ?: geo.manifest.defaultCenter.lat)
        val focusLng = if (areaChanged) geo.manifest.defaultCenter.lng else (latestState.initialLng ?: geo.manifest.defaultCenter.lng)
        val hasDeepLink = !areaChanged && latestState.initialLat != null && latestState.initialLng != null
        val isFirstLoad = activeStyle == null

        map.setStyle(Style.Builder().fromJson(FeaturedArea3DStyle.baseStyleJson(isDark))) { style ->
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
            val initPt = latestState.userLocation ?: latestState.activeRoute?.points?.firstOrNull()
            style.addSource(
                GeoJsonSource(SRC_USER, initPt?.let { pointGeoJson(it.lat, it.lng, latestState.userBearingDeg) } ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION),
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
            // Green parks & forest with GPU-tiled botanical tree canopy pattern
            style.addImage(
                IMG_PARK_CANOPY,
                createParkCanopyBitmap(p.greenFill, p.greenCanopyDark, p.greenCanopyLight),
            )
            style.addLayer(
                FillLayer(LYR_GREEN_FILL, SRC_CITY).apply {
                    sourceLayer = "green"
                    setProperties(PropertyFactory.fillColor(p.greenFill), PropertyFactory.fillOutlineColor(p.greenOutline), PropertyFactory.fillOpacity(0.95f))
                },
            )
            style.addLayer(
                FillLayer(LYR_GREEN_CANOPY, SRC_CITY).apply {
                    sourceLayer = "green"
                    minZoom = 13.0f
                    setProperties(PropertyFactory.fillPattern(IMG_PARK_CANOPY), PropertyFactory.fillOpacity(0.72f))
                },
            )
            // Archaeological grounds
            style.addLayer(
                FillLayer(LYR_SITE_FILL, SRC_CITY).apply {
                    sourceLayer = "sites"
                    setProperties(PropertyFactory.fillColor(p.siteFill), PropertyFactory.fillOpacity(0.88f))
                },
            )
            style.addLayer(
                LineLayer(LYR_SITE_OUTLINE, SRC_CITY).apply {
                    sourceLayer = "sites"
                    setProperties(PropertyFactory.lineColor(p.siteOutline), PropertyFactory.lineWidth(1.4f))
                },
            )
            // Water moats, rivers & lakes
            style.addLayer(
                FillLayer(LYR_WATER_FILL, SRC_CITY).apply {
                    sourceLayer = "water_polys"
                    setProperties(
                        PropertyFactory.fillColor(Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(11, p.waterDeep), Expression.stop(15, p.waterFill))),
                        PropertyFactory.fillOpacity(0.96f),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_WATER_OUTLINE, SRC_CITY).apply {
                    sourceLayer = "water_polys"
                    setProperties(PropertyFactory.lineColor(p.waterOutline), PropertyFactory.lineWidth(0.8f), PropertyFactory.lineOpacity(0.75f))
                },
            )
            style.addLayer(
                LineLayer(LYR_WATER_LINES, SRC_CITY).apply {
                    sourceLayer = "water_lines"
                    setProperties(
                        PropertyFactory.lineColor(p.waterFill),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(11, 3.5f),
                                Expression.stop(14, 11.0f),
                                Expression.stop(16, 26.0f),
                                Expression.stop(18, 52.0f),
                            ),
                        ),
                    )
                },
            )
            // Sun-aligned bridge shadow (SW 225 deg sun -> NE cast shadow [+X, -Y])
            style.addLayer(
                FillLayer(LYR_BRIDGE_SHADOW, SRC_CITY).apply {
                    sourceLayer = "bridges"
                    minZoom = 12.0f
                    setFilter(Expression.eq(Expression.get("p"), Expression.literal("deck")))
                    setProperties(
                        PropertyFactory.fillColor(p.buildingShadow),
                        PropertyFactory.fillOpacity(if (isDark) 0.58f else 0.36f),
                        PropertyFactory.fillTranslate(arrayOf(9.0f, -8.0f)),
                    )
                },
            )
            style.addLayer(
                FillLayer("lyr-bridge-deck-pad", SRC_CITY).apply {
                    sourceLayer = "bridges"
                    minZoom = 12.0f
                    setFilter(Expression.eq(Expression.get("p"), Expression.literal("deck")))
                    setProperties(
                        PropertyFactory.fillColor(p.bridgePillar),
                        PropertyFactory.fillOpacity(0.95f),
                    )
                },
            )
            // Meter-locked Web Mercator exponential(2.0) roads — ZERO separation when zooming in, exact 1:1 match with bridges!
            style.addLayer(
                LineLayer(LYR_ROAD_CASING, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setProperties(
                        PropertyFactory.lineColor(p.roadCasing),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(11, Expression.match(Expression.get("t"), Expression.literal(1), Expression.literal(3.4f), Expression.literal(2), Expression.literal(2.2f), Expression.literal(1.2f))),
                                Expression.stop(15, Expression.match(Expression.get("t"), Expression.literal(1), Expression.literal(7.2f), Expression.literal(2), Expression.literal(4.8f), Expression.literal(3.1f))),
                                Expression.stop(19, Expression.match(Expression.get("t"), Expression.literal(1), Expression.literal(112.0f), Expression.literal(2), Expression.literal(73.0f), Expression.literal(46.0f))),
                            ),
                        ),
                    )
                },
            )
            // Minor streets (5.5 m real-world width) + ochre-brown dirt/sand/laterite roads
            style.addLayer(
                LineLayer(LYR_ROAD_MINOR, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(Expression.eq(Expression.get("t"), Expression.literal(3)))
                    setProperties(
                        PropertyFactory.lineColor(
                            Expression.switchCase(
                                Expression.eq(Expression.get("sf"), Expression.literal("dirt")),
                                Expression.literal("#A67B5B"),
                                Expression.literal(p.roadMinor),
                            ),
                        ),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(13, 1.4f),
                                Expression.stop(15, 2.35f),
                                Expression.stop(19, 37.6f),
                            ),
                        ),
                    )
                },
            )
            // Secondary roads (9.0 m real-world width)
            style.addLayer(
                LineLayer(LYR_ROAD_SECONDARY, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(Expression.eq(Expression.get("t"), Expression.literal(2)))
                    setProperties(
                        PropertyFactory.lineColor(p.roadSecondary),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(12, 1.8f),
                                Expression.stop(15, 3.85f),
                                Expression.stop(19, 61.5f),
                            ),
                        ),
                    )
                },
            )
            // 2-lane center dashed marking on secondary avenues
            style.addLayer(
                LineLayer(LYR_ROAD_LANE_SEC, SRC_CITY).apply {
                    sourceLayer = "roads"
                    minZoom = 15.2f
                    setFilter(Expression.eq(Expression.get("t"), Expression.literal(2)))
                    setProperties(
                        PropertyFactory.lineColor(p.roadLaneMark),
                        PropertyFactory.lineDasharray(arrayOf(3.0f, 3.2f)),
                        PropertyFactory.lineWidth(0.95f),
                        PropertyFactory.lineOpacity(0.68f),
                    )
                },
            )
            // Primary TWO-WAY boulevards (14.0 m real-world width, exact match to 7.0 m half_w bridge decks!)
            style.addLayer(
                LineLayer(LYR_ROAD_PRIMARY, SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.get("t"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(-1)),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.roadPrimary),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(11, 2.5f),
                                Expression.stop(15, 5.98f),
                                Expression.stop(19, 95.7f),
                            ),
                        ),
                    )
                },
            )
            // Primary ONE-WAY carriageways & ramps (5.2 m for 1-lane ramps, 9.5 m for 2+ lane carriageways!)
            style.addLayer(
                LineLayer("lyr-road-primary-ow", SRC_CITY).apply {
                    sourceLayer = "roads"
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.get("t"), Expression.literal(1)),
                            Expression.any(
                                Expression.eq(Expression.get("ow"), Expression.literal(1)),
                                Expression.eq(Expression.get("ow"), Expression.literal(-1)),
                            ),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.roadPrimary),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.exponential(2.0f),
                                Expression.zoom(),
                                Expression.stop(11, 2.2f),
                                Expression.stop(15, Expression.match(Expression.get("ln"), Expression.literal(1), Expression.literal(2.22f), Expression.literal(4.06f))),
                                Expression.stop(19, Expression.match(Expression.get("ln"), Expression.literal(1), Expression.literal(35.5f), Expression.literal(65.0f))),
                            ),
                        ),
                    )
                },
            )
            // Yellow center median ONLY on two-way primary roads (NEVER down the middle of a one-way carriageway!)
            style.addLayer(
                LineLayer(LYR_ROAD_MEDIAN, SRC_CITY).apply {
                    sourceLayer = "roads"
                    minZoom = 14.8f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.get("t"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(-1)),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor("#F59E0B"),
                        PropertyFactory.lineWidth(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(15, 1.1f),
                                Expression.stop(18, 2.2f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.92f),
                    )
                },
            )
            // Single clean white dashed divider down multi-lane ONE-WAY primary carriageways (skip 1-lane ramps!)
            style.addLayer(
                LineLayer("lyr-road-lane-oneway", SRC_CITY).apply {
                    sourceLayer = "roads"
                    minZoom = 15.0f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.get("t"), Expression.literal(1)),
                            Expression.neq(Expression.get("ln"), Expression.literal(1)),
                            Expression.any(
                                Expression.eq(Expression.get("ow"), Expression.literal(1)),
                                Expression.eq(Expression.get("ow"), Expression.literal(-1)),
                            ),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.roadLaneMark),
                        PropertyFactory.lineDasharray(arrayOf(3.2f, 3.6f)),
                        PropertyFactory.lineWidth(1.0f),
                        PropertyFactory.lineOpacity(0.72f),
                    )
                },
            )
            // Outer white dashed lanes ONLY on wide TWO-WAY primary boulevards
            style.addLayer(
                LineLayer(LYR_ROAD_LANE_LEFT, SRC_CITY).apply {
                    sourceLayer = "roads"
                    minZoom = 15.2f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.get("t"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(-1)),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.roadLaneMark),
                        PropertyFactory.lineDasharray(arrayOf(3.2f, 3.6f)),
                        PropertyFactory.lineWidth(1.1f),
                        PropertyFactory.lineOffset(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(15, -2.6f),
                                Expression.stop(16, -4.6f),
                                Expression.stop(18, -10.5f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.86f),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_ROAD_LANE_RIGHT, SRC_CITY).apply {
                    sourceLayer = "roads"
                    minZoom = 15.2f
                    setFilter(
                        Expression.all(
                            Expression.eq(Expression.get("t"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(1)),
                            Expression.neq(Expression.get("ow"), Expression.literal(-1)),
                        ),
                    )
                    setProperties(
                        PropertyFactory.lineColor(p.roadLaneMark),
                        PropertyFactory.lineDasharray(arrayOf(3.2f, 3.6f)),
                        PropertyFactory.lineWidth(1.1f),
                        PropertyFactory.lineOffset(
                            Expression.interpolate(
                                Expression.linear(),
                                Expression.zoom(),
                                Expression.stop(15, 2.6f),
                                Expression.stop(16, 4.6f),
                                Expression.stop(18, 10.5f),
                            ),
                        ),
                        PropertyFactory.lineOpacity(0.86f),
                    )
                },
            )
            // Zebra crosswalk stripes at major intersections
            style.addLayer(
                FillLayer(LYR_CROSSWALKS, SRC_CROSSWALKS).apply {
                    minZoom = 15.2f
                    setProperties(
                        PropertyFactory.fillColor("#F8FAFC"),
                        PropertyFactory.fillOpacity(0.90f),
                    )
                },
            )
            // 3D traffic light poles, gantry arms & glowing Red/Amber/Green signal heads at major junctions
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
            // Real 3D yellow Jersey barrier median separators down the gap between twin dual-carriageway roads!
            style.addLayer(
                FillExtrusionLayer("lyr-medians-3d", SRC_CITY).apply {
                    sourceLayer = "medians"
                    minZoom = 14.5f
                    setProperties(
                        PropertyFactory.fillExtrusionColor("#F59E0B"),
                        PropertyFactory.fillExtrusionHeight(Expression.coalesce(Expression.toNumber(Expression.get("h")), Expression.literal(0.68))),
                        PropertyFactory.fillExtrusionBase(Expression.literal(0.0)),
                        PropertyFactory.fillExtrusionOpacity(0.98f),
                        PropertyFactory.fillExtrusionVerticalGradient(true),
                    )
                },
            )
            // Active navigation route
            style.addLayer(
                LineLayer(LYR_ROUTE_CASING, SRC_ROUTE).apply {
                    setProperties(
                        PropertyFactory.lineColor("#FFFFFF"),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(10.0f),
                        PropertyFactory.lineOpacity(0.92f),
                    )
                },
            )
            style.addLayer(
                LineLayer(LYR_ROUTE_LINE, SRC_ROUTE).apply {
                    setProperties(
                        PropertyFactory.lineColor(latestState.selectedAvatar.accentHex),
                        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                        PropertyFactory.lineWidth(6.5f),
                        PropertyFactory.lineOpacity(0.98f),
                    )
                },
            )

            val multiPartColorExpr = Expression.switchCase(
                Expression.eq(Expression.get("p"), Expression.literal("awning")), Expression.literal(p.shopAwning),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("hotel")), Expression.eq(Expression.get("p"), Expression.literal("base"))), Expression.literal(p.hotelBase),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("hotel")), Expression.eq(Expression.get("p"), Expression.literal("penthouse"))), Expression.literal(p.hotelCrown),
                Expression.all(Expression.eq(Expression.get("k"), Expression.literal("apartment")), Expression.eq(Expression.get("p"), Expression.literal("penthouse"))), Expression.literal(p.aptPenthouse),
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
                                Expression.stop(16.0, if (isDark) 0.48f else 0.25f),
                                Expression.stop(18.5, if (isDark) 0.54f else 0.30f),
                            ),
                        ),
                        PropertyFactory.fillTranslate(arrayOf(5.0f, -4.5f)),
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
            // Native C++ OpenGL ES 3.0 smooth sloped 3D bridges (deck, parapets, piers & sun-aligned shadow)
            if (slopedBridgeController != null) {
                runCatching {
                    style.addLayer(slopedBridgeController.createLayer(LYR_SLOPED_BRIDGES_GL))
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
            // My House pin
            style.addLayer(
                CircleLayer(LYR_HOME_PIN, SRC_HOME).apply {
                    setProperties(
                        PropertyFactory.circleRadius(9.5f),
                        PropertyFactory.circleColor("#F97316"),
                        PropertyFactory.circleStrokeColor("#FFFFFF"),
                        PropertyFactory.circleStrokeWidth(2.6f),
                        PropertyFactory.circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_VIEWPORT),
                    )
                },
            )
            // Real 3D extruded Motor / Car / Bike / Walk model
            style.addLayer(
                CircleLayer(LYR_USER_HALO, SRC_USER).apply {
                    setProperties(
                        PropertyFactory.circleRadius(24f),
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
                val curUser = latestState.userLocation
                val userInside = curUser != null && curUser.lat in b.south..b.north && curUser.lng in b.west..b.east
                if (hasDeepLink && !initialDiveDone) {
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
        state.slopedBridges3d,
        state.bridgeHeight,
        state.showParkTrees,
        state.showShadows,
        state.showAtmosphere,
        isDark,
    ) {
        val style = activeStyle ?: return@LaunchedEffect
        val isSat = state.mapStyleMode != FeaturedMapStyleMode.VECTOR
        val show3DBuildings = when {
            state.mapStyleMode == FeaturedMapStyleMode.SATELLITE -> false
            state.cameraMode == FeaturedCameraMode.VIEW_2D -> false
            else -> true
        }
        val useSlopedBridges = slopedBridgeController != null &&
            state.slopedBridges3d &&
            show3DBuildings &&
            state.mapStyleMode != FeaturedMapStyleMode.SATELLITE
        val showVectorGround = if (isSat) Property.NONE else Property.VISIBLE
        style.getLayer(LYR_SATELLITE)?.setProperties(PropertyFactory.visibility(if (isSat) Property.VISIBLE else Property.NONE))
        listOf(LYR_GREEN_FILL, LYR_GREEN_CANOPY, LYR_SITE_FILL, LYR_SITE_OUTLINE, LYR_WATER_FILL, LYR_WATER_OUTLINE, LYR_WATER_LINES).forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(showVectorGround))
        }
        // Keep subtle roads visible on Sat 3D, hide heavy opaque fills on pure Satellite
        val roadVis = if (state.mapStyleMode == FeaturedMapStyleMode.SATELLITE) Property.NONE else Property.VISIBLE
        listOf(LYR_ROAD_CASING, LYR_ROAD_MINOR, LYR_ROAD_SECONDARY, LYR_ROAD_PRIMARY, "lyr-road-primary-ow", LYR_ROAD_LANE_SEC, LYR_ROAD_MEDIAN, "lyr-road-lane-oneway", LYR_ROAD_LANE_LEFT, LYR_ROAD_LANE_RIGHT, "lyr-medians-3d").forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(roadVis))
        }
        // Hide flat 2D bridge pad/curbs/shadow whenever smooth sloped C++ 3D bridges are active!
        val flatBridgeVis = if (roadVis == Property.VISIBLE && !useSlopedBridges) Property.VISIBLE else Property.NONE
        listOf("lyr-bridge-deck-pad", LYR_BRIDGES_3D).forEach { id ->
            style.getLayer(id)?.setProperties(PropertyFactory.visibility(flatBridgeVis))
        }
        style.getLayer(LYR_BRIDGE_SHADOW)?.setProperties(
            PropertyFactory.visibility(
                if (showVectorGround == Property.VISIBLE && state.showShadows && !useSlopedBridges) Property.VISIBLE else Property.NONE,
            ),
        )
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
        val show2D = state.mapStyleMode == FeaturedMapStyleMode.VECTOR && state.cameraMode == FeaturedCameraMode.VIEW_2D
        style.getLayer(LYR_BUILDINGS_2D)?.setProperties(PropertyFactory.visibility(if (show2D) Property.VISIBLE else Property.NONE))
        style.getLayer(LYR_BUILDINGS_2D_OUTLINE)?.setProperties(PropertyFactory.visibility(if (show2D) Property.VISIBLE else Property.NONE))

        slopedBridgeController?.updateParams(
            visible = useSlopedBridges,
            heightScale = state.bridgeHeight.scale,
            showShadows = state.showShadows && !isSat,
            showAtmosphere = state.showAtmosphere && !isSat,
            darkMode = isDark,
        )
        mapLibreMap?.triggerRepaint()
    }

    // Pop in background-loaded off-road 3D park trees without reloading the whole map style!
    LaunchedEffect(activeStyle, state.geoData?.treesGeoJson) {
        val trees = state.geoData?.treesGeoJson ?: return@LaunchedEffect
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_TREES_3D)?.setGeoJson(trees)
    }

    // Push background-loaded binary TNB3 sloped bridge mesh to the native C++ OpenGL layer!
    LaunchedEffect(slopedBridgeController, activeStyle, state.geoData?.bridgesMeshBytes) {
        val bytes = state.geoData?.bridgesMeshBytes ?: return@LaunchedEffect
        if (slopedBridgeController?.uploadMesh(bytes) == true) {
            mapLibreMap?.triggerRepaint()
        }
    }

    LaunchedEffect(activeStyle, state.selectedBuilding) {
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_HIGHLIGHT)?.setGeoJson(
            state.selectedBuilding?.highlightGeoJson ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    LaunchedEffect(activeStyle, state.selectedAvatar, state.userLocation, state.userBearingDeg, state.activeRoute) {
        val style = activeStyle ?: return@LaunchedEffect
        val avatar = state.selectedAvatar
        val pt = state.userLocation ?: state.activeRoute?.points?.firstOrNull()
        style.getLayer(LYR_USER_HALO)?.setProperties(PropertyFactory.circleColor(avatar.accentHex))
        style.getLayer(LYR_ROUTE_LINE)?.setProperties(PropertyFactory.lineColor(avatar.accentHex))
        style.getSourceAs<GeoJsonSource>(SRC_USER)?.setGeoJson(
            if (pt != null) pointGeoJson(pt.lat, pt.lng, state.userBearingDeg) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
        style.getSourceAs<GeoJsonSource>(SRC_VEHICLE_3D)?.setGeoJson(
            if (pt != null) createVehicle3DGeoJson(pt.lat, pt.lng, state.userBearingDeg, avatar) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    LaunchedEffect(activeStyle, state.homeLocation) {
        val home = state.homeLocation
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_HOME)?.setGeoJson(
            if (home != null) pointGeoJson(home.lat, home.lng) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
        )
    }

    LaunchedEffect(activeStyle, mapLibreMap, state.activeRoute) {
        val style = activeStyle ?: return@LaunchedEffect
        val src = style.getSourceAs<GeoJsonSource>(SRC_ROUTE) ?: return@LaunchedEffect
        val route = state.activeRoute ?: run {
            src.setGeoJson(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
            return@LaunchedEffect
        }
        src.setGeoJson(route.geoJson)
        val map = mapLibreMap ?: return@LaunchedEffect
        val start = route.points.firstOrNull() ?: return@LaunchedEffect
        val end = route.points.lastOrNull() ?: return@LaunchedEffect
        if (route.points.size >= 2) {
            val heading = FeaturedRoadRouter.bearingDegrees(start.lat, start.lng, end.lat, end.lng)
            val fitZoom = when {
                route.distanceMeters < 350 -> 17.4
                route.distanceMeters < 900 -> 16.2
                route.distanceMeters < 2_000 -> 15.1
                else -> 14.0
            }
            flyToGoogleEarth(map, (start.lat + end.lat) / 2.0, (start.lng + end.lng) / 2.0, fitZoom, 58.0, heading)
        }
    }

    LaunchedEffect(activeStyle, state.places, state.selectedPlaceId, isKhmer) {
        activeStyle?.getSourceAs<GeoJsonSource>(SRC_PLACES)?.setGeoJson(FeaturedArea3DStyle.placesToGeoJson(state.places, isKhmer))
        mapLibreMap?.let { refreshHudFromMap(it) }
    }

    LaunchedEffect(activeStyle, mapLibreMap, state.cameraMode) {
        val style = activeStyle ?: return@LaunchedEffect
        val map = mapLibreMap ?: return@LaunchedEffect
        val is3d = state.cameraMode != FeaturedCameraMode.VIEW_2D
        val vis3d = if (is3d) Property.VISIBLE else Property.NONE
        val vis2d = if (is3d) Property.NONE else Property.VISIBLE
        style.getLayer(LYR_BUILDINGS_3D)?.setProperties(PropertyFactory.visibility(vis3d))
        style.getLayer(LYR_BUILDINGS_SHADOW)?.setProperties(PropertyFactory.visibility(vis3d))
        style.getLayer(LYR_BUILDINGS_2D)?.setProperties(PropertyFactory.visibility(vis2d))
        style.getLayer(LYR_BUILDINGS_2D_OUTLINE)?.setProperties(PropertyFactory.visibility(vis2d))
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
            SkyHorizonOverlay(tilt = cameraTilt, palette = palette, modifier = Modifier.align(Alignment.TopCenter))
        }

        if (projectedRoadSigns.isNotEmpty() || projectedDrivingSigns.isNotEmpty()) {
            ProjectedMapSignsOverlay(
                roadSigns = projectedRoadSigns,
                drivingSigns = projectedDrivingSigns,
            )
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

        // Top bar: Back, City Switcher, Search, Mode toggle
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).statusBarsPadding().padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showBackButton) {
                    MapControlButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("Back", "ត្រឡប់", "返回"), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }

                val nextArea = FeaturedAreaRegistry.areas.firstOrNull { it.areaId != state.activeAreaId }
                Surface(
                    onClick = { nextArea?.let { viewModel.onSwitchArea(it.areaId) } },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(1f).shadow(4.dp, RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Icon(
                            imageVector = when (state.cameraMode) {
                                FeaturedCameraMode.FIRST_PERSON -> Icons.AutoMirrored.Rounded.DirectionsWalk
                                FeaturedCameraMode.VIEW_3D -> Icons.Rounded.ViewInAr
                                FeaturedCameraMode.VIEW_2D -> Icons.Rounded.Layers
                            },
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (state.cameraMode == FeaturedCameraMode.FIRST_PERSON) tr("Street View", "ទិដ្ឋភាពផ្លូវ", "街景视角") else areaName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = tr("Switch city", "ប្តូរទីក្រុង", "切换城市"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }

                MapControlButton(onClick = { showSearchSheet = true }) {
                    Icon(Icons.Rounded.Search, contentDescription = tr("Search map", "ស្វែងរកលើផែនទី", "搜索地图"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                }

                MapControlButton(onClick = { showMapSettingsSheet = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = tr("Map settings", "ការកំណត់ផែនទី", "地图设置"), tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                }
            }

            val spots = state.geoData?.manifest?.spots.orEmpty()
            val activeNavHint = state.activeRoute?.nextTurn
            if (activeNavHint != null) {
                TurnHintBanner(hint = activeNavHint, accentColor = Color(android.graphics.Color.parseColor(state.selectedAvatar.accentHex)))
            } else if (spots.isNotEmpty()) {
                LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.homeLocation?.let { home ->
                        item(key = "home_chip", contentType = "spot_chip") {
                            Surface(
                                onClick = {
                                    mapLibreMap?.let { map -> flyToGoogleEarth(map, home.lat, home.lng, 17.2, 58.0, cameraBearing.toDouble()) }
                                },
                                shape = RoundedCornerShape(50),
                                color = secondaryColor,
                                border = BorderStroke(1.dp, secondaryColor),
                                modifier = Modifier.heightIn(min = 36.dp),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary, modifier = Modifier.size(15.dp))
                                    Text(text = tr("My House", "ផ្ទះខ្ញុំ", "我的家"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                    items(items = spots, key = { it.id }, contentType = { "spot_chip" }) { spot ->
                        val selected = activeSpotId == spot.id
                        Surface(
                            onClick = { flyToSpot(spot) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) secondaryColor else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, if (selected) secondaryColor else colors.border),
                            modifier = Modifier.heightIn(min = 36.dp),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isKhmer && spot.nameKm.isNotBlank()) spot.nameKm else spot.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        val hasBottomCard = state.selectedPlace != null || state.selectedBuilding != null || state.activeRoute != null
        val bottomPadOffset = (if (hasBottomCard) 176.dp else 18.dp) + bottomBarInset
        val navBarMod = if (bottomBarInset > 0.dp) Modifier.padding(bottom = bottomBarInset) else Modifier.navigationBarsPadding()

        if (state.cameraMode == FeaturedCameraMode.FIRST_PERSON) {
            FirstPersonWalkPad(
                onStepForward = { stepCameraAlongHeading(55.0) },
                onStepBackward = { stepCameraAlongHeading(-55.0) },
                onTurnLeft = { turnCamera(-28.0) },
                onTurnRight = { turnCamera(28.0) },
                modifier = Modifier.align(Alignment.BottomStart).then(if (bottomBarInset > 0.dp) Modifier else Modifier.navigationBarsPadding()).padding(start = 14.dp, bottom = bottomPadOffset),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).then(if (bottomBarInset > 0.dp) Modifier else Modifier.navigationBarsPadding()).padding(end = 14.dp, bottom = bottomPadOffset),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CompassControlButton(
                bearing = cameraBearing,
                onResetNorth = {
                    mapLibreMap?.let { map ->
                        map.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(map.cameraPosition).bearing(0.0).build()), 450)
                    }
                },
            )
            MapControlButton(onClick = { mapLibreMap?.animateCamera(CameraUpdateFactory.zoomIn(), 250) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(onClick = { mapLibreMap?.animateCamera(CameraUpdateFactory.zoomOut(), 250) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(
                onClick = {
                    val def = state.geoData?.manifest?.defaultCenter ?: return@MapControlButton
                    activeSpotId = state.geoData?.manifest?.spots?.firstOrNull()?.id
                    mapLibreMap?.let { map ->
                        flyToGoogleEarth(
                            map = map,
                            lat = def.lat,
                            lng = def.lng,
                            targetZoom = def.zoom,
                            targetTilt = when (state.cameraMode) {
                                FeaturedCameraMode.VIEW_2D -> 0.0
                                FeaturedCameraMode.VIEW_3D -> def.tilt
                                FeaturedCameraMode.FIRST_PERSON -> 74.0
                            },
                            targetBearing = if (state.cameraMode == FeaturedCameraMode.VIEW_2D) 0.0 else def.bearing,
                        )
                    }
                },
            ) {
                Icon(Icons.Rounded.CropFree, contentDescription = "Reset view", tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(onClick = { requestMyLocation() }) {
                if (isLocating) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = primaryColor, modifier = Modifier.size(18.dp))
                } else {
                    Icon(Icons.Rounded.MyLocation, contentDescription = tr("My location", "ទីតាំងខ្ញុំ", "我的位置"), tint = primaryColor)
                }
            }
        }

        val activeRoute = state.activeRoute
        val selectedPlace = state.selectedPlace
        val selectedBuilding = state.selectedBuilding
        when {
            activeRoute != null -> {
                val loc = state.userLocation
                val remaining = if (loc != null && (activeRoute.usedLiveGps || state.isSimulating)) activeRoute.snapToRoute(loc.lat, loc.lng).remainingMeters else activeRoute.distanceMeters
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).then(navBarMod).padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    if (!state.followUser) {
                        Surface(
                            onClick = { viewModel.onSetFollowUser(true) },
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
                        onOpenExternalMaps = { MapIntentHelper.openDirections(context, activeRoute.destLat, activeRoute.destLng, activeRoute.destinationName) },
                        onStop = { viewModel.onStopNavigation() },
                    )
                }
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

    if (showMapSettingsSheet) {
        MapSettingsSheet(
            cameraMode = state.cameraMode,
            mapStyleMode = state.mapStyleMode,
            selectedAvatar = state.selectedAvatar,
            showStreetSigns = state.showStreetSigns,
            showDrivingSigns = state.showDrivingSigns,
            voiceEnabled = state.voiceEnabled,
            graphicsQuality = state.graphicsQuality,
            slopedBridges3d = state.slopedBridges3d,
            bridgeHeight = state.bridgeHeight,
            showParkTrees = state.showParkTrees,
            showShadows = state.showShadows,
            showAtmosphere = state.showAtmosphere,
            onSelectCameraMode = viewModel::onSetCameraMode,
            onSelectMapStyleMode = viewModel::onSetMapStyleMode,
            onSelectAvatar = viewModel::onSelectAvatar,
            onToggleStreetSigns = viewModel::onSetShowStreetSigns,
            onToggleDrivingSigns = viewModel::onSetShowDrivingSigns,
            onToggleVoice = viewModel::onSetVoiceEnabled,
            onSelectGraphicsQuality = viewModel::onSetGraphicsQuality,
            onToggleSlopedBridges3d = viewModel::onSetSlopedBridges3d,
            onSelectBridgeHeight = viewModel::onSetBridgeHeight,
            onToggleParkTrees = viewModel::onSetShowParkTrees,
            onToggleShadows = viewModel::onSetShowShadows,
            onToggleAtmosphere = viewModel::onSetShowAtmosphere,
            onDismiss = { showMapSettingsSheet = false },
        )
    }

    if (showSearchSheet) {
        val searchResults = remember(searchQuery, state.places, state.geoData, state.homeLocation) {
            viewModel.search(searchQuery)
        }
        FeaturedSearchSheet(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            results = searchResults,
            onSelect = { item ->
                showSearchSheet = false
                searchQuery = ""
                mapLibreMap?.let { map ->
                    flyToGoogleEarth(
                        map = map,
                        lat = item.lat,
                        lng = item.lng,
                        targetZoom = if (item.kind == "spot") 15.6 else 17.3,
                        targetTilt = 58.0,
                        targetBearing = cameraBearing.toDouble(),
                    )
                }
                when {
                    item.placeId != null -> viewModel.onSelectPlace(item.placeId)
                    item.buildingBid != null -> {
                        state.geoData?.namedBuildings?.firstOrNull { it.bid == item.buildingBid }?.let { entry ->
                            viewModel.onSelectNamedBuilding(entry)
                        }
                    }
                    else -> viewModel.onClearSelection()
                }
            },
            onDismiss = { showSearchSheet = false },
        )
    }
}
