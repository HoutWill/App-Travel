package com.example.travelapp.feature.featuredmap

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.PriorityQueue
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class RoutePoint(val lat: Double, val lng: Double)

data class RouteTurnHint(
    val instruction: String,
    val distanceMeters: Double,
    val streetName: String,
)

data class RoadSignPoint(
    val name: String,
    val tier: Int,
    val lat: Double,
    val lng: Double,
)

enum class DrivingSignKind {
    SPEED_60,
    SPEED_40,
    SPEED,
    SIGNAL,
    STOP,
    CROSSWALK,
    POLICE,
}

data class DrivingSignPoint(
    val kind: DrivingSignKind,
    val lat: Double,
    val lng: Double,
    val value: Int = 0,
)

data class SnappedRouteProgress(
    val snappedLat: Double,
    val snappedLng: Double,
    val distanceFromRouteMeters: Double,
    val remainingMeters: Double,
    val segmentBearingDeg: Double,
    val nearestSegIndex: Int,
)

data class RoadFurnitureData(
    val signs: List<RoadSignPoint>,
    val drivingSigns: List<DrivingSignPoint> = emptyList(),
    val trafficLightsGeoJson: String,
    val crosswalksGeoJson: String,
    val treesGeoJson: String = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
)

data class ActiveRoadRoute(
    val points: List<RoutePoint>,
    val distanceMeters: Double,
    val destinationName: String,
    val destLat: Double,
    val destLng: Double,
    val usedLiveGps: Boolean,
    val geoJson: String,
    val startBearingDeg: Double,
    val nextTurn: RouteTurnHint? = null,
) {
    fun etaMinutes(avatar: TravelAvatar): Int =
        ((distanceMeters / avatar.speedMetersPerMin).roundToInt()).coerceAtLeast(1)

    fun remainingDistanceFrom(lat: Double, lng: Double): Double {
        if (points.isEmpty()) return 0.0
        var bestIdx = 0
        var bestDist = Double.MAX_VALUE
        for (i in points.indices) {
            val d = FeaturedRoadRouter.distanceMeters(lat, lng, points[i].lat, points[i].lng)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        var rem = bestDist
        for (i in (bestIdx + 1) until points.size) {
            rem += FeaturedRoadRouter.distanceMeters(
                points[i - 1].lat, points[i - 1].lng,
                points[i].lat, points[i].lng,
            )
        }
        return rem
    }

    /** Snaps live GPS onto the nearest route segment for smooth road-locked avatar & off-route detection. */
    fun snapToRoute(lat: Double, lng: Double): SnappedRouteProgress {
        if (points.size < 2) {
            val d = points.firstOrNull()?.let { FeaturedRoadRouter.distanceMeters(lat, lng, it.lat, it.lng) } ?: 0.0
            return SnappedRouteProgress(lat, lng, d, d, startBearingDeg, 0)
        }
        var bestSeg = 0
        var bestDist = Double.MAX_VALUE
        var bestLat = points[0].lat
        var bestLng = points[0].lng

        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val kx = 111_320.0 * cosLat
        val ky = 110_540.0
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            val abx = (b.lng - a.lng) * kx
            val aby = (b.lat - a.lat) * ky
            val apx = (lng - a.lng) * kx
            val apy = (lat - a.lat) * ky
            val ab2 = abx * abx + aby * aby
            val t = if (ab2 > 1e-6) ((apx * abx + apy * aby) / ab2).coerceIn(0.0, 1.0) else 0.0
            val pLng = a.lng + (b.lng - a.lng) * t
            val pLat = a.lat + (b.lat - a.lat) * t
            val d = FeaturedRoadRouter.distanceMeters(lat, lng, pLat, pLng)
            if (d < bestDist) {
                bestDist = d
                bestSeg = i
                bestLat = pLat
                bestLng = pLng
            }
        }
        var rem = FeaturedRoadRouter.distanceMeters(bestLat, bestLng, points[bestSeg + 1].lat, points[bestSeg + 1].lng)
        for (i in (bestSeg + 1) until points.lastIndex) {
            rem += FeaturedRoadRouter.distanceMeters(points[i].lat, points[i].lng, points[i + 1].lat, points[i + 1].lng)
        }
        val segBearing = FeaturedRoadRouter.bearingDegrees(
            points[bestSeg].lat, points[bestSeg].lng,
            points[bestSeg + 1].lat, points[bestSeg + 1].lng,
        )
        return SnappedRouteProgress(bestLat, bestLng, bestDist, rem, segBearing, bestSeg)
    }
}

