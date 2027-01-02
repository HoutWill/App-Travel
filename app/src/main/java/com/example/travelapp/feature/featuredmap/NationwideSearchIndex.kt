package com.example.travelapp.feature.featuredmap

import android.content.Context
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

data class NationwideSearchEntry(
    val id: String,
    val areaId: String,
    val areaName: String,
    val title: String,
    val titleKm: String = "",
    val subtitle: String,
    val kind: String,
    val lat: Double,
    val lng: Double,
    val hours: String? = null,
    val searchKey: String = "$title $titleKm $areaName $subtitle".lowercase(),
)

/**
 * Compact in-memory offline search index covering ALL 32 bundled Cambodia city/island packs
 * (~2.4 MB JSON total, parsed once lazily on Dispatchers.IO with zero Room schema churn).
 */
class NationwideSearchIndex private constructor(
    private val entries: List<NationwideSearchEntry>,
) {
    val size: Int get() = entries.size

    fun search(
        query: String,
        excludeAreaId: String?,
        refLat: Double,
        refLng: Double,
        limit: Int = 14,
    ): List<MapSearchResult> {
        val q = query.trim().lowercase()
        if (q.length < 2 || entries.isEmpty()) return emptyList()

        val scored = ArrayList<Triple<Int, Double, NationwideSearchEntry>>(32)
        for (e in entries) {
            if (excludeAreaId != null && e.areaId == excludeAreaId) continue
            val tLow = e.title.lowercase()
            val matchTier = when {
                tLow == q -> 0
                tLow.startsWith(q) -> 1
                e.titleKm.isNotEmpty() && e.titleKm.contains(q, ignoreCase = true) -> 1
                tLow.contains(q) -> 2
                e.searchKey.contains(q) -> 3
                else -> continue
            }
            val dist = MapPoiHelper.distanceMeters(refLat, refLng, e.lat, e.lng)
            scored.add(Triple(matchTier, dist, e))
        }
        if (scored.isEmpty()) return emptyList()

        scored.sortWith(compareBy<Triple<Int, Double, NationwideSearchEntry>> { it.first }.thenBy { it.second })
        val seen = HashSet<String>(limit * 2)
        val out = ArrayList<MapSearchResult>(limit)
        for ((_, dist, e) in scored) {
            val dedup = "${e.areaId}|${e.title.lowercase()}|${e.kind}"
            if (!seen.add(dedup)) continue
            out.add(
                MapSearchResult(
                    id = e.id,
                    title = e.title,
                    subtitle = e.subtitle,
                    lat = e.lat,
                    lng = e.lng,
                    kind = e.kind,
                    distanceLabel = MapPoiHelper.formatDistance(dist),
                    hours = e.hours,
                ),
            )
            if (out.size >= limit) break
        }
        return out
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun fromEntries(entries: List<NationwideSearchEntry>): NationwideSearchIndex =
            NationwideSearchIndex(entries)

        fun loadFromAssets(context: Context): NationwideSearchIndex {
            val all = ArrayList<NationwideSearchEntry>(12_000)
            for (area in FeaturedAreaRegistry.areas) {
                val aid = area.areaId
                val aName = area.name

                // 1. Offline OSM POIs (cafes, pagodas, pharmacies, fuel, markets, banks, ATMs, hotels)
                MapPackManager.readPackText(context, aid, "pois.json")?.let { raw ->
                    val pois = MapPoiHelper.parsePoisJson(raw)
                    for (poi in pois) {
                        if (poi.n.isBlank()) continue
                        val catLabel = poi.category?.labelEn ?: poi.c
                        all.add(
                            NationwideSearchEntry(
                                id = "nw_poi_${aid}_${poi.id}",
                                areaId = aid,
                                areaName = aName,
                                title = poi.n,
                                titleKm = poi.nk.orEmpty(),
                                subtitle = "$aName  $catLabel",
                                kind = "poi",
                                lat = poi.lat,
                                lng = poi.lng,
                                hours = poi.oh,
                            ),
                        )
                    }
                }

                // 2. Named buildings & landmarks from search_index.json
                MapPackManager.readPackText(context, aid, "search_index.json")?.let { raw ->
                    runCatching {
                        val list = json.decodeFromString<List<NamedBuildingEntry>>(raw)
                        for (b in list) {
                            if (b.n.isBlank()) continue
                            val kindCap = b.k.replaceFirstChar { it.uppercase() }
                            all.add(
                                NationwideSearchEntry(
                                    id = "nw_b_${aid}_${b.bid}",
                                    areaId = aid,
                                    areaName = aName,
                                    title = b.n,
                                    subtitle = "$aName  $kindCap  ${b.h.roundToInt()} m",
                                    kind = "building",
                                    lat = b.lat,
                                    lng = b.lng,
                                ),
                            )
                        }
                    }
                }

                // 3. Distinct street names per city/province
                MapPackManager.readPackText(context, aid, "street_labels.json")?.let { raw ->
                    runCatching {
                        val arr = json.parseToJsonElement(raw).jsonArray
                        val seenSt = HashSet<String>(128)
                        for (el in arr) {
                            val obj = el.jsonObject
                            val name = obj["n"]?.jsonPrimitive?.content?.trim().orEmpty()
                            if (name.length < 2 || !seenSt.add(name.lowercase())) continue
                            val lat = obj["lat"]?.jsonPrimitive?.doubleOrNull ?: continue
                            val lng = obj["lng"]?.jsonPrimitive?.doubleOrNull ?: continue
                            all.add(
                                NationwideSearchEntry(
                                    id = "nw_st_${aid}_${seenSt.size}",
                                    areaId = aid,
                                    areaName = aName,
                                    title = name,
                                    subtitle = "$aName  Street",
                                    kind = "street",
                                    lat = lat,
                                    lng = lng,
                                ),
                            )
                        }
                    }
                }
            }
            return NationwideSearchIndex(all)
        }
    }
}
