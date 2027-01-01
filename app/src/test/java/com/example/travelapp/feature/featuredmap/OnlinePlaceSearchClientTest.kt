package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlinePlaceSearchClientTest {

    @Test
    fun parseGooglePlacesJson_extractsNameRatingAndLocation() {
        val sample = """
            {
              "places": [
                {
                  "id": "abc123",
                  "displayName": { "text": "Brown Coffee Riverside" },
                  "formattedAddress": "Sisowath Quay, Phnom Penh, Cambodia",
                  "primaryTypeDisplayName": { "text": "Coffee shop" },
                  "rating": 4.6,
                  "location": { "latitude": 11.5692, "longitude": 104.9301 }
                }
              ]
            }
        """.trimIndent()

        val parsed = OnlinePlaceSearchClient.parseGooglePlacesJson(sample)
        assertEquals(1, parsed.size)
        assertEquals("Brown Coffee Riverside", parsed[0].name)
        assertEquals("Google", parsed[0].source)
        assertEquals(11.5692, parsed[0].lat, 0.0001)
        assertTrue(parsed[0].subtitle.contains("Coffee shop"))
        assertTrue(parsed[0].subtitle.contains("4.6"))
    }

    @Test
    fun parsePhotonJson_extractsOsmPlaceAndDeduplicates() {
        val sample = """
            {
              "features": [
                {
                  "geometry": { "coordinates": [104.9282, 11.5564] },
                  "properties": {
                    "osm_id": 101,
                    "name": "Lucky Supermarket",
                    "osm_value": "supermarket",
                    "street": "Preah Sihanouk Blvd",
                    "city": "Phnom Penh"
                  }
                },
                {
                  "geometry": { "coordinates": [104.9282, 11.5564] },
                  "properties": {
                    "osm_id": 102,
                    "name": "Lucky Supermarket",
                    "osm_value": "supermarket"
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = OnlinePlaceSearchClient.parsePhotonJson(sample)
        assertEquals(1, parsed.size)
        assertEquals("Lucky Supermarket", parsed[0].name)
        assertEquals("Online", parsed[0].source)
        assertTrue(parsed[0].subtitle.contains("Supermarket"))
    }

    @Test
    fun mergeWithOffline_skipsNearbyDuplicates() {
        val offline = listOf(
            MapSearchResult(
                id = "poi_1",
                title = "Brown Coffee",
                subtitle = "Coffee",
                lat = 11.5564,
                lng = 104.9282,
                kind = "poi",
            ),
        )
        val online = listOf(
            OnlineSearchResult("g_1", "Brown Coffee", "Cafe", 11.55645, 104.92822, "Google"),
            OnlineSearchResult("g_2", "Tube Coffee", "Cafe", 11.5610, 104.9250, "Google"),
        )
        val merged = OnlinePlaceSearchClient.mergeWithOffline(offline, online, 11.5564, 104.9282)
        assertEquals(2, merged.size)
        assertEquals("Brown Coffee", merged[0].title)
        assertEquals("Tube Coffee", merged[1].title)
        assertEquals("online", merged[1].kind)
    }
}