/**
 * Lightweight 100% offline A* road router built directly from the bundled OSM `roads.geojson`.
 * Tracks street names so active 3D navigation shows clean turn hints and live ETAs per avatar.
 */
class FeaturedRoadRouter private constructor(
    private val nodes: List<RoutePoint>,
    private val adjacency: List<List<Edge>>,
) {
    private data class Edge(val to: Int, val weightMeters: Double, val streetName: String)

    private data class HeapNode(val id: Int, val fScore: Double) : Comparable<HeapNode> {
        override fun compareTo(other: HeapNode): Int = fScore.compareTo(other.fScore)
    }

    fun route(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        destinationName: String,
        usedLiveGps: Boolean,
    ): ActiveRoadRoute {
        val directDist = distanceMeters(startLat, startLng, endLat, endLng)
        if (nodes.isEmpty()) {
            val pts = listOf(RoutePoint(startLat, startLng), RoutePoint(endLat, endLng))
            return buildRoute(pts, directDist, destinationName, endLat, endLng, usedLiveGps, null)
        }

        val startId = findNearestNode(startLat, startLng)
        val endId = findNearestNode(endLat, endLng)
        val pathIds = if (startId >= 0 && endId >= 0) aStar(startId, endId) else emptyList()

        val points = if (pathIds.size >= 2) {
            buildList(pathIds.size + 2) {
                add(RoutePoint(startLat, startLng))
                for (id in pathIds) add(nodes[id])
                add(RoutePoint(endLat, endLng))
            }
        } else {
            listOf(RoutePoint(startLat, startLng), RoutePoint(endLat, endLng))
        }

        var totalMeters = 0.0
        for (i in 1 until points.size) {
            totalMeters += distanceMeters(
                points[i - 1].lat, points[i - 1].lng,
                points[i].lat, points[i].lng,
            )
        }

        val turnHint = computeFirstTurnHint(pathIds)
        return buildRoute(points, totalMeters, destinationName, endLat, endLng, usedLiveGps, turnHint)
    }

    private fun computeFirstTurnHint(pathIds: List<Int>): RouteTurnHint? {
        if (pathIds.size < 2) return null
        val firstEdge = adjacency[pathIds[0]].firstOrNull { it.to == pathIds[1] } ?: return null
        val startStreet = firstEdge.streetName
        var distSoFar = firstEdge.weightMeters
        var prevBearing = bearingDegrees(
            nodes[pathIds[0]].lat, nodes[pathIds[0]].lng,
            nodes[pathIds[1]].lat, nodes[pathIds[1]].lng,
        )

        for (i in 1 until pathIds.size - 1) {
            val a = nodes[pathIds[i]]
            val b = nodes[pathIds[i + 1]]
            val edge = adjacency[pathIds[i]].firstOrNull { it.to == pathIds[i + 1] } ?: break
            val curBearing = bearingDegrees(a.lat, a.lng, b.lat, b.lng)
            val delta = normalizeSignedAngle(curBearing - prevBearing)
            if (distSoFar >= 40.0 && kotlin.math.abs(delta) >= 38.0) {
                val turnWord = when {
                    delta > 110 -> "Make a sharp right"
                    delta > 38 -> "Turn right"
                    delta < -110 -> "Make a sharp left"
                    else -> "Turn left"
                }
                val label = if (edge.streetName.isNotBlank()) "$turnWord onto ${edge.streetName}" else turnWord
                return RouteTurnHint(label, distSoFar, edge.streetName)
            }
            distSoFar += edge.weightMeters
            prevBearing = curBearing
        }
        val headingText = if (startStreet.isNotBlank()) "Head along $startStreet" else "Continue ahead"
        return RouteTurnHint(headingText, distSoFar, startStreet)
    }

    private fun findNearestNode(lat: Double, lng: Double): Int {
        var bestId = -1
        var bestDist = Double.MAX_VALUE
        for (i in nodes.indices) {
            val n = nodes[i]
            val d = distanceMeters(lat, lng, n.lat, n.lng)
            if (d < bestDist) {
                bestDist = d
                bestId = i
            }
        }
        return bestId
    }

    private fun aStar(start: Int, goal: Int): List<Int> {
        if (start == goal) return listOf(start)
        val n = nodes.size
        val gScore = DoubleArray(n) { Double.POSITIVE_INFINITY }
        val cameFrom = IntArray(n) { -1 }
        val closed = BooleanArray(n)
        gScore[start] = 0.0

        val goalPt = nodes[goal]
        val open = PriorityQueue<HeapNode>()
        open.add(HeapNode(start, distanceMeters(nodes[start].lat, nodes[start].lng, goalPt.lat, goalPt.lng)))

        while (open.isNotEmpty()) {
            val cur = open.poll()?.id ?: break
            if (cur == goal) {
                val path = ArrayList<Int>()
                var step = goal
                while (step != -1) {
                    path.add(step)
                    step = cameFrom[step]
                }
                path.reverse()
                return path
            }
            if (closed[cur]) continue
            closed[cur] = true

            for (edge in adjacency[cur]) {
                if (closed[edge.to]) continue
                val tentativeG = gScore[cur] + edge.weightMeters
                if (tentativeG < gScore[edge.to]) {
                    cameFrom[edge.to] = cur
                    gScore[edge.to] = tentativeG
                    val nextPt = nodes[edge.to]
                    val h = distanceMeters(nextPt.lat, nextPt.lng, goalPt.lat, goalPt.lng)
                    open.add(HeapNode(edge.to, tentativeG + h))
                }
            }
        }
        return emptyList()
    }

    private fun buildRoute(
        points: List<RoutePoint>,
        distanceMeters: Double,
        destinationName: String,
        destLat: Double,
        destLng: Double,
        usedLiveGps: Boolean,
        nextTurn: RouteTurnHint?,
    ): ActiveRoadRoute {
        val sb = StringBuilder(points.size * 28 + 128)
        sb.append("{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[")
        points.forEachIndexed { idx, pt ->
            if (idx > 0) sb.append(',')
            sb.append('[').append(pt.lng).append(',').append(pt.lat).append(']')
        }
        sb.append("]}}]}")
        val startBearing = if (points.size >= 2) {
            bearingDegrees(points[0].lat, points[0].lng, points[1].lat, points[1].lng)
        } else {
            0.0
        }
        return ActiveRoadRoute(
            points = points,
            distanceMeters = distanceMeters,
            destinationName = destinationName,
            destLat = destLat,
            destLng = destLng,
            usedLiveGps = usedLiveGps,
            geoJson = sb.toString(),
            startBearingDeg = startBearing,
            nextTurn = nextTurn,
        )
    }

    companion object {
        fun empty(): FeaturedRoadRouter = FeaturedRoadRouter(emptyList(), emptyList())

        /** Fast binary graph loader (< 100 ms vs 6 s JSON DOM parse for 50k+ roads!). */
        fun fromBinaryStream(stream: java.io.InputStream): FeaturedRoadRouter {
            val dis = java.io.DataInputStream(java.io.BufferedInputStream(stream, 64 * 1024))
            val magic = dis.readInt()
            require(magic == 0x544E5247) { "Invalid routing_graph.bin magic" }
            val version = dis.readInt()
            require(version == 1) { "Unsupported routing_graph.bin version: $version" }

            val streetCount = dis.readInt()
            val streets = Array(streetCount) {
                val len = dis.readUnsignedShort()
                val buf = ByteArray(len)
                dis.readFully(buf)
                String(buf, Charsets.UTF_8)
            }

            val nodeCount = dis.readInt()
            val nodes = ArrayList<RoutePoint>(nodeCount)
            for (i in 0 until nodeCount) {
                val lat = dis.readFloat().toDouble()
                val lng = dis.readFloat().toDouble()
                nodes.add(RoutePoint(lat, lng))
            }

            val adj = ArrayList<List<Edge>>(nodeCount)
            for (i in 0 until nodeCount) {
                val deg = dis.readUnsignedShort()
                if (deg == 0) {
                    adj.add(emptyList())
                } else {
                    val list = ArrayList<Edge>(deg)
                    for (j in 0 until deg) {
                        val to = dis.readInt()
                        val w = dis.readFloat().toDouble()
                        val sIdx = dis.readInt()
                        list.add(Edge(to, w, if (sIdx in streets.indices) streets[sIdx] else ""))
                    }
                    adj.add(list)
                }
            }
            return FeaturedRoadRouter(nodes, adj)
        }

        /** Parses compact pre-compiled street_labels.json (`[[tier, lat, lng, name], ...]`). */
        fun parseStreetLabels(rawJson: String): List<RoadSignPoint> {
            val arr = runCatching { Json.parseToJsonElement(rawJson).jsonArray }.getOrNull() ?: return emptyList()
            val out = ArrayList<RoadSignPoint>(arr.size)
            for (el in arr) {
                val row = el.jsonArray
                if (row.size < 4) continue
                val tier = row[0].jsonPrimitive.content.toIntOrNull() ?: 3
                val lat = row[1].jsonPrimitive.doubleOrNull ?: continue
                val lng = row[2].jsonPrimitive.doubleOrNull ?: continue
                val name = row[3].jsonPrimitive.content
                out.add(RoadSignPoint(name = name, tier = tier, lat = lat, lng = lng))
            }
            return out
        }

        fun fromGeoJson(rawGeoJson: String): FeaturedRoadRouter {
            val root = Json.parseToJsonElement(rawGeoJson).jsonObject
            val features = root["features"]?.jsonArray ?: return FeaturedRoadRouter(emptyList(), emptyList())

            val keyToId = HashMap<Long, Int>(8192)
            val nodes = ArrayList<RoutePoint>(8192)
            val adj = ArrayList<MutableList<Edge>>(8192)

            fun nodeKey(lat: Double, lng: Double): Long {
                val rLat = (lat * 100_000.0).roundToInt().toLong()
                val rLng = (lng * 100_000.0).roundToInt().toLong()
                return (rLat shl 32) xor (rLng and 0xFFFF_FFFFL)
            }

            fun getOrAdd(lat: Double, lng: Double): Int {
                val k = nodeKey(lat, lng)
                val existing = keyToId[k]
                if (existing != null) return existing
                val id = nodes.size
                keyToId[k] = id
                nodes.add(RoutePoint(lat, lng))
                adj.add(ArrayList(4))
                return id
            }

            for (el in features) {
                val obj = el.jsonObject
                val props = obj["properties"]?.jsonObject
                val streetName = props?.get("n")?.jsonPrimitive?.content.orEmpty()
                val oneway = props?.get("ow")?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                val geom = obj["geometry"]?.jsonObject ?: continue
                if (geom["type"]?.jsonPrimitive?.content != "LineString") continue
                val coords = geom["coordinates"]?.jsonArray ?: continue
                var prevId = -1
                for (ptEl in coords) {
                    val arr = ptEl.jsonArray
                    val lng = arr.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: continue
                    val lat = arr.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: continue
                    val id = getOrAdd(lat, lng)
                    if (prevId != -1 && prevId != id) {
                        val a = nodes[prevId]
                        val b = nodes[id]
                        val w = distanceMeters(a.lat, a.lng, b.lat, b.lng)
                        if (oneway != -1) adj[prevId].add(Edge(id, w, streetName))
                        if (oneway != 1) adj[id].add(Edge(prevId, w, streetName))
                    }
                    prevId = id
                }
            }

            return FeaturedRoadRouter(nodes, adj)
        }

        fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val sLat = sin(dLat / 2.0)
            val sLng = sin(dLng / 2.0)
            val h = sLat * sLat + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sLng * sLng
            return 2.0 * r * atan2(sqrt(h), sqrt(1.0 - h))
        }

        fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val dLambda = Math.toRadians(lng2 - lng1)
            val y = sin(dLambda) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
            return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        }

        private fun normalizeSignedAngle(diff: Double): Double {
            var d = (diff + 180.0) % 360.0
            if (d < 0) d += 360.0
            return d - 180.0
        }

        fun satelliteTileUrl(lat: Double, lng: Double, zoom: Int = 18): String {
            val n = (1 shl zoom).toDouble()
            val x = floor(((lng + 180.0) / 360.0) * n).toInt().coerceIn(0, (1 shl zoom) - 1)
            val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
            val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n)
                .toInt()
                .coerceIn(0, (1 shl zoom) - 1)
            return "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$y/$x"
        }

        /**
         * Extracts offline street-sign anchor points, real major-intersection 3D traffic light
         * clusters (pole + arm + red/amber/green lenses), and zebra crosswalk stripes directly from
         * bundled `roads.geojson` with zero extra downloads.
         */
        fun extractRoadFurniture(rawGeoJson: String): RoadFurnitureData {
            val root = runCatching { Json.parseToJsonElement(rawGeoJson).jsonObject }.getOrNull()
                ?: return RoadFurnitureData(emptyList(), emptyList(), FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
            val features = root["features"]?.jsonArray
                ?: return RoadFurnitureData(emptyList(), emptyList(), FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)

            val signs = ArrayList<RoadSignPoint>(1024)
            val seenSignCells = HashSet<String>(1024)

            // Junction detection: snapped ~12 m grid -> distinct road names + tiers meeting there
            val nodeRoads = HashMap<Long, MutableSet<String>>(4096)
            val nodeCoords = HashMap<Long, RoutePoint>(4096)
            val nodeTier = HashMap<Long, Int>(4096)
            val nodeHeading = HashMap<Long, Double>(4096)

            fun nodeKey(lat: Double, lng: Double): Long {
                val rLat = (lat * 9_000.0).roundToInt().toLong()
                val rLng = (lng * 9_000.0).roundToInt().toLong()
                return (rLat shl 32) xor (rLng and 0xFFFF_FFFFL)
            }

            // Also collect sidewalk 3D tree spots along primary boulevards (t=1) for lush real-life avenues
            val treeSpots = ArrayList<Triple<Double, Double, Double>>(900)
            val seenTreeCells = HashSet<Long>(1024)

            for (featEl in features) {
                val feat = featEl.jsonObject
                val props = feat["properties"]?.jsonObject ?: continue
                val tier = props["t"]?.jsonPrimitive?.content?.toIntOrNull() ?: 3
                val name = props["n"]?.jsonPrimitive?.content?.trim().orEmpty()
                val coords = feat["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: continue
                if (coords.size < 2) continue

                if (name.isNotEmpty() && name.length <= 42) {
                    val mid = coords[coords.size / 2].jsonArray
                    val lng = mid[0].jsonPrimitive.doubleOrNull
                    val lat = mid[1].jsonPrimitive.doubleOrNull
                    if (lat != null && lng != null) {
                        val cell = "${(lat * 420).roundToInt()}_${(lng * 420).roundToInt()}_$name"
                        if (seenSignCells.add(cell)) {
                            signs.add(RoadSignPoint(name = name, tier = tier, lat = lat, lng = lng))
                        }
                    }
                }

                if (tier <= 2) {
                    val roadId = name.ifEmpty { "t${tier}_${coords.hashCode()}" }
                    for (idx in coords.indices) {
                        val c = coords[idx].jsonArray
                        val lng = c[0].jsonPrimitive.doubleOrNull ?: continue
                        val lat = c[1].jsonPrimitive.doubleOrNull ?: continue
                        val key = nodeKey(lat, lng)
                        nodeRoads.getOrPut(key) { HashSet(4) }.add(roadId)
                        nodeCoords.putIfAbsent(key, RoutePoint(lat, lng))
                        val prevT = nodeTier[key]
                        if (prevT == null || tier < prevT) nodeTier[key] = tier
                        if (key !in nodeHeading && idx + 1 < coords.size) {
                            val n = coords[idx + 1].jsonArray
                            val nLng = n[0].jsonPrimitive.doubleOrNull
                            val nLat = n[1].jsonPrimitive.doubleOrNull
                            if (nLat != null && nLng != null) {
                                val deg = bearingDegrees(lat, lng, nLat, nLng)
                                nodeHeading[key] = deg
                                // Plant alternating sidewalk trees along primary boulevards
                                if (tier == 1 && treeSpots.size < 720) {
                                    val tCell = (((lat * 1_650.0).roundToInt().toLong()) shl 32) xor ((lng * 1_650.0).roundToInt().toLong() and 0xFFFF_FFFFL)
                                    if (seenTreeCells.add(tCell)) {
                                        treeSpots.add(Triple(lat, lng, deg))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pick real intersections (2+ distinct primary/secondary roads), spaced >= 85 m apart
            val placed = ArrayList<RoutePoint>(380)
            val placedHeadings = ArrayList<Double>(380)
            val candidates = nodeRoads.entries
                .asSequence()
                .filter { it.value.size >= 2 }
                .sortedBy { nodeTier[it.key] ?: 2 }
                .take(1_800)

            for (entry in candidates) {
                val pt = nodeCoords[entry.key] ?: continue
                if (placed.any { distanceMeters(pt.lat, pt.lng, it.lat, it.lng) < 85.0 }) continue
                placed.add(pt)
                placedHeadings.add(nodeHeading[entry.key] ?: 0.0)
                if (placed.size >= 380) break
            }

            val lightsSb = StringBuilder(placed.size * 1050 + 64)
            lightsSb.append("{\"type\":\"FeatureCollection\",\"features\":[")
            val crossSb = StringBuilder(placed.size * 520 + 64)
            crossSb.append("{\"type\":\"FeatureCollection\",\"features\":[")
            var firstLight = true
            var firstCross = true

            fun appendBox(
                sb: StringBuilder,
                isFirst: Boolean,
                cx: Double,
                cy: Double,
                halfW: Double,
                halfD: Double,
                rad: Double,
                mh: Double,
                h: Double,
                color: String,
            ): Boolean {
                val cosLat = cos(Math.toRadians(cy)).coerceAtLeast(0.1)
                val cosA = cos(rad)
                val sinA = sin(rad)
                val corners = arrayOf(
                    doubleArrayOf(-halfW, -halfD),
                    doubleArrayOf(halfW, -halfD),
                    doubleArrayOf(halfW, halfD),
                    doubleArrayOf(-halfW, halfD),
                    doubleArrayOf(-halfW, -halfD),
                )
                if (!isFirst) sb.append(',')
                sb.append("{\"type\":\"Feature\",\"properties\":{\"c\":\"").append(color)
                    .append("\",\"mh\":").append(mh)
                    .append(",\"h\":").append(h)
                    .append("},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
                corners.forEachIndexed { i, off ->
                    if (i > 0) sb.append(',')
                    val east = off[0] * cosA - off[1] * sinA
                    val north = off[0] * sinA + off[1] * cosA
                    val lng = cx + east / (111_320.0 * cosLat)
                    val lat = cy + north / 110_540.0
                    sb.append('[').append(String.format(java.util.Locale.US, "%.6f,%.6f", lng, lat)).append(']')
                }
                sb.append("]]}}")
                return false
            }

            placed.forEachIndexed { idx, pt ->
                val deg = placedHeadings[idx]
                val rad = Math.toRadians(deg)
                val cosLat = cos(Math.toRadians(pt.lat)).coerceAtLeast(0.1)
                val perpE = cos(rad)
                val perpN = -sin(rad)
                val fwdE = sin(rad)
                val fwdN = cos(rad)

                // Corner pole stands ~6.8 m from road center on the curb
                val poleLng = pt.lng + (perpE * 6.8) / (111_320.0 * cosLat)
                val poleLat = pt.lat + (perpN * 6.8) / 110_540.0
                val headLng = pt.lng + (perpE * 3.6) / (111_320.0 * cosLat)
                val headLat = pt.lat + (perpN * 3.6) / 110_540.0

                // Pole + gantry arm + dark signal casing
                firstLight = appendBox(lightsSb, firstLight, poleLng, poleLat, 0.38, 0.38, rad, 0.0, 8.6, "#334155")
                firstLight = appendBox(lightsSb, firstLight, (poleLng + headLng) * 0.5, (poleLat + headLat) * 0.5, 2.0, 0.28, rad, 8.0, 8.6, "#475569")
                firstLight = appendBox(lightsSb, firstLight, headLng, headLat, 0.90, 0.68, rad, 5.4, 9.2, "#0F172A")

                // Red / Amber / Green stacked 3D signal lenses + lit top beacon
                val activeColor = when (idx % 3) {
                    0 -> "#EF4444"
                    1 -> "#F59E0B"
                    else -> "#22C55E"
                }
                val lensLng = headLng + (fwdE * 0.18) / (111_320.0 * cosLat)
                val lensLat = headLat + (fwdN * 0.18) / 110_540.0
                firstLight = appendBox(lightsSb, firstLight, lensLng, lensLat, 0.66, 0.66, rad, 8.0, 8.9, if (idx % 3 == 0) "#EF4444" else "#7F1D1D")
                firstLight = appendBox(lightsSb, firstLight, lensLng, lensLat, 0.66, 0.66, rad, 6.8, 7.7, if (idx % 3 == 1) "#F59E0B" else "#78350F")
                firstLight = appendBox(lightsSb, firstLight, lensLng, lensLat, 0.66, 0.66, rad, 5.6, 6.5, if (idx % 3 == 2) "#22C55E" else "#14532D")
                firstLight = appendBox(lightsSb, firstLight, headLng, headLat, 0.95, 0.72, rad, 9.2, 9.7, activeColor)

                // Crisp white zebra crosswalk stripes across the junction approach
                val cwCenterLng = pt.lng + (fwdE * 5.6) / (111_320.0 * cosLat)
                val cwCenterLat = pt.lat + (fwdN * 5.6) / 110_540.0
                for (stripe in -2..2) {
                    val sLng = cwCenterLng + (perpE * stripe * 2.0) / (111_320.0 * cosLat)
                    val sLat = cwCenterLat + (perpN * stripe * 2.0) / 110_540.0
                    firstCross = appendBox(crossSb, firstCross, sLng, sLat, 0.48, 1.75, rad, 0.0, 0.0, "#F8FAFC")
                }
            }

            lightsSb.append("]}")
            crossSb.append("]}")

            // Real OSM signs are loaded separately from road_signs.json (no fake modulo signs!)
            return RoadFurnitureData(
                signs = signs,
                drivingSigns = emptyList(),
                trafficLightsGeoJson = lightsSb.toString(),
                crosswalksGeoJson = crossSb.toString(),
                treesGeoJson = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
            )
        }

        fun parseRealOsmSigns(rawJson: String): List<DrivingSignPoint> {
            val arr = runCatching { Json.parseToJsonElement(rawJson).jsonArray }.getOrNull() ?: return emptyList()
            val out = ArrayList<DrivingSignPoint>(arr.size)
            for (el in arr) {
                val obj = el.jsonObject
                val lat = obj["lat"]?.jsonPrimitive?.doubleOrNull ?: continue
                val lng = obj["lng"]?.jsonPrimitive?.doubleOrNull ?: continue
                val v = obj["v"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                val kind = when (obj["k"]?.jsonPrimitive?.content) {
                    "signal" -> DrivingSignKind.SIGNAL
                    "stop" -> DrivingSignKind.STOP
                    "cross" -> DrivingSignKind.CROSSWALK
                    "police" -> DrivingSignKind.POLICE
                    "speed" -> DrivingSignKind.SPEED
                    else -> continue
                }
                out.add(DrivingSignPoint(kind = kind, lat = lat, lng = lng, value = v))
            }
            return out
        }

        /** Builds lightweight 3D traffic light poles strictly at REAL OSM traffic_signals nodes. */
        fun buildRealTrafficLightsGeoJson(signs: List<DrivingSignPoint>): String {
            val signals = signs.filter { it.kind == DrivingSignKind.SIGNAL }
            if (signals.isEmpty()) return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
            val sb = StringBuilder(signals.size * 520 + 64)
            sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
            var first = true
            fun box(cx: Double, cy: Double, hw: Double, hd: Double, mh: Double, h: Double, c: String) {
                val cosLat = cos(Math.toRadians(cy)).coerceAtLeast(0.1)
                val dlng = hw / (111_320.0 * cosLat)
                val dlat = hd / 110_540.0
                if (!first) sb.append(',')
                first = false
                sb.append("{\"type\":\"Feature\",\"properties\":{\"c\":\"").append(c)
                    .append("\",\"mh\":").append(mh).append(",\"h\":").append(h)
                    .append("},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
                    .append(String.format(java.util.Locale.US, "[%.6f,%.6f],[%.6f,%.6f],[%.6f,%.6f],[%.6f,%.6f],[%.6f,%.6f]",
                        cx - dlng, cy - dlat, cx + dlng, cy - dlat, cx + dlng, cy + dlat, cx - dlng, cy + dlat, cx - dlng, cy - dlat))
                    .append("]]}}")
            }
            signals.take(400).forEach { s ->
                box(s.lng, s.lat, 0.32, 0.32, 0.0, 6.2, "#334155")
                box(s.lng, s.lat, 0.65, 0.65, 4.4, 7.0, "#0F172A")
                box(s.lng, s.lat, 0.70, 0.70, 7.0, 7.5, "#EF4444")
            }
            sb.append("]}")
            return sb.toString()
        }

        /** Crosswalks are shown via crisp real OSM crossing signs — no skewed fake bars. */
        fun buildRealCrosswalksGeoJson(signs: List<DrivingSignPoint>): String =
            FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
    }
}
