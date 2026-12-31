package com.example.travelapp.feature.featuredmap

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.navigation.FeaturedArea3DRoute
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.feature.map.readLastKnownLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

data class SelectedBuildingInfo(
    val bid: String,
    val name: String,
    val archetype: String,
    val heightMeters: Double,
    val floors: Int,
    val isMeasuredHeight: Boolean,
    val lat: Double,
    val lng: Double,
    val highlightGeoJson: String,
    val matchedPlaceId: Long? = null,
)

data class MapSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val kind: String,
    val placeId: Long? = null,
    val buildingBid: String? = null,
)

data class FeaturedArea3DUiState(
    val activeAreaId: String = "phnom_penh",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val geoData: FeaturedAreaGeoData? = null,
    val places: List<Place> = emptyList(),
    val selectedPlaceId: Long? = null,
    val selectedBuilding: SelectedBuildingInfo? = null,
    val activeRoute: ActiveRoadRoute? = null,
    val selectedAvatar: TravelAvatar = TravelAvatar.MOTOR,
    val userLocation: RoutePoint? = null,
    val userBearingDeg: Float = 0f,
    val liveSpeedKmh: Double = 0.0,
    val activeSpeedLimitKmh: Int? = null,
    val isSimulating: Boolean = false,
    val showStreetSigns: Boolean = true,
    val showDrivingSigns: Boolean = true,
    val voiceEnabled: Boolean = true,
    val graphicsQuality: MapGraphicsQuality = MapGraphicsQuality.HIGH,
    val slopedBridges3d: Boolean = true,
    val bridgeHeight: MapBridgeHeight = MapBridgeHeight.REAL,
    val showParkTrees: Boolean = true,
    val showShadows: Boolean = true,
    val showAtmosphere: Boolean = true,
    val homeLocation: RoutePoint? = null,
    val followUser: Boolean = false,
    val cameraMode: FeaturedCameraMode = FeaturedCameraMode.VIEW_3D,
    val mapStyleMode: FeaturedMapStyleMode = FeaturedMapStyleMode.VECTOR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val showKhrPrimary: Boolean = false,
    val initialPlaceId: Long? = null,
    val initialLat: Double? = null,
    val initialLng: Double? = null,
) {
    val is3DEnabled: Boolean
        get() = cameraMode != FeaturedCameraMode.VIEW_2D

    val selectedPlace: Place?
        get() = places.firstOrNull { it.id == selectedPlaceId }
}

private data class FeaturedLocalControls(
    val activeAreaId: String = "phnom_penh",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val geoData: FeaturedAreaGeoData? = null,
    val selectedPlaceId: Long? = null,
    val selectedBuilding: SelectedBuildingInfo? = null,
    val activeRoute: ActiveRoadRoute? = null,
    val selectedAvatar: TravelAvatar = TravelAvatar.MOTOR,
    val userLocation: RoutePoint? = null,
    val userBearingDeg: Float = 0f,
    val liveSpeedKmh: Double = 0.0,
    val activeSpeedLimitKmh: Int? = null,
    val isSimulating: Boolean = false,
    val showStreetSigns: Boolean = true,
    val showDrivingSigns: Boolean = true,
    val voiceEnabled: Boolean = true,
    val graphicsQuality: MapGraphicsQuality = MapGraphicsQuality.HIGH,
    val slopedBridges3d: Boolean = true,
    val bridgeHeight: MapBridgeHeight = MapBridgeHeight.REAL,
    val showParkTrees: Boolean = true,
    val showShadows: Boolean = true,
    val showAtmosphere: Boolean = true,
    val homeLocation: RoutePoint? = null,
    val followUser: Boolean = false,
    val cameraMode: FeaturedCameraMode = FeaturedCameraMode.VIEW_3D,
    val mapStyleMode: FeaturedMapStyleMode = FeaturedMapStyleMode.VECTOR,
)

private object FeaturedAreaCache {
    val areas = HashMap<String, FeaturedAreaGeoData>(2)
}

