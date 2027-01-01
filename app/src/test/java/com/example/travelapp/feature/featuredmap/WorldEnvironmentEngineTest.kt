package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldEnvironmentEngineTest {

    @Test
    fun resolveLighting_supportsDayAndNightOnly() {
        assertEquals(EffectiveLighting.DAY, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.DAY))
        assertEquals(EffectiveLighting.NIGHT, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.NIGHT))
        assertEquals(2, MapTimeOfDay.entries.size)
    }

    @Test
    fun lampsAndSignals_generateCurbGeoJsonFeatures() {
        val raw = """
            {
              "streetLamps": [[11.55, 104.92, 1]],
              "trafficSignals": [{"lat": 11.55, "lng": 104.92, "hlat": 11.55003, "hlng": 104.92002, "alat": 11.55001, "alng": 104.92001, "alen": 3.5, "aang": 45.0}]
            }
        """.trimIndent()
        val env = WorldEnvironmentEngine.parseWorldEnv(raw, FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
        assertEquals(1, env.streetLamps.size)
        assertEquals(1, env.trafficSignals.size)

        val sigJson = WorldEnvironmentEngine.buildCurbTrafficSignalsGeoJson(env.trafficSignals)
        assertTrue(sigJson.contains("#DC2626") && sigJson.contains("#F59E0B") && sigJson.contains("#16A34A"))
    }
}
