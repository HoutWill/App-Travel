package com.example.travelapp.feature.map

import android.Manifest
import androidx.core.os.CancellationSignal
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.CategoryChipRow
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

@Composable
fun MapScreen(
    contentPadding: PaddingValues,
    onOpenPlace: (Long) -> Unit,
    onAddPlaceAt: (Double, Double) -> Unit,
    onOpenRoutesToCity: (String) -> Unit = {},
    onOpenFeatured3D: () -> Unit = {},
    onOpenPlace3D: (Place) -> Unit = {},
    viewModel: MapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = TravelAppTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val backgroundColor = MaterialTheme.colorScheme.background
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val addHereLabel = stringResource(R.string.action_add_here)
    val systemDark = isSystemInDarkTheme()
    val isDarkMap = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var mapLayer by rememberSaveable { mutableStateOf(MapLayerType.TERRAIN) }
    var showLayerSheet by remember { mutableStateOf(false) }
    var showPlacesSheet by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var userLocation by remember {
        mutableStateOf(readLastKnownLocation(context)?.let { GeoPoint(it.latitude, it.longitude) })
    }
    var activeLocationCancel by remember { mutableStateOf<CancellationSignal?>(null) }

    val currentIsAdmin by rememberUpdatedState(state.userRole.isAdmin)
    var currentZoom by remember { mutableDoubleStateOf(CambodiaBorderMask.DEFAULT_ZOOM) }
    val showLabels = currentZoom >= LABEL_ZOOM_THRESHOLD || state.selectedProvince != null

    val mapView = remember {
        MapView(context).apply {
            setTileSource(tileSourceFor(MapLayerType.TERRAIN))
            setMultiTouchControls(true)
            setTilesScaledToDpi(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setScrollableAreaLimitDouble(CambodiaBorderMask.SCROLL_BOUNDS)
            minZoomLevel = CambodiaBorderMask.MIN_ZOOM
            maxZoomLevel = 18.0
            controller.setZoom(CambodiaBorderMask.DEFAULT_ZOOM)
            controller.setCenter(CambodiaBorderMask.DEFAULT_CENTER)
            onResume()
        }
    }

    fun locateUserNow() {
        activeLocationCancel?.cancel()
        val signal = CancellationSignal()
        activeLocationCancel = signal
        isLocating = true
        fetchFreshLocation(context, signal) { loc ->
            isLocating = false
            userLocation = loc
            if (loc == null) {
                Toast.makeText(context, "Turn on GPS to find your location", Toast.LENGTH_SHORT).show()
                return@fetchFreshLocation
            }
            val bounds = CambodiaBorderMask.SCROLL_BOUNDS
            val insideCambodia = loc.latitude in bounds.latSouth..bounds.latNorth &&
                loc.longitude in bounds.lonWest..bounds.lonEast
            if (insideCambodia) {
                mapView.controller.setZoom(13.5)
                mapView.controller.animateTo(loc)
            } else {
                Toast.makeText(context, "You are outside Cambodia — showing full map", Toast.LENGTH_SHORT).show()
                mapView.controller.setZoom(CambodiaBorderMask.DEFAULT_ZOOM)
                mapView.controller.animateTo(CambodiaBorderMask.DEFAULT_CENTER)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locateUserNow()
        } else {
            Toast.makeText(context, "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestMyLocation() {
        if (hasLocationPermission(context)) {
            locateUserNow()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    fun flyToPlace(place: Place) {
        viewModel.onJumpToPlace(place)
        mapView.controller.setZoom(13.0)
        mapView.controller.animateTo(GeoPoint(place.latitude, place.longitude))
    }

    DisposableEffect(Unit) {
        onDispose { activeLocationCancel?.cancel() }
    }

    DisposableEffect(mapView) {
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean = false
            override fun onZoom(event: ZoomEvent?): Boolean {
                val z = event?.zoomLevel ?: mapView.zoomLevelDouble
                if ((z >= LABEL_ZOOM_THRESHOLD) != (currentZoom >= LABEL_ZOOM_THRESHOLD)) {
                    currentZoom = z
                }
                return false
            }
        }
        mapView.addMapListener(listener)
        onDispose { mapView.removeMapListener(listener) }
    }

    LaunchedEffect(mapLayer, mapView) {
        mapView.setTileSource(tileSourceFor(mapLayer))
        mapView.invalidate()
    }

    LaunchedEffect(isDarkMap, mapLayer, mapView) {
        mapView.overlayManager.tilesOverlay.setColorFilter(
            if (isDarkMap && mapLayer != MapLayerType.SATELLITE) darkMapColorFilter() else null,
        )
        mapView.invalidate()
    }

    LaunchedEffect(state.offlineMapCache) {
        Configuration.getInstance().tileFileSystemCacheMaxBytes =
            if (state.offlineMapCache) 100L * 1024L * 1024L else 8L * 1024L * 1024L
    }

    val borderRings by produceState(initialValue = emptyList<List<GeoPoint>>(), context) {
        value = withContext(Dispatchers.IO) { CambodiaBorderMask.loadRings(context) }
    }
    val provinceBoundaries by produceState(initialValue = emptyMap<String, ProvinceBoundary>(), context) {
        value = withContext(Dispatchers.IO) { CambodiaBorderMask.loadProvinces(context) }
    }
    val highlightedBoundary = state.selectedProvince?.let { provinceBoundaries[it.name] }

    LaunchedEffect(
        borderRings,
        highlightedBoundary,
        backgroundColor,
        primaryColor,
        isDarkMap,
        mapLayer,
        mapView,
    ) {
        mapView.overlays.removeAll { it is Polygon || it is Polyline }
        val overlays = if (highlightedBoundary != null) {
            CambodiaBorderMask.createProvinceSpotlightOverlays(
                context = context,
                nationalRings = borderRings,
                province = highlightedBoundary,
                dimOutsideColor = backgroundColor.copy(alpha = if (isDarkMap) 0.72f else 0.56f).toArgb(),
                nationalHairlineColor = primaryColor.copy(alpha = 0.28f).toArgb(),
                provinceFillTintColor = primaryColor.copy(alpha = if (isDarkMap) 0.12f else 0.08f).toArgb(),
                provinceHaloColor = primaryColor.copy(alpha = if (isDarkMap) 0.34f else 0.24f).toArgb(),
                provinceStrokeColor = primaryColor.copy(alpha = 0.96f).toArgb(),
            )
        } else {
            val maskAlpha = if (mapLayer == MapLayerType.SATELLITE) 0.44f else if (isDarkMap) 0.50f else 0.34f
            CambodiaBorderMask.createOverlays(
                context = context,
                rings = borderRings,
                maskFillColor = backgroundColor.copy(alpha = maskAlpha).toArgb(),
                borderStrokeColor = primaryColor.copy(alpha = 0.85f).toArgb(),
            )
        }
        val insertIndex = if (mapView.overlays.firstOrNull() is MapEventsOverlay) 1 else 0
        mapView.overlays.addAll(insertIndex, overlays)
        mapView.invalidate()
    }

    LaunchedEffect(highlightedBoundary, state.selectedProvince?.id, mapView) {
        val boundary = highlightedBoundary
        val province = state.selectedProvince
        if (boundary != null) {
            val b = boundary.bounds
            val latPad = ((b.latNorth - b.latSouth) * 0.22).coerceAtLeast(0.08)
            val lngPad = ((b.lonEast - b.lonWest) * 0.18).coerceAtLeast(0.08)
            val padded = BoundingBox(
                (b.latNorth + latPad).coerceAtMost(CambodiaBorderMask.SCROLL_BOUNDS.latNorth),
                (b.lonEast + lngPad).coerceAtMost(CambodiaBorderMask.SCROLL_BOUNDS.lonEast),
                (b.latSouth - latPad).coerceAtLeast(CambodiaBorderMask.SCROLL_BOUNDS.latSouth),
                (b.lonWest - lngPad).coerceAtLeast(CambodiaBorderMask.SCROLL_BOUNDS.lonWest),
            )
            mapView.post {
                val padPx = (48 * density).toInt()
                mapView.zoomToBoundingBox(padded, true, padPx)
            }
        } else if (province != null) {
            mapView.controller.setZoom(9.8)
            mapView.controller.animateTo(GeoPoint(province.centerLat, province.centerLng))
        }
    }

    DisposableEffect(mapView) {
        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                viewModel.onSelectPlace(null)
                viewModel.onDismissPendingPoint()
                return true
            }

            override fun longPressHelper(p: GeoPoint?): Boolean {
                if (p != null && currentIsAdmin) {
                    viewModel.onLongPressMap(p.latitude, p.longitude)
                }
                return true
            }
        })
        mapView.overlays.add(0, eventsOverlay)
        onDispose { mapView.overlays.remove(eventsOverlay) }
    }

    LaunchedEffect(
        state.places,
        state.selectedPlace?.id,
        state.pendingAddPoint,
        userLocation,
        showLabels,
        colors,
        surfaceColor,
        onSurfaceColor,
        onPrimaryColor,
        addHereLabel,
    ) {
        mapView.overlays.removeAll { it is Marker }

        state.places.forEach { place ->
            val isSelected = state.selectedPlace?.id == place.id
            val pinColor = pinColorForCategory(place.category, colors).toArgb()
            val markerDrawable = createPinDrawable(
                context = context,
                fillColor = pinColor,
                strokeColor = surfaceColor.toArgb(),
                dotColor = onPrimaryColor.toArgb(),
                sizeDp = if (isSelected) 38f else 28f,
                label = if (showLabels || isSelected) place.name else null,
                labelBgColor = surfaceColor.copy(alpha = 0.94f).toArgb(),
                labelTextColor = onSurfaceColor.toArgb(),
            )
            val marker = Marker(mapView).apply {
                position = GeoPoint(place.latitude, place.longitude)
                title = place.name
                snippet = place.provinceName
                icon = markerDrawable
                val anchorY = if (showLabels || isSelected) 0.62f else 1.0f
                setAnchor(Marker.ANCHOR_CENTER, anchorY)
                setOnMarkerClickListener { _, _ ->
                    viewModel.onSelectPlace(place.id)
                    if (mapView.zoomLevelDouble < 9.5) {
                        mapView.controller.setZoom(10.6)
                    }
                    mapView.controller.animateTo(position)
                    true
                }
            }
            mapView.overlays.add(marker)
        }

        userLocation?.let { loc ->
            val b = CambodiaBorderMask.SCROLL_BOUNDS
            if (loc.latitude in b.latSouth..b.latNorth && loc.longitude in b.lonWest..b.lonEast) {
                val userMarker = Marker(mapView).apply {
                    position = loc
                    title = "You"
                    icon = createUserDotDrawable(context, primaryColor.toArgb())
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    setOnMarkerClickListener { _, _ -> true }
                }
                mapView.overlays.add(userMarker)
            }
        }

        state.pendingAddPoint?.let { pin ->
            val pinDrawable = createPinDrawable(
                context = context,
                fillColor = primaryColor.toArgb(),
                strokeColor = surfaceColor.toArgb(),
                dotColor = onPrimaryColor.toArgb(),
                sizeDp = 36f,
                label = addHereLabel,
                labelBgColor = surfaceColor.copy(alpha = 0.94f).toArgb(),
                labelTextColor = onSurfaceColor.toArgb(),
            )
            val pinMarker = Marker(mapView).apply {
                position = GeoPoint(pin.latitude, pin.longitude)
                title = addHereLabel
                icon = pinDrawable
                setAnchor(Marker.ANCHOR_CENTER, 0.62f)
            }
            mapView.overlays.add(pinMarker)
        }

        mapView.invalidate()
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    activeLocationCancel?.cancel()
                    isLocating = false
                    mapView.onPause()
                }
                Lifecycle.Event.ON_STOP -> {
                    activeLocationCancel?.cancel()
                    isLocating = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(backgroundColor.copy(alpha = 0.85f), Color.Transparent),
                    ),
                )
                .padding(top = contentPadding.calculateTopPadding() + 52.dp),
        )

        // Floating Google Maps Top Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = contentPadding.calculateTopPadding() + 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppSearchBar(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                placeholder = tr("Search Cambodia map", "ស្វែងរកលើផែនទីកម្ពុជា", "搜索柬埔寨地图"),
                onSearchSubmit = { state.searchSuggestions.firstOrNull()?.let { flyToPlace(it) } },
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            if (state.query.isNotBlank() && state.searchSuggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(10.dp, RoundedCornerShape(20.dp)),
                ) {
                    Column {
                        state.searchSuggestions.forEachIndexed { idx, place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { flyToPlace(place) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.localizedTitle(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${localizedProvince(place.provinceName)}   ${place.category.localizedLabel()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (idx < state.searchSuggestions.lastIndex) {
                                HorizontalDivider(
                                    color = colors.border.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = viewModel::onToggleSavedOnly,
                    shape = RoundedCornerShape(50),
                    color = if (state.savedOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = if (state.savedOnly) null else BorderStroke(1.dp, colors.border),
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (state.savedOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Saved only",
                            tint = if (state.savedOnly) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.nav_saved),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.savedOnly) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                CategoryChipRow(
                    selected = state.selectedCategory,
                    onSelect = viewModel::onCategorySelect,
                    contentPadding = PaddingValues(end = 16.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item(key = "prov_all", contentType = "province_chip") {
                    val isAll = state.selectedProvince == null
                    Surface(
                        modifier = Modifier.clickable {
                            viewModel.onProvinceSelect(null)
                            mapView.controller.setZoom(CambodiaBorderMask.DEFAULT_ZOOM)
                            mapView.controller.animateTo(CambodiaBorderMask.DEFAULT_CENTER)
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isAll) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = if (isAll) null else BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = tr("All Cambodia", "ទូទាំងកម្ពុជា", "全柬埔寨"),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAll) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                items(items = state.provinces, key = { "prov_${it.id}" }, contentType = { "province_chip" }) { province ->
                    val selected = state.selectedProvince?.id == province.id
                    Surface(
                        modifier = Modifier.clickable {
                            if (selected) {
                                viewModel.onProvinceSelect(null)
                                mapView.controller.setZoom(CambodiaBorderMask.DEFAULT_ZOOM)
                                mapView.controller.animateTo(CambodiaBorderMask.DEFAULT_CENTER)
                            } else {
                                viewModel.onProvinceSelect(province.id)
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = if (selected) null else BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = localizedProvince(province.name),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val activeProvince = state.selectedProvince
                if (activeProvince != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable {
                                    viewModel.onProvinceSelect(null)
                                    mapView.controller.setZoom(CambodiaBorderMask.DEFAULT_ZOOM)
                                    mapView.controller.animateTo(CambodiaBorderMask.DEFAULT_CENTER)
                                }
                                .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = tr(
                                    "${activeProvince.name}  ${state.places.size} places",
                                    "${localizedProvince(activeProvince.name)}  ${state.places.size} កន្លែង",
                                    "${localizedProvince(activeProvince.name)}  ${state.places.size} 个地点",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear province",
                                tint = primaryColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onOpenFeatured3D,
                        shape = RoundedCornerShape(50),
                        color = primaryColor,
                        modifier = Modifier.shadow(4.dp, RoundedCornerShape(50)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewInAr,
                                contentDescription = null,
                                tint = onPrimaryColor,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = tr("3D", "3D", "3D"),
                                style = MaterialTheme.typography.labelLarge,
                                color = onPrimaryColor,
                                maxLines = 1,
                            )
                        }
                    }

                    MapControlButton(onClick = { showLayerSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Map layers",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }

        // Right-side Zoom, Fit Cambodia & Fresh GPS My Location buttons
        val bottomOffset = if (state.selectedPlace != null || state.pendingAddPoint != null) {
            contentPadding.calculateBottomPadding() + 204.dp
        } else {
            contentPadding.calculateBottomPadding() + 74.dp
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomOffset),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MapControlButton(onClick = { mapView.controller.zoomIn() }) {
                Icon(Icons.Rounded.Add, contentDescription = "Zoom in", tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(onClick = { mapView.controller.zoomOut() }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(
                onClick = {
                    viewModel.onProvinceSelect(null)
                    mapView.controller.setZoom(CambodiaBorderMask.DEFAULT_ZOOM)
                    mapView.controller.animateTo(CambodiaBorderMask.DEFAULT_CENTER)
                },
            ) {
                Icon(Icons.Rounded.CropFree, contentDescription = "Fit Cambodia", tint = MaterialTheme.colorScheme.onSurface)
            }
            MapControlButton(onClick = { requestMyLocation() }) {
                if (isLocating) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "My location", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        val selectedPlace = state.selectedPlace
        val pendingPoint = state.pendingAddPoint
        when {
            selectedPlace != null -> {
                val distKm = userLocation?.let { haversineKm(it, selectedPlace.latitude, selectedPlace.longitude) }
                MapPlacePreviewCard(
                    place = selectedPlace,
                    showKhrPrimary = state.showKhrPrimary,
                    distanceKm = distKm,
                    onDetails = { onOpenPlace(selectedPlace.id) },
                    onRoutes = { onOpenRoutesToCity(selectedPlace.provinceName) },
                    onToggleFavorite = { viewModel.onToggleFavorite(selectedPlace.id, selectedPlace.isFavorite) },
                    onDirections = {
                        MapIntentHelper.openDirections(
                            context = context,
                            latitude = selectedPlace.latitude,
                            longitude = selectedPlace.longitude,
                            label = selectedPlace.name,
                        )
                    },
                    onOpen3D = { onOpenPlace3D(selectedPlace) },
                    onDismiss = { viewModel.onSelectPlace(null) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = contentPadding.calculateBottomPadding() + 16.dp,
                        ),
                )
            }

            pendingPoint != null -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = contentPadding.calculateBottomPadding() + 16.dp,
                        ),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.add_place_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.4f", pendingPoint.latitude)}, ${String.format(Locale.US, "%.4f", pendingPoint.longitude)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = {
                                val lat = pendingPoint.latitude
                                val lng = pendingPoint.longitude
                                viewModel.onDismissPendingPoint()
                                onAddPlaceAt(lat, lng)
                            },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddLocationAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.action_add_here),
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }

            else -> {
                Surface(
                    onClick = { showPlacesSheet = true },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = contentPadding.calculateBottomPadding() + 18.dp)
                        .shadow(8.dp, RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = tr(
                                when (state.places.size) {
                                    0 -> "No places here"
                                    1 -> "1 place on map"
                                    else -> "${state.places.size} places on map"
                                },
                                "${state.places.size} កន្លែងលើផែនទី",
                                "地图上有 ${state.places.size} 个景点",
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (showLayerSheet) {
        MapLayerPickerSheet(
            currentLayer = mapLayer,
            onSelect = {
                mapLayer = it
                showLayerSheet = false
            },
            onDismiss = { showLayerSheet = false },
        )
    }

    if (showPlacesSheet) {
        MapPlacesListSheet(
            places = state.places,
            showKhrPrimary = state.showKhrPrimary,
            userLocation = userLocation,
            hasFilters = state.savedOnly || state.selectedCategory != null || state.selectedProvince != null,
            onResetFilters = {
                if (state.savedOnly) viewModel.onToggleSavedOnly()
                viewModel.onCategorySelect(null)
                viewModel.onProvinceSelect(null)
            },
            onSelectPlace = { place ->
                showPlacesSheet = false
                flyToPlace(place)
            },
            onDismiss = { showPlacesSheet = false },
        )
    }
}
