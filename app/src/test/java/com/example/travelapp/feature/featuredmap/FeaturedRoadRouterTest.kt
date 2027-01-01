package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturedRoadRouterTest {

    @Test
    fun laneOffsetsMatchRightHandTrafficMbtiles() {
        assertEquals(listOf(1.90, 4.80), FeaturedRoadRouter.laneOffsetsMeters(tier = 1, isOneWay = false, laneCount = 2))
        assertEquals(listOf(-3.94, 0.0, 3.94), FeaturedRoadRouter.laneOffsetsMeters(tier = 1, isOneWay = true, laneCount = 3))
        assertEquals(listOf(-2.05, 2.05), FeaturedRoadRouter.laneOffsetsMeters(tier = 1, isOneWay = true, laneCount = 2))
        assertEquals(listOf(2.05), FeaturedRoadRouter.laneOffsetsMeters(tier = 2, isOneWay = false, laneCount = 2))
        assertEquals(listOf(0.0), FeaturedRoadRouter.laneOffsetsMeters(tier = 0, isOneWay = false, laneCount = 1))
    }

    @Test
    fun carPrefersFasterPrimaryOverShorterSlowAlley() {
        // Direct minor alley: 0 -> 1 (tier 3, 200 m @ 19 km/h ~ 38s)
        // Detour primary boulevard: 0 -> 2 -> 1 (tier 1, ~280 m @ 60 km/h ~ 17s!)
        val nodes = listOf(
            RoutePoint(11.5500, 104.9200),
            RoutePoint(11.5520, 104.9200),
            RoutePoint(11.5510, 104.9210),
        )
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = nodes,
            edgeSpecs = listOf(
                TestEdgeSpec(0, 1, streetName = "Narrow Alley", tier = 3, lanes = 1, maxSpeedKmh = 18),
                TestEdgeSpec(0, 2, streetName = "Main Blvd", tier = 1, lanes = 2, maxSpeedKmh = 60),
                TestEdgeSpec(2, 1, streetName = "Main Blvd", tier = 1, lanes = 2, maxSpeedKmh = 60),
            ),
        )
        val carRoute = router.route(nodes[0].lat, nodes[0].lng, nodes[1].lat, nodes[1].lng, "Dest", true, avatar = TravelAvatar.CAR)
        assertTrue("Car should take Main Blvd detour, got ${carRoute.streetNamesPerSegment}", carRoute.streetNamesPerSegment.all { it == "Main Blvd" })
        assertTrue("Car ETA should be computed from speeds", carRoute.etaSeconds in 10.0..35.0)
    }

    @Test
    fun carBlockedFromWalkwayWhileHumanUsesWalkway() {
        val nodes = listOf(
            RoutePoint(11.5600, 104.9300),
            RoutePoint(11.5610, 104.9300),
            RoutePoint(11.5605, 104.9315),
        )
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = nodes,
            edgeSpecs = listOf(
                TestEdgeSpec(0, 1, streetName = "River Promenade", tier = 0, lanes = 1),
                TestEdgeSpec(0, 2, streetName = "Road", tier = 1, lanes = 2),
                TestEdgeSpec(2, 1, streetName = "Road", tier = 1, lanes = 2),
            ),
        )
        val car = router.route(nodes[0].lat, nodes[0].lng, nodes[1].lat, nodes[1].lng, "Dest", true, avatar = TravelAvatar.CAR)
        val walk = router.route(nodes[0].lat, nodes[0].lng, nodes[1].lat, nodes[1].lng, "Dest", true, avatar = TravelAvatar.HUMAN)
        assertTrue("Car must avoid walkways", car.streetNamesPerSegment.none { it == "River Promenade" })
        assertTrue("Human should take River Promenade", walk.streetNamesPerSegment.all { it == "River Promenade" })
    }

    @Test
    fun laneSolverChoosesLeftForLeftTurnAndRightForRightTurn() {
        // North 120m (0->1) then West 100m (1->2) => LEFT turn -> target lane 0 (+1.90 m inner)
        // North 120m (0->1) then East 100m (1->3) => RIGHT turn -> target lane 1 (+4.80 m outer)
        val nodes = listOf(
            RoutePoint(11.5500, 104.9200),
            RoutePoint(11.5511, 104.9200),
            RoutePoint(11.5511, 104.9191),
            RoutePoint(11.5511, 104.9209),
        )
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = nodes,
            edgeSpecs = listOf(
                TestEdgeSpec(0, 1, streetName = "Norodom", tier = 1, lanes = 2, isOneWay = false),
                TestEdgeSpec(1, 2, streetName = "Left St", tier = 1, lanes = 2, isOneWay = false),
                TestEdgeSpec(1, 3, streetName = "Right St", tier = 1, lanes = 2, isOneWay = false),
            ),
        )
        val leftRoute = router.route(nodes[0].lat, nodes[0].lng, nodes[2].lat, nodes[2].lng, "Left", true, avatar = TravelAvatar.CAR)
        val rightRoute = router.route(nodes[0].lat, nodes[0].lng, nodes[3].lat, nodes[3].lng, "Right", true, avatar = TravelAvatar.CAR)

        assertEquals(0, leftRoute.segmentEdges.first().targetLaneIdx)
        assertEquals(1.90, leftRoute.segmentEdges.first().laneOffsetM, 0.01)

        assertEquals(1, rightRoute.segmentEdges.first().targetLaneIdx)
        assertEquals(4.80, rightRoute.segmentEdges.first().laneOffsetM, 0.01)

        assertEquals(ManeuverType.LEFT, leftRoute.steps.first().maneuver)
        assertEquals(ManeuverType.RIGHT, rightRoute.steps.first().maneuver)
        assertTrue("Display line must be shifted East of centerline", leftRoute.displayPoints.first().lng > nodes[0].lng)
    }

    @Test
    fun headingAwareSnapRejectsOppositeCarriageway() {
        val pts = listOf(
            RoutePoint(11.5500, 104.9200), // heading North
            RoutePoint(11.5520, 104.9200),
            RoutePoint(11.5520, 104.92015), // U-turn / loop
            RoutePoint(11.5500, 104.92015), // heading South right beside Northbound!
        )
        val route = ActiveRoadRoute(
            points = pts,
            distanceMeters = 460.0,
            destinationName = "Loop",
            destLat = pts.last().lat,
            destLng = pts.last().lng,
            usedLiveGps = true,
            geoJson = FeaturedRoadRouter.lineGeoJson(pts),
            startBearingDeg = 0.0,
        )
        // Closer to Southbound (seg 2) physically, but vehicle is driving NORTH (heading = 0, speed = 8 m/s)!
        val snap = route.snapToRoute(lat = 11.5510, lng = 104.92012, headingDeg = 0f, speedMps = 8.0)
        assertEquals("Heading North must lock onto Northbound seg 0, not opposite seg 2!", 0, snap.nearestSegIndex)
        assertNotEquals(2, snap.nearestSegIndex)
    }

    @Test
    fun motorCruisesInRightLaneAndSwitchesLeftBeforeLeftTurn() {
        // 0 -> 1 (240 m North, straight) -> 2 (200 m North, then West left turn -> 3)
        val nodes = listOf(
            RoutePoint(11.5500, 104.9200),
            RoutePoint(11.5522, 104.9200),
            RoutePoint(11.5535, 104.9200),
            RoutePoint(11.5535, 104.9185),
        )
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = nodes,
            edgeSpecs = listOf(
                TestEdgeSpec(0, 1, streetName = "Main Blvd", tier = 1, lanes = 2, isOneWay = false),
                TestEdgeSpec(1, 2, streetName = "Main Blvd", tier = 1, lanes = 2, isOneWay = false),
                TestEdgeSpec(2, 3, streetName = "Side St", tier = 1, lanes = 2, isOneWay = false),
            ),
        )
        val motor = router.route(nodes[0].lat, nodes[0].lng, nodes[3].lat, nodes[3].lng, "West", true, avatar = TravelAvatar.MOTOR)
        assertEquals("Motor should cruise in rightmost lane on far straight segment", 1, motor.segmentEdges[0].targetLaneIdx)
        assertEquals("Motor should switch left before left turn", 0, motor.segmentEdges[1].targetLaneIdx)
        // S-curve segment 1 has extra points; verify rawToDisplayIdx keeps segment 0 aligned at t=0.5!
        val midSeg0 = motor.displayPointAt(0, 0.5)
        val expectedMidLat = (nodes[0].lat + nodes[1].lat) * 0.5
        assertEquals("displayPointAt must stay synced with raw segment 0", expectedMidLat, midSeg0.lat, 0.0001)
    }

    @Test
    fun realTurnRestrictionBlocksNoLeftTurnForCarAndMotorButNotHuman() {
        // Direct left turn 0 -> 1 -> 2 is forbidden by no_left_turn sign!
        // Legal detour: 0 -> 1 -> 3 -> 4 -> 2
        val nodes = listOf(
            RoutePoint(11.5500, 104.9200),
            RoutePoint(11.5510, 104.9200),
            RoutePoint(11.5510, 104.9190),
            RoutePoint(11.5520, 104.9200),
            RoutePoint(11.5520, 104.9190),
        )
        val edges = listOf(
            TestEdgeSpec(0, 1, streetName = "Blvd", tier = 1, lanes = 2),       // 0
            TestEdgeSpec(1, 2, streetName = "Short Left", tier = 2, lanes = 2), // 1 (forbidden from 0!)
            TestEdgeSpec(1, 3, streetName = "Blvd", tier = 1, lanes = 2),       // 2
            TestEdgeSpec(3, 4, streetName = "Loop Rd", tier = 2, lanes = 2),    // 3
            TestEdgeSpec(4, 2, streetName = "Loop Rd", tier = 2, lanes = 2),    // 4
        )
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = nodes,
            edgeSpecs = edges,
            restrictions = listOf(TestRestrictionSpec(fromEdgeIdx = 0, toEdgeIdx = 1)),
        )
        val motor = router.route(nodes[0].lat, nodes[0].lng, nodes[2].lat, nodes[2].lng, "Dest", true, avatar = TravelAvatar.MOTOR)
        val car = router.route(nodes[0].lat, nodes[0].lng, nodes[2].lat, nodes[2].lng, "Dest", true, avatar = TravelAvatar.CAR)
        val walk = router.route(nodes[0].lat, nodes[0].lng, nodes[2].lat, nodes[2].lng, "Dest", true, avatar = TravelAvatar.HUMAN)

        assertTrue("Motor must obey no_left_turn sign, got ${motor.streetNamesPerSegment}", motor.streetNamesPerSegment.none { it == "Short Left" })
        assertTrue("Car must obey no_left_turn sign, got ${car.streetNamesPerSegment}", car.streetNamesPerSegment.none { it == "Short Left" })
        assertTrue("Pedestrian can still take Short Left, got ${walk.streetNamesPerSegment}", walk.streetNamesPerSegment.any { it == "Short Left" })
    }

    @Test
    fun threeEdgeViaRestrictionBlocksDualCarriagewayNoUTurnChain() {
        // 0 -> 1 -> 2 (via cutout) -> 3 (U-turn back) is forbidden as 3-edge chain (0,1,2)
        // Legal detour: 0 -> 1 -> 4 -> 5 -> 3
        val nodes = listOf(
            RoutePoint(11.5500, 104.9200),
            RoutePoint(11.5510, 104.9200),
            RoutePoint(11.5510, 104.9201),
            RoutePoint(11.5500, 104.9201),
            RoutePoint(11.5520, 104.9200),
            RoutePoint(11.5520, 104.9201),
        )
        val edges = listOf(
            TestEdgeSpec(0, 1, streetName = "NB", tier = 1, lanes = 2, isOneWay = true),    // 0
            TestEdgeSpec(1, 2, streetName = "Cutout", tier = 1, lanes = 1, isOneWay = true),// 1 (via)
            TestEdgeSpec(2, 3, streetName = "SB", tier = 1, lanes = 2, isOneWay = true),    // 2 (forbidden after 0->1!)
            TestEdgeSpec(1, 4, streetName = "NB", tier = 1, lanes = 2, isOneWay = true),    // 3
            TestEdgeSpec(4, 5, streetName = "U-Loop", tier = 1, lanes = 1, isOneWay = true),// 4
            TestEdgeSpec(5, 3, streetName = "SB", tier = 1, lanes = 2, isOneWay = true),    // 5
        )
        val router = FeaturedRoadRouter.fromTestEdges(
            nodes = nodes,
            edgeSpecs = edges,
            restrictions = listOf(TestRestrictionSpec(fromEdgeIdx = 0, viaEdgeIdx = 1, toEdgeIdx = 2)),
        )
        val car = router.route(nodes[0].lat, nodes[0].lng, nodes[3].lat, nodes[3].lng, "Dest", true, avatar = TravelAvatar.CAR)
        assertTrue("Car must obey dual-carriageway no_u_turn chain, got ${car.streetNamesPerSegment}", car.streetNamesPerSegment.none { it == "Cutout" })
        assertTrue("Car should take legal U-Loop", car.streetNamesPerSegment.any { it == "U-Loop" })
    }
}
