package com.example.travelapp.feature.featuredmap

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class ChunkKey(val row: Int, val col: Int)

data class BuildingChunk(
    val key: ChunkKey,
    val centerLat: Double,
    val centerLng: Double,
    val featuresJson: List<String>,
    val buildingCount: Int,
)

data class BuildingRecord(
    val bid: String,
    val name: String,
    val archetype: String,
    val heightMeters: Double,
    val floors: Int,
    val heightSource: String,
    val centerLat: Double,
    val centerLng: Double,
    val partsJson: List<String>,
) {
    fun toHighlightGeoJson(): String {
        val sb = StringBuilder(partsJson.size * 320 + 64)
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
        partsJson.forEachIndexed { idx, part ->
            if (idx > 0) sb.append(',')
            sb.append(part)
        }
        sb.append("]}")
        return sb.toString()
    }
}

data class StreamedBuildingBatch(
    val chunkKeys: Set<ChunkKey>,
    val geoJson: String,
    val renderedCount: Int,
    val totalCount: Int,
)

@Serializable
private data class DiskChunkMeta(
    val id: String,
    val r: Int,
    val c: Int,
    val lat: Double,
    val lng: Double,
    val cnt: Int,
)

@Serializable
private data class DiskChunksIndex(
    val cell: Double,
    val totalBuildings: Int,
    val horizonCount: Int = 0,
    val chunks: List<DiskChunkMeta>,
)

/**
 * Video-game-style spatial chunk streamer with:
 * 1) Instant cold start from pre-split `assets/maps/<city>/chunks_index.json` (~20 KB).
 * 2) Lazy on-demand chunk file loading + caching (only reads chunks in front of camera).
 * 3) Forward view-cone frustum culling + multi-part `bid` grouping + nearest-building hit lookup.
 */
