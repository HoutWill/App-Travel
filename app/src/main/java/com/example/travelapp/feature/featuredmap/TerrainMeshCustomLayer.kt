package com.example.travelapp.feature.featuredmap

import android.graphics.Bitmap
import com.example.travelapp.feature.kulenmap.PhnomKulenTerrainBundle
import org.maplibre.android.style.layers.CustomLayer
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

/**
 * Native C++ OpenGL ES 3.0 MapLibre CustomLayer that renders real displaced 3D DEM mountain
 * terrain (e.g., Phnom Kulen) directly inside the live Web Mercator MapLibre map, with
 * seamless feathered edges, Esri satellite or shaded-relief drape, and draped OSM trails.
 */
internal class TerrainMeshLayerController : AutoCloseable {
    private val handlePtr: Long = TerrainMeshCustomLayer.createHandle()
    private var closed = false

    fun createLayer(layerId: String): CustomLayer =
        TerrainMeshCustomLayer.createLayer(layerId, handlePtr)

    fun uploadBundle(bundle: PhnomKulenTerrainBundle, meshRes: Int = 148): Boolean {
        if (closed || handlePtr == 0L) return false

        val centerLat = (bundle.south + bundle.north) * 0.5
        val centerLng = (bundle.west + bundle.east) * 0.5
        val originMX = mercX01(centerLng)
        val originMY = mercY01(centerLat)
        val cosLat = cos(centerLat * PI / 180.0)

        fun toEastM(lng: Double): Float = ((mercX01(lng) - originMX) * EARTH_CIRC_M * cosLat).toFloat()
        fun toNorthM(lat: Double): Float = ((originMY - mercY01(lat)) * EARTH_CIRC_M * cosLat).toFloat()

        fun edgeWeight(u: Float, v: Float): Float {
            val d = min(min(u, 1f - u), min(v, 1f - v))
            return smoothstep(0f, 0.14f, d)
        }

        val gw = meshRes
        val gh = meshRes
        val heights = FloatArray(gw * gh)
        val verts = FloatArray(gw * gh * 8)

        for (y in 0 until gh) {
            val v = y.toFloat() / (gh - 1)
            val lat = bundle.north - v * (bundle.north - bundle.south)
            val northM = toNorthM(lat)
            for (x in 0 until gw) {
                val u = x.toFloat() / (gw - 1)
                val lng = bundle.west + u * (bundle.east - bundle.west)
                val eastM = toEastM(lng)
                val ew = edgeWeight(u, v)
                val elevM = max(0f, bundle.sampleElevationMeters(lat, lng) - bundle.minElevationM) * ew
                val idx = y * gw + x
                heights[idx] = elevM
                val base = idx * 8
                verts[base] = eastM
                verts[base + 1] = northM
                verts[base + 2] = elevM
                verts[base + 3] = u
                verts[base + 4] = v
                verts[base + 5] = ew
            }
        }

        // Compute ENU slope gradients (dElev/dEast, dElev/dNorth) for real-time sun shading
        val cellEastM = max(1f, ((toEastM(bundle.east) - toEastM(bundle.west)) / (gw - 1)))
        val cellNorthM = max(1f, ((toNorthM(bundle.north) - toNorthM(bundle.south)) / (gh - 1)))
        for (y in 0 until gh) {
            val ym = max(0, y - 1)
            val yp = min(gh - 1, y + 1)
            for (x in 0 until gw) {
                val xm = max(0, x - 1)
                val xp = min(gw - 1, x + 1)
                // East increases with +x; North decreases with +y
                val dhDEast = (heights[y * gw + xp] - heights[y * gw + xm]) / ((xp - xm).coerceAtLeast(1) * cellEastM)
                val dhDNorth = (heights[ym * gw + x] - heights[yp * gw + x]) / ((yp - ym).coerceAtLeast(1) * cellNorthM)
                val base = (y * gw + x) * 8
                verts[base + 6] = dhDEast
                verts[base + 7] = dhDNorth
            }
        }

        val triCount = (gw - 1) * (gh - 1) * 2
        val indices = ShortArray(triCount * 3)
        var ptr = 0
        for (y in 0 until gh - 1) {
            for (x in 0 until gw - 1) {
                val i0 = (y * gw + x).toShort()
                val i1 = (i0 + 1).toShort()
                val i2 = (i0 + gw).toShort()
                val i3 = (i2 + 1).toShort()
                indices[ptr++] = i0
                indices[ptr++] = i2
                indices[ptr++] = i1
                indices[ptr++] = i1
                indices[ptr++] = i2
                indices[ptr++] = i3
            }
        }

        // Build draped real OSM polyline segments (5 floats/vert: eastM, northM, elevM, kind, edge)
        val osmList = ArrayList<Float>(bundle.osmPolylines.size * 20)
        for (line in bundle.osmPolylines) {
            val kindCode = when (line.kind) {
                "water" -> 0f
                "trail" -> 1f
                else -> 2f
            }
            for (j in 0 until line.coords.size - 1) {
                val (lat0, lng0) = line.coords[j]
                val (lat1, lng1) = line.coords[j + 1]
                val u0 = ((lng0 - bundle.west) / (bundle.east - bundle.west)).toFloat()
                val v0 = ((bundle.north - lat0) / (bundle.north - bundle.south)).toFloat()
                val u1 = ((lng1 - bundle.west) / (bundle.east - bundle.west)).toFloat()
                val v1 = ((bundle.north - lat1) / (bundle.north - bundle.south)).toFloat()
                val ew0 = edgeWeight(u0, v0)
                val ew1 = edgeWeight(u1, v1)
                val e0 = max(0f, bundle.sampleElevationMeters(lat0, lng0) - bundle.minElevationM) * ew0
                val e1 = max(0f, bundle.sampleElevationMeters(lat1, lng1) - bundle.minElevationM) * ew1
                osmList.add(toEastM(lng0)); osmList.add(toNorthM(lat0)); osmList.add(e0); osmList.add(kindCode); osmList.add(ew0)
                osmList.add(toEastM(lng1)); osmList.add(toNorthM(lat1)); osmList.add(e1); osmList.add(kindCode); osmList.add(ew1)
            }
        }

        val satRgba = bitmapToRgbaBytes(bundle.satelliteBitmap)
        val topoRgba = bitmapToRgbaBytes(bundle.topoBitmap)

        return TerrainMeshCustomLayer.uploadTerrain(
            handlePtr = handlePtr,
            centerLat = centerLat,
            centerLng = centerLng,
            meshVerts = verts,
            meshIndices = indices,
            osmVerts = osmList.toFloatArray(),
            satW = bundle.satelliteBitmap.width,
            satH = bundle.satelliteBitmap.height,
            satRgba = satRgba,
            topoW = bundle.topoBitmap.width,
            topoH = bundle.topoBitmap.height,
            topoRgba = topoRgba,
        )
    }

