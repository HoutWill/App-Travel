package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NationwideMapTest {

    @Test
    fun nationwideSearch_ranksExactAndPrefixAndExcludesActiveCity() {
        val index = NationwideSearchIndex.fromEntries(
            listOf(
                NationwideSearchEntry(
                    id = "1",
                    areaId = "phnom_penh",
                    areaName = "Phnom Penh",
                    title = "Koh Kong Cafe",
                    subtitle = "Phnom Penh  Cafe",
                    kind = "poi",
                    lat = 11.5564,
                    lng = 104.9282,
                ),
                NationwideSearchEntry(
                    id = "2",
                    areaId = "koh_kong",
                    areaName = "Koh Kong",
                    title = "Old Koh Kong Bridge",
                    subtitle = "Koh Kong  Landmark",
                    kind = "building",
                    lat = 11.6170,
                    lng = 102.9810,
                ),
                NationwideSearchEntry(
                    id = "3",
                    areaId = "koh_kong",
                    areaName = "Koh Kong",
                    title = "Koh Kong Market",
                    titleKm = "ផ្សារកោះកុង",
                    subtitle = "Koh Kong  Market",
                    kind = "poi",
                    lat = 11.6152,
                    lng = 102.9834,
                ),
                NationwideSearchEntry(
                    id = "4",
                    areaId = "siem_reap",
                    areaName = "Siem Reap",
                    title = "Koh Kong",
                    subtitle = "Siem Reap  Street",
                    kind = "street",
                    lat = 13.3547,
                    lng = 103.8548,
                ),
            ),
        )

        val res = index.search(
            query = "koh kong",
            excludeAreaId = "phnom_penh",
            refLat = 11.5564,
            refLng = 104.9282,
            limit = 10,
        )
        assertEquals(3, res.size)
        // Exact match ranks first
        assertEquals("4", res[0].id)
        // Prefix match ranks ahead of substring match
        assertEquals("3", res[1].id)
        assertEquals("2", res[2].id)
        assertTrue(res[1].distanceLabel.isNotBlank())

        // Khmer query match works across provinces
        val kmRes = index.search("ផ្សារកោះកុង", excludeAreaId = "phnom_penh", refLat = 11.5564, refLng = 104.9282)
        assertEquals(1, kmRes.size)
        assertEquals("3", kmRes[0].id)
    }

    @Test
    fun stitchRoutes_mergesThreeLegsAndPreservesOffsetsAndArriveOnlyAtEnd() {
        fun meta(street: String) = RoutedEdgeMeta(
            tier = 1,
            laneCount = 1,
            isOneWay = false,
            isDirt = false,
            isBridge = false,
            isRoundabout = false,
            endSignalized = false,
            maxSpeedKmh = 60,
            streetName = street,
        )

        val leg1 = ActiveRoadRoute(
            points = listOf(RoutePoint(11.550, 104.920), RoutePoint(11.555, 104.925)),
            distanceMeters = 780.0,
            destinationName = "Dest",
            destLat = 11.616,
            destLng = 102.983,
            usedLiveGps = false,
            geoJson = FeaturedRoadRouter.lineGeoJson(listOf(RoutePoint(11.550, 104.920), RoutePoint(11.555, 104.925))),
            startBearingDeg = 45.0,
            streetNamesPerSegment = listOf("Local St"),
            segmentEdges = listOf(meta("Local St")),
            etaSeconds = 90.0,
            steps = listOf(
                RouteStep(ManeuverType.STRAIGHT, "Head on Local St", "Local St", 780.0, startSegIndex = 0),
                RouteStep(ManeuverType.ARRIVE, "Arrive", "Local St", 0.0, startSegIndex = 1),
            ),
            signalCount = 1,
            routedAvatar = TravelAvatar.CAR,
            rawToDisplayIdx = intArrayOf(0, 1),
        )
        val leg2 = ActiveRoadRoute(
            points = listOf(RoutePoint(11.555, 104.925), RoutePoint(11.600, 103.500), RoutePoint(11.615, 102.985)),
            distanceMeters = 220_000.0,
            destinationName = "Dest",
            destLat = 11.616,
            destLng = 102.983,
            usedLiveGps = false,
            geoJson = FeaturedRoadRouter.lineGeoJson(listOf(RoutePoint(11.555, 104.925), RoutePoint(11.600, 103.500), RoutePoint(11.615, 102.985))),
            startBearingDeg = 270.0,
            streetNamesPerSegment = listOf("NR4", "NR48"),
            segmentEdges = listOf(meta("NR4"), meta("NR48")),
            etaSeconds = 13_000.0,
            steps = listOf(
                RouteStep(ManeuverType.LEFT, "Turn onto NR4", "NR4", 160_000.0, startSegIndex = 0),
                RouteStep(ManeuverType.RIGHT, "Turn onto NR48", "NR48", 60_000.0, startSegIndex = 1),
                RouteStep(ManeuverType.ARRIVE, "Arrive", "NR48", 0.0, startSegIndex = 2),
            ),
            signalCount = 3,
            routedAvatar = TravelAvatar.CAR,
            rawToDisplayIdx = intArrayOf(0, 1, 2),
        )
        val leg3 = ActiveRoadRoute(
            points = listOf(RoutePoint(11.615, 102.985), RoutePoint(11.616, 102.983)),
            distanceMeters = 240.0,
            destinationName = "Dest",
            destLat = 11.616,
            destLng = 102.983,
            usedLiveGps = false,
            geoJson = FeaturedRoadRouter.lineGeoJson(listOf(RoutePoint(11.615, 102.985), RoutePoint(11.616, 102.983))),
            startBearingDeg = 300.0,
            streetNamesPerSegment = listOf("Beach Rd"),
            segmentEdges = listOf(meta("Beach Rd")),
            etaSeconds = 40.0,
            steps = listOf(
                RouteStep(ManeuverType.RIGHT, "Turn onto Beach Rd", "Beach Rd", 240.0, startSegIndex = 0),
                RouteStep(ManeuverType.ARRIVE, "Arrive at Dest", "Beach Rd", 0.0, startSegIndex = 1),
            ),
            signalCount = 0,
            routedAvatar = TravelAvatar.CAR,
            rawToDisplayIdx = intArrayOf(0, 1),
        )

        val stitched = FeaturedRoadRouter.stitchRoutes(
            legs = listOf(leg1, leg2, leg3),
            destinationName = "Dest",
            destLat = 11.616,
            destLng = 102.983,
            usedLiveGps = false,
            avatar = TravelAvatar.CAR,
        )

        // 2 + 2 + 1 = 5 vertices (duplicate junctions dropped)
        assertEquals(5, stitched.points.size)
        assertEquals(4, stitched.segmentEdges.size)
        assertEquals(4, stitched.streetNamesPerSegment.size)
        assertEquals(5, stitched.rawToDisplayIdx.size)
        assertEquals(221_020.0, stitched.distanceMeters, 0.01)
        assertEquals(13_130.0, stitched.etaSeconds, 0.01)
        assertEquals(4, stitched.signalCount)
        assertEquals(listOf("Local St", "NR4", "NR48", "Beach Rd"), stitched.streetNamesPerSegment)
        // Only the final leg keeps ARRIVE
        assertEquals(1, stitched.steps.count { it.maneuver == ManeuverType.ARRIVE })
        assertEquals(1, stitched.steps.first { it.streetName == "NR4" }.startSegIndex)
        assertEquals(3, stitched.steps.first { it.streetName == "Beach Rd" }.startSegIndex)
        assertEquals(4, stitched.steps.first { it.maneuver == ManeuverType.ARRIVE }.startSegIndex)
        // Snap across stitched route works without out-of-bounds
        val snap = stitched.snapToRoute(11.615, 102.985, headingDeg = 300f, lastSegIndex = 2)
        assertTrue(snap.distanceFromRouteMeters < 50.0)
    }

    @Test
    fun nearestNodeCoord_respectsMaxDistance() {
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = listOf(
                RoutePoint(11.5564, 104.9282),
                RoutePoint(11.5574, 104.9282),
            ),
            edgeSpecs = listOf(
                TestEdgeSpec(from = 0, to = 1, streetName = "Main Blvd", tier = 1),
            ),
        )
        assertTrue(router.segmentAvailableHint())
        assertNotNull(router.nearestNodeCoord(11.5565, 104.9282, maxDistMeters = 500.0))
        assertNull(router.nearestNodeCoord(11.5800, 104.9282, maxDistMeters = 500.0))
    }
}
