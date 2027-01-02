package com.example.travelapp.feature.featuredmap

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.InputStream
import java.util.Locale
import java.util.PriorityQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class RoutePoint(val lat: Double, val lng: Double)

enum class ManeuverType {
    STRAIGHT,
    SLIGHT_LEFT,
    LEFT,
    SHARP_LEFT,
    SLIGHT_RIGHT,
    RIGHT,
    SHARP_RIGHT,
    U_TURN,
    KEEP_LEFT,
    KEEP_RIGHT,
    ROUNDABOUT,
    LANE_SWITCH,
    ARRIVE,
}

data class LaneArrowHint(
    val kind: String,
    val isRecommended: Boolean,
)

data class RouteStep(
    val maneuver: ManeuverType,
    val instruction: String,
    val streetName: String,
    val distanceMeters: Double,
    val startSegIndex: Int,
    val lanes: List<LaneArrowHint> = emptyList(),
    val roundaboutExit: Int = 0,
    val signalCount: Int = 0,
)

data class RouteTurnHint(
    val instruction: String,
    val distanceMeters: Double,
    val streetName: String,
    val maneuver: ManeuverType = ManeuverType.STRAIGHT,
    val lanes: List<LaneArrowHint> = emptyList(),
    val thenHint: RouteTurnHint? = null,
    val roundaboutExit: Int = 0,
    val targetLaneIdx: Int = 0,
    val laneCount: Int = 1,
    val switchAhead: Boolean = false,
)

data class RoutedEdgeMeta(
    val tier: Int,
    val laneCount: Int,
    val isOneWay: Boolean,
    val isDirt: Boolean,
    val isBridge: Boolean,
    val isRoundabout: Boolean,
    val endSignalized: Boolean,
    val maxSpeedKmh: Int,
    val streetName: String,
    val turnLanesRaw: String = "",
    val targetLaneIdx: Int = 0,
    val laneOffsetM: Double = 0.0,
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
    CAMERA,
    CHECKPOINT,
    TOLL,
    BUMP,
    NO_LEFT_TURN,
    NO_RIGHT_TURN,
    NO_U_TURN,
    NO_STRAIGHT,
    ONLY_STRAIGHT,
    ONLY_RIGHT,
    ONLY_LEFT,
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
    val displayLat: Double,
    val displayLng: Double,
    val distanceFromRouteMeters: Double,
    val remainingMeters: Double,
    val remainingSeconds: Double,
    val segmentBearingDeg: Double,
    val nearestSegIndex: Int,
    val tOnSegment: Double,
    val displayBearingDeg: Double = segmentBearingDeg,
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
    val streetNamesPerSegment: List<String> = emptyList(),
    val displayPoints: List<RoutePoint> = points,
    val segmentEdges: List<RoutedEdgeMeta> = emptyList(),
    val etaSeconds: Double = 0.0,
    val steps: List<RouteStep> = emptyList(),
    val signalCount: Int = 0,
    val alternateRoute: ActiveRoadRoute? = null,
    val routedAvatar: TravelAvatar = TravelAvatar.CAR,
    val rawToDisplayIdx: IntArray = IntArray(0),
    val routeId: String = "${destLat}_${destLng}_${distanceMeters.roundToInt()}",
) {
    fun etaMinutes(avatar: TravelAvatar): Int {
        val sec = if (avatar == routedAvatar && etaSeconds > 1.0) {
            etaSeconds
        } else {
            distanceMeters / (avatar.speedMetersPerMin / 60.0)
        }
        return (sec / 60.0).roundToInt().coerceAtLeast(1)
    }

    fun speedLimitKmhAt(segIdx: Int): Int? {
        val ms = segmentEdges.getOrNull(segIdx)?.maxSpeedKmh ?: 0
        return if (ms >= 10) ms else null
    }

    private fun resolveDisplayPosition(segIdx: Int, t: Double): Triple<Int, Double, RoutePoint> {
        val pts = if (displayPoints.size >= 2) displayPoints else points
        if (pts.isEmpty()) return Triple(0, 0.0, RoutePoint(destLat, destLng))
        if (pts.size == 1) return Triple(0, 0.0, pts[0])
        val segCount = (points.size - 1).coerceAtLeast(1)
        val clampedSeg = segIdx.coerceIn(0, segCount - 1)
        val clampedT = t.coerceIn(0.0, 1.0)
        // Exact per-segment mapping avoids index drift when S-curve lane switches insert extra points.
        if (rawToDisplayIdx.size == points.size && pts === displayPoints) {
            val dStart = rawToDisplayIdx[clampedSeg].coerceIn(0, pts.lastIndex - 1)
            val dEnd = rawToDisplayIdx[clampedSeg + 1].coerceIn(dStart + 1, pts.lastIndex)
            if (dEnd - dStart == 1) {
                val a = pts[dStart]
                val b = pts[dEnd]
                return Triple(dStart, clampedT, RoutePoint(a.lat + (b.lat - a.lat) * clampedT, a.lng + (b.lng - a.lng) * clampedT))
            }
            var totalLen = 0.0
            for (i in dStart until dEnd) {
                totalLen += FeaturedRoadRouter.distanceMeters(pts[i].lat, pts[i].lng, pts[i + 1].lat, pts[i + 1].lng)
            }
            val targetLen = totalLen * clampedT
            var acc = 0.0
            for (i in dStart until dEnd) {
                val sLen = FeaturedRoadRouter.distanceMeters(pts[i].lat, pts[i].lng, pts[i + 1].lat, pts[i + 1].lng)
                if (acc + sLen >= targetLen || i == dEnd - 1) {
                    val localT = if (sLen > 1e-4) ((targetLen - acc) / sLen).coerceIn(0.0, 1.0) else 0.0
                    val a = pts[i]
                    val b = pts[i + 1]
                    return Triple(i, localT, RoutePoint(a.lat + (b.lat - a.lat) * localT, a.lng + (b.lng - a.lng) * localT))
                }
                acc += sLen
            }
        }
        val frac = ((clampedSeg + clampedT) / segCount.toDouble()).coerceIn(0.0, 1.0)
        val exact = frac * (pts.size - 1)
        val i0 = exact.toInt().coerceIn(0, pts.lastIndex - 1)
        val localT = (exact - i0).coerceIn(0.0, 1.0)
        val a = pts[i0]
        val b = pts[i0 + 1]
        return Triple(i0, localT, RoutePoint(a.lat + (b.lat - a.lat) * localT, a.lng + (b.lng - a.lng) * localT))
    }

    fun displayPointAt(segIdx: Int, t: Double): RoutePoint = resolveDisplayPosition(segIdx, t).third

    fun displayBearingAt(segIdx: Int, t: Double): Double {
        val pts = if (displayPoints.size >= 2) displayPoints else points
        if (pts.size < 2) return startBearingDeg
        val (i0, _, _) = resolveDisplayPosition(segIdx, t)
        val a = pts[i0.coerceIn(0, pts.lastIndex - 1)]
        val b = pts[(i0 + 1).coerceAtMost(pts.lastIndex)]
        return FeaturedRoadRouter.bearingDegrees(a.lat, a.lng, b.lat, b.lng)
    }

    fun splitProgressGeoJson(segIdx: Int, t: Double): Pair<String, String> {
        val pts = if (displayPoints.size >= 2) displayPoints else points
        if (pts.size < 2) return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION to geoJson
        val (splitIdx, _, mid) = resolveDisplayPosition(segIdx, t)
        val hasTraveled = splitIdx > 0 || FeaturedRoadRouter.distanceMeters(pts[0].lat, pts[0].lng, mid.lat, mid.lng) > 0.5

        val traveled = if (hasTraveled) {
            buildList(splitIdx + 2) {
                for (i in 0..splitIdx) add(pts[i])
                add(mid)
            }
        } else {
            emptyList()
        }
        val remaining = buildList(pts.size - splitIdx + 1) {
            add(mid)
            for (i in (splitIdx + 1) until pts.size) add(pts[i])
        }
        val tJson = if (traveled.size >= 2) FeaturedRoadRouter.lineGeoJson(traveled) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
        val rJson = if (remaining.size >= 2) FeaturedRoadRouter.lineGeoJson(remaining) else FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
        return tJson to rJson
    }

    fun nextTurnChevronGeoJson(segIdx: Int): String {
        val upcomingStep = steps.firstOrNull { it.startSegIndex > segIdx && it.maneuver != ManeuverType.ARRIVE && it.maneuver != ManeuverType.STRAIGHT }
            ?: return FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
        val idx = upcomingStep.startSegIndex.coerceIn(1, points.lastIndex - 1)
        val a = points[(idx - 1).coerceAtLeast(0)]
        val pivot = points[idx]
        val b = points[(idx + 1).coerceAtMost(points.lastIndex)]
        val inBrg = FeaturedRoadRouter.bearingDegrees(a.lat, a.lng, pivot.lat, pivot.lng)
        val outBrg = FeaturedRoadRouter.bearingDegrees(pivot.lat, pivot.lng, b.lat, b.lng)
        val pStart = FeaturedRoadRouter.offsetPoint(pivot, (inBrg + 180.0) % 360.0, 14.0)
        val pEnd = FeaturedRoadRouter.offsetPoint(pivot, outBrg, 16.0)
        val pHeadL = FeaturedRoadRouter.offsetPoint(pEnd, (outBrg + 148.0) % 360.0, 5.5)
        val pHeadR = FeaturedRoadRouter.offsetPoint(pEnd, (outBrg - 148.0 + 360.0) % 360.0, 5.5)
        return "{\"type\":\"FeatureCollection\",\"features\":[" +
            "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[" +
            "[${pStart.lng},${pStart.lat}],[${pivot.lng},${pivot.lat}],[${pEnd.lng},${pEnd.lat}]]}}," +
            "{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[" +
            "[${pHeadL.lng},${pHeadL.lat}],[${pEnd.lng},${pEnd.lat}],[${pHeadR.lng},${pHeadR.lat}]]}}" +
            "]}"
    }

    fun nextTurnFrom(segIdx: Int, curLat: Double, curLng: Double): RouteTurnHint? {
        if (points.size < 2) return null
        val start = segIdx.coerceIn(0, points.lastIndex - 1)
        val curEdge = segmentEdges.getOrNull(start)
        val curDistToNext = FeaturedRoadRouter.distanceMeters(curLat, curLng, points[start + 1].lat, points[start + 1].lng)

        if (steps.isNotEmpty()) {
            val nextIdx = steps.indexOfFirst { it.startSegIndex > start && it.maneuver != ManeuverType.STRAIGHT }
            if (nextIdx >= 0) {
                val st = steps[nextIdx]
                var dist = curDistToNext
                for (i in (start + 1) until st.startSegIndex.coerceAtMost(points.lastIndex)) {
                    dist += FeaturedRoadRouter.distanceMeters(points[i].lat, points[i].lng, points[i + 1].lat, points[i + 1].lng)
                }
                val thenStep = steps.getOrNull(nextIdx + 1)?.takeIf { it.maneuver != ManeuverType.ARRIVE && it.distanceMeters <= 150.0 }
                val thenHint = thenStep?.let {
                    RouteTurnHint(it.instruction, it.distanceMeters, it.streetName, it.maneuver, it.lanes, roundaboutExit = it.roundaboutExit)
                }
                val nextEdge = segmentEdges.getOrNull((st.startSegIndex - 1).coerceIn(0, segmentEdges.lastIndex))
                val targetLane = nextEdge?.targetLaneIdx ?: curEdge?.targetLaneIdx ?: 0
                val laneCount = nextEdge?.laneCount ?: curEdge?.laneCount ?: 1
                val curLane = curEdge?.targetLaneIdx ?: targetLane
                val switchAhead = laneCount >= 2 && (targetLane != curLane || dist <= 180.0)
                return RouteTurnHint(
                    instruction = st.instruction,
                    distanceMeters = dist,
                    streetName = st.streetName,
                    maneuver = st.maneuver,
                    lanes = st.lanes,
                    thenHint = thenHint,
                    roundaboutExit = st.roundaboutExit,
                    targetLaneIdx = targetLane,
                    laneCount = laneCount,
                    switchAhead = switchAhead,
                )
            }
            val rem = remainingDistanceFrom(curLat, curLng)
            return RouteTurnHint("Arrive at $destinationName", rem, curEdge?.streetName.orEmpty(), ManeuverType.ARRIVE)
        }

        var distSoFar = curDistToNext
        var prevBearing = FeaturedRoadRouter.bearingDegrees(points[start].lat, points[start].lng, points[start + 1].lat, points[start + 1].lng)
        val curStreet = streetNamesPerSegment.getOrNull(start).orEmpty()
        for (i in (start + 1) until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            val curBearing = FeaturedRoadRouter.bearingDegrees(a.lat, a.lng, b.lat, b.lng)
            val delta = FeaturedRoadRouter.normalizeSignedAngleDeg(curBearing - prevBearing)
            val street = streetNamesPerSegment.getOrNull(i).orEmpty()
            if (distSoFar >= 25.0 && abs(delta) >= 35.0) {
                val m = FeaturedRoadRouter.classifyManeuver(delta)
                return RouteTurnHint(FeaturedRoadRouter.maneuverInstruction(m, street, 0), distSoFar, street, m)
            }
            distSoFar += FeaturedRoadRouter.distanceMeters(a.lat, a.lng, b.lat, b.lng)
            prevBearing = curBearing
        }
        if (distSoFar <= 30.0) return RouteTurnHint("Arrive at $destinationName", distSoFar, curStreet, ManeuverType.ARRIVE)
        return RouteTurnHint(if (curStreet.isNotBlank()) "Continue on $curStreet" else "Continue ahead", distSoFar, curStreet, ManeuverType.STRAIGHT)
    }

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
            rem += FeaturedRoadRouter.distanceMeters(points[i - 1].lat, points[i - 1].lng, points[i].lat, points[i].lng)
        }
        return rem
    }

    fun snapToRoute(
        lat: Double,
        lng: Double,
        headingDeg: Float? = null,
        lastSegIndex: Int? = null,
        speedMps: Double = 0.0,
    ): SnappedRouteProgress {
        if (points.size < 2) {
            val d = points.firstOrNull()?.let { FeaturedRoadRouter.distanceMeters(lat, lng, it.lat, it.lng) } ?: 0.0
            return SnappedRouteProgress(lat, lng, lat, lng, d, d, 0.0, startBearingDeg, 0, 0.0)
        }
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
        val kx = 111_320.0 * cosLat
        val ky = 110_540.0
        val useHeading = headingDeg != null && speedMps >= 1.2

        fun searchRange(fromIdx: Int, toIdx: Int): SnappedRouteProgress? {
            var bestSeg = -1
            var bestScore = Double.MAX_VALUE
            var bestDist = Double.MAX_VALUE
            var bestLat = points[0].lat
            var bestLng = points[0].lng
            var bestT = 0.0
            for (i in fromIdx.coerceAtLeast(0)..toIdx.coerceAtMost(points.lastIndex - 1)) {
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
                var score = d
                if (useHeading) {
                    val segBrg = FeaturedRoadRouter.bearingDegrees(a.lat, a.lng, b.lat, b.lng)
                    val angDiff = abs(FeaturedRoadRouter.normalizeSignedAngleDeg(segBrg - headingDeg.toDouble()))
                    if (angDiff > 75.0) score += 60.0
                    else if (angDiff > 35.0) score += (angDiff - 35.0) * 0.45
                }
                if (score < bestScore) {
                    bestScore = score
                    bestDist = d
                    bestSeg = i
                    bestLat = pLat
                    bestLng = pLng
                    bestT = t
                }
            }
            if (bestSeg < 0) return null
            var rem = FeaturedRoadRouter.distanceMeters(bestLat, bestLng, points[bestSeg + 1].lat, points[bestSeg + 1].lng)
            for (i in (bestSeg + 1) until points.lastIndex) {
                rem += FeaturedRoadRouter.distanceMeters(points[i].lat, points[i].lng, points[i + 1].lat, points[i + 1].lng)
            }
            val remSec = if (distanceMeters > 1.0 && etaSeconds > 1.0) etaSeconds * (rem / distanceMeters) else 0.0
            val segBearing = FeaturedRoadRouter.bearingDegrees(points[bestSeg].lat, points[bestSeg].lng, points[bestSeg + 1].lat, points[bestSeg + 1].lng)
            val disp = displayPointAt(bestSeg, bestT)
            val dispBrg = displayBearingAt(bestSeg, bestT)
            return SnappedRouteProgress(bestLat, bestLng, disp.lat, disp.lng, bestDist, rem, remSec, segBearing, bestSeg, bestT, dispBrg)
        }

        if (lastSegIndex != null) {
            val local = searchRange(lastSegIndex - 1, lastSegIndex + 16)
            if (local != null && local.distanceFromRouteMeters < 32.0) return local
        }
        return searchRange(0, points.lastIndex - 1)
            ?: SnappedRouteProgress(lat, lng, lat, lng, 0.0, 0.0, 0.0, startBearingDeg, 0, 0.0)
    }
}