    fun updateParams(
        visible: Boolean,
        useSatellite: Boolean,
        showOsm: Boolean,
        exaggeration: Float,
        opacity: Float = 1.0f,
        showAtmosphere: Boolean,
        darkMode: Boolean,
    ) {
        if (!closed && handlePtr != 0L) {
            TerrainMeshCustomLayer.setParams(
                handlePtr = handlePtr,
                visible = visible,
                useSatellite = useSatellite,
                showOsm = showOsm,
                exaggeration = exaggeration,
                opacity = opacity,
                showAtmosphere = showAtmosphere,
                darkMode = darkMode,
            )
        }
    }

    override fun close() {
        if (!closed && handlePtr != 0L) {
            closed = true
            TerrainMeshCustomLayer.destroyHandle(handlePtr)
        }
    }

    private fun bitmapToRgbaBytes(src: Bitmap): ByteArray {
        val rgbaBmp = if (src.config == Bitmap.Config.ARGB_8888) src else src.copy(Bitmap.Config.ARGB_8888, false)
        val buf = ByteBuffer.allocate(rgbaBmp.rowBytes * rgbaBmp.height)
        rgbaBmp.copyPixelsToBuffer(buf)
        if (rgbaBmp !== src) rgbaBmp.recycle()
        return buf.array()
    }

    private fun mercX01(lngDeg: Double): Double = (lngDeg + 180.0) / 360.0

    private fun mercY01(latDeg: Double): Double {
        val lat = latDeg.coerceIn(-85.05112878, 85.05112878)
        val rad = lat * (PI / 180.0)
        return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) * 0.5
    }

    private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    companion object {
        private const val EARTH_CIRC_M = 40075016.68557849
    }
}

internal object TerrainMeshCustomLayer {
    private val loaded: Boolean = runCatching {
        System.loadLibrary("tovna_bridges")
        true
    }.getOrDefault(false)

    val isAvailable: Boolean get() = loaded

    fun createHandle(): Long = if (loaded) nativeCreateHandle() else 0L

    fun createLayer(layerId: String, handlePtr: Long): CustomLayer {
        require(loaded && handlePtr != 0L) { "Native terrain mesh library unavailable" }
        return CustomLayer(layerId, nativeCreateHost(handlePtr))
    }

    fun uploadTerrain(
        handlePtr: Long,
        centerLat: Double,
        centerLng: Double,
        meshVerts: FloatArray,
        meshIndices: ShortArray,
        osmVerts: FloatArray,
        satW: Int,
        satH: Int,
        satRgba: ByteArray,
        topoW: Int,
        topoH: Int,
        topoRgba: ByteArray,
    ): Boolean = loaded && handlePtr != 0L && nativeUploadTerrain(
        handlePtr, centerLat, centerLng,
        meshVerts, meshIndices, osmVerts,
        satW, satH, satRgba,
        topoW, topoH, topoRgba,
    )

    fun setParams(
        handlePtr: Long,
        visible: Boolean,
        useSatellite: Boolean,
        showOsm: Boolean,
        exaggeration: Float,
        opacity: Float,
        showAtmosphere: Boolean,
        darkMode: Boolean,
    ) {
        if (loaded && handlePtr != 0L) {
            nativeSetParams(handlePtr, visible, useSatellite, showOsm, exaggeration, opacity, showAtmosphere, darkMode)
        }
    }

    fun destroyHandle(handlePtr: Long) {
        if (loaded && handlePtr != 0L) nativeDestroyHandle(handlePtr)
    }

    @JvmStatic
    private external fun nativeCreateHandle(): Long

    @JvmStatic
    private external fun nativeCreateHost(handlePtr: Long): Long

    @JvmStatic
    private external fun nativeDestroyHandle(handlePtr: Long)

    @JvmStatic
    private external fun nativeUploadTerrain(
        handlePtr: Long,
        centerLat: Double,
        centerLng: Double,
        meshVerts: FloatArray,
        meshIndices: ShortArray,
        osmVerts: FloatArray,
        satW: Int,
        satH: Int,
        satRgba: ByteArray,
        topoW: Int,
        topoH: Int,
        topoRgba: ByteArray,
    ): Boolean

    @JvmStatic
    private external fun nativeSetParams(
        handlePtr: Long,
        visible: Boolean,
        useSatellite: Boolean,
        showOsm: Boolean,
        exaggeration: Float,
        opacity: Float,
        showAtmosphere: Boolean,
        darkMode: Boolean,
    )
}
