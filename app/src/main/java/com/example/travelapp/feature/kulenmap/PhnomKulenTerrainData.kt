package com.example.travelapp.feature.kulenmap

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.cos
import kotlin.math.max

data class KulenLandmark(
    val id: String,
    val name: String,
    val nameKm: String,
    val kind: String,
    val lat: Double,
    val lng: Double,
    val elevationM: Float,
)

data class KulenPolyline(
    val kind: String, // "road", "trail", "water"
    val coords: List<Pair<Double, Double>>, // (lat, lng)
)

data class PhnomKulenTerrainBundle(
    val name: String,
    val nameKm: String,
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
    val gridWidth: Int,
    val gridHeight: Int,
    val minElevationM: Float,
    val maxElevationM: Float,
    val elevations: FloatArray,
    val landmarks: List<KulenLandmark>,
    val osmGeoJson: String,
    val osmPolylines: List<KulenPolyline>,
    val satelliteBitmap: Bitmap,
    val topoBitmap: Bitmap,
    val vectorBinBytes: ByteArray? = null,
) {
    /** Real horizontal span in kilometers (east-west). */
    val widthKm: Double
        get() = (east - west) * 111.32 * cos(Math.toRadians((south + north) * 0.5))

    /** Real vertical span in kilometers (north-south). */
    val heightKm: Double
        get() = (north - south) * 110.54

    /** Bilinear sample of real AWS Terrarium DEM height in meters. */
    fun sampleElevationMeters(lat: Double, lng: Double): Float {
        val fx = ((lng - west) / (east - west) * (gridWidth - 1)).coerceIn(0.0, (gridWidth - 1.001))
        val fy = ((north - lat) / (north - south) * (gridHeight - 1)).coerceIn(0.0, (gridHeight - 1.001))
        val x0 = fx.toInt()
        val y0 = fy.toInt()
        val tx = (fx - x0).toFloat()
        val ty = (fy - y0).toFloat()
        val v00 = elevations[y0 * gridWidth + x0]
        val v10 = elevations[y0 * gridWidth + x0 + 1]
        val v01 = elevations[(y0 + 1) * gridWidth + x0]
        val v11 = elevations[(y0 + 1) * gridWidth + x0 + 1]
        val top = v00 * (1f - tx) + v10 * tx
        val bot = v01 * (1f - tx) + v11 * tx
        return top * (1f - ty) + bot * ty
    }

    /** Normalized world coordinates in [-1, 1] x [0, maxY] x [-aspect, aspect]. */
    fun latLngToWorld(lat: Double, lng: Double, exaggeration: Float): FloatArray {
        val nx = ((lng - west) / (east - west) * 2.0 - 1.0).toFloat()
        val aspect = (heightKm / widthKm).toFloat()
        val nz = ((north - lat) / (north - south) * 2.0 - 1.0).toFloat() * aspect
        val metersPerWorldUnit = (widthKm * 1000.0 / 2.0).toFloat()
        val elevM = sampleElevationMeters(lat, lng)
        val ny = max(0f, (elevM - minElevationM) / max(metersPerWorldUnit, 1f)) * exaggeration
        return floatArrayOf(nx, ny, nz)
    }

    fun recycleBitmaps() {
        if (!satelliteBitmap.isRecycled) satelliteBitmap.recycle()
        if (!topoBitmap.isRecycled) topoBitmap.recycle()
    }

    companion object {
        private const val ASSET_DIR = "maps/phnom_kulen"

        fun loadFromAssets(context: Context, parseGeoJson: Boolean = true): PhnomKulenTerrainBundle {
            val am = context.assets
            val metaRaw = am.open("$ASSET_DIR/terrain_meta.json").bufferedReader().use { it.readText() }
            val meta = JSONObject(metaRaw)
            val south = meta.getDouble("south")
            val west = meta.getDouble("west")
            val north = meta.getDouble("north")
            val east = meta.getDouble("east")

            val landmarksJson = meta.getJSONArray("landmarks")
            val landmarks = ArrayList<KulenLandmark>(landmarksJson.length())
            for (i in 0 until landmarksJson.length()) {
                val o = landmarksJson.getJSONObject(i)
                landmarks.add(
                    KulenLandmark(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        nameKm = o.optString("nameKm", ""),
                        kind = o.optString("kind", "attraction"),
                        lat = o.getDouble("lat"),
                        lng = o.getDouble("lng"),
                        elevationM = o.optDouble("elevationM", 0.0).toFloat(),
                    ),
                )
            }

            // Read binary Float32 elevation DEM
            val demBytes = am.open("$ASSET_DIR/elevation_dem.bin").use { it.readBytes() }
            val buf = ByteBuffer.wrap(demBytes).order(ByteOrder.LITTLE_ENDIAN)
            val gw = buf.int
            val gh = buf.int
            val minE = buf.float
            val maxE = buf.float
            val count = gw * gh
            val elevs = FloatArray(count)
            for (i in 0 until count) {
                elevs[i] = buf.float
            }

            // Load pre-baked TNV2 binary ribbons & 3D buildings if available (fast <15ms load!)
            val vectorBinBytes = runCatching {
                am.open("$ASSET_DIR/kulen_vector.bin").use { it.readBytes() }
            }.getOrNull()

            // Only parse GeoJSON if legacy GL view requests osmPolylines/osmGeoJson
            val osmRaw = if (parseGeoJson) {
                am.open("$ASSET_DIR/osm_features.geojson").bufferedReader().use { it.readText() }
            } else {
                ""
            }
            val lines = ArrayList<KulenPolyline>()
            if (osmRaw.isNotEmpty()) {
                val osmObj = JSONObject(osmRaw)
                val feats = osmObj.getJSONArray("features")
                for (i in 0 until feats.length()) {
                    val f = feats.optJSONObject(i) ?: continue
                    val geom = f.optJSONObject("geometry") ?: continue
                    if (geom.optString("type") != "LineString") continue
                    val kind = f.optJSONObject("properties")?.optString("kind") ?: continue
                    if (kind != "road" && kind != "trail" && kind != "water") continue
                    val coords = geom.optJSONArray("coordinates") ?: continue
                    if (coords.length() < 2) continue
                    val pts = ArrayList<Pair<Double, Double>>(coords.length())
                    for (j in 0 until coords.length()) {
                        val c = coords.getJSONArray(j)
                        val lng = c.getDouble(0)
                        val lat = c.getDouble(1)
                        if (lat in south..north && lng in west..east) {
                            pts.add(lat to lng)
                        }
                    }
                    if (pts.size >= 2) {
                        lines.add(KulenPolyline(kind = kind, coords = pts))
                    }
                }
            }

            val satBmp = am.open("$ASSET_DIR/satellite.webp").use { BitmapFactory.decodeStream(it) }
            val topoBmp = am.open("$ASSET_DIR/topo_relief.webp").use { BitmapFactory.decodeStream(it) }

            return PhnomKulenTerrainBundle(
                name = meta.optString("name", "Phnom Kulen"),
                nameKm = meta.optString("nameKm", "ភ្នំគូលែន"),
                south = south,
                west = west,
                north = north,
                east = east,
                gridWidth = gw,
                gridHeight = gh,
                minElevationM = minE,
                maxElevationM = maxE,
                elevations = elevs,
                landmarks = landmarks,
                osmGeoJson = osmRaw,
                osmPolylines = lines,
                satelliteBitmap = satBmp,
                topoBitmap = topoBmp,
                vectorBinBytes = vectorBinBytes,
            )
        }
    }
}
