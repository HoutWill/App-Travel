package com.example.travelapp.feature.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.location.Location
import android.location.LocationManager
import androidx.core.os.CancellationSignal
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.location.LocationManagerCompat
import com.example.travelapp.core.designsystem.theme.TravelColors
import com.example.travelapp.domain.model.PlaceCategory
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal const val LABEL_ZOOM_THRESHOLD = 9.3
private const val FRESH_FIX_MAX_AGE_MS = 25_000L
private const val TWO_MINUTES_MS = 120_000L

internal enum class MapLayerType(
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val sourceName: String,
    val baseUrl: String,
) {
    STANDARD(
        label = "Default",
        subtitle = "Clean roads & cities",
        icon = Icons.Rounded.Map,
        sourceName = "EsriWorldStreet",
        baseUrl = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/",
    ),
    TERRAIN(
        label = "Terrain",
        subtitle = "Mountains & elevation",
        icon = Icons.Rounded.Terrain,
        sourceName = "EsriWorldTopo",
        baseUrl = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/",
    ),
    SATELLITE(
        label = "Satellite",
        subtitle = "Aerial imagery",
        icon = Icons.Rounded.SatelliteAlt,
        sourceName = "EsriWorldImagery",
        baseUrl = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/",
    ),
}

internal fun tileSourceFor(layer: MapLayerType): OnlineTileSourceBase = object : OnlineTileSourceBase(
    layer.sourceName,
    0,
    18,
    256,
    "",
    arrayOf(layer.baseUrl),
    "Tiles © Esri — Esri, HERE, Garmin, OpenStreetMap contributors",
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

internal fun darkMapColorFilter(): android.graphics.ColorMatrixColorFilter {
    val grayscale = android.graphics.ColorMatrix().apply { setSaturation(0f) }
    val warmInvert = android.graphics.ColorMatrix(
        floatArrayOf(
            -0.78f, 0f, 0f, 0f, 224f,
            0f, -0.78f, 0f, 0f, 218f,
            0f, 0f, -0.78f, 0f, 210f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    grayscale.postConcat(warmInvert)
    return android.graphics.ColorMatrixColorFilter(grayscale)
}

internal fun pinColorForCategory(category: PlaceCategory, colors: TravelColors): Color = when (category) {
    PlaceCategory.TEMPLE -> colors.pinTemple
    PlaceCategory.BEACH -> colors.pinBeach
    PlaceCategory.NATURE -> colors.pinNature
    PlaceCategory.CULTURE -> colors.pinCulture
    PlaceCategory.FOOD -> colors.pinFood
    PlaceCategory.HIDDEN_GEM -> colors.pinHiddenGem
}

internal fun createUserDotDrawable(context: Context, accentColor: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (30f * density).toInt()
    val bitmap = createBitmap(sizePx, sizePx)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = 56
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.48f, haloPaint)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.27f, ringPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx * 0.19f, dotPaint)

    return BitmapDrawable(context.resources, bitmap)
}

internal fun createPinDrawable(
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

internal fun hasLocationPermission(context: Context): Boolean {
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return hasFine || hasCoarse
}

/** Standard Android accuracy+recency filter so blurry cell-tower fixes never overwrite crisp GPS fixes. */
internal fun isBetterLocation(candidate: Location, currentBest: Location?): Boolean {
    if (currentBest == null) return true
    val timeDelta = candidate.time - currentBest.time
    val isSignificantlyNewer = timeDelta > TWO_MINUTES_MS
    val isSignificantlyOlder = timeDelta < -TWO_MINUTES_MS
    if (isSignificantlyNewer) return true
    if (isSignificantlyOlder) return false

    val isNewer = timeDelta > 0L
    val accDelta = (candidate.accuracy - currentBest.accuracy).toInt()
    val isMoreAccurate = accDelta < 0
    val isLessAccurate = accDelta > 0
    val isSignificantlyLessAccurate = accDelta > 35
    val isFromSameProvider = candidate.provider == currentBest.provider

    return when {
        isMoreAccurate -> true
        isNewer && !isLessAccurate -> true
        isNewer && !isSignificantlyLessAccurate && isFromSameProvider -> true
        else -> false
    }
}

@SuppressLint("MissingPermission")
internal fun readLastKnownLocation(context: Context): Location? {
    if (!hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    )
    var best: Location? = null
    for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
        if (isBetterLocation(loc, best)) {
            best = loc
        }
    }
    return best
}

/**
 * Returns a fresh GPS/network fix via LocationManagerCompat.getCurrentLocation when lastKnown is missing, stale, or blurry.
 */
@SuppressLint("MissingPermission")
internal fun fetchFreshLocation(
    context: Context,
    cancellationSignal: CancellationSignal,
    onResult: (GeoPoint?) -> Unit,
) {
    if (!hasLocationPermission(context)) {
        onResult(null)
        return
    }
    val cached = readLastKnownLocation(context)
    val now = System.currentTimeMillis()
    val sharpAndFresh = cached != null &&
        (now - cached.time) <= FRESH_FIX_MAX_AGE_MS &&
        (!cached.hasAccuracy() || cached.accuracy <= 35f)
    if (sharpAndFresh) {
        onResult(GeoPoint(cached.latitude, cached.longitude))
        return
    }

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        onResult(cached?.let { GeoPoint(it.latitude, it.longitude) })
        return
    }

    val provider = when {
        runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
            LocationManager.GPS_PROVIDER
        runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
            LocationManager.NETWORK_PROVIDER
        else -> null
    }

    if (provider == null) {
        onResult(cached?.let { GeoPoint(it.latitude, it.longitude) })
        return
    }

    runCatching {
        LocationManagerCompat.getCurrentLocation(
            lm,
            provider,
            cancellationSignal,
            ContextCompat.getMainExecutor(context),
        ) { fresh ->
            if (cancellationSignal.isCanceled) return@getCurrentLocation
            val target = fresh ?: cached
            onResult(target?.let { GeoPoint(it.latitude, it.longitude) })
        }
    }.onFailure {
        if (!cancellationSignal.isCanceled) {
            onResult(cached?.let { GeoPoint(it.latitude, it.longitude) })
        }
    }
}

internal fun haversineKm(a: GeoPoint, bLat: Double, bLng: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(bLat - a.latitude)
    val dLng = Math.toRadians(bLng - a.longitude)
    val sinLat = sin(dLat / 2.0)
    val sinLng = sin(dLng / 2.0)
    val h = sinLat * sinLat +
        cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(bLat)) * sinLng * sinLng
    return 2.0 * r * atan2(sqrt(h), sqrt(1.0 - h))
}
