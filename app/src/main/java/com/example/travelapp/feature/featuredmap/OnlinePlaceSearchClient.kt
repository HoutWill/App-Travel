package com.example.travelapp.feature.featuredmap

import com.example.travelapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class OnlineSearchResult(
    val id: String,
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val source: String, // "Google" or "Online"
    val rating: Double? = null,
)

/**
 * Hybrid online place search client for Tov Na Map Search.
 * - Uses Google Places API (New) automatically when GOOGLE_PLACES_API_KEY is set in local.properties.
 * - Falls back seamlessly to free live Photon (OpenStreetMap) autocomplete so online search works
 *   out-of-the-box with zero API key or billing setup.
 */
object OnlinePlaceSearchClient {
    private const val TIMEOUT_MS = 4500
    // Cambodia bounding box (minLon, minLat, maxLon, maxLat)
    private const val KH_BBOX = "102.30,9.90,107.70,14.75"
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun search(
        query: String,
        biasLat: Double,
        biasLng: Double,
        limit: Int = 8,
    ): List<OnlineSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val googleKey = BuildConfig.GOOGLE_PLACES_API_KEY.trim()
        if (googleKey.isNotEmpty()) {
            val googleResults = runCatching {
                queryGooglePlacesNew(trimmed, biasLat, biasLng, limit, googleKey)
            }.getOrDefault(emptyList())
            if (googleResults.isNotEmpty()) return@withContext googleResults
        }

        runCatching {
            queryPhoton(trimmed, biasLat, biasLng, limit)
        }.getOrDefault(emptyList())
    }

    private fun queryGooglePlacesNew(
        query: String,
        biasLat: Double,
        biasLng: Double,
        limit: Int,
        apiKey: String,
    ): List<OnlineSearchResult> {
        val url = URL("https://places.googleapis.com/v1/places:searchText")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("X-Goog-Api-Key", apiKey)
            setRequestProperty(
                "X-Goog-FieldMask",
                "places.id,places.displayName,places.formattedAddress,places.location,places.primaryTypeDisplayName,places.rating",
            )
        }
        return try {
            val body = buildJsonObject {
                put("textQuery", query)
                put("maxResultCount", limit.coerceIn(1, 15))
                put("regionCode", "KH")
                putJsonObject("locationBias") {
                    putJsonObject("circle") {
                        putJsonObject("center") {
                            put("latitude", biasLat)
                            put("longitude", biasLng)
                        }
                        put("radius", 30000.0)
                    }
                }
            }.toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return emptyList()
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseGooglePlacesJson(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun queryPhoton(
        query: String,
        biasLat: Double,
        biasLng: Double,
        limit: Int,
    ): List<OnlineSearchResult> {
        val enc = URLEncoder.encode(query, "UTF-8")
        val urlStr = String.format(
            Locale.US,
            "https://photon.komoot.io/api/?q=%s&lat=%.5f&lon=%.5f&limit=%d&bbox=%s&lang=en",
            enc, biasLat, biasLng, limit.coerceIn(1, 15), KH_BBOX,
        )
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "TovNaTravelApp/1.0")
        }
        return try {
            if (conn.responseCode !in 200..299) return emptyList()
            val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            parsePhotonJson(text)
        } finally {
            conn.disconnect()
        }
    }

    internal fun parseGooglePlacesJson(raw: String): List<OnlineSearchResult> {
        val root = json.parseToJsonElement(raw).jsonObject
        val places = root["places"]?.jsonArray ?: return emptyList()
        val out = ArrayList<OnlineSearchResult>(places.size)
        for (el in places) {
            val p = el as? JsonObject ?: continue
            val name = p["displayName"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val loc = p["location"]?.jsonObject ?: continue
            val lat = loc["latitude"]?.jsonPrimitive?.doubleOrNull ?: continue
            val lng = loc["longitude"]?.jsonPrimitive?.doubleOrNull ?: continue
            if (name.isEmpty()) continue
            val id = p["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "${lat}_$lng"
            val typeLabel = p["primaryTypeDisplayName"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val addr = p["formattedAddress"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val rating = p["rating"]?.jsonPrimitive?.doubleOrNull
            val subParts = listOfNotNull(
                typeLabel.ifBlank { null },
                rating?.let { String.format(Locale.US, "%.1f stars", it) },
                addr.substringBefore(", Cambodia").ifBlank { null },
            )
            out.add(
                OnlineSearchResult(
                    id = "g_$id",
                    name = name,
                    subtitle = subParts.joinToString("  ").ifBlank { "Google Place" },
                    lat = lat,
                    lng = lng,
                    source = "Google",
                    rating = rating,
                ),
            )
        }
        return out
    }

    internal fun parsePhotonJson(raw: String): List<OnlineSearchResult> {
        val root = json.parseToJsonElement(raw).jsonObject
        val feats = root["features"]?.jsonArray ?: return emptyList()
        val out = ArrayList<OnlineSearchResult>(feats.size)
        val seen = HashSet<String>()
        for (i in feats.indices) {
            val f = feats[i] as? JsonObject ?: continue
            val coords = f["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: continue
            if (coords.size < 2) continue
            val lng = coords[0].jsonPrimitive.doubleOrNull ?: continue
            val lat = coords[1].jsonPrimitive.doubleOrNull ?: continue

            val props = f["properties"]?.jsonObject ?: continue
            val name = props["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (name.isEmpty()) continue
            val dedup = "${name.lowercase()}_${(lat * 1000).toInt()}_${(lng * 1000).toInt()}"
            if (!seen.add(dedup)) continue

            val osmVal = props["osm_value"]?.jsonPrimitive?.contentOrNull.orEmpty()
                .replace('_', ' ')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
            val city = props["city"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: props["state"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val street = props["street"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val sub = listOfNotNull(
                osmVal.ifBlank { null },
                street.ifBlank { null },
                city.ifBlank { null },
            ).joinToString("  ").ifBlank { "Cambodia" }

            val osmId = props["osm_id"]?.jsonPrimitive?.longOrNull ?: i.toLong()
            out.add(
                OnlineSearchResult(
                    id = "ph_$osmId",
                    name = name,
                    subtitle = sub,
                    lat = lat,
                    lng = lng,
                    source = "Online",
                ),
            )
        }
        return out
    }

    /** Merge online results into offline results, dropping near-duplicate names (~45 m). */
    fun mergeWithOffline(
        offline: List<MapSearchResult>,
        online: List<OnlineSearchResult>,
        refLat: Double,
        refLng: Double,
    ): List<MapSearchResult> {
        if (online.isEmpty()) return offline
        val out = ArrayList<MapSearchResult>(offline.size + online.size)
        out.addAll(offline)
        for (o in online) {
            val isDup = offline.any { ex ->
                ex.title.equals(o.name, ignoreCase = true) &&
                    MapPoiHelper.distanceMeters(ex.lat, ex.lng, o.lat, o.lng) < 45.0
            }
            if (!isDup) {
                val dist = MapPoiHelper.formatDistance(MapPoiHelper.distanceMeters(refLat, refLng, o.lat, o.lng))
                out.add(
                    MapSearchResult(
                        id = o.id,
                        title = o.name,
                        subtitle = "${o.source}  ${o.subtitle}",
                        lat = o.lat,
                        lng = o.lng,
                        kind = "online",
                        distanceLabel = dist,
                    ),
                )
            }
        }
        return out
    }
}
