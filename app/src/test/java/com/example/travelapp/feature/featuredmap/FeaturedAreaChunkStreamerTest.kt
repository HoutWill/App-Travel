package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturedAreaChunkStreamerTest {

    private fun buildTestStreamer(): FeaturedAreaChunkStreamer {
        val raw = """
        {
          "type": "FeatureCollection",
          "features": [
            {"type":"Feature","properties":{"bid":"c1","p":"base","k":"hotel","h":4.2,"fl":5,"n":"Sky Hotel"},"geometry":{"type":"Polygon","coordinates":[[[103.855,13.355],[103.856,13.355],[103.856,13.356],[103.855,13.355]]]}},
            {"type":"Feature","properties":{"bid":"c1","p":"tower","k":"hotel","h":18.0,"mh":4.2,"fl":5,"n":"Sky Hotel"},"geometry":{"type":"Polygon","coordinates":[[[103.8552,13.3552],[103.8558,13.3552],[103.8558,13.3558],[103.8552,13.3552]]]}},
            {"type":"Feature","properties":{"bid":"c2","p":"body","k":"house","h":6.0,"fl":1},"geometry":{"type":"Polygon","coordinates":[[[103.855,13.342],[103.8555,13.342],[103.8555,13.3425],[103.855,13.342]]]}},
            {"type":"Feature","properties":{"bid":"t1","p":"body","k":"temple","h":34.0,"n":"Angkor Wat"},"geometry":{"type":"Polygon","coordinates":[[[103.867,13.412],[103.868,13.412],[103.868,13.413],[103.867,13.412]]]}}
          ]
        }
        """.trimIndent()
        return FeaturedAreaChunkStreamer.fromGeoJson(raw)
    }

    @Test
    fun multiPartBuildingGroupsTogetherAndFindsByBid() {
        val streamer = buildTestStreamer()
        val hotel = streamer.findBuilding("c1")
        assertNotNull(hotel)
        assertEquals(2, hotel!!.partsJson.size)
        assertEquals(18.0, hotel.heightMeters, 0.01)
        assertEquals(5, hotel.floors)
        assertTrue(hotel.toHighlightGeoJson().contains("\"tower\""))
        assertTrue(hotel.toHighlightGeoJson().contains("\"base\""))
    }

    @Test
    fun firstPersonCullsFarBehindCamera() {
        val streamer = buildTestStreamer()
        // Standing at Pub Street facing North (0°), tilted 74° (FP)
        val selected = streamer.selectChunks(
            cameraLat = 13.355,
            cameraLng = 103.855,
            bearingDeg = 0.0,
            tiltDeg = 74.0,
            zoom = 17.6,
        )
        val batch = streamer.buildBatch(selected, includeHorizon = true)
        assertTrue(batch.geoJson.contains("\"c1\""))
        assertFalse("South house far behind should be culled", batch.geoJson.contains("\"c2\""))
        assertTrue("Horizon temple must remain visible", batch.geoJson.contains("\"temple\""))
    }

    @Test
    fun registryMatchesSiemReapAndPhnomPenh() {
        assertTrue(FeaturedAreaRegistry.supports3D(13.3547, 103.8548)) // Pub Street
        assertTrue(FeaturedAreaRegistry.supports3D(13.4125, 103.8670)) // Angkor Wat
        assertTrue(FeaturedAreaRegistry.supports3D(11.5564, 104.9282)) // Phnom Penh
        assertTrue(FeaturedAreaRegistry.supports3D(11.5637, 104.9313)) // Royal Palace
        assertTrue(FeaturedAreaRegistry.supports3D(10.4833, 104.3167)) // Kep
        assertTrue(FeaturedAreaRegistry.supports3D(10.6104, 104.1814)) // Kampot
        assertTrue(FeaturedAreaRegistry.supports3D(10.6275, 103.5221)) // Sihanoukville
        assertTrue(FeaturedAreaRegistry.supports3D(13.0957, 103.2022)) // Battambang
        assertTrue(FeaturedAreaRegistry.supports3D(12.4558, 107.1881)) // Mondulkiri (all 25 provinces 3D!)
        assertTrue(FeaturedAreaRegistry.supports3D(10.7080, 103.2680)) // Koh Rong island
        assertTrue(FeaturedAreaRegistry.supports3D(10.4335, 104.3245)) // Koh Tonsay (Rabbit Island)
        assertEquals(32, FeaturedAreaRegistry.areas.size)
        assertFalse(FeaturedAreaRegistry.supports3D(13.7563, 100.5018)) // Bangkok (outside Cambodia)
    }

    @Test
    fun roadRouterFindsConnectedPathOffline() {
        val roadsJson = """
        {
          "type": "FeatureCollection",
          "features": [
            {"type":"Feature","properties":{"t":1},"geometry":{"type":"LineString","coordinates":[[103.8540,13.3540],[103.8550,13.3540],[103.8560,13.3540]]}},
            {"type":"Feature","properties":{"t":2},"geometry":{"type":"LineString","coordinates":[[103.8560,13.3540],[103.8560,13.3550],[103.8560,13.3560]]}}
          ]
        }
        """.trimIndent()
        val router = FeaturedRoadRouter.fromGeoJson(roadsJson)
        val route = router.route(
            startLat = 13.3540,
            startLng = 103.8540,
            endLat = 13.3560,
            endLng = 103.8560,
            destinationName = "Test Hotel",
            usedLiveGps = false,
        )
        assertTrue("Expected multi-point road route", route.points.size >= 5)
        assertTrue("Distance should follow L-shaped roads (>400m)", route.distanceMeters > 400.0)
        assertTrue(route.etaMinutes(TravelAvatar.HUMAN) >= 4)
        assertTrue(route.etaMinutes(TravelAvatar.MOTOR) <= route.etaMinutes(TravelAvatar.HUMAN))
        assertTrue(route.nextTurn != null)
        assertTrue(route.geoJson.contains("\"LineString\""))
    }
}
