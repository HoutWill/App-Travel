package com.example.travelapp.feature.tripmap

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.PriceTag
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.feature.map.CambodiaBorderMask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

private fun tripTileSource(): OnlineTileSourceBase = object : OnlineTileSourceBase(
    "EsriWorldTopo",
    0,
    18,
    256,
    "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/"),
    "Tiles © Esri",
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

private fun darkFilter(): ColorMatrixColorFilter {
    val grayscale = ColorMatrix().apply { setSaturation(0f) }
    val warmInvert = ColorMatrix(
        floatArrayOf(
            -0.78f, 0f, 0f, 0f, 224f,
            0f, -0.78f, 0f, 0f, 218f,
            0f, 0f, -0.78f, 0f, 210f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    grayscale.postConcat(warmInvert)
    return ColorMatrixColorFilter(grayscale)
}

private fun createNumberedPin(
    context: Context,
    number: Int,
    fillColor: Int,
    strokeColor: Int,
    textColor: Int,
    isSelected: Boolean,
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizeDp = if (isSelected) 38f else 32f
    val size = (sizeDp * density).toInt()
    val bitmap: Bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)
    val r = size / 2f - (2f * density)

    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = (if (isSelected) 15f else 13f) * density
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    canvas.drawCircle(size / 2f, size / 2f, r, fill)
    canvas.drawCircle(size / 2f, size / 2f, r, stroke)
    val textY = size / 2f - (text.descent() + text.ascent()) / 2f
    canvas.drawText(number.toString(), size / 2f, textY, text)
    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun TripMapScreen(
    onBack: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    viewModel: TripMapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val backgroundColor = MaterialTheme.colorScheme.background
    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(tripTileSource())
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

    val borderRings by produceState(initialValue = emptyList<List<GeoPoint>>(), context) {
        value = withContext(Dispatchers.IO) { CambodiaBorderMask.loadRings(context) }
    }

    LaunchedEffect(isDark, mapView) {
        mapView.overlayManager.tilesOverlay.setColorFilter(if (isDark) darkFilter() else null)
        mapView.invalidate()
    }

    LaunchedEffect(borderRings, backgroundColor, primaryColor, isDark, mapView) {
        mapView.overlays.removeAll { it is Polygon }
        val maskAlpha = if (isDark) 0.50f else 0.34f
        val overlays = CambodiaBorderMask.createOverlays(
            context = context,
            rings = borderRings,
            maskFillColor = backgroundColor.copy(alpha = maskAlpha).toArgb(),
            borderStrokeColor = primaryColor.copy(alpha = 0.72f).toArgb(),
        ).filterIsInstance<Polygon>()
        mapView.overlays.addAll(0, overlays)
        mapView.invalidate()
    }

    LaunchedEffect(state.dayStops, state.selectedStopId, primaryColor, secondaryColor, surfaceColor, onPrimaryColor, density) {
        mapView.overlays.removeAll { it is Marker || it is Polyline }
        val stops = state.dayStops
        val points = stops.mapNotNull { stop ->
            stop.place?.let { GeoPoint(it.latitude, it.longitude) }
        }

        if (points.size >= 2) {
            val routeLine = Polyline().apply {
                setPoints(points)
                outlinePaint.color = primaryColor.toArgb()
                outlinePaint.strokeWidth = 3.2f * density
                outlinePaint.isAntiAlias = true
                outlinePaint.pathEffect = DashPathEffect(floatArrayOf(14f * density, 8f * density), 0f)
            }
            mapView.overlays.add(routeLine)
        }

        stops.forEachIndexed { idx, stop ->
            val place = stop.place ?: return@forEachIndexed
            val isSelected = stop.id == state.selectedStopId
            val marker = Marker(mapView).apply {
                position = GeoPoint(place.latitude, place.longitude)
                title = "${idx + 1}. ${place.name}"
                icon = createNumberedPin(
                    context = context,
                    number = idx + 1,
                    fillColor = if (isSelected) secondaryColor.toArgb() else primaryColor.toArgb(),
                    strokeColor = surfaceColor.toArgb(),
                    textColor = onPrimaryColor.toArgb(),
                    isSelected = isSelected,
                )
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                setOnMarkerClickListener { _, _ ->
                    viewModel.onSelectStop(stop.id)
                    mapView.controller.animateTo(position)
                    true
                }
            }
            mapView.overlays.add(marker)
        }

        if (state.selectedStopId == null && points.isNotEmpty()) {
            mapView.post {
                if (points.size == 1) {
                    mapView.controller.setZoom(12.0)
                    mapView.controller.animateTo(points.first())
                } else {
                    val box = BoundingBox.fromGeoPointsSafe(points)
                    mapView.zoomToBoundingBox(box, true, 160)
                }
            }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = state.trip?.title ?: "Trip map",
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

            val trip = state.trip
            if (trip != null) {
                LazyRow(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(count = trip.days, key = { "tday_${it + 1}" }, contentType = { "day_chip" }) { idx ->
                        val day = idx + 1
                        SelectableChip(
                            label = "Day $day",
                            selected = state.selectedDay == day,
                            onClick = { viewModel.onSelectDay(day) },
                        )
                    }
                }
            }

            if (state.dayStops.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, TravelAppTheme.colors.border),
                ) {
                    Text(
                        text = "No stops on Day ${state.selectedDay} yet.",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            val selected = state.selectedStop
            val selectedPlace = selected?.place
            if (selected != null && selectedPlace != null) {
                val orderNumber = state.dayStops.indexOfFirst { it.id == selected.id } + 1
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$orderNumber. ${selectedPlace.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = selectedPlace.provinceName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            PriceTag(
                                priceUsd = selectedPlace.visitorPriceUsd,
                                showKhrPrimary = state.showKhrPrimary,
                            )
                            IconButton(onClick = { viewModel.onSelectStop(null) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onOpenPlace(selectedPlace.id) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TravelAppTheme.colors.border),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.action_details))
                            }
                            Button(
                                onClick = {
                                    MapIntentHelper.openDirections(
                                        context = context,
                                        latitude = selectedPlace.latitude,
                                        longitude = selectedPlace.longitude,
                                        label = selectedPlace.name,
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.action_directions),
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