class FeaturedAreaChunkStreamer(
    private val chunkMeta: Map<ChunkKey, ChunkMetaEntry>,
    private val preloadedChunks: Map<ChunkKey, BuildingChunk>,
    private val horizonFeaturesJson: List<String>,
    private val initialBuildingsById: Map<String, BuildingRecord>,
    val totalBuildings: Int,
    val cellSizeDeg: Double = DEFAULT_CELL_SIZE_DEG,
    private val chunkLoader: ((ChunkKey) -> BuildingChunk?)? = null,
) {
    data class ChunkMetaEntry(
        val key: ChunkKey,
        val id: String,
        val centerLat: Double,
        val centerLng: Double,
        val buildingCount: Int,
    )

    private val chunkCache = ConcurrentHashMap<ChunkKey, BuildingChunk>(preloadedChunks)
    private val buildingsById = ConcurrentHashMap<String, BuildingRecord>(initialBuildingsById)

    val totalChunks: Int get() = chunkMeta.size

    fun findBuilding(bid: String): BuildingRecord? = buildingsById[bid]

    fun searchNamedBuildings(query: String, limit: Int = 12): List<BuildingRecord> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return buildingsById.values
            .asSequence()
            .filter { it.name.isNotBlank() && it.name.lowercase().contains(q) }
            .sortedByDescending { it.heightMeters }
            .take(limit)
            .toList()
    }

    /**
     * Spatial fallback over currently loaded chunks (and horizon) so tapping a thin/tilted 3D building
     * always succeeds reliably without scanning the whole city on disk.
     */
    fun findNearestBuilding(lat: Double, lng: Double, maxMeters: Double = 36.0): BuildingRecord? {
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        var best: BuildingRecord? = null
        var bestDist = maxMeters
        for (record in buildingsById.values) {
            val d = approxDistanceMeters(lat, lng, record.centerLat, record.centerLng, cosLat)
            if (d < bestDist) {
                bestDist = d
                best = record
            }
        }
        return best
    }

    fun selectChunks(
        cameraLat: Double,
        cameraLng: Double,
        bearingDeg: Double,
        tiltDeg: Double,
        zoom: Double,
    ): Set<ChunkKey> {
        val isFirstPerson = tiltDeg >= 60.0
        val isFlat2D = tiltDeg < 15.0

        val forwardMaxMeters: Double
        val backBubbleMeters: Double
        val halfConeDeg: Double
        val forwardBiasMeters: Double

        when {
            isFirstPerson -> {
                forwardMaxMeters = 850.0
                backBubbleMeters = 240.0
                halfConeDeg = 66.0
                forwardBiasMeters = 150.0
            }
            isFlat2D -> {
                val scale = (16.5 - zoom).coerceIn(0.0, 4.0)
                forwardMaxMeters = 950.0 + scale * 850.0
                backBubbleMeters = forwardMaxMeters
                halfConeDeg = 180.0
                forwardBiasMeters = 0.0
            }
            else -> {
                val zoomExtra = ((16.5 - zoom).coerceIn(0.0, 3.5)) * 600.0
                forwardMaxMeters = 1_300.0 + zoomExtra
                backBubbleMeters = 580.0 + zoomExtra * 0.45
                halfConeDeg = 96.0
                forwardBiasMeters = 200.0
            }
        }

        val rad = Math.toRadians(bearingDeg)
        val cosLat = cos(Math.toRadians(cameraLat)).coerceAtLeast(0.1)
        val refLat = cameraLat + (forwardBiasMeters * cos(rad)) / METERS_PER_DEG_LAT
        val refLng = cameraLng + (forwardBiasMeters * sin(rad)) / (METERS_PER_DEG_LAT * cosLat)

        val candidates = ArrayList<Pair<ChunkKey, Double>>(48)
        for ((key, meta) in chunkMeta) {
            val distFromCam = approxDistanceMeters(cameraLat, cameraLng, meta.centerLat, meta.centerLng, cosLat)
            if (distFromCam <= backBubbleMeters) {
                candidates.add(key to distFromCam)
                continue
            }
            if (distFromCam > forwardMaxMeters + forwardBiasMeters) {
                continue
            }
            if (halfConeDeg >= 179.0) {
                candidates.add(key to distFromCam)
                continue
            }
            val distFromRef = approxDistanceMeters(refLat, refLng, meta.centerLat, meta.centerLng, cosLat)
            if (distFromRef > forwardMaxMeters) {
                continue
            }
            val bearingToChunk = bearingDegrees(cameraLat, cameraLng, meta.centerLat, meta.centerLng, cosLat)
            val angleDiff = abs(normalizeAngleDiff(bearingToChunk - bearingDeg))
            if (angleDiff <= halfConeDeg) {
                candidates.add(key to distFromCam)
            }
        }

        val maxChunks = if (isFirstPerson) 14 else 24
        val selected = HashSet<ChunkKey>(maxChunks)
        if (candidates.size > maxChunks) {
            candidates.sortBy { it.second }
            for (i in 0 until maxChunks) selected.add(candidates[i].first)
        } else {
            for ((k, _) in candidates) selected.add(k)
        }
        return selected
    }

    fun buildBatch(chunkKeys: Set<ChunkKey>, includeHorizon: Boolean = true): StreamedBuildingBatch {
        val sb = StringBuilder(chunkKeys.size * 14_000 + 24_000)
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
        var featureCount = 0
        var buildingCount = 0
        if (includeHorizon) {
            for (feat in horizonFeaturesJson) {
                if (featureCount > 0) sb.append(',')
                sb.append(feat)
                featureCount++
            }
        }
        for (key in chunkKeys) {
            val chunk = chunkCache[key] ?: chunkLoader?.invoke(key)?.also { loaded ->
                chunkCache[key] = loaded
            } ?: continue
            buildingCount += chunk.buildingCount
            for (feat in chunk.featuresJson) {
                if (featureCount > 0) sb.append(',')
                sb.append(feat)
                featureCount++
            }
        }
        sb.append("]}")
        return StreamedBuildingBatch(
            chunkKeys = chunkKeys,
            geoJson = sb.toString(),
            renderedCount = buildingCount + if (includeHorizon) horizonFeaturesJson.size else 0,
            totalCount = totalBuildings,
        )
    }

    private fun indexFeaturesIntoRecords(rawGeoJson: String) {
        parseFeatureList(rawGeoJson, buildingsById)
    }

    companion object {
        const val DEFAULT_CELL_SIZE_DEG = 0.004
        private const val METERS_PER_DEG_LAT = 111_320.0
        private val jsonParser = Json { ignoreUnknownKeys = true }

        /**
         * Instant startup loader: parses ONLY the ~20 KB `chunks_index.json` + `horizon.geojson`.
         * Individual city chunks are read lazily from `assets/maps/<areaId>/chunks/` on demand!
         */
        fun loadFromAssets(context: Context, areaId: String): FeaturedAreaChunkStreamer {
            val base = "maps/$areaId"
            val indexRaw = context.assets.open("$base/chunks_index.json").bufferedReader().use { it.readText() }
            val index = jsonParser.decodeFromString<DiskChunksIndex>(indexRaw)

            val metaMap = HashMap<ChunkKey, ChunkMetaEntry>(index.chunks.size)
            for (c in index.chunks) {
                val key = ChunkKey(c.r, c.c)
                metaMap[key] = ChunkMetaEntry(key, c.id, c.lat, c.lng, c.cnt)
            }

            val horizonRaw = runCatching {
                context.assets.open("$base/horizon.geojson").bufferedReader().use { it.readText() }
            }.getOrDefault(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)

            val horizonRecords = HashMap<String, BuildingRecord>(256)
            val horizonFeatures = parseFeatureList(horizonRaw, horizonRecords)

            lateinit var streamer: FeaturedAreaChunkStreamer
            val loader: (ChunkKey) -> BuildingChunk? = { key ->
                val meta = metaMap[key]
                if (meta == null) {
                    null
                } else {
                    runCatching {
                        val raw = context.assets.open("$base/chunks/${meta.id}.geojson")
                            .bufferedReader()
                            .use { it.readText() }
                        val feats = parseFeatureList(raw, streamer.buildingsById)
                        BuildingChunk(
                            key = key,
                            centerLat = meta.centerLat,
                            centerLng = meta.centerLng,
                            featuresJson = feats,
                            buildingCount = meta.buildingCount,
                        )
                    }.getOrNull()
                }
            }

            streamer = FeaturedAreaChunkStreamer(
                chunkMeta = metaMap,
                preloadedChunks = emptyMap(),
                horizonFeaturesJson = horizonFeatures,
                initialBuildingsById = horizonRecords,
                totalBuildings = index.totalBuildings,
                cellSizeDeg = index.cell,
                chunkLoader = loader,
            )
            return streamer
        }

        /**
         * In-memory GeoJSON factory (kept for JVM unit tests and backward compatibility).
         */
        fun fromGeoJson(
            rawGeoJson: String,
            cellSizeDeg: Double = DEFAULT_CELL_SIZE_DEG,
        ): FeaturedAreaChunkStreamer {
            val root = Json.parseToJsonElement(rawGeoJson).jsonObject
            val features = root["features"]?.jsonArray
                ?: return FeaturedAreaChunkStreamer(emptyMap(), emptyMap(), emptyList(), emptyMap(), 0, cellSizeDeg)

            val groupedByChunk = HashMap<ChunkKey, MutableList<String>>(64)
            val chunkBuildingSets = HashMap<ChunkKey, MutableSet<String>>(64)
            val bidToChunk = HashMap<String, ChunkKey>(4096)
            val records = HashMap<String, BuildingRecord>(4096)
            val bidParts = HashMap<String, MutableList<String>>(4096)
            val horizon = ArrayList<String>(128)
            val total = features.size

            for (i in 0 until total) {
                val featEl = features[i]
                val featObj = featEl.jsonObject
                val props = featObj["properties"]?.jsonObject ?: continue
                val kind = props["k"]?.jsonPrimitive?.content.orEmpty()
                val height = props["h"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val floors = props["fl"]?.jsonPrimitive?.intOrNull ?: ((height / 3.6).toInt()).coerceAtLeast(1)
                val name = props["n"]?.jsonPrimitive?.content.orEmpty()
                val hSrc = props["hs"]?.jsonPrimitive?.content ?: "est"
                val bid = props["bid"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: "f$i"
                val raw = featEl.toString()

                val geom = featObj["geometry"]?.jsonObject ?: continue
                val rings = geom["coordinates"]?.jsonArray ?: continue
                val outer = rings.firstOrNull()?.jsonArray ?: continue
                val firstPt = outer.firstOrNull()?.jsonArray ?: continue
                val lng = firstPt.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: continue
                val lat = firstPt.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: continue

                val partsList = bidParts.getOrPut(bid) { ArrayList(3) }
                partsList.add(raw)
                val existing = records[bid]
                if (existing == null || height > existing.heightMeters) {
                    records[bid] = BuildingRecord(
                        bid = bid,
                        name = name.ifBlank { existing?.name.orEmpty() },
                        archetype = kind,
                        heightMeters = height,
                        floors = floors,
                        heightSource = hSrc,
                        centerLat = existing?.centerLat ?: lat,
                        centerLng = existing?.centerLng ?: lng,
                        partsJson = partsList,
                    )
                }

                if (kind == "temple" || height >= 60.0) {
                    horizon.add(raw)
                    continue
                }

                val key = bidToChunk.getOrPut(bid) {
                    ChunkKey(
                        row = floor(lat / cellSizeDeg).toInt(),
                        col = floor(lng / cellSizeDeg).toInt(),
                    )
                }
                groupedByChunk.getOrPut(key) { ArrayList(64) }.add(raw)
                chunkBuildingSets.getOrPut(key) { HashSet(32) }.add(bid)
            }

            val metaMap = HashMap<ChunkKey, ChunkMetaEntry>(groupedByChunk.size)
            val chunkMap = HashMap<ChunkKey, BuildingChunk>(groupedByChunk.size)
            for ((key, list) in groupedByChunk) {
                val cLat = (key.row + 0.5) * cellSizeDeg
                val cLng = (key.col + 0.5) * cellSizeDeg
                val cnt = chunkBuildingSets[key]?.size ?: 0
                metaMap[key] = ChunkMetaEntry(key, "${key.row}_${key.col}", cLat, cLng, cnt)
                chunkMap[key] = BuildingChunk(key, cLat, cLng, list, cnt)
            }

            return FeaturedAreaChunkStreamer(
                chunkMeta = metaMap,
                preloadedChunks = chunkMap,
                horizonFeaturesJson = horizon,
                initialBuildingsById = records,
                totalBuildings = records.size,
                cellSizeDeg = cellSizeDeg,
            )
        }

        private fun parseFeatureList(
            rawGeoJson: String,
            targetRecords: MutableMap<String, BuildingRecord>,
        ): List<String> {
            val root = Json.parseToJsonElement(rawGeoJson).jsonObject
            val features = root["features"]?.jsonArray ?: return emptyList()
            val rawList = ArrayList<String>(features.size)
            val localParts = HashMap<String, MutableList<String>>(64)

            for (i in 0 until features.size) {
                val featEl = features[i]
                val raw = featEl.toString()
                rawList.add(raw)

                val featObj = featEl.jsonObject
                val props = featObj["properties"]?.jsonObject ?: continue
                val bid = props["bid"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: continue
                val kind = props["k"]?.jsonPrimitive?.content.orEmpty()
                val height = props["h"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val floors = props["fl"]?.jsonPrimitive?.intOrNull ?: ((height / 3.6).toInt()).coerceAtLeast(1)
                val name = props["n"]?.jsonPrimitive?.content.orEmpty()
                val hSrc = props["hs"]?.jsonPrimitive?.content ?: "est"

                val geom = featObj["geometry"]?.jsonObject ?: continue
                val firstPt = geom["coordinates"]?.jsonArray?.firstOrNull()?.jsonArray?.firstOrNull()?.jsonArray ?: continue
                val lng = firstPt.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: continue
                val lat = firstPt.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: continue

                val parts = localParts.getOrPut(bid) { ArrayList(3) }
                parts.add(raw)
                val existing = targetRecords[bid]
                if (existing == null || height > existing.heightMeters) {
                    targetRecords[bid] = BuildingRecord(
                        bid = bid,
                        name = name.ifBlank { existing?.name.orEmpty() },
                        archetype = kind,
                        heightMeters = height,
                        floors = floors,
                        heightSource = hSrc,
                        centerLat = existing?.centerLat ?: lat,
                        centerLng = existing?.centerLng ?: lng,
                        partsJson = parts,
                    )
                }
            }
            return rawList
        }

        private fun approxDistanceMeters(
            lat1: Double,
            lng1: Double,
            lat2: Double,
            lng2: Double,
            cosLat: Double,
        ): Double {
            val dy = (lat2 - lat1) * METERS_PER_DEG_LAT
            val dx = (lng2 - lng1) * METERS_PER_DEG_LAT * cosLat
            return sqrt(dx * dx + dy * dy)
        }

        private fun bearingDegrees(
            lat1: Double,
            lng1: Double,
            lat2: Double,
            lng2: Double,
            cosLat: Double,
        ): Double {
            val dy = lat2 - lat1
            val dx = (lng2 - lng1) * cosLat
            return (Math.toDegrees(atan2(dx, dy)) + 360.0) % 360.0
        }

        private fun normalizeAngleDiff(diff: Double): Double {
            var d = (diff + 180.0) % 360.0
            if (d < 0) d += 360.0
            return d - 180.0
        }
    }
}