internal data class TestEdgeSpec(
    val from: Int,
    val to: Int,
    val streetName: String = "",
    val tier: Int = 1,
    val lanes: Int = 2,
    val isOneWay: Boolean = false,
    val isDirt: Boolean = false,
    val isBridge: Boolean = false,
    val isRoundabout: Boolean = false,
    val endSignalized: Boolean = false,
    val maxSpeedKmh: Int = 0,
    val turnLanesRaw: String = "",
)

internal data class TestRestrictionSpec(
    val fromEdgeIdx: Int,
    val toEdgeIdx: Int,
    val viaEdgeIdx: Int = -1,
)

/**
 * Low-RAM CSR (Compressed Sparse Row) offline smart A* router:
 * ~9-10 MB total heap for 217k nodes & 464k edges (vs ~55 MB with boxed Edge objects!).
 */
class FeaturedRoadRouter private constructor(
    private val nodeLat: FloatArray,
    private val nodeLng: FloatArray,
    private val headOffset: IntArray,   // size = nodeCount + 1
    private val edgeFrom: IntArray,     // size = edgeCount
    private val edgeTo: IntArray,       // size = edgeCount
    private val edgeLenM: FloatArray,   // size = edgeCount
    private val edgeStreetIdx: IntArray,
    private val edgeFlags: ShortArray,
    private val edgeMaxSpeed: ByteArray,
    private val edgeTurnIdx: ByteArray,
    private val streets: Array<String>,
    private val turnLanesTbl: Array<String>,
    private val restrictedPairs: HashSet<Long> = HashSet(),
    private val restrictedChains: HashMap<Long, IntArray> = HashMap(),
) {
    private val nodeCount: Int get() = nodeLat.size
    private val edgeCount: Int get() = edgeTo.size

    private data class EdgeHeapNode(val edgeId: Int, val fScoreSec: Double) : Comparable<EdgeHeapNode> {
        override fun compareTo(other: EdgeHeapNode): Int = fScoreSec.compareTo(other.fScoreSec)
    }

    private fun eTier(eid: Int): Int = edgeFlags[eid].toInt() and 0x3
    private fun eLanes(eid: Int): Int {
        val raw = (edgeFlags[eid].toInt() ushr 2) and 0x3
        return if (raw == 0) (if (eTier(eid) <= 2) 2 else 1) else raw
    }
    private fun eOneWay(eid: Int): Boolean = (edgeFlags[eid].toInt() and (1 shl 4)) != 0
    private fun eDirt(eid: Int): Boolean = (edgeFlags[eid].toInt() and (1 shl 5)) != 0
    private fun eBridge(eid: Int): Boolean = (edgeFlags[eid].toInt() and (1 shl 6)) != 0
    private fun eRoundabout(eid: Int): Boolean = (edgeFlags[eid].toInt() and (1 shl 7)) != 0
    private fun eEndSig(eid: Int): Boolean = (edgeFlags[eid].toInt() and (1 shl 8)) != 0
    private fun eSteps(eid: Int): Boolean = (edgeFlags[eid].toInt() and (1 shl 9)) != 0
    private fun eMaxSpeed(eid: Int): Int = edgeMaxSpeed[eid].toInt() and 0xFF
    private fun eStreet(eid: Int): String {
        val idx = edgeStreetIdx[eid]
        return if (idx in streets.indices) streets[idx] else ""
    }
    private fun eTurnLanes(eid: Int): String {
        val idx = edgeTurnIdx[eid].toInt() and 0xFF
        return if (idx in turnLanesTbl.indices) turnLanesTbl[idx] else ""
    }

    // ~110 m spatial grid for O(1) nearest-road snapping across 217k+ nodes (includes dead-end cul-de-sacs!)
    private val spatialGrid: HashMap<Long, IntArray> by lazy {
        val hasIncident = BooleanArray(nodeCount)
        for (eid in 0 until edgeCount) {
            hasIncident[edgeFrom[eid]] = true
            hasIncident[edgeTo[eid]] = true
        }
        val tmp = HashMap<Long, MutableList<Int>>(nodeCount / 14 + 16)
        for (i in 0 until nodeCount) {
            if (!hasIncident[i]) continue
            val k = gridKey(nodeLat[i].toDouble(), nodeLng[i].toDouble())
            tmp.getOrPut(k) { ArrayList(4) }.add(i)
        }
        val out = HashMap<Long, IntArray>(tmp.size)
        for ((k, v) in tmp) out[k] = v.toIntArray()
        out
    }

    private fun gridKey(lat: Double, lng: Double): Long {
        val rLat = (lat * 1000.0).toInt().toLong()
        val rLng = (lng * 1000.0).toInt().toLong()
        return (rLat shl 32) xor (rLng and 0xFFFF_FFFFL)
    }

    fun route(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        destinationName: String,
        usedLiveGps: Boolean,
        avatar: TravelAvatar = TravelAvatar.CAR,
        startHeadingDeg: Float? = null,
        avoidDirt: Boolean = (avatar == TravelAvatar.CAR),
        computeAlternate: Boolean = false,
    ): ActiveRoadRoute {
        val directDist = distanceMeters(startLat, startLng, endLat, endLng)
        if (nodeCount == 0 || edgeCount == 0) {
            val pts = listOf(RoutePoint(startLat, startLng), RoutePoint(endLat, endLng))
            return ActiveRoadRoute(
                points = pts,
                distanceMeters = directDist,
                destinationName = destinationName,
                destLat = endLat,
                destLng = endLng,
                usedLiveGps = usedLiveGps,
                geoJson = lineGeoJson(pts),
                startBearingDeg = bearingDegrees(startLat, startLng, endLat, endLng),
            )
        }

        val startId = findNearestNode(startLat, startLng, avatar, startHeadingDeg, isDestination = false)
        val endId = findNearestNode(endLat, endLng, avatar, null, isDestination = true)
        val pathEdgeIds = if (startId >= 0 && endId >= 0 && startId != endId) {
            edgeAStar(startId, endId, avatar, avoidDirt, null)
        } else {
            IntArray(0)
        }

        val primary = buildSmartRoute(startLat, startLng, endLat, endLng, destinationName, usedLiveGps, avatar, pathEdgeIds)
        if (!computeAlternate || pathEdgeIds.size < 6) return primary

        val penSet = HashSet<Int>(pathEdgeIds.size)
        val trim = (pathEdgeIds.size / 10).coerceAtLeast(1)
        for (i in trim until (pathEdgeIds.size - trim)) penSet.add(pathEdgeIds[i])
        val altEdgeIds = edgeAStar(startId, endId, avatar, avoidDirt, penSet)
        if (altEdgeIds.size < 4) return primary
        var overlapCount = 0
        for (eid in altEdgeIds) if (eid in penSet) overlapCount++
        if (overlapCount.toDouble() / altEdgeIds.size.toDouble() >= 0.70) return primary

        val altRoute = buildSmartRoute(startLat, startLng, endLat, endLng, destinationName, usedLiveGps, avatar, altEdgeIds)
        return if (altRoute.etaSeconds <= primary.etaSeconds * 1.65) primary.copy(alternateRoute = altRoute) else primary
    }

    /** True when the graph has loaded roads and can perform routing. */
    fun segmentAvailableHint(): Boolean = nodeCount > 0 && edgeCount > 0

    /** Finds the closest connected graph node coordinate within [maxDistMeters], for hybrid city↔highway stitching. */
    fun nearestNodeCoord(lat: Double, lng: Double, maxDistMeters: Double = 5_000.0): RoutePoint? {
        if (nodeCount == 0) return null
        val nid = findNearestNode(lat, lng, TravelAvatar.CAR, null, isDestination = true)
        if (nid < 0) return null
        val nLa = nodeLat[nid].toDouble()
        val nLn = nodeLng[nid].toDouble()
        return if (distanceMeters(lat, lng, nLa, nLn) <= maxDistMeters) RoutePoint(nLa, nLn) else null
    }

    private fun edgeSpeedMps(eid: Int, avatar: TravelAvatar, avoidDirt: Boolean): Double {
        val tier = eTier(eid)
        if (tier == 0 && (avatar == TravelAvatar.CAR || avatar == TravelAvatar.MOTOR)) return -1.0
        val ms = eMaxSpeed(eid)
        val isDirt = eDirt(eid)
        val kmh: Double = when (avatar) {
            TravelAvatar.CAR -> when {
                isDirt -> if (avoidDirt) 5.5 else 12.0
                tier == 1 -> if (ms in 15..110) ms.toDouble() else 48.0
                tier == 2 -> if (ms in 15..80) minOf(ms.toDouble(), 42.0) else 34.0
                else -> 19.0
            }
            TravelAvatar.MOTOR -> when {
                isDirt -> if (avoidDirt) 8.5 else 16.0
                tier == 1 -> if (ms in 15..90) minOf(ms.toDouble(), 46.0) else 44.0
                tier == 2 -> 34.0
                else -> 24.0
            }
            TravelAvatar.BIKE -> when {
                eSteps(eid) -> 3.0
                isDirt -> 10.0
                tier == 0 -> 13.0
                tier == 1 -> 13.5
                tier == 2 -> 17.0
                else -> 15.5
            }
            TravelAvatar.HUMAN -> when {
                eSteps(eid) -> 2.8
                tier == 0 -> 5.0
                tier == 3 -> 4.7
                tier == 2 -> 4.1
                else -> if (eBridge(eid)) 2.2 else 2.8
            }
        }
        return (kmh / 3.6).coerceAtLeast(0.6)
    }

    private fun turnPenaltySec(prevEid: Int, nextEid: Int, avatar: TravelAvatar): Double {
        val mid = edgeTo[prevEid]
        if (mid != edgeFrom[nextEid]) return 0.0
        val u = edgeFrom[prevEid]
        val v = edgeTo[nextEid]
        val bIn = bearingDegrees(nodeLat[u].toDouble(), nodeLng[u].toDouble(), nodeLat[mid].toDouble(), nodeLng[mid].toDouble())
        val bOut = bearingDegrees(nodeLat[mid].toDouble(), nodeLng[mid].toDouble(), nodeLat[v].toDouble(), nodeLng[v].toDouble())
        val delta = normalizeSignedAngle(bOut - bIn)
        val absD = abs(delta)

        var cost = 0.0
        if (eEndSig(prevEid) && !eBridge(nextEid) && !eRoundabout(prevEid)) {
            cost += when (avatar) {
                TravelAvatar.CAR, TravelAvatar.MOTOR -> 14.0
                TravelAvatar.BIKE, TravelAvatar.HUMAN -> 8.0
            }
        }
        if (!eRoundabout(prevEid) && eRoundabout(nextEid) && avatar != TravelAvatar.HUMAN) {
            cost += 4.0
        }
        val crossesDoubleYellow = eTier(prevEid) == 1 && !eOneWay(prevEid) && !eRoundabout(prevEid)
        when {
            absD > 145.0 -> cost += if (crossesDoubleYellow) {
                when (avatar) {
                    TravelAvatar.CAR -> 180.0; TravelAvatar.MOTOR -> 120.0; TravelAvatar.BIKE -> 14.0; TravelAvatar.HUMAN -> 2.0
                }
            } else {
                when (avatar) {
                    TravelAvatar.CAR -> 28.0; TravelAvatar.MOTOR -> 16.0; TravelAvatar.BIKE -> 8.0; TravelAvatar.HUMAN -> 2.0
                }
            }
            delta in -135.0..-35.0 -> {
                cost += when (avatar) {
                    TravelAvatar.CAR -> 10.0; TravelAvatar.MOTOR -> 6.0; TravelAvatar.BIKE -> 4.0; TravelAvatar.HUMAN -> 0.5
                }
                if (crossesDoubleYellow && !eEndSig(prevEid) && eTier(nextEid) >= 3) {
                    cost += when (avatar) {
                        TravelAvatar.CAR -> 25.0; TravelAvatar.MOTOR -> 16.0; else -> 0.0
                    }
                }
            }
            delta in 35.0..135.0 -> cost += when (avatar) {
                TravelAvatar.CAR -> 3.0; TravelAvatar.MOTOR -> 2.0; TravelAvatar.BIKE -> 1.5; TravelAvatar.HUMAN -> 0.5
            }
        }
        return cost
    }

    private fun isTurnForbidden(prevEid: Int, nextEid: Int, cameFrom: IntArray, avatar: TravelAvatar): Boolean {
        if (avatar == TravelAvatar.HUMAN) return false
        val pairKey = (prevEid.toLong() shl 32) xor (nextEid.toLong() and 0xFFFF_FFFFL)
        if (restrictedPairs.isNotEmpty() && pairKey in restrictedPairs) return true
        if (restrictedChains.isNotEmpty()) {
            val forbiddenFrom = restrictedChains[pairKey] ?: return false
            val grandPrev = cameFrom[prevEid]
            if (grandPrev < 0) return false
            for (fe in forbiddenFrom) {
                if (fe == grandPrev) return true
            }
        }
        return false
    }

    // Reusable fast flat-earth meter distance for A* heuristic & inner loop (eliminates sin/cos/atan2 overhead!)
    private fun fastDistM(lat1: Double, lng1: Double, lat2: Double, lng2: Double, kx: Double): Double {
        val dx = (lng2 - lng1) * kx
        val dy = (lat2 - lat1) * 110_540.0
        return sqrt(dx * dx + dy * dy)
    }

    /**
     * Zero-allocation primitive-array A* with binary min-heap + flat-earth heuristic + gentle arterial bias
     * for far trips (> 2.5 km) so cross-city routing stays fast (< 25 ms) with minimal GC churn.
     */
    private fun edgeAStar(
        startNode: Int,
        goalNode: Int,
        avatar: TravelAvatar,
        avoidDirt: Boolean,
        penalizedEdgeIds: Set<Int>?,
    ): IntArray {
        val sLat = nodeLat[startNode].toDouble()
        val sLng = nodeLng[startNode].toDouble()
        val gLat = nodeLat[goalNode].toDouble()
        val gLng = nodeLng[goalNode].toDouble()
        val kx = 111_320.0 * cos(Math.toRadians((sLat + gLat) * 0.5)).coerceAtLeast(0.1)
        val directDistM = fastDistM(sLat, sLng, gLat, gLng, kx)
        val maxSpeedMps = when (avatar) {
            TravelAvatar.CAR -> 90.0 / 3.6
            TravelAvatar.MOTOR -> 50.0 / 3.6
            TravelAvatar.BIKE -> 19.0 / 3.6
            TravelAvatar.HUMAN -> 5.2 / 3.6
        }
        // Slight weighted heuristic + soft residential-alley avoidance strictly in middle of long car/motor trips
        val farTrip = directDistM > 2_500.0 && (avatar == TravelAvatar.CAR || avatar == TravelAvatar.MOTOR)
        val hWeight = if (farTrip) 1.28 else 1.0

        val gScore = FloatArray(edgeCount) { Float.POSITIVE_INFINITY }
        val cameFrom = IntArray(edgeCount) { -1 }
        val closed = BooleanArray(edgeCount)

        // Primitive binary min-heap (avoids PriorityQueue<EdgeHeapNode> boxing completely!)
        var heapCap = 1024
        var heapE = IntArray(heapCap)
        var heapF = FloatArray(heapCap)
        var heapSize = 0
        fun push(eid: Int, f: Float) {
            if (heapSize >= heapCap) {
                heapCap = heapCap shl 1
                heapE = heapE.copyOf(heapCap)
                heapF = heapF.copyOf(heapCap)
            }
            var i = heapSize++
            while (i > 0) {
                val p = (i - 1) ushr 1
                if (heapF[p] <= f) break
                heapE[i] = heapE[p]; heapF[i] = heapF[p]
                i = p
            }
            heapE[i] = eid; heapF[i] = f
        }
        fun popEdge(): Int {
            val top = heapE[0]
            val last = --heapSize
            if (last > 0) {
                val le = heapE[last]; val lf = heapF[last]
                var i = 0
                val half = last ushr 1
                while (i < half) {
                    var c = (i shl 1) + 1
                    val r = c + 1
                    if (r < last && heapF[r] < heapF[c]) c = r
                    if (lf <= heapF[c]) break
                    heapE[i] = heapE[c]; heapF[i] = heapF[c]
                    i = c
                }
                heapE[i] = le; heapF[i] = lf
            }
            return top
        }

        for (eid in headOffset[startNode] until headOffset[startNode + 1]) {
            val spd = edgeSpeedMps(eid, avatar, avoidDirt)
            if (spd <= 0.0) continue
            var g = edgeLenM[eid].toDouble() / spd
            if (penalizedEdgeIds != null && eid in penalizedEdgeIds) g *= 2.8
            gScore[eid] = g.toFloat()
            val to = edgeTo[eid]
            val h = (fastDistM(nodeLat[to].toDouble(), nodeLng[to].toDouble(), gLat, gLng, kx) / maxSpeedMps) * hWeight
            push(eid, (g + h).toFloat())
        }

        var goalEdgeId = -1
        var expansions = 0
        val maxExp = if (farTrip) 260_000 else 180_000
        while (heapSize > 0 && expansions++ < maxExp) {
            val eid = popEdge()
            if (closed[eid]) continue
            closed[eid] = true
            val mid = edgeTo[eid]
            if (mid == goalNode) {
                goalEdgeId = eid
                break
            }
            val curG = gScore[eid].toDouble()
            for (nextId in headOffset[mid] until headOffset[mid + 1]) {
                if (closed[nextId]) continue
                val spd = edgeSpeedMps(nextId, avatar, avoidDirt)
                if (spd <= 0.0) continue
                if (isTurnForbidden(eid, nextId, cameFrom, avatar)) continue
                var stepSec = (edgeLenM[nextId].toDouble() / spd) + turnPenaltySec(eid, nextId, avatar)
                // Gently discourage far trips from crawling through tiny tier-3 alleys far from start/goal
                val to = edgeTo[nextId]
                val toLat = nodeLat[to].toDouble()
                val toLng = nodeLng[to].toDouble()
                val dGoal = fastDistM(toLat, toLng, gLat, gLng, kx)
                if (farTrip && eTier(nextId) >= 3 && dGoal > 850.0 && fastDistM(toLat, toLng, sLat, sLng, kx) > 850.0) {
                    stepSec *= 1.45
                }
                if (penalizedEdgeIds != null && nextId in penalizedEdgeIds) stepSec *= 2.8
                val tentG = (curG + stepSec).toFloat()
                if (tentG < gScore[nextId]) {
                    gScore[nextId] = tentG
                    cameFrom[nextId] = eid
                    val h = (dGoal / maxSpeedMps) * hWeight
                    push(nextId, tentG + h.toFloat())
                }
            }
        }

        if (goalEdgeId < 0) return IntArray(0)
        val tmp = ArrayList<Int>(64)
        var step = goalEdgeId
        while (step >= 0) {
            tmp.add(step)
            step = cameFrom[step]
        }
        val out = IntArray(tmp.size)
        for (i in tmp.indices) out[i] = tmp[tmp.lastIndex - i]
        return out
    }

    private fun findNearestNode(lat: Double, lng: Double, avatar: TravelAvatar, headingDeg: Float?, isDestination: Boolean): Int {
        val baseLat = (lat * 1000.0).toInt()
        val baseLng = (lng * 1000.0).toInt()
        var bestId = -1
        var bestScore = Double.MAX_VALUE

        for (radius in 0..4) {
            for (dLat in -radius..radius) {
                for (dLng in -radius..radius) {
                    if (radius > 0 && abs(dLat) < radius && abs(dLng) < radius) continue
                    val k = ((baseLat + dLat).toLong() shl 32) xor ((baseLng + dLng).toLong() and 0xFFFF_FFFFL)
                    val arr = spatialGrid[k] ?: continue
                    for (id in arr) {
                        val s = headOffset[id]
                        val e = headOffset[id + 1]
                        var usable = isDestination
                        var minAng = 180.0
                        if (!isDestination) {
                            if (e <= s) continue
                            for (eid in s until e) {
                                if (edgeSpeedMps(eid, avatar, false) <= 0.0) continue
                                usable = true
                                if (headingDeg != null) {
                                    val to = edgeTo[eid]
                                    val b = bearingDegrees(nodeLat[id].toDouble(), nodeLng[id].toDouble(), nodeLat[to].toDouble(), nodeLng[to].toDouble())
                                    val ad = abs(normalizeSignedAngle(b - headingDeg.toDouble()))
                                    if (ad < minAng) minAng = ad
                                }
                            }
                        }
                        if (!usable) continue
                        var score = distanceMeters(lat, lng, nodeLat[id].toDouble(), nodeLng[id].toDouble())
                        if (!isDestination && headingDeg != null && minAng > 70.0) score += 22.0
                        if (score < bestScore) {
                            bestScore = score
                            bestId = id
                        }
                    }
                }
            }
            if (bestId >= 0 && bestScore <= 95.0) return bestId
        }

        if (bestId < 0) {
            for (i in 0 until nodeCount) {
                if (!isDestination && headOffset[i + 1] <= headOffset[i]) continue
                val d = distanceMeters(lat, lng, nodeLat[i].toDouble(), nodeLng[i].toDouble())
                if (d < bestScore) {
                    bestScore = d
                    bestId = i
                }
            }
        }
        return bestId
    }

    private fun buildSmartRoute(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        destinationName: String,
        usedLiveGps: Boolean,
        avatar: TravelAvatar,
        pathEdgeIds: IntArray,
    ): ActiveRoadRoute {
        if (pathEdgeIds.isEmpty()) {
            val pts = listOf(RoutePoint(startLat, startLng), RoutePoint(endLat, endLng))
            val d = distanceMeters(startLat, startLng, endLat, endLng)
            return ActiveRoadRoute(
                points = pts,
                distanceMeters = d,
                destinationName = destinationName,
                destLat = endLat,
                destLng = endLng,
                usedLiveGps = usedLiveGps,
                geoJson = lineGeoJson(pts),
                startBearingDeg = bearingDegrees(startLat, startLng, endLat, endLng),
                etaSeconds = d / (avatar.speedMetersPerMin / 60.0),
                nextTurn = RouteTurnHint("Head toward $destinationName", d, "", ManeuverType.STRAIGHT),
            )
        }

        val rawPts = ArrayList<RoutePoint>(pathEdgeIds.size + 1)
        val firstFrom = edgeFrom[pathEdgeIds[0]]
        rawPts.add(RoutePoint(nodeLat[firstFrom].toDouble(), nodeLng[firstFrom].toDouble()))
        for (eid in pathEdgeIds) {
            val to = edgeTo[eid]
            rawPts.add(RoutePoint(nodeLat[to].toDouble(), nodeLng[to].toDouble()))
        }

        var totalDist = 0.0
        var totalSec = 0.0
        var sigCount = 0
        for (i in pathEdgeIds.indices) {
            val eid = pathEdgeIds[i]
            val len = edgeLenM[eid].toDouble()
            totalDist += len
            val spd = edgeSpeedMps(eid, avatar, avatar == TravelAvatar.CAR).coerceAtLeast(0.6)
            totalSec += len / spd
            if (i > 0) totalSec += turnPenaltySec(pathEdgeIds[i - 1], eid, avatar)
            if (eEndSig(eid) && !eBridge(eid)) sigCount++
        }

        val laneChoices = solveLaneSequence(pathEdgeIds, avatar)
        val segMetas = ArrayList<RoutedEdgeMeta>(pathEdgeIds.size)
        val streetNames = ArrayList<String>(pathEdgeIds.size)
        for (i in pathEdgeIds.indices) {
            val eid = pathEdgeIds[i]
            val offsets = laneOffsetsMeters(eTier(eid), eOneWay(eid), eLanes(eid))
            val lIdx = laneChoices[i].coerceIn(0, offsets.lastIndex)
            val sName = eStreet(eid)
            segMetas.add(
                RoutedEdgeMeta(
                    tier = eTier(eid),
                    laneCount = offsets.size,
                    isOneWay = eOneWay(eid),
                    isDirt = eDirt(eid),
                    isBridge = eBridge(eid),
                    isRoundabout = eRoundabout(eid),
                    endSignalized = eEndSig(eid),
                    maxSpeedKmh = eMaxSpeed(eid),
                    streetName = sName,
                    turnLanesRaw = eTurnLanes(eid),
                    targetLaneIdx = lIdx,
                    laneOffsetM = offsets[lIdx],
                ),
            )
            streetNames.add(sName)
        }

        val (dispPts, rawToDisp) = buildLaneOffsetPolyline(rawPts, segMetas)
        val steps = buildRouteSteps(pathEdgeIds, segMetas, destinationName)
        val firstHint = steps.firstOrNull { it.maneuver != ManeuverType.STRAIGHT }?.let { st ->
            val thenStep = steps.getOrNull(steps.indexOf(st) + 1)?.takeIf { it.maneuver != ManeuverType.ARRIVE && it.distanceMeters <= 150.0 }
            val meta = segMetas.getOrNull((st.startSegIndex - 1).coerceIn(0, segMetas.lastIndex))
            RouteTurnHint(
                instruction = st.instruction,
                distanceMeters = st.distanceMeters,
                streetName = st.streetName,
                maneuver = st.maneuver,
                lanes = st.lanes,
                thenHint = thenStep?.let {
                    RouteTurnHint(it.instruction, it.distanceMeters, it.streetName, it.maneuver, it.lanes, roundaboutExit = it.roundaboutExit)
                },
                roundaboutExit = st.roundaboutExit,
                targetLaneIdx = meta?.targetLaneIdx ?: 0,
                laneCount = meta?.laneCount ?: 1,
                switchAhead = (meta?.laneCount ?: 1) >= 2 && st.distanceMeters <= 220.0,
            )
        }

        val startBearing = if (dispPts.size >= 2) bearingDegrees(dispPts[0].lat, dispPts[0].lng, dispPts[1].lat, dispPts[1].lng)
        else if (rawPts.size >= 2) bearingDegrees(rawPts[0].lat, rawPts[0].lng, rawPts[1].lat, rawPts[1].lng) else 0.0
        return ActiveRoadRoute(
            points = rawPts,
            distanceMeters = totalDist,
            destinationName = destinationName,
            destLat = endLat,
            destLng = endLng,
            usedLiveGps = usedLiveGps,
            geoJson = lineGeoJson(dispPts),
            startBearingDeg = startBearing,
            nextTurn = firstHint,
            streetNamesPerSegment = streetNames,
            displayPoints = dispPts,
            segmentEdges = segMetas,
            etaSeconds = totalSec,
            steps = steps,
            signalCount = sigCount,
            routedAvatar = avatar,
            rawToDisplayIdx = rawToDisp,
        )
    }

    private fun solveLaneSequence(pathEdgeIds: IntArray, avatar: TravelAvatar): IntArray {
        val n = pathEdgeIds.size
        val chosen = IntArray(n)
        if (n == 0) return chosen

        val nextTurnDir = IntArray(n)
        val distToTurn = DoubleArray(n) { Double.POSITIVE_INFINITY }
        for (i in (n - 2) downTo 0) {
            val e0 = pathEdgeIds[i]
            val e1 = pathEdgeIds[i + 1]
            val b0 = bearingDegrees(nodeLat[edgeFrom[e0]].toDouble(), nodeLng[edgeFrom[e0]].toDouble(), nodeLat[edgeTo[e0]].toDouble(), nodeLng[edgeTo[e0]].toDouble())
            val b1 = bearingDegrees(nodeLat[edgeFrom[e1]].toDouble(), nodeLng[edgeFrom[e1]].toDouble(), nodeLat[edgeTo[e1]].toDouble(), nodeLng[edgeTo[e1]].toDouble())
            val d = normalizeSignedAngle(b1 - b0)
            when {
                d <= -35.0 -> { nextTurnDir[i] = -1; distToTurn[i] = edgeLenM[e0].toDouble() }
                d >= 35.0 -> { nextTurnDir[i] = 1; distToTurn[i] = edgeLenM[e0].toDouble() }
                else -> { nextTurnDir[i] = nextTurnDir[i + 1]; distToTurn[i] = distToTurn[i + 1] + edgeLenM[e0].toDouble() }
            }
        }

        for (i in 0 until n) {
            val eid = pathEdgeIds[i]
            val laneCount = laneOffsetsMeters(eTier(eid), eOneWay(eid), eLanes(eid)).size
            if (laneCount <= 1) { chosen[i] = 0; continue }
            val dir = nextTurnDir[i]
            val dist = distToTurn[i]
            val tl = eTurnLanes(eid)
            if (tl.isNotBlank() && dir != 0 && dist <= 90.0) {
                val matched = pickTurnLaneIndex(tl, laneCount, dir)
                if (matched != null) { chosen[i] = matched; continue }
            }
            chosen[i] = when {
                dist <= 185.0 && dir < 0 -> 0
                dist <= 185.0 && dir > 0 -> laneCount - 1
                // In Cambodia RHT, motorbikes & bicycles cruise in the rightmost lane and shift left only for left turns.
                avatar == TravelAvatar.MOTOR || avatar == TravelAvatar.BIKE -> laneCount - 1
                eRoundabout(eid) -> if (dist <= 90.0 && dir > 0) laneCount - 1 else 0
                laneCount >= 3 -> 1
                else -> 0
            }
        }
        return chosen
    }

    private fun buildLaneOffsetPolyline(rawPts: List<RoutePoint>, metas: List<RoutedEdgeMeta>): Pair<List<RoutePoint>, IntArray> {
        if (rawPts.size < 2 || metas.isEmpty()) return rawPts to IntArray(rawPts.size) { it }
        val out = ArrayList<RoutePoint>(rawPts.size * 2)
        val rawToDisp = IntArray(rawPts.size)
        var prevOffset = metas[0].laneOffsetM
        for (i in metas.indices) {
            val a = rawPts[i]
            val b = rawPts[i + 1]
            val targetOffset = metas[i].laneOffsetM
            val brg = bearingDegrees(a.lat, a.lng, b.lat, b.lng)
            val rightBrg = (brg + 90.0) % 360.0
            val segLen = distanceMeters(a.lat, a.lng, b.lat, b.lng)
            if (i == 0) {
                rawToDisp[0] = 0
            }
            if (abs(targetOffset - prevOffset) >= 0.35 && segLen >= 6.0) {
                val switchLen = minOf(34.0, segLen)
                val steps = if (switchLen >= 18.0) 6 else 4
                val startS = if (i == 0) 0 else 1
                for (s in startS..steps) {
                    val u = s.toDouble() / steps.toDouble()
                    val smooth = u * u * (3.0 - 2.0 * u)
                    val off = prevOffset + (targetOffset - prevOffset) * smooth
                    out.add(offsetPoint(offsetPoint(a, brg, switchLen * u), rightBrg, off))
                }
                if (segLen > switchLen + 1.0) out.add(offsetPoint(b, rightBrg, targetOffset))
            } else {
                if (i == 0) out.add(offsetPoint(a, rightBrg, targetOffset))
                out.add(offsetPoint(b, rightBrg, targetOffset))
            }
            rawToDisp[i + 1] = out.lastIndex.coerceAtLeast(0)
            prevOffset = targetOffset
        }
        return out to rawToDisp
    }

    private fun buildRouteSteps(pathEdgeIds: IntArray, metas: List<RoutedEdgeMeta>, destinationName: String): List<RouteStep> {
        val steps = ArrayList<RouteStep>()
        var i = 1
        var distAccum = edgeLenM[pathEdgeIds[0]].toDouble()
        var sigAccum = if (eEndSig(pathEdgeIds[0]) && !eBridge(pathEdgeIds[0])) 1 else 0

        while (i < pathEdgeIds.size) {
            val prev = pathEdgeIds[i - 1]
            val cur = pathEdgeIds[i]
            if (!eRoundabout(prev) && eRoundabout(cur)) {
                var j = i
                var exits = 1
                var rbEndStreet = ""
                while (j < pathEdgeIds.size && eRoundabout(pathEdgeIds[j])) {
                    val rbE = pathEdgeIds[j]
                    val mid = edgeTo[rbE]
                    val back = edgeFrom[rbE]
                    var outNonRb = 0
                    for (oe in headOffset[mid] until headOffset[mid + 1]) {
                        if (!eRoundabout(oe) && eTier(oe) >= 1 && edgeTo[oe] != back) outNonRb++
                    }
                    if (j + 1 < pathEdgeIds.size && !eRoundabout(pathEdgeIds[j + 1])) {
                        rbEndStreet = eStreet(pathEdgeIds[j + 1])
                        break
                    }
                    if (outNonRb > 0) exits++
                    j++
                }
                val laneHints = buildLaneStrip(metas[i - 1].laneCount, metas[i - 1].targetLaneIdx, ManeuverType.ROUNDABOUT, eTurnLanes(prev))
                steps.add(RouteStep(ManeuverType.ROUNDABOUT, maneuverInstruction(ManeuverType.ROUNDABOUT, rbEndStreet, exits), rbEndStreet, distAccum, i, laneHints, exits.coerceIn(1, 6), sigAccum))
                distAccum = 0.0; sigAccum = 0; i = (j + 1).coerceAtLeast(i + 1)
                continue
            }

            val b0 = bearingDegrees(nodeLat[edgeFrom[prev]].toDouble(), nodeLng[edgeFrom[prev]].toDouble(), nodeLat[edgeTo[prev]].toDouble(), nodeLng[edgeTo[prev]].toDouble())
            val b1 = bearingDegrees(nodeLat[edgeFrom[cur]].toDouble(), nodeLng[edgeFrom[cur]].toDouble(), nodeLat[edgeTo[cur]].toDouble(), nodeLng[edgeTo[cur]].toDouble())
            val delta = normalizeSignedAngle(b1 - b0)
            val prevSt = eStreet(prev)
            val curSt = eStreet(cur)
            var outChoices = 0
            val pMid = edgeTo[prev]
            val pBack = edgeFrom[prev]
            for (oe in headOffset[pMid] until headOffset[pMid + 1]) {
                if (eTier(oe) >= 1 && edgeTo[oe] != pBack) outChoices++
            }
            val isSignificantTurn = abs(delta) >= 32.0 && distAccum >= 18.0 && !eRoundabout(cur)
            val isForkSwitch = abs(delta) >= 20.0 && prevSt != curSt && curSt.isNotBlank() && outChoices >= 2 && distAccum >= 25.0

            if (isSignificantTurn || isForkSwitch) {
                val m = if (isForkSwitch && abs(delta) < 32.0) (if (delta < 0) ManeuverType.KEEP_LEFT else ManeuverType.KEEP_RIGHT) else classifyManeuver(delta)
                val laneHints = buildLaneStrip(metas[i - 1].laneCount, metas[i - 1].targetLaneIdx, m, eTurnLanes(prev))
                steps.add(RouteStep(m, maneuverInstruction(m, curSt, 0), curSt, distAccum, i, laneHints, signalCount = sigAccum))
                distAccum = 0.0; sigAccum = 0
            }
            distAccum += edgeLenM[cur].toDouble()
            if (eEndSig(cur) && !eBridge(cur)) sigAccum++
            i++
        }
        steps.add(RouteStep(ManeuverType.ARRIVE, "Arrive at $destinationName", eStreet(pathEdgeIds.last()), distAccum, pathEdgeIds.size, signalCount = sigAccum))
        return steps
    }

    private fun buildLaneStrip(laneCount: Int, targetLaneIdx: Int, maneuver: ManeuverType, rawTurnLanes: String): List<LaneArrowHint> {
        if (laneCount <= 1) return emptyList()
        val parsed = if (rawTurnLanes.isNotBlank()) rawTurnLanes.split('|').map { normalizeTurnToken(it) } else emptyList()
        return (0 until laneCount).map { idx ->
            val kind = if (parsed.size == laneCount) parsed[idx] else when {
                laneCount == 2 && idx == 0 -> if (maneuver in LEFT_MANEUVERS) "l" else "sl"
                laneCount == 2 && idx == 1 -> if (maneuver in RIGHT_MANEUVERS) "r" else "sr"
                idx == 0 -> "l"; idx == laneCount - 1 -> "r"; else -> "s"
            }
            LaneArrowHint(kind = kind, isRecommended = idx == targetLaneIdx)
        }
    }

    private fun normalizeTurnToken(tok: String): String {
        val parts = tok.split(';').map { it.trim().lowercase(Locale.US) }.toSet()
        val hasL = parts.any { it.contains("left") }
        val hasR = parts.any { it.contains("right") }
        val hasS = parts.any { it == "through" || it == "none" || it.isEmpty() } || (!hasL && !hasR)
        return when {
            hasL && hasS && !hasR -> "sl"; hasR && hasS && !hasL -> "sr"; hasL && hasR && !hasS -> "lr"
            hasL && !hasS && !hasR -> "l"; hasR && !hasS && !hasL -> "r"; else -> "s"
        }
    }

    private fun pickTurnLaneIndex(raw: String, laneCount: Int, dir: Int): Int? {
        val tokens = raw.split('|').map { normalizeTurnToken(it) }
        if (tokens.isEmpty()) return null
        val wantChar = if (dir < 0) 'l' else 'r'
        val mapped = if (tokens.size == laneCount) tokens else (0 until laneCount).map { i -> tokens[(i * tokens.size / laneCount).coerceIn(0, tokens.lastIndex)] }
        val hits = mapped.indices.filter { wantChar in mapped[it] }
        return if (hits.isEmpty()) null else if (dir < 0) hits.first() else hits.last()
    }

    companion object {
        private val LEFT_MANEUVERS = setOf(ManeuverType.LEFT, ManeuverType.SLIGHT_LEFT, ManeuverType.SHARP_LEFT, ManeuverType.KEEP_LEFT, ManeuverType.U_TURN)
        private val RIGHT_MANEUVERS = setOf(ManeuverType.RIGHT, ManeuverType.SLIGHT_RIGHT, ManeuverType.SHARP_RIGHT, ManeuverType.KEEP_RIGHT)

        fun empty(): FeaturedRoadRouter = FeaturedRoadRouter(
            FloatArray(0), FloatArray(0), IntArray(1), IntArray(0), IntArray(0), FloatArray(0),
            IntArray(0), ShortArray(0), ByteArray(0), ByteArray(0), emptyArray(), emptyArray(),
        )

        /**
         * Stitches 2 or 3 consecutive [ActiveRoadRoute] legs (e.g. origin city → national highway → dest city)
         * into one seamless turn-by-turn route preserving offsets, steps, lane metadata, and ETA.
         */
        fun stitchRoutes(
            legs: List<ActiveRoadRoute>,
            destinationName: String,
            destLat: Double,
            destLng: Double,
            usedLiveGps: Boolean,
            avatar: TravelAvatar,
        ): ActiveRoadRoute {
            val nonEmpty = legs.filter { it.points.size >= 2 }
            if (nonEmpty.isEmpty()) {
                return ActiveRoadRoute(emptyList(), 0.0, destinationName, destLat, destLng, usedLiveGps, lineGeoJson(emptyList()), 0.0, routedAvatar = avatar)
            }
            if (nonEmpty.size == 1) {
                return nonEmpty[0].copy(
                    destinationName = destinationName,
                    destLat = destLat,
                    destLng = destLng,
                    usedLiveGps = usedLiveGps,
                )
            }

            val rawPts = ArrayList<RoutePoint>()
            val dispPts = ArrayList<RoutePoint>()
            val segMetas = ArrayList<RoutedEdgeMeta>()
            val streetNames = ArrayList<String>()
            val steps = ArrayList<RouteStep>()
            val rawToDisp = ArrayList<Int>()
            var totalDist = 0.0
            var totalSec = 0.0
            var totalSignals = 0

            nonEmpty.forEachIndexed { legIdx, leg ->
                val rawSegOffset = if (rawPts.isEmpty()) 0 else rawPts.size - 1
                val dispStartOffset = dispPts.size
                val isLastLeg = legIdx == nonEmpty.lastIndex

                if (rawPts.isEmpty()) {
                    rawPts.addAll(leg.points)
                } else {
                    for (i in 1 until leg.points.size) rawPts.add(leg.points[i])
                }

                val legDisp = leg.displayPoints.ifEmpty { leg.points }
                val legDispSkip = if (dispPts.isNotEmpty() && distanceMeters(dispPts.last().lat, dispPts.last().lng, legDisp.first().lat, legDisp.first().lng) < 2.0) 1 else 0
                val dispAdj = if (dispPts.isEmpty()) 0 else dispStartOffset - legDispSkip
                for (i in legDispSkip until legDisp.size) dispPts.add(legDisp[i])

                val legMap = if (leg.rawToDisplayIdx.size == leg.points.size) leg.rawToDisplayIdx else null
                val mapStart = if (rawToDisp.isEmpty()) 0 else 1
                for (i in mapStart until leg.points.size) {
                    val localDispIdx = legMap?.get(i) ?: i.coerceAtMost(legDisp.lastIndex)
                    rawToDisp.add((dispAdj + localDispIdx).coerceIn(0, (dispPts.size - 1).coerceAtLeast(0)))
                }

                segMetas.addAll(leg.segmentEdges)
                streetNames.addAll(leg.streetNamesPerSegment)
                totalDist += leg.distanceMeters
                totalSec += leg.etaSeconds
                totalSignals += leg.signalCount

                for (st in leg.steps) {
                    if (!isLastLeg && st.maneuver == ManeuverType.ARRIVE) continue
                    steps.add(st.copy(startSegIndex = st.startSegIndex + rawSegOffset))
                }
            }

            val startBearing = if (dispPts.size >= 2) {
                bearingDegrees(dispPts[0].lat, dispPts[0].lng, dispPts[1].lat, dispPts[1].lng)
            } else {
                bearingDegrees(rawPts[0].lat, rawPts[0].lng, rawPts[1].lat, rawPts[1].lng)
            }
            val firstHint = steps.firstOrNull { it.maneuver != ManeuverType.STRAIGHT }?.let { st ->
                val thenStep = steps.getOrNull(steps.indexOf(st) + 1)?.takeIf { it.maneuver != ManeuverType.ARRIVE && it.distanceMeters <= 150.0 }
                RouteTurnHint(
                    instruction = st.instruction,
                    distanceMeters = st.distanceMeters,
                    streetName = st.streetName,
                    maneuver = st.maneuver,
                    lanes = st.lanes,
                    thenHint = thenStep?.let {
                        RouteTurnHint(it.instruction, it.distanceMeters, it.streetName, it.maneuver, it.lanes, roundaboutExit = it.roundaboutExit)
                    },
                    roundaboutExit = st.roundaboutExit,
                )
            }

            return ActiveRoadRoute(
                points = rawPts,
                distanceMeters = totalDist,
                destinationName = destinationName,
                destLat = destLat,
                destLng = destLng,
                usedLiveGps = usedLiveGps,
                geoJson = lineGeoJson(dispPts),
                startBearingDeg = startBearing,
                nextTurn = firstHint,
                streetNamesPerSegment = streetNames,
                displayPoints = dispPts,
                segmentEdges = segMetas,
                etaSeconds = totalSec,
                steps = steps,
                signalCount = totalSignals,
                routedAvatar = avatar,
                rawToDisplayIdx = rawToDisp.toIntArray(),
                routeId = "hybrid_${destLat}_${destLng}_${totalDist.roundToInt()}",
            )
        }

        fun laneOffsetsMeters(tier: Int, isOneWay: Boolean, laneCount: Int): List<Double> = when {
            tier == 0 -> listOf(0.0)
            tier == 1 && !isOneWay -> listOf(1.90, 4.80)
            tier == 1 && isOneWay && laneCount >= 3 -> listOf(-3.94, 0.0, 3.94)
            tier == 1 && isOneWay && laneCount <= 1 -> listOf(0.0)
            tier == 1 && isOneWay -> listOf(-2.05, 2.05)
            tier == 2 && !isOneWay -> listOf(2.05)
            tier == 2 && isOneWay && laneCount >= 2 -> listOf(-2.00, 2.00)
            else -> listOf(0.0)
        }

        internal fun classifyManeuver(deltaDeg: Double): ManeuverType = when {
            abs(deltaDeg) > 145.0 -> ManeuverType.U_TURN
            deltaDeg > 110.0 -> ManeuverType.SHARP_RIGHT
            deltaDeg > 42.0 -> ManeuverType.RIGHT
            deltaDeg > 20.0 -> ManeuverType.SLIGHT_RIGHT
            deltaDeg < -110.0 -> ManeuverType.SHARP_LEFT
            deltaDeg < -42.0 -> ManeuverType.LEFT
            deltaDeg < -20.0 -> ManeuverType.SLIGHT_LEFT
            else -> ManeuverType.STRAIGHT
        }

        internal fun maneuverInstruction(type: ManeuverType, street: String, roundaboutExit: Int): String {
            val onto = if (street.isNotBlank()) " onto $street" else ""
            return when (type) {
                ManeuverType.STRAIGHT -> if (street.isNotBlank()) "Continue on $street" else "Continue ahead"
                ManeuverType.SLIGHT_LEFT -> "Bear left$onto"
                ManeuverType.LEFT -> "Turn left$onto"
                ManeuverType.SHARP_LEFT -> "Sharp left$onto"
                ManeuverType.SLIGHT_RIGHT -> "Bear right$onto"
                ManeuverType.RIGHT -> "Turn right$onto"
                ManeuverType.SHARP_RIGHT -> "Sharp right$onto"
                ManeuverType.U_TURN -> "Make a U-turn"
                ManeuverType.KEEP_LEFT -> "Keep left$onto"
                ManeuverType.KEEP_RIGHT -> "Keep right$onto"
                ManeuverType.ROUNDABOUT -> "Take the ${when (roundaboutExit) { 1 -> "1st"; 2 -> "2nd"; 3 -> "3rd"; else -> "${roundaboutExit}th" }} exit$onto"
                ManeuverType.LANE_SWITCH -> "Switch lane$onto"
                ManeuverType.ARRIVE -> "Arrive at destination"
            }
        }

        fun lineGeoJson(points: List<RoutePoint>): String {
            val sb = StringBuilder(points.size * 28 + 128)
            sb.append("{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[")
            points.forEachIndexed { idx, pt ->
                if (idx > 0) sb.append(',')
                sb.append('[').append(pt.lng).append(',').append(pt.lat).append(']')
            }
            sb.append("]}}]}")
            return sb.toString()
        }

        fun offsetPoint(origin: RoutePoint, bearingDeg: Double, distMeters: Double): RoutePoint {
            val rad = Math.toRadians(bearingDeg)
            val cosLat = cos(Math.toRadians(origin.lat)).coerceAtLeast(0.1)
            return RoutePoint(
                lat = origin.lat + (distMeters * cos(rad)) / 110_540.0,
                lng = origin.lng + (distMeters * sin(rad)) / (111_320.0 * cosLat),
            )
        }

        private fun packFlags(tier: Int, lanes: Int, isOneWay: Boolean, isDirt: Boolean, isBridge: Boolean, isRoundabout: Boolean, endSig: Boolean, isSteps: Boolean = false): Short {
            var f = tier and 0x3
            f = f or ((lanes.coerceIn(0, 3)) shl 2)
            if (isOneWay) f = f or (1 shl 4)
            if (isDirt) f = f or (1 shl 5)
            if (isBridge) f = f or (1 shl 6)
            if (isRoundabout) f = f or (1 shl 7)
            if (endSig) f = f or (1 shl 8)
            if (isSteps) f = f or (1 shl 9)
            return f.toShort()
        }

        internal fun fromTestEdges(
            nodes: List<RoutePoint>,
            edgeSpecs: List<TestEdgeSpec>,
            restrictions: List<TestRestrictionSpec> = emptyList(),
        ): FeaturedRoadRouter {
            val n = nodes.size
            val nLat = FloatArray(n) { nodes[it].lat.toFloat() }
            val nLng = FloatArray(n) { nodes[it].lng.toFloat() }
            val grouped = Array(n) { ArrayList<Pair<Int, TestEdgeSpec>>() }
            val streets = ArrayList<String>().apply { add("") }
            val streetMap = HashMap<String, Int>().apply { put("", 0) }
            val tls = ArrayList<String>().apply { add("") }
            val tlMap = HashMap<String, Int>().apply { put("", 0) }
            edgeSpecs.forEachIndexed { specIdx, s -> grouped[s.from].add(specIdx to s) }
            val m = edgeSpecs.size
            val head = IntArray(n + 1)
            val eFrom = IntArray(m)
            val eTo = IntArray(m)
            val eLen = FloatArray(m)
            val eSt = IntArray(m)
            val eFl = ShortArray(m)
            val eMs = ByteArray(m)
            val eTl = ByteArray(m)
            val specToCsrEid = IntArray(m)
            var idx = 0
            for (u in 0 until n) {
                head[u] = idx
                for ((specIdx, s) in grouped[u]) {
                    val si = streetMap.getOrPut(s.streetName) { streets.add(s.streetName); streets.lastIndex }
                    val ti = tlMap.getOrPut(s.turnLanesRaw) { tls.add(s.turnLanesRaw); tls.lastIndex }
                    specToCsrEid[specIdx] = idx
                    eFrom[idx] = u
                    eTo[idx] = s.to
                    eLen[idx] = distanceMeters(nodes[u].lat, nodes[u].lng, nodes[s.to].lat, nodes[s.to].lng).toFloat()
                    eSt[idx] = si
                    eFl[idx] = packFlags(s.tier, s.lanes, s.isOneWay, s.isDirt, s.isBridge, s.isRoundabout, s.endSignalized)
                    eMs[idx] = s.maxSpeedKmh.toByte()
                    eTl[idx] = ti.toByte()
                    idx++
                }
            }
            head[n] = idx
            val pairs = HashSet<Long>()
            val chainsTmp = HashMap<Long, MutableList<Int>>()
            for (r in restrictions) {
                val fe = specToCsrEid[r.fromEdgeIdx]
                val te = specToCsrEid[r.toEdgeIdx]
                if (r.viaEdgeIdx < 0) {
                    pairs.add((fe.toLong() shl 32) xor (te.toLong() and 0xFFFF_FFFFL))
                } else {
                    val ve = specToCsrEid[r.viaEdgeIdx]
                    val k = (ve.toLong() shl 32) xor (te.toLong() and 0xFFFF_FFFFL)
                    chainsTmp.getOrPut(k) { ArrayList(1) }.add(fe)
                }
            }
            val chains = HashMap<Long, IntArray>(chainsTmp.size)
            for ((k, v) in chainsTmp) chains[k] = v.toIntArray()
            return FeaturedRoadRouter(nLat, nLng, head, eFrom, eTo, eLen, eSt, eFl, eMs, eTl, streets.toTypedArray(), tls.toTypedArray(), pairs, chains)
        }

        /** Single-pass low-RAM binary loader directly into primitive CSR arrays (zero Edge object boxing!). */
        fun fromBinaryStream(stream: InputStream): FeaturedRoadRouter {
            val dis = DataInputStream(BufferedInputStream(stream, 64 * 1024))
            val magic = dis.readInt()
            require(magic == 0x544E5247) { "Invalid routing_graph.bin magic" }
            val version = dis.readInt()
            require(version == 1 || version == 2 || version == 3) { "Unsupported routing_graph.bin version: $version" }

            val streetCount = dis.readInt()
            val streets = Array(streetCount) {
                val len = dis.readUnsignedShort()
                val buf = ByteArray(len)
                dis.readFully(buf)
                String(buf, Charsets.UTF_8)
            }
            val turnLanesTbl = if (version >= 2) {
                val tlCount = dis.readUnsignedShort()
                Array(tlCount) {
                    val len = dis.readUnsignedByte()
                    val buf = ByteArray(len)
                    dis.readFully(buf)
                    String(buf, Charsets.UTF_8)
                }
            } else emptyArray()

            val nodeCount = dis.readInt()
            val nLat = FloatArray(nodeCount)
            val nLng = FloatArray(nodeCount)
            for (i in 0 until nodeCount) {
                nLat[i] = dis.readFloat()
                nLng[i] = dis.readFloat()
            }

            // Dynamic primitive arrays growing geometrically (zero boxing!)
            var cap = maxOf(nodeCount * 2 + 16, 1024)
            var eFrom = IntArray(cap)
            var eTo = IntArray(cap)
            var eLen = FloatArray(cap)
            var eSt = IntArray(cap)
            var eFl = ShortArray(cap)
            var eMs = ByteArray(cap)
            var eTl = ByteArray(cap)
            val head = IntArray(nodeCount + 1)
            var size = 0

            fun ensureCap(need: Int) {
                if (need <= cap) return
                var newCap = cap
                while (newCap < need) newCap = newCap + (newCap ushr 1)
                eFrom = eFrom.copyOf(newCap)
                eTo = eTo.copyOf(newCap)
                eLen = eLen.copyOf(newCap)
                eSt = eSt.copyOf(newCap)
                eFl = eFl.copyOf(newCap)
                eMs = eMs.copyOf(newCap)
                eTl = eTl.copyOf(newCap)
                cap = newCap
            }

            for (u in 0 until nodeCount) {
                head[u] = size
                val deg = dis.readUnsignedShort()
                if (deg > 0) {
                    ensureCap(size + deg)
                    for (j in 0 until deg) {
                        eFrom[size] = u
                        eTo[size] = dis.readInt()
                        eLen[size] = dis.readFloat()
                        eSt[size] = dis.readInt()
                        if (version >= 2) {
                            eFl[size] = dis.readUnsignedShort().toShort()
                            eMs[size] = dis.readUnsignedByte().toByte()
                            eTl[size] = dis.readUnsignedByte().toByte()
                        } else {
                            eFl[size] = packFlags(2, 2, false, false, false, false, false)
                        }
                        size++
                    }
                }
            }
            head[nodeCount] = size
            val restrictedPairs = HashSet<Long>()
            val restrictedChains = HashMap<Long, IntArray>()
            if (version >= 3) {
                val pairCount = dis.readInt()
                for (i in 0 until pairCount) {
                    val fe = dis.readInt()
                    val te = dis.readInt()
                    restrictedPairs.add((fe.toLong() shl 32) xor (te.toLong() and 0xFFFF_FFFFL))
                }
                val chainCount = dis.readInt()
                val tmpChains = HashMap<Long, MutableList<Int>>(chainCount)
                for (i in 0 until chainCount) {
                    val fe = dis.readInt()
                    val ve = dis.readInt()
                    val te = dis.readInt()
                    val k = (ve.toLong() shl 32) xor (te.toLong() and 0xFFFF_FFFFL)
                    tmpChains.getOrPut(k) { ArrayList(1) }.add(fe)
                }
                for ((k, v) in tmpChains) restrictedChains[k] = v.toIntArray()
            }
            return FeaturedRoadRouter(
                nLat, nLng, head,
                eFrom.copyOf(size), eTo.copyOf(size), eLen.copyOf(size),
                eSt.copyOf(size), eFl.copyOf(size), eMs.copyOf(size), eTl.copyOf(size),
                streets, turnLanesTbl, restrictedPairs, restrictedChains,
            )
        }

        fun parseStreetLabels(rawJson: String): List<RoadSignPoint> {
            val arr = runCatching { Json.parseToJsonElement(rawJson).jsonArray }.getOrNull() ?: return emptyList()
            val out = ArrayList<RoadSignPoint>(arr.size)
            for (el in arr) {
                val row = el.jsonArray
                if (row.size < 4) continue
                val tier = row[0].jsonPrimitive.content.toIntOrNull() ?: 3
                val lat = row[1].jsonPrimitive.doubleOrNull ?: continue
                val lng = row[2].jsonPrimitive.doubleOrNull ?: continue
                out.add(RoadSignPoint(name = row[3].jsonPrimitive.content, tier = tier, lat = lat, lng = lng))
            }
            return out
        }

        fun fromGeoJson(rawGeoJson: String): FeaturedRoadRouter {
            val root = Json.parseToJsonElement(rawGeoJson).jsonObject
            val features = root["features"]?.jsonArray ?: return empty()
            val keyToId = HashMap<Long, Int>(8192)
            val nodes = ArrayList<RoutePoint>(8192)
            val specs = ArrayList<TestEdgeSpec>(16384)
            fun getOrAdd(lat: Double, lng: Double): Int {
                val k = ((lat * 100_000.0).roundToInt().toLong() shl 32) xor ((lng * 100_000.0).roundToInt().toLong() and 0xFFFF_FFFFL)
                keyToId[k]?.let { return it }
                val id = nodes.size; keyToId[k] = id; nodes.add(RoutePoint(lat, lng)); return id
            }
            for (el in features) {
                val obj = el.jsonObject
                val props = obj["properties"]?.jsonObject
                val street = props?.get("n")?.jsonPrimitive?.content.orEmpty()
                val ow = props?.get("ow")?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                val tier = props?.get("t")?.jsonPrimitive?.content?.toIntOrNull() ?: 3
                val lanes = props?.get("ln")?.jsonPrimitive?.content?.toIntOrNull() ?: (if (tier <= 2) 2 else 1)
                val geom = obj["geometry"]?.jsonObject ?: continue
                if (geom["type"]?.jsonPrimitive?.content != "LineString") continue
                val coords = geom["coordinates"]?.jsonArray ?: continue
                var prev = -1
                for (ptEl in coords) {
                    val arr = ptEl.jsonArray
                    val lng = arr.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: continue
                    val lat = arr.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: continue
                    val id = getOrAdd(lat, lng)
                    if (prev != -1 && prev != id) {
                        if (ow != -1) specs.add(TestEdgeSpec(prev, id, street, tier, lanes, ow != 0))
                        if (ow != 1) specs.add(TestEdgeSpec(id, prev, street, tier, lanes, ow != 0))
                    }
                    prev = id
                }
            }
            return fromTestEdges(nodes, specs)
        }

        fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLng = Math.toRadians(lng2 - lng1)
            val sLat = sin(dLat / 2.0)
            val sLng = sin(dLng / 2.0)
            val h = sLat * sLat + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sLng * sLng
            return 2.0 * r * atan2(sqrt(h), sqrt((1.0 - h).coerceAtLeast(0.0)))
        }

        fun bearingDegrees(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val dLambda = Math.toRadians(lng2 - lng1)
            return (Math.toDegrees(atan2(sin(dLambda) * cos(phi2), cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda))) + 360.0) % 360.0
        }

        internal fun normalizeSignedAngleDeg(diff: Double): Double = normalizeSignedAngle(diff)

        private fun normalizeSignedAngle(diff: Double): Double {
            var d = (diff + 180.0) % 360.0
            if (d < 0) d += 360.0
            return d - 180.0
        }

        fun satelliteTileUrl(lat: Double, lng: Double, zoom: Int = 18): String {
            val n = (1 shl zoom).toDouble()
            val x = floor(((lng + 180.0) / 360.0) * n).toInt().coerceIn(0, (1 shl zoom) - 1)
            val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
            val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt().coerceIn(0, (1 shl zoom) - 1)
            return "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$zoom/$y/$x"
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
                    "cross", "crosswalk" -> DrivingSignKind.CROSSWALK
                    "police" -> DrivingSignKind.POLICE
                    "camera" -> DrivingSignKind.CAMERA
                    "checkpoint" -> DrivingSignKind.CHECKPOINT
                    "toll" -> DrivingSignKind.TOLL
                    "bump" -> DrivingSignKind.BUMP
                    "speed" -> DrivingSignKind.SPEED
                    "no_left" -> DrivingSignKind.NO_LEFT_TURN
                    "no_right" -> DrivingSignKind.NO_RIGHT_TURN
                    "no_u_turn" -> DrivingSignKind.NO_U_TURN
                    "no_straight" -> DrivingSignKind.NO_STRAIGHT
                    "only_straight" -> DrivingSignKind.ONLY_STRAIGHT
                    "only_right" -> DrivingSignKind.ONLY_RIGHT
                    "only_left" -> DrivingSignKind.ONLY_LEFT
                    else -> continue
                }
                out.add(DrivingSignPoint(kind = kind, lat = lat, lng = lng, value = v))
            }
            return out
        }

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
                    .append(String.format(Locale.US, "[%.6f,%.6f],[%.6f,%.6f],[%.6f,%.6f],[%.6f,%.6f],[%.6f,%.6f]",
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

        fun buildRealCrosswalksGeoJson(signs: List<DrivingSignPoint>): String =
            FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION
    }
}
