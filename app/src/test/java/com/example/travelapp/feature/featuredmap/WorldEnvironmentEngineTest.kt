package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldEnvironmentEngineTest {

    @Test
    fun resolveLighting_autoCoversDaySunsetNight() {
        assertEquals(EffectiveLighting.DAY, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.AUTO, 12.0f))
        assertEquals(EffectiveLighting.SUNSET, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.AUTO, 17.5f))
        assertEquals(EffectiveLighting.SUNSET, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.AUTO, 5.8f))
        assertEquals(EffectiveLighting.NIGHT, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.AUTO, 22.0f))
        assertEquals(EffectiveLighting.NIGHT, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.NIGHT, 12.0f))
        assertEquals(EffectiveLighting.DAY, WorldEnvironmentEngine.resolveLighting(MapTimeOfDay.DAY, 23.0f))
    }

    @Test
    fun resolveWeather_autoFallsBackToClearWhenOffline() {
        assertEquals(EffectiveWeather.CLEAR, WorldEnvironmentEngine.resolveWeather(MapWeatherMode.AUTO, null))
        assertEquals(EffectiveWeather.RAIN, WorldEnvironmentEngine.resolveWeather(MapWeatherMode.AUTO, EffectiveWeather.RAIN))
        assertEquals(EffectiveWeather.CLOUDY, WorldEnvironmentEngine.resolveWeather(MapWeatherMode.CLOUDY, EffectiveWeather.RAIN))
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

        val sigJson = WorldEnvironmentEngine.buildCurbTrafficSignalsGeoJson(env.trafficSignals, phase = 1)
        assertTrue(sigJson.contains("#FF3B30") || sigJson.contains("#FBBF24") || sigJson.contains("#22C55E"))
    }
}