@HiltViewModel
class FeaturedArea3DViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val routeArgs = runCatching { savedStateHandle.toRoute<FeaturedArea3DRoute>() }.getOrNull()

    // Synchronously read cached GPS so frame 1 opens in the user's ACTUAL city!
    private val cachedGps = readLastKnownLocation(context)?.let { RoutePoint(it.latitude, it.longitude) }
    private val startingAreaId = routeArgs?.areaId
        ?: run {
            val lat = routeArgs?.initialLat
            val lng = routeArgs?.initialLng
            if (lat != null && lng != null) FeaturedAreaRegistry.areaFor(lat, lng) else null
        }
        ?: cachedGps?.let { FeaturedAreaRegistry.areaFor(it.lat, it.lng) }
        ?: DEFAULT_AREA_ID

    private val controls = MutableStateFlow(
        FeaturedLocalControls(
            activeAreaId = startingAreaId,
            selectedPlaceId = routeArgs?.initialPlaceId,
            userLocation = cachedGps,
            homeLocation = loadSavedHome(startingAreaId),
            showStreetSigns = prefs.getBoolean("show_street_signs", true),
            showDrivingSigns = prefs.getBoolean("show_driving_signs", true),
            voiceEnabled = prefs.getBoolean("voice_enabled", true),
            graphicsQuality = runCatching {
                MapGraphicsQuality.valueOf(prefs.getString("graphics_quality", MapGraphicsQuality.HIGH.name)!!)
            }.getOrDefault(MapGraphicsQuality.HIGH),
            slopedBridges3d = prefs.getBoolean("sloped_bridges_3d", true),
            bridgeHeight = runCatching {
                MapBridgeHeight.valueOf(prefs.getString("bridge_height", MapBridgeHeight.REAL.name)!!)
            }.getOrDefault(MapBridgeHeight.REAL),
            showParkTrees = prefs.getBoolean("show_park_trees", true),
            showShadows = prefs.getBoolean("show_shadows", true),
            showAtmosphere = prefs.getBoolean("show_atmosphere", true),
            mapStyleMode = runCatching {
                FeaturedMapStyleMode.valueOf(prefs.getString("map_style_mode", FeaturedMapStyleMode.VECTOR.name)!!)
            }.getOrDefault(FeaturedMapStyleMode.VECTOR),
        ),
    )

    private var offRouteSinceMs: Long = 0L

    val uiState: StateFlow<FeaturedArea3DUiState> = combine(
        getPlacesUseCase.observeAll(),
        getUserPreferencesUseCase(),
        controls,
    ) { allPlaces, userPrefs, local ->
        val areaInfo = FeaturedAreaRegistry.getArea(local.activeAreaId)
        val areaPlaces = allPlaces.filter { place ->
            val bounds = local.geoData?.manifest?.bounds
            if (bounds != null) {
                place.latitude in bounds.south..bounds.north &&
                    place.longitude in bounds.west..bounds.east
            } else {
                areaInfo == null || place.provinceId == areaInfo.provinceId
            }
        }
        FeaturedArea3DUiState(
            activeAreaId = local.activeAreaId,
            isLoading = local.isLoading,
            errorMessage = local.errorMessage,
            geoData = local.geoData,
            places = areaPlaces,
            selectedPlaceId = local.selectedPlaceId,
            selectedBuilding = local.selectedBuilding,
            activeRoute = local.activeRoute,
            selectedAvatar = local.selectedAvatar,
            userLocation = local.userLocation,
            userBearingDeg = local.userBearingDeg,
            liveSpeedKmh = local.liveSpeedKmh,
            activeSpeedLimitKmh = local.activeSpeedLimitKmh,
            isSimulating = local.isSimulating,
            showStreetSigns = local.showStreetSigns,
            showDrivingSigns = local.showDrivingSigns,
            voiceEnabled = local.voiceEnabled,
            graphicsQuality = local.graphicsQuality,
            slopedBridges3d = local.slopedBridges3d,
            bridgeHeight = local.bridgeHeight,
            showParkTrees = local.showParkTrees,
            showShadows = local.showShadows,
            showAtmosphere = local.showAtmosphere,
            homeLocation = local.homeLocation,
            followUser = local.followUser,
            cameraMode = local.cameraMode,
            mapStyleMode = local.mapStyleMode,
            themeMode = userPrefs.themeMode,
            showKhrPrimary = userPrefs.showKhrPrimary,
            initialPlaceId = routeArgs?.initialPlaceId,
            initialLat = routeArgs?.initialLat,
            initialLng = routeArgs?.initialLng,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FeaturedArea3DUiState(
            activeAreaId = startingAreaId,
            userLocation = cachedGps,
            homeLocation = loadSavedHome(startingAreaId),
        ),
    )

    init {
        loadArea(startingAreaId)
    }

    private fun loadSavedHome(areaId: String): RoutePoint? {
        val raw = prefs.getString("home_$areaId", null) ?: return null
        val parts = raw.split(',')
        val lat = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
        val lng = parts.getOrNull(1)?.toDoubleOrNull() ?: return null
        return RoutePoint(lat, lng)
    }

    private fun saveHome(areaId: String, lat: Double, lng: Double) {
        prefs.edit().putString("home_$areaId", "$lat,$lng").apply()
    }

    private fun ensureMbtilesFile(areaId: String): File {
        val outDir = File(context.filesDir, "maps").apply { mkdirs() }
        val outFile = File(outDir, "${areaId}_v$MBTILES_VERSION.mbtiles")
        if (!outFile.exists() || outFile.length() == 0L) {
            // Remove older versions for this city to save device storage
            outDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("${areaId}_v") && f.name != outFile.name) {
                    f.delete()
                }
            }
            val tmpFile = File(outDir, "${outFile.name}.tmp")
            context.assets.open("maps/$areaId/tiles.mbtiles").use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
        }
        return outFile
    }

    fun onSwitchArea(areaId: String) {
        if (areaId == controls.value.activeAreaId && controls.value.geoData?.manifest?.id == areaId) return
        controls.value = controls.value.copy(
            activeAreaId = areaId,
            selectedPlaceId = null,
            selectedBuilding = null,
            activeRoute = null,
            homeLocation = loadSavedHome(areaId),
        )
        loadArea(areaId)
    }

    private fun loadArea(areaId: String) {
        val cached = FeaturedAreaCache.areas[areaId]
        if (cached != null) {
            controls.value = controls.value.copy(
                isLoading = false,
                geoData = cached,
                errorMessage = null,
            )
            return
        }
        viewModelScope.launch {
            controls.value = controls.value.copy(isLoading = true, errorMessage = null)
            // Phase 1 (< 150 ms after first copy): show 3D map IMMEDIATELY with tiny metadata + labels + real OSM signs!
            val fastResult = withContext(Dispatchers.IO) {
                runCatching {
                    val base = "maps/$areaId"
                    val mbtilesFile = ensureMbtilesFile(areaId)
                    val manifestRaw = context.assets.open("$base/manifest.json").bufferedReader().use { it.readText() }
                    val manifest = FeaturedArea3DStyle.json.decodeFromString<FeaturedAreaManifest>(manifestRaw)

                    val labelsRaw = runCatching {
                        context.assets.open("$base/street_labels.json").bufferedReader().use { it.readText() }
                    }.getOrDefault("[]")
                    val labels = FeaturedRoadRouter.parseStreetLabels(labelsRaw)

                    val realSignsRaw = runCatching {
                        context.assets.open("$base/road_signs.json").bufferedReader().use { it.readText() }
                    }.getOrDefault("[]")
                    val realSigns = FeaturedRoadRouter.parseRealOsmSigns(realSignsRaw)

                    FeaturedAreaGeoData(
                        manifest = manifest,
                        mbtilesPath = mbtilesFile.absolutePath,
                        namedBuildings = emptyList(),
                        roadRouter = FeaturedRoadRouter.empty(),
                        roadSigns = labels,
                        drivingSigns = realSigns,
                        trafficLightsGeoJson = FeaturedRoadRouter.buildRealTrafficLightsGeoJson(realSigns),
                        crosswalksGeoJson = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
                        treesGeoJson = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
                    )
                }
            }
            val baseData = fastResult.getOrElse { err ->
                controls.value = controls.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to load map tiles",
                )
                return@launch
            }
            if (controls.value.activeAreaId == areaId) {
                controls.value = controls.value.copy(
                    isLoading = false,
                    geoData = baseData,
                    errorMessage = null,
                )
            }

            // Phase 2 (background, zero UI block): load search index + fast binary A* routing graph!
            val enriched = withContext(Dispatchers.IO) {
                val base = "maps/$areaId"
                val namedRaw = runCatching {
                    context.assets.open("$base/search_index.json").bufferedReader().use { it.readText() }
                }.getOrDefault("[]")
                val named = runCatching {
                    FeaturedArea3DStyle.json.decodeFromString<List<NamedBuildingEntry>>(namedRaw)
                }.getOrDefault(emptyList())

                val router = runCatching {
                    context.assets.open("$base/routing_graph.bin").use { FeaturedRoadRouter.fromBinaryStream(it) }
                }.getOrElse {
                    // Fallback strictly if binary graph is ever missing
                    runCatching {
                        val raw = context.assets.open("$base/roads.geojson").bufferedReader().use { r -> r.readText() }
                        FeaturedRoadRouter.fromGeoJson(raw)
                    }.getOrDefault(FeaturedRoadRouter.empty())
                }

                val treesRaw = runCatching {
                    context.assets.open("$base/trees_3d.geojson").bufferedReader().use { it.readText() }
                }.getOrDefault(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)

                val bridgesBin = runCatching {
                    context.assets.open("$base/bridges_3d.bin").use { it.readBytes() }
                }.getOrNull()

                baseData.copy(
                    namedBuildings = named,
                    roadRouter = router,
                    treesGeoJson = treesRaw,
                    bridgesMeshBytes = bridgesBin,
                ).also { FeaturedAreaCache.areas[areaId] = it }
            }
            if (controls.value.activeAreaId == areaId) {
                controls.value = controls.value.copy(geoData = enriched)
            }
        }
    }

    fun search(query: String): List<MapSearchResult> {
        val q = query.trim().lowercase()
        val state = uiState.value
        val results = ArrayList<MapSearchResult>(24)

        state.homeLocation?.let { home ->
            if (q.isEmpty() || "home".contains(q) || "house".contains(q) || "ផ្ទះ".contains(q) || "家".contains(q)) {
                results.add(
                    MapSearchResult(
                        id = "home",
                        title = "My House",
                        subtitle = "Saved home pin",
                        lat = home.lat,
                        lng = home.lng,
                        kind = "home",
                    ),
                )
            }
        }

        state.places
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || (it.nameKm?.contains(q, ignoreCase = true) == true) }
            .take(6)
            .forEach { place ->
                results.add(
                    MapSearchResult(
                        id = "p_${place.id}",
                        title = place.name,
                        subtitle = place.category.label,
                        lat = place.latitude,
                        lng = place.longitude,
                        kind = "place",
                        placeId = place.id,
                    ),
                )
            }

        state.geoData?.manifest?.spots.orEmpty()
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.nameKm.contains(q, ignoreCase = true) }
            .take(6)
            .forEach { spot ->
                if (results.none { it.title.equals(spot.name, ignoreCase = true) }) {
                    results.add(
                        MapSearchResult(
                            id = "s_${spot.id}",
                            title = spot.name,
                            subtitle = "District",
                            lat = spot.lat,
                            lng = spot.lng,
                            kind = "spot",
                        ),
                    )
                }
            }

        if (q.isNotEmpty()) {
            state.geoData?.namedBuildings.orEmpty()
                .asSequence()
                .filter { it.n.lowercase().contains(q) }
                .sortedByDescending { it.h }
                .take(12)
                .forEach { b ->
                    results.add(
                        MapSearchResult(
                            id = "b_${b.bid}",
                            title = b.n,
                            subtitle = "${b.k.replaceFirstChar { it.uppercase() }}  ${b.h} m",
                            lat = b.lat,
                            lng = b.lng,
                            kind = "building",
                            buildingBid = b.bid,
                        ),
                    )
                }
        }
        return results
    }

    fun onSetCameraMode(mode: FeaturedCameraMode) {
        controls.value = controls.value.copy(cameraMode = mode)
    }

    fun onSetMapStyleMode(mode: FeaturedMapStyleMode) {
        prefs.edit().putString("map_style_mode", mode.name).apply()
        controls.value = controls.value.copy(mapStyleMode = mode)
    }

    fun onCycleCameraMode() {
        val next = when (controls.value.cameraMode) {
            FeaturedCameraMode.VIEW_3D -> FeaturedCameraMode.FIRST_PERSON
            FeaturedCameraMode.FIRST_PERSON -> FeaturedCameraMode.VIEW_2D
            FeaturedCameraMode.VIEW_2D -> FeaturedCameraMode.VIEW_3D
        }
        onSetCameraMode(next)
    }

    fun onSelectAvatar(avatar: TravelAvatar) {
        controls.value = controls.value.copy(selectedAvatar = avatar)
    }

    fun onSetHomeLocation(lat: Double, lng: Double) {
        val areaId = controls.value.activeAreaId
        saveHome(areaId, lat, lng)
        controls.value = controls.value.copy(homeLocation = RoutePoint(lat, lng))
    }

    fun onSetShowStreetSigns(enabled: Boolean) {
        prefs.edit().putBoolean("show_street_signs", enabled).apply()
        controls.value = controls.value.copy(showStreetSigns = enabled)
    }

    fun onSetShowDrivingSigns(enabled: Boolean) {
        prefs.edit().putBoolean("show_driving_signs", enabled).apply()
        controls.value = controls.value.copy(showDrivingSigns = enabled)
    }

    fun onSetVoiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("voice_enabled", enabled).apply()
        controls.value = controls.value.copy(voiceEnabled = enabled)
    }

    fun onSetGraphicsQuality(quality: MapGraphicsQuality) {
        val (bridges, trees, shadows, atmo) = when (quality) {
            MapGraphicsQuality.LOW -> arrayOf(false, false, false, false)
            MapGraphicsQuality.BALANCED -> arrayOf(true, true, false, true)
            MapGraphicsQuality.HIGH -> arrayOf(true, true, true, true)
            MapGraphicsQuality.CUSTOM -> {
                val c = controls.value
                arrayOf(c.slopedBridges3d, c.showParkTrees, c.showShadows, c.showAtmosphere)
            }
        }
        prefs.edit()
            .putString("graphics_quality", quality.name)
            .putBoolean("sloped_bridges_3d", bridges)
            .putBoolean("show_park_trees", trees)
            .putBoolean("show_shadows", shadows)
            .putBoolean("show_atmosphere", atmo)
            .apply()
        controls.value = controls.value.copy(
            graphicsQuality = quality,
            slopedBridges3d = bridges,
            showParkTrees = trees,
            showShadows = shadows,
            showAtmosphere = atmo,
        )
    }

    fun onSetSlopedBridges3d(enabled: Boolean) {
        prefs.edit()
            .putBoolean("sloped_bridges_3d", enabled)
            .putString("graphics_quality", MapGraphicsQuality.CUSTOM.name)
            .apply()
        controls.value = controls.value.copy(
            slopedBridges3d = enabled,
            graphicsQuality = MapGraphicsQuality.CUSTOM,
        )
    }

    fun onSetBridgeHeight(height: MapBridgeHeight) {
        prefs.edit().putString("bridge_height", height.name).apply()
        controls.value = controls.value.copy(bridgeHeight = height)
    }

    fun onSetShowParkTrees(enabled: Boolean) {
        prefs.edit()
            .putBoolean("show_park_trees", enabled)
            .putString("graphics_quality", MapGraphicsQuality.CUSTOM.name)
            .apply()
        controls.value = controls.value.copy(
            showParkTrees = enabled,
            graphicsQuality = MapGraphicsQuality.CUSTOM,
        )
    }

    fun onSetShowShadows(enabled: Boolean) {
        prefs.edit()
            .putBoolean("show_shadows", enabled)
            .putString("graphics_quality", MapGraphicsQuality.CUSTOM.name)
            .apply()
        controls.value = controls.value.copy(
            showShadows = enabled,
            graphicsQuality = MapGraphicsQuality.CUSTOM,
        )
    }

    fun onSetShowAtmosphere(enabled: Boolean) {
        prefs.edit()
            .putBoolean("show_atmosphere", enabled)
            .putString("graphics_quality", MapGraphicsQuality.CUSTOM.name)
            .apply()
        controls.value = controls.value.copy(
            showAtmosphere = enabled,
            graphicsQuality = MapGraphicsQuality.CUSTOM,
        )
    }

    fun onSetFollowUser(follow: Boolean) {
        controls.value = controls.value.copy(followUser = follow)
    }

    fun onToggleSimulate() {
        val cur = controls.value
        val next = !cur.isSimulating
        controls.value = cur.copy(isSimulating = next, followUser = if (next) true else cur.followUser)
    }

    fun onUpdateUserLocation(lat: Double, lng: Double, bearingDeg: Float? = null, speedMps: Float? = null) {
        val cur = controls.value
        val route = cur.activeRoute
        val rawKmh = if (speedMps != null && speedMps >= 0.4f) speedMps * 3.6 else 0.0
        val smoothedKmh = if (rawKmh > 0.0) {
            if (cur.liveSpeedKmh <= 0.5) rawKmh else (0.35 * rawKmh + 0.65 * cur.liveSpeedKmh)
        } else {
            cur.liveSpeedKmh * 0.7
        }

        val snap = route?.snapToRoute(lat, lng)
        val finalLat = if (snap != null && snap.distanceFromRouteMeters < 35.0) snap.snappedLat else lat
        val finalLng = if (snap != null && snap.distanceFromRouteMeters < 35.0) snap.snappedLng else lng
        val nextBearing = bearingDeg
            ?: snap?.segmentBearingDeg?.toFloat()
            ?: cur.activeRoute?.startBearingDeg?.toFloat()
            ?: cur.userBearingDeg

        val nearLimit = cur.geoData?.drivingSigns
            ?.firstOrNull {
                it.kind == DrivingSignKind.SPEED && it.value > 0 &&
                    FeaturedRoadRouter.distanceMeters(finalLat, finalLng, it.lat, it.lng) < 120.0
            }?.value

        controls.value = cur.copy(
            userLocation = RoutePoint(finalLat, finalLng),
            userBearingDeg = nextBearing,
            liveSpeedKmh = if (smoothedKmh < 0.8) 0.0 else smoothedKmh,
            activeSpeedLimitKmh = nearLimit,
        )

        if (route != null && !cur.isSimulating && route.usedLiveGps && snap != null) {
            val now = System.currentTimeMillis()
            if (snap.distanceFromRouteMeters > 35.0) {
                if (offRouteSinceMs == 0L) offRouteSinceMs = now
                else if (now - offRouteSinceMs >= 4_000L) {
                    offRouteSinceMs = 0L
                    onStartNavigation(route.destLat, route.destLng, route.destinationName, lat, lng)
                }
            } else {
                offRouteSinceMs = 0L
            }
        }
    }

    fun onSelectPlace(placeId: Long?) {
        controls.value = controls.value.copy(
            selectedPlaceId = placeId,
            selectedBuilding = if (placeId != null) null else controls.value.selectedBuilding,
        )
    }

    fun onSelectBuilding(info: SelectedBuildingInfo) {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = info,
        )
    }

    fun onSelectNamedBuilding(entry: NamedBuildingEntry) {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = SelectedBuildingInfo(
                bid = entry.bid,
                name = entry.n,
                archetype = entry.k,
                heightMeters = entry.h,
                floors = entry.fl,
                isMeasuredHeight = entry.hs == "osm",
                lat = entry.lat,
                lng = entry.lng,
                highlightGeoJson = FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION,
            ),
        )
    }

    fun onStartNavigation(
        destLat: Double,
        destLng: Double,
        destName: String,
        fallbackStartLat: Double,
        fallbackStartLng: Double,
    ) {
        val geo = controls.value.geoData ?: return
        val bounds = geo.manifest.bounds
        val gps = controls.value.userLocation
        val gpsInsideArea = gps != null &&
            gps.lat in bounds.south..bounds.north &&
            gps.lng in bounds.west..bounds.east

        val startLat = if (gpsInsideArea) gps.lat else (controls.value.homeLocation?.lat ?: fallbackStartLat)
        val startLng = if (gpsInsideArea) gps.lng else (controls.value.homeLocation?.lng ?: fallbackStartLng)

        viewModelScope.launch {
            val route = withContext(Dispatchers.Default) {
                geo.roadRouter.route(
                    startLat = startLat,
                    startLng = startLng,
                    endLat = destLat,
                    endLng = destLng,
                    destinationName = destName,
                    usedLiveGps = gpsInsideArea,
                )
            }
            controls.value = controls.value.copy(
                activeRoute = route,
                userBearingDeg = route.startBearingDeg.toFloat(),
                followUser = true,
                selectedPlaceId = null,
                selectedBuilding = null,
                cameraMode = FeaturedCameraMode.VIEW_3D,
            )
        }
    }

    fun onStopNavigation() {
        offRouteSinceMs = 0L
        controls.value = controls.value.copy(activeRoute = null, followUser = false, isSimulating = false, liveSpeedKmh = 0.0)
    }

    fun onClearSelection() {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = null,
        )
    }

    private companion object {
        const val PREFS_NAME = "featured_3d_prefs"
        const val DEFAULT_AREA_ID = "phnom_penh"
        const val MBTILES_VERSION = 11
    }
}
