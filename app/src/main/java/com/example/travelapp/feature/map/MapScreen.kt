package com.example.travelapp.feature.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.CategoryChipRow
import com.example.travelapp.core.designsystem.component.PlaceHeroBanner
import com.example.travelapp.core.designsystem.component.PriceTag
import com.example.travelapp.core.designsystem.component.RatingInline
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.designsystem.theme.TravelColors
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.ThemeMode
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

private const val LABEL_ZOOM_THRESHOLD = 9.3

private fun cambodiaTileSource(): OnlineTileSourceBase = object : OnlineTileSourceBase(
    "EsriWorldTopo",
    0,
    18,
    256,
    "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/"),
    "Tiles © Esri — Esri, HERE, Garmin, OpenStreetMap contributors",
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

private fun darkMapColorFilter(): android.graphics.ColorMatrixColorFilter {
    val grayscale = android.graphics.ColorMatrix().apply { setSaturation(0f) }
    val warmInvert = android.graphics.ColorMatrix(
        floatArrayOf(
            -0.78f, 0f, 0f, 0f, 224f,
            0f, -0.78f, 0f, 0f, 218f,
            0f, 0f, -0.78f, 0f, 210f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    grayscale.postConcat(warmInvert)
    return android.graphics.ColorMatrixColorFilter(grayscale)
}

private fun pinColorForCategory(category: PlaceCategory, colors: TravelColors): Color = when (category) {
    PlaceCategory.TEMPLE -> colors.pinTemple
    PlaceCategory.BEACH -> colors.pinBeach
    PlaceCategory.NATURE -> colors.pinNature
    PlaceCategory.CULTURE -> colors.pinCulture
    PlaceCategory.FOOD -> colors.pinFood
    PlaceCategory.HIDDEN_GEM -> colors.pinHiddenGem
}

private fun createPinDrawable(
    context: Context,
    fillColor: Int,
    strokeColor: Int,
    dotColor: Int,
    sizeDp: Float = 30f,
    label: String? = null,
    labelBgColor: Int = strokeColor,
    labelTextColor: Int = fillColor,
): Drawable {
    val density = context.resources.displayMetrics.density
    val pinW = sizeDp * density
    val pinH = sizeDp * 1.25f * density

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = labelTextColor
        textSize = 11.5f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val hasLabel = !label.isNullOrBlank()
    val shortLabel = if (hasLabel) {
        if (label.length > 16) label.take(15) + "…" else label
    } else ""

    val hPad = 7f * density
    val pillH = 20f * density
    val pillW = if (hasLabel) textPaint.measureText(shortLabel) + (hPad * 2f) else 0f
    val gap = if (hasLabel) 3f * density else 0f

    val totalW = maxOf(pinW, pillW).toInt()
    val totalH = (pinH + gap + if (hasLabel) pillH else 0f).toInt()
    val bitmap: Bitmap = createBitmap(totalW, totalH)
    val canvas = Canvas(bitmap)

    val cx = totalW / 2f
    val r = pinW * 0.40f
    val cy = r + (2f * density)
    val pinBottom = pinH - (2f * density)

    val pinPath = Path().apply {
        moveTo(cx, pinBottom)
        cubicTo(cx - r * 0.35f, pinH * 0.68f, cx - r, cy + r * 0.65f, cx - r, cy)
        arcTo(cx - r, cy - r, cx + r, cy + r, 180f, 180f, false)
        cubicTo(cx + r, cy + r * 0.65f, cx + r * 0.35f, pinH * 0.68f, cx, pinBottom)
        close()
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dotColor
        style = Paint.Style.FILL
    }

    canvas.drawPath(pinPath, fillPaint)
    canvas.drawPath(pinPath, strokePaint)
    canvas.drawCircle(cx, cy, r * 0.36f, innerPaint)

    if (hasLabel) {
        val left = cx - pillW / 2f
        val top = pinH + gap
        val rect = RectF(left, top, left + pillW, top + pillH)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelBgColor
            style = Paint.Style.FILL
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        canvas.drawRoundRect(rect, 6f * density, 6f * density, pillBg)
        canvas.drawRoundRect(rect, 6f * density, 6f * density, pillBorder)
        val textY = top + (pillH / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(shortLabel, left + hPad, textY, textPaint)
    }

    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun MapScreen(
    contentPadding: PaddingValues,
    onOpenPlace: (Long) -> Unit,
    onAddPlaceAt: (Double, Double) -> Unit,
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

    val currentIsAdmin by rememberUpdatedState(state.userRole.isAdmin)
    var currentZoom by remember { mutableDoubleStateOf(CambodiaBorderMask.DEFAULT_ZOOM) }
    val showLabels = currentZoom >= LABEL_ZOOM_THRESHOLD || state.selectedProvince != null

    val mapView = remember {
        MapView(context).apply {
            setTileSource(cambodiaTileSource())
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

    LaunchedEffect(isDarkMap, mapView) {
        mapView.overlayManager.tilesOverlay.setColorFilter(
            if (isDarkMap) darkMapColorFilter() else null
        )
        mapView.invalidate()
    }

    val borderRings = remember(context) { CambodiaBorderMask.loadRings(context) }
    val provinceBoundaries = remember(context) { CambodiaBorderMask.loadProvinces(context) }
    val highlightedBoundary = state.selectedProvince?.let { provinceBoundaries[it.name] }

    // Render either national Cambodia mask OR crisp single-province spotlight highlight.
    LaunchedEffect(
        borderRings,
        highlightedBoundary,
        backgroundColor,
        primaryColor,
        isDarkMap,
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
            val maskAlpha = if (isDarkMap) 0.50f else 0.34f
            CambodiaBorderMask.createOverlays(
                context = context,
                rings = borderRings,
                maskFillColor = backgroundColor.copy(alpha = maskAlpha).toArgb(),
                borderStrokeColor = primaryColor.copy(alpha = 0.85f).toArgb(),
            )
        }
        // Keep MapEventsOverlay at index 0 if present, add borders right above it
        val insertIndex = if (mapView.overlays.firstOrNull() is MapEventsOverlay) 1 else 0
        mapView.overlays.addAll(insertIndex, overlays)
        mapView.invalidate()
    }

    // Smoothly zoom camera to frame the highlighted province (or return to Cambodia view).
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
        onDispose {
            mapView.overlays.remove(eventsOverlay)
        }
    }

    // Update category-colored markers (and labels when zoomed in or province is spotlighted).
    LaunchedEffect(
        state.places,
        state.selectedPlace?.id,
        state.pendingAddPoint,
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
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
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

        // Subtle top fade so status bar icons remain legible over real map tiles
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backgroundColor.copy(alpha = 0.85f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(top = contentPadding.calculateTopPadding() + 48.dp),
        )

        // Category chips + Province spotlight filter chips
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = contentPadding.calculateTopPadding() + 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CategoryChipRow(
                selected = state.selectedCategory,
                onSelect = viewModel::onCategorySelect,
                contentPadding = PaddingValues(horizontal = 16.dp),
            )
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
                        color = if (isAll) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        },
                        border = if (isAll) null else BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = "All Cambodia",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAll) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
                items(
                    items = state.provinces,
                    key = { "prov_${it.id}" },
                    contentType = { "province_chip" },
                ) { province ->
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
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                        },
                        border = if (selected) null else BorderStroke(1.dp, colors.border),
                    ) {
                        Text(
                            text = province.name,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }

            // Active province highlight pill with place count + quick clear
            val activeProvince = state.selectedProvince
            if (activeProvince != null) {
                Surface(
                    modifier = Modifier.padding(horizontal = 16.dp),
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
                            text = "${activeProvince.name}  ${state.places.size} places",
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
            } else if (state.userRole.isAdmin && state.selectedPlace == null && state.pendingAddPoint == null) {
                Surface(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Text(
                        text = stringResource(R.string.map_hint),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Clean zoom & center controls
        val bottomOffset = if (state.selectedPlace != null || state.pendingAddPoint != null) {
            contentPadding.calculateBottomPadding() + 172.dp
        } else {
            contentPadding.calculateBottomPadding() + 20.dp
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
                Icon(Icons.Rounded.MyLocation, contentDescription = "Center Cambodia", tint = MaterialTheme.colorScheme.primary)
            }
        }

        val selectedPlace = state.selectedPlace
        val pendingPoint = state.pendingAddPoint
        when {
            selectedPlace != null -> {
                MapPlacePreviewCard(
                    place = selectedPlace,
                    showKhrPrimary = state.showKhrPrimary,
                    onDetails = { onOpenPlace(selectedPlace.id) },
                    onToggleFavorite = {
                        viewModel.onToggleFavorite(selectedPlace.id, selectedPlace.isFavorite)
                    },
                    onDirections = {
                        MapIntentHelper.openDirections(
                            context = context,
                            latitude = selectedPlace.latitude,
                            longitude = selectedPlace.longitude,
                            label = selectedPlace.name,
                        )
                    },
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
                    shape = RoundedCornerShape(16.dp),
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
                            shape = RoundedCornerShape(10.dp),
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
        }
    }
}

@Composable
private fun MapControlButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, TravelAppTheme.colors.border),
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun MapPlacePreviewCard(
    place: Place,
    showKhrPrimary: Boolean,
    onDetails: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDirections: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, TravelAppTheme.colors.border),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlaceHeroBanner(
                    placeId = place.id,
                    category = place.category,
                    imageUri = place.imageUri,
                    contentDescription = place.name,
                    iconSize = 28.dp,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = place.provinceName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RatingInline(rating = place.averageRating, reviewCount = place.reviewCount)
                        PriceTag(priceUsd = place.visitorPriceUsd, showKhrPrimary = showKhrPrimary)
                    }
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (place.isFavorite) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.FavoriteBorder
                        },
                        contentDescription = stringResource(
                            if (place.isFavorite) R.string.action_unfavorite
                            else R.string.action_favorite
                        ),
                        tint = if (place.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDetails,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TravelAppTheme.colors.border),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_details))
                }
                Button(
                    onClick = onDirections,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_directions),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}
