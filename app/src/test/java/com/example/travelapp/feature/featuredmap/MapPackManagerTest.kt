package com.example.travelapp.feature.featuredmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MapPackManagerTest {

    @Test
    fun `parseCatalogJson reads packs and falls back cleanly on bad json`() {
        val raw = """
            {
              "version": 1,
              "packs": [
                {"id":"kampot","name":"Kampot","nameKm":"កំពត","nameZh":"贡布","sizeMb":2.4,"downloadUrl":"https://example.com/kampot.zip","sha256":"abc123"}
              ]
            }
        """.trimIndent()
        val parsed = MapPackManager.parseCatalogJson(raw)
        assertEquals(1, parsed.size)
        assertEquals("kampot", parsed[0].id)
        assertEquals("abc123", parsed[0].sha256)

        val fallback = MapPackManager.parseCatalogJson("{broken")
        assertTrue(fallback.any { it.id == "phnom_penh" && it.builtIn })
        assertTrue(fallback.any { it.id == "siem_reap" && it.builtIn })
        assertTrue(fallback.any { it.id == "kampot" && it.builtIn })
        assertTrue(fallback.any { it.id == "sihanoukville" && it.builtIn })
        assertTrue(fallback.any { it.id == "battambang" && it.builtIn })
        assertTrue(fallback.any { it.id == "kep" && it.builtIn })
    }

    @Test
    fun `resolveSha256Hex returns standard lowercase digest`() {
        val digest = MapPackManager.resolveSha256Hex("tovna".toByteArray())
        assertEquals(64, digest.length)
        assertTrue(digest.all { it in '0'..'9' || it in 'a'..'f' })
    }
}
