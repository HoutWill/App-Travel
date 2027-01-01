package com.example.travelapp.feature.kulenmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.util.MapIntentHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.HillshadeLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterDemSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

private enum class KulenViewMode(val label: String) {
    TERRAIN_3D("3D Terrain"),
    MAP_OSM("Map & Trails"),
}

@Composable
fun PhnomKulenTerrainScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    val isDark = isSystemInDarkTheme()

    var bundle by remember { mutableStateOf<PhnomKulenTerrainBundle?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var viewMode by remember { mutableStateOf(KulenViewMode.TERRAIN_3D) }
    var textureMode by remember { mutableStateOf(KulenTextureMode.SATELLITE) }
    var showOsm by remember { mutableStateOf(true) }
    var exaggeration by remember { mutableFloatStateOf(2.6f) }
    var selectedLandmark by remember { mutableStateOf<KulenLandmark?>(null) }
    var projectedPins by remember { mutableStateOf<List<ProjectedLandmarkPin>>(emptyList()) }

    var glViewRef by remember { mutableStateOf<PhnomKulenTerrainGLView?>(null) }
    var mapLibreRef by remember { mutableStateOf<MapLibreMap?>(null) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching { PhnomKulenTerrainBundle.loadFromAssets(context) }
        }
        loaded.onSuccess {
            bundle = it
            selectedLandmark = it.landmarks.firstOrNull()
        }.onFailure {
            loadError = it.message ?: "Failed to load Phnom Kulen terrain bundle"
        }
    }

    DisposableEffect(bundle) {
        val current = bundle
        onDispose {
            current?.recycleBitmaps()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when {
            loadError != null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Couldn't load terrain map",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = loadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            bundle == null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Loading real DEM terrain...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                val data = bundle!!

                // Active map viewport: TRUE OpenGL 3D DEM Mesh OR live MapLibre Hillshade + Satellite + OSM
                if (viewMode == KulenViewMode.TERRAIN_3D) {
                    val lifecycleOwner = LocalLifecycleOwner.current
                    DisposableEffect(lifecycleOwner, glViewRef) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                                Lifecycle.Event.ON_PAUSE -> glViewRef?.onPause()
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PhnomKulenTerrainGLView(
                                context = ctx,
                                bundle = data,
                                isDarkTheme = isDark,
                                onProjectedPins = { pins -> projectedPins = pins },
                            ).also { view ->
                                glViewRef = view
                            }
                        },
                        update = { view ->
                            view.setTextureMode(textureMode)
                            view.setShowOsmOverlay(showOsm)
                            view.setExaggeration(exaggeration)
                        },
                    )

                    // Floating projected 3D landmark pills anchored to exact DEM mountain heights
                    projectedPins.forEach { pin ->
                        if (pin.isVisible) {
                            val isSelected = selectedLandmark?.id == pin.landmark.id
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = (pin.xPx - 46f).roundToInt(),
                                            y = (pin.yPx - 36f).roundToInt(),
                                        )
                                    }
                                    .clickable {
                                        selectedLandmark = pin.landmark
                                        glViewRef?.focusLandmark(pin.landmark)
                                    },
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else colors.photoTagBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) colors.onPhoto else colors.onPhoto.copy(alpha = 0.35f),
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = iconForLandmark(pin.landmark.kind),
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.coral,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = "${pin.landmark.elevationM.roundToInt()}m",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.onPhoto,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    KulenMapLibreView(
                        bundle = data,
                        showOsm = showOsm,
                        showSatellite = textureMode == KulenTextureMode.SATELLITE,
                        onMapReady = { map -> mapLibreRef = map },
                    )
                }

                // Top Header Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.photoButtonBg)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.onPhoto,
                            )
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = colors.photoTagBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = "Phnom Kulen Terrain",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onPhoto,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Real DEM ${data.minElevationM.roundToInt()}m to ${data.maxElevationM.roundToInt()}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onPhoto.copy(alpha = 0.85f),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Terrain,
                                    contentDescription = null,
                                    tint = colors.coral,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.photoButtonBg)
                                .clickable {
                                    if (viewMode == KulenViewMode.TERRAIN_3D) {
                                        glViewRef?.resetCamera()
                                    } else {
                                        mapLibreRef?.animateCamera(
                                            CameraUpdateFactory.newCameraPosition(
                                                CameraPosition.Builder()
                                                    .target(LatLng(13.568, 104.115))
                                                    .zoom(12.2)
                                                    .tilt(0.0)
                                                    .bearing(0.0)
                                                    .build(),
                                            ),
                                            650,
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Reset view",
                                tint = colors.onPhoto,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    SegmentedToggle(
                        options = KulenViewMode.entries,
                        selected = viewMode,
                        labelOf = { it.label },
                        onSelect = { viewMode = it },
                        expandOptions = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Layer toggle pills: Satellite / Relief + OSM Trails
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KulenLayerChip(
                            icon = Icons.Rounded.Layers,
                            label = if (textureMode == KulenTextureMode.SATELLITE) "Satellite" else "Topo Relief",
                            active = true,
                            onClick = {
                                textureMode = if (textureMode == KulenTextureMode.SATELLITE) {
                                    KulenTextureMode.TOPO_RELIEF
                                } else {
                                    KulenTextureMode.SATELLITE
                                }
                            },
                        )
                        KulenLayerChip(
                            icon = Icons.Rounded.Route,
                            label = "OSM Roads & Trails",
                            active = showOsm,
                            onClick = { showOsm = !showOsm },
                        )
                    }
                }

                // Bottom Controls: Relief slider (3D mode) + Landmark Chips + Selected Landmark Card
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (viewMode == KulenViewMode.TERRAIN_3D) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.photoTagBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "Relief ${String.format(java.util.Locale.US, "%.1fx", exaggeration)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onPhoto,
                                    modifier = Modifier.width(68.dp),
                                )
                                Slider(
                                    value = exaggeration,
                                    onValueChange = { exaggeration = it },
                                    valueRange = 1.0f..4.2f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.coral,
                                        activeTrackColor = colors.coral,
                                        inactiveTrackColor = colors.onPhoto.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = data.landmarks,
                            key = { it.id },
                            contentType = { "kulen_landmark" },
                        ) { lm ->
                            val isSelected = selectedLandmark?.id == lm.id
                            Surface(
                                onClick = {
                                    selectedLandmark = lm
                                    if (viewMode == KulenViewMode.TERRAIN_3D) {
                                        glViewRef?.focusLandmark(lm)
                                    } else {
                                        mapLibreRef?.animateCamera(
                                            CameraUpdateFactory.newCameraPosition(
                                                CameraPosition.Builder()
                                                    .target(LatLng(lm.lat, lm.lng))
                                                    .zoom(14.3)
                                                    .build(),
                                            ),
                                            650,
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface,
                                border = if (isSelected) null else BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = iconForLandmark(lm.kind),
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else colors.coral,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = lm.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    selectedLandmark?.let { lm ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.localBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = iconForLandmark(lm.kind),
                                        contentDescription = null,
                                        tint = colors.localText,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lm.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${lm.nameKm}  ${lm.elevationM.roundToInt()} m elevation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    onClick = {
                                        MapIntentHelper.openDirections(
                                            context = context,
                                            latitude = lm.lat,
                                            longitude = lm.lng,
                                            label = lm.name,
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Directions,
                                            contentDescription = "Directions",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Go",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KulenMapLibreView(
    bundle: PhnomKulenTerrainBundle,
    showOsm: Boolean,
    showSatellite: Boolean,
    onMapReady: (MapLibreMap) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context)
    }

    val landmarksGeoJson = remember(bundle) {
        val arr = JSONArray()
        bundle.landmarks.forEach { lm ->
            arr.put(
                JSONObject()
                    .put("type", "Feature")
                    .put(
                        "geometry",
                        JSONObject()
                            .put("type", "Point")
                            .put("coordinates", JSONArray().put(lm.lng).put(lm.lat)),
                    )
                    .put(
                        "properties",
                        JSONObject()
                            .put("name", lm.name)
                            .put("kind", lm.kind),
                    ),
            )
        }
        JSONObject()
            .put("type", "FeatureCollection")
            .put("features", arr)
            .toString()
    }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(mapRef, showOsm, showSatellite) {
        val style = mapRef?.style ?: return@LaunchedEffect
        val vis = if (showOsm) Property.VISIBLE else Property.NONE
        style.getLayer("kulen-roads")?.setProperties(PropertyFactory.visibility(vis))
        style.getLayer("kulen-trails")?.setProperties(PropertyFactory.visibility(vis))
        style.getLayer("kulen-water")?.setProperties(PropertyFactory.visibility(vis))
        style.getLayer("kulen-sat")?.setProperties(
            PropertyFactory.visibility(if (showSatellite) Property.VISIBLE else Property.NONE),
        )
        style.getLayer("kulen-hillshade")?.setProperties(
            PropertyFactory.hillshadeExaggeration(if (showSatellite) 0.55f else 0.90f),
        )
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
            mapView.apply {
                getMapAsync { map ->
                    mapRef = map
                    onMapReady(map)
                    val baseStyle = """
                        {
                          "version": 8,
                          "layers": [
                            {
                              "id": "bg",
                              "type": "background",
                              "paint": { "background-color": "#D7E5D0" }
                            }
                          ]
                        }
                    """.trimIndent()
                    map.setStyle(Style.Builder().fromJson(baseStyle)) { style ->
                        // 1. Live Esri World Imagery Satellite tiles
                        val satSet = TileSet(
                            "tileset",
                            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
                        ).apply {
                            minZoom = 8f
                            maxZoom = 18f
                        }
                        style.addSource(RasterSource("src-kulen-sat", satSet, 256))
                        style.addLayer(
                            RasterLayer("kulen-sat", "src-kulen-sat").apply {
                                setProperties(
                                    PropertyFactory.visibility(if (showSatellite) Property.VISIBLE else Property.NONE),
                                )
                            },
                        )

                        // 2. Real AWS Terrarium DEM RasterSource + HillshadeLayer for crisp shaded terrain!
                        val demSet = TileSet(
                            "tileset",
                            "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png",
                        ).apply {
                            encoding = "terrarium"
                            minZoom = 5f
                            maxZoom = 15f
                        }
                        style.addSource(RasterDemSource("src-kulen-dem", demSet, 256))
                        style.addLayer(
                            HillshadeLayer("kulen-hillshade", "src-kulen-dem").apply {
                                setProperties(
                                    PropertyFactory.hillshadeExaggeration(if (showSatellite) 0.55f else 0.90f),
                                    PropertyFactory.hillshadeIlluminationDirection(arrayOf(315f)),
                                    PropertyFactory.hillshadeShadowColor(arrayOf("#0F172A")),
                                    PropertyFactory.hillshadeHighlightColor(arrayOf("#FFF7ED")),
                                )
                            },
                        )

                        // 3. Real OpenStreetMap GeoJSON overlay (589 roads, trails, rivers, POIs)
                        style.addSource(GeoJsonSource("src-kulen-osm", bundle.osmGeoJson))
                        style.addLayer(
                            LineLayer("kulen-water", "src-kulen-osm").apply {
                                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("water")))
                                setProperties(
                                    PropertyFactory.lineColor("#38BDF8"),
                                    PropertyFactory.lineWidth(2.4f),
                                )
                            },
                        )
                        style.addLayer(
                            LineLayer("kulen-trails", "src-kulen-osm").apply {
                                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("trail")))
                                setProperties(
                                    PropertyFactory.lineColor("#FB923C"),
                                    PropertyFactory.lineWidth(2.0f),
                                    PropertyFactory.lineDasharray(arrayOf(2.5f, 1.5f)),
                                )
                            },
                        )
                        style.addLayer(
                            LineLayer("kulen-roads", "src-kulen-osm").apply {
                                setFilter(Expression.eq(Expression.get("kind"), Expression.literal("road")))
                                setProperties(
                                    PropertyFactory.lineColor("#FEF3C7"),
                                    PropertyFactory.lineWidth(3.0f),
                                )
                            },
                        )

                        // 4. Landmark pins
                        style.addSource(GeoJsonSource("src-kulen-pins", landmarksGeoJson))
                        style.addLayer(
                            CircleLayer("kulen-pins-circle", "src-kulen-pins").apply {
                                setProperties(
                                    PropertyFactory.circleRadius(8f),
                                    PropertyFactory.circleColor("#F97316"),
                                    PropertyFactory.circleStrokeWidth(2.5f),
                                    PropertyFactory.circleStrokeColor("#FFFFFF"),
                                )
                            },
                        )
                    }
                    map.moveCamera(
                        CameraUpdateFactory.newCameraPosition(
                            CameraPosition.Builder()
                                .target(LatLng(13.568, 104.115))
                                .zoom(12.2)
                                .build(),
                        ),
                    )
                }
            }
        },
    )
}

@Composable
private fun KulenLayerChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (active) MaterialTheme.colorScheme.primary else colors.photoTagBg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else colors.onPhoto,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) MaterialTheme.colorScheme.onPrimary else colors.onPhoto,
            )
        }
    }
}

private fun iconForLandmark(kind: String) = when (kind) {
    "waterfall" -> Icons.Rounded.Water
    "peak", "viewpoint" -> Icons.Rounded.Terrain
    else -> Icons.Rounded.Place
}
