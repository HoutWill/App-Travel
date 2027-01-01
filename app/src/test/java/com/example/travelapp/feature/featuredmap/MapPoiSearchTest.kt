package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapPoiSearchTest {

    @Test
    fun `cambodia registry has all 25 unique provinces`() {
        val all = CambodiaProvincesRegistry.all
        assertEquals(25, all.size)
        assertEquals(25, all.map { it.id }.toSet().size)
        assertNotNull(CambodiaProvincesRegistry.byId("phnom_penh")?.builtIn3dAreaId)
        assertNotNull(CambodiaProvincesRegistry.byId("siem_reap")?.builtIn3dAreaId)
        assertTrue(all.all { it.lat in 9.8..15.0 && it.lng in 102.0..108.0 })
    }

    @Test
    fun `parsePoisJson skips invalid rows and keeps khmer and hours`() {
        val raw = """
            [
              {"id":"n1","n":"Brown Coffee","nk":"ប្រោន កាហ្វេ","c":"cafe","lat":11.556,"lng":104.928,"oh":"07:00-21:00","ph":"+85523"},
              {"id":"n2","n":"","c":"cafe","lat":11.55,"lng":104.92},
              {"id":"n3","n":"Bad Lat","c":"food","lat":99.0,"lng":104.92},
              {"id":"n4","n":"PTT Station","c":"gas","lat":11.56,"lng":104.93}
            ]
        """.trimIndent()
        val parsed = MapPoiHelper.parsePoisJson(raw)
        assertEquals(2, parsed.size)
        assertEquals("ប្រោន កាហ្វេ", parsed[0].nk)
        assertEquals("07:00-21:00", parsed[0].oh)
        assertEquals(MapPoiCategory.GAS, parsed[1].category)
    }

    @Test
    fun `filterPois filters by category and sorts nearest first`() {
        val pois = listOf(
            MapPoiEntry("1", "Far Cafe", "cafe", 11.59, 104.95),
            MapPoiEntry("2", "Near Cafe", "cafe", 11.5565, 104.9285),
            MapPoiEntry("3", "Near Food", "food", 11.5564, 104.9282),
        )
        val res = MapPoiHelper.filterPois(pois, MapPoiCategory.CAFE, "", 11.5564, 104.9282)
        assertEquals(2, res.size)
        assertEquals("Near Cafe", res[0].first.n)
        assertEquals("Far Cafe", res[1].first.n)
        assertTrue(res[0].second < res[1].second)
    }

    @Test
    fun `addRecentSearch deduplicates case-insensitively and caps at 10`() {
        var list = emptyList<String>()
        for (i in 1..12) {
            list = MapPoiHelper.addRecentSearch(list, "Place $i")
        }
        assertEquals(10, list.size)
        assertEquals("Place 12", list.first())
        list = MapPoiHelper.addRecentSearch(list, "place 5")
        assertEquals(10, list.size)
        assertEquals("place 5", list.first())
        assertEquals(1, list.count { it.equals("Place 5", ignoreCase = true) })
    }
}
