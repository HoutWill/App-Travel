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
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs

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

data class DroppedPinInfo(
    val lat: Double,
    val lng: Double,
    val label: String,
    val isOutsideCity: Boolean = false,
)

data class SavedHomePlace(
    val lat: Double,
    val lng: Double,
    val label: String,
    val areaId: String?,
)

data class RouteOriginOverride(
    val label: String,
    val point: RoutePoint,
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
    val poiId: String? = null,
    val provinceId: String? = null,
    val distanceLabel: String = "",
    val hours: String? = null,
)

data class UpcomingRoadAlert(
    val kind: DrivingSignKind,
    val distanceMeters: Int,
    val speedKmh: Int = 0,
)

data class FeaturedArea3DUiState(
    val activeAreaId: String = "phnom_penh",
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val geoData: FeaturedAreaGeoData? = null,
    val places: List<Place> = emptyList(),
    val selectedPlaceId: Long? = null,
    val selectedBuilding: SelectedBuildingInfo? = null,
    val selectedPoi: MapPoiEntry? = null,
    val selectedProvince: CambodiaProvinceEntry? = null,
    val selectedPoiCategory: MapPoiCategory? = null,
    val recentSearches: List<String> = emptyList(),
    val cambodiaBasePath: String? = null,
    val cambodiaDemPath: String? = null,
    val cambodiaBuildingsPath: String? = null,
    val nationalDrivingSigns: List<DrivingSignPoint> = emptyList(),
    val droppedPin: DroppedPinInfo? = null,
    val activeRoute: ActiveRoadRoute? = null,
    val selectedAvatar: TravelAvatar = TravelAvatar.MOTOR,
    val userLocation: RoutePoint? = null,
    val userDisplayLocation: RoutePoint? = null,
    val userAccuracyMeters: Float = 0f,
    val userBearingDeg: Float = 0f,
    val liveSpeedKmh: Double = 0.0,
    val activeSpeedLimitKmh: Int? = null,
    val upcomingAlert: UpcomingRoadAlert? = null,
    val lastSnappedSegIndex: Int = 0,
    val lastSnappedT: Double = 0.0,
    val isSimulating: Boolean = false,
    val showStreetSigns: Boolean = true,
    val showDrivingSigns: Boolean = false,
    val voiceEnabled: Boolean = true,
    val avoidDirtRoads: Boolean = true,
    val graphicsQuality: MapGraphicsQuality = MapGraphicsQuality.HIGH,
    val showParkTrees: Boolean = true,
    val showShadows: Boolean = true,
    val showAtmosphere: Boolean = true,
    val timeOfDay: MapTimeOfDay = MapTimeOfDay.DAY,
    val showCityLights: Boolean = true,
    val showClouds: Boolean = false,
    val showSandAndDetails: Boolean = true,
    val showTraffic: Boolean = false,
    val showShopLabels: Boolean = true,
    val packCatalog: List<MapPackCatalogEntry> = MapPackManager.defaultCatalog,
    val packStates: Map<String, PackInstallState> = emptyMap(),
    val deviceProfile: DevicePerformanceProfile? = null,
    val homePlace: SavedHomePlace? = null,
    val isPickingHomeOnMap: Boolean = false,
    val routeOriginOverride: RouteOriginOverride? = null,
    val followUser: Boolean = false,
    val cameraMode: FeaturedCameraMode = FeaturedCameraMode.VIEW_3D,
    val mapStyleMode: FeaturedMapStyleMode = FeaturedMapStyleMode.VECTOR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val showKhrPrimary: Boolean = false,
    val initialPlaceId: Long? = null,
    val initialLat: Double? = null,
    val initialLng: Double? = null,
) {
    val homeLocation: RoutePoint?
        get() = homePlace?.let { RoutePoint(it.lat, it.lng) }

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
    val selectedPoi: MapPoiEntry? = null,
    val selectedProvince: CambodiaProvinceEntry? = null,
    val selectedPoiCategory: MapPoiCategory? = null,
    val recentSearches: List<String> = emptyList(),
    val cambodiaBasePath: String? = null,
    val cambodiaDemPath: String? = null,
    val cambodiaBuildingsPath: String? = null,
    val nationalDrivingSigns: List<DrivingSignPoint> = emptyList(),
    val droppedPin: DroppedPinInfo? = null,
    val activeRoute: ActiveRoadRoute? = null,
    val selectedAvatar: TravelAvatar = TravelAvatar.MOTOR,
    val userLocation: RoutePoint? = null,
    val userDisplayLocation: RoutePoint? = null,
    val userAccuracyMeters: Float = 0f,
    val userBearingDeg: Float = 0f,
    val liveSpeedKmh: Double = 0.0,
    val activeSpeedLimitKmh: Int? = null,
    val upcomingAlert: UpcomingRoadAlert? = null,
    val lastSnappedSegIndex: Int = 0,
    val lastSnappedT: Double = 0.0,
    val isSimulating: Boolean = false,
    val showStreetSigns: Boolean = true,
    val showDrivingSigns: Boolean = false,
    val voiceEnabled: Boolean = true,
    val avoidDirtRoads: Boolean = true,
    val graphicsQuality: MapGraphicsQuality = MapGraphicsQuality.HIGH,
    val showParkTrees: Boolean = true,
    val showShadows: Boolean = true,
    val showAtmosphere: Boolean = true,
    val timeOfDay: MapTimeOfDay = MapTimeOfDay.DAY,
    val showCityLights: Boolean = true,
    val showClouds: Boolean = false,
    val showSandAndDetails: Boolean = true,
    val showTraffic: Boolean = false,
    val showShopLabels: Boolean = true,
    val packCatalog: List<MapPackCatalogEntry> = MapPackManager.defaultCatalog,
    val packStates: Map<String, PackInstallState> = emptyMap(),
    val homePlace: SavedHomePlace? = null,
    val isPickingHomeOnMap: Boolean = false,
    val routeOriginOverride: RouteOriginOverride? = null,
    val followUser: Boolean = false,
    val cameraMode: FeaturedCameraMode = FeaturedCameraMode.VIEW_3D,
    val mapStyleMode: FeaturedMapStyleMode = FeaturedMapStyleMode.VECTOR,
)

private object FeaturedAreaCache {
    val areas = java.util.concurrent.ConcurrentHashMap<String, FeaturedAreaGeoData>(2)
}

@HiltViewModel
class FeaturedArea3DViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
) : ViewModel() {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val deviceProfile = DevicePerformanceDetector.detect(context)
    private val routeArgs = runCatching { savedStateHandle.toRoute<FeaturedArea3DRoute>() }.getOrNull()

    private val defaultQuality = deviceProfile.recommendedQuality
    private val savedQuality = runCatching {
        prefs.getString("graphics_quality", null)?.let { MapGraphicsQuality.valueOf(it) }
    }.getOrNull() ?: defaultQuality
    private val defaultTrees = savedQuality != MapGraphicsQuality.LOW
    private val defaultShadows = savedQuality == MapGraphicsQuality.HIGH
    private val defaultAtmo = savedQuality != MapGraphicsQuality.LOW

    private val lastLoc = readLastKnownLocation(context)
    private val cachedGps = lastLoc?.let { RoutePoint(it.latitude, it.longitude) }
    private val cachedAcc = lastLoc?.takeIf { it.hasAccuracy() }?.accuracy ?: 0f
    private val startingAreaId = routeArgs?.areaId
        ?: run {
            val lat = routeArgs?.initialLat
            val lng = routeArgs?.initialLng
            if (lat != null && lng != null) FeaturedAreaRegistry.areaFor(lat, lng) else null
        }
        ?: cachedGps?.let { FeaturedAreaRegistry.areaFor(it.lat, it.lng) }
        ?: DEFAULT_AREA_ID

    private val initialControls = FeaturedLocalControls(
        activeAreaId = startingAreaId,
        selectedPlaceId = routeArgs?.initialPlaceId,
        userLocation = cachedGps,
        userDisplayLocation = cachedGps,
        userAccuracyMeters = cachedAcc,
        homePlace = loadSavedHomeGlobal(startingAreaId),
        recentSearches = loadRecentSearches(),
        showStreetSigns = prefs.getBoolean("show_street_signs", true),
        showDrivingSigns = prefs.getBoolean("show_driving_signs", false),
        voiceEnabled = prefs.getBoolean("voice_enabled", true),
        avoidDirtRoads = prefs.getBoolean("avoid_dirt_roads", true),
        graphicsQuality = savedQuality,
        showParkTrees = prefs.getBoolean("show_park_trees", defaultTrees),
        showShadows = prefs.getBoolean("show_shadows", defaultShadows),
        showAtmosphere = prefs.getBoolean("show_atmosphere", defaultAtmo),
        timeOfDay = runCatching {
            MapTimeOfDay.valueOf(prefs.getString("time_of_day", null) ?: MapTimeOfDay.DAY.name)
        }.getOrDefault(MapTimeOfDay.DAY),
        showCityLights = prefs.getBoolean("show_city_lights", true),
        showClouds = prefs.getBoolean("show_clouds", false),
        showSandAndDetails = prefs.getBoolean("show_sand_details", true),
        showTraffic = false,
        showShopLabels = prefs.getBoolean("show_shop_labels", true),
        mapStyleMode = runCatching {
            FeaturedMapStyleMode.valueOf(prefs.getString("map_style_mode", null) ?: FeaturedMapStyleMode.VECTOR.name)
        }.getOrDefault(FeaturedMapStyleMode.VECTOR),
    )

    private val controls = MutableStateFlow(initialControls)

    private var offRouteSinceMs: Long = 0L
    private var lastGpsFixMs: Long = 0L
    private var lastAutoSwitchMs: Long = 0L
    private var pendingNavigateHomeAfterSwitch: Boolean = false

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
            selectedPoi = local.selectedPoi,
            selectedProvince = local.selectedProvince,
            selectedPoiCategory = local.selectedPoiCategory,
            recentSearches = local.recentSearches,
            cambodiaBasePath = local.cambodiaBasePath,
            cambodiaDemPath = local.cambodiaDemPath,
            cambodiaBuildingsPath = local.cambodiaBuildingsPath,
            nationalDrivingSigns = local.nationalDrivingSigns,
            droppedPin = local.droppedPin,
            activeRoute = local.activeRoute,
            selectedAvatar = local.selectedAvatar,
            userLocation = local.userLocation,
            userDisplayLocation = local.userDisplayLocation,
            userAccuracyMeters = local.userAccuracyMeters,
            userBearingDeg = local.userBearingDeg,
            liveSpeedKmh = local.liveSpeedKmh,
            activeSpeedLimitKmh = local.activeSpeedLimitKmh,
            upcomingAlert = local.upcomingAlert,
            lastSnappedSegIndex = local.lastSnappedSegIndex,
            lastSnappedT = local.lastSnappedT,
            isSimulating = local.isSimulating,
            showStreetSigns = local.showStreetSigns,
            showDrivingSigns = local.showDrivingSigns,
            voiceEnabled = local.voiceEnabled,
            avoidDirtRoads = local.avoidDirtRoads,
            graphicsQuality = local.graphicsQuality,
            showParkTrees = local.showParkTrees,
            showShadows = local.showShadows,
            showAtmosphere = local.showAtmosphere,
            timeOfDay = local.timeOfDay,
            showCityLights = local.showCityLights,
            showClouds = local.showClouds,
            showSandAndDetails = local.showSandAndDetails,
            showTraffic = local.showTraffic,
            showShopLabels = local.showShopLabels,
            packCatalog = local.packCatalog,
            packStates = local.packStates,
            deviceProfile = deviceProfile,
            homePlace = local.homePlace,
            isPickingHomeOnMap = local.isPickingHomeOnMap,
            routeOriginOverride = local.routeOriginOverride,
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
            userDisplayLocation = cachedGps,
            userAccuracyMeters = cachedAcc,
            homePlace = initialControls.homePlace,
            recentSearches = initialControls.recentSearches,
            showStreetSigns = initialControls.showStreetSigns,
            showDrivingSigns = initialControls.showDrivingSigns,
            voiceEnabled = initialControls.voiceEnabled,
            avoidDirtRoads = initialControls.avoidDirtRoads,
            graphicsQuality = initialControls.graphicsQuality,
            showParkTrees = initialControls.showParkTrees,
            showShadows = initialControls.showShadows,
            showAtmosphere = initialControls.showAtmosphere,
            timeOfDay = initialControls.timeOfDay,
            showCityLights = initialControls.showCityLights,
            showClouds = initialControls.showClouds,
            showSandAndDetails = initialControls.showSandAndDetails,
            showTraffic = initialControls.showTraffic,
            showShopLabels = initialControls.showShopLabels,
            packCatalog = initialControls.packCatalog,
            packStates = initialControls.packStates,
            deviceProfile = deviceProfile,
            mapStyleMode = initialControls.mapStyleMode,
        ),
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val baseFile = ensureAssetMbtiles("maps/cambodia_base.mbtiles", "cambodia_base_v$CAMBODIA_BASE_VERSION.mbtiles", "cambodia_base_v")
            val demFile = ensureAssetMbtiles("maps/cambodia_dem.mbtiles", "cambodia_dem_v$CAMBODIA_DEM_VERSION.mbtiles", "cambodia_dem_v")
            // Clean up legacy oversized buildings cache so low-end devices reclaim storage & RAM
            runCatching {
                File(context.filesDir, "maps").listFiles()?.forEach { f ->
                    if (f.name.startsWith("cambodia_buildings_v")) f.delete()
                }
            }
            val natSigns = runCatching {
                context.assets.open("maps/cambodia_road_signs.json").bufferedReader().use {
                    FeaturedRoadRouter.parseRealOsmSigns(it.readText())
                }
            }.getOrDefault(emptyList())
            val localStates = MapPackManager.inspectStates(context, MapPackManager.defaultCatalog)
            controls.value = controls.value.copy(
                cambodiaBasePath = baseFile?.absolutePath,
                cambodiaDemPath = demFile?.absolutePath,
                cambodiaBuildingsPath = null,
                nationalDrivingSigns = natSigns,
                packStates = localStates,
            )
            // Build nationwide offline search index lazily in background (~2.4 MB JSON across 32 packs)
            runCatching { NationwideSearchIndex.loadFromAssets(context) }.getOrNull()?.let { idx ->
                nationwideSearchIndex = idx
            }
        }
        loadArea(startingAreaId)
    }

    private fun ensureAssetMbtiles(assetPath: String, outName: String, cleanupPrefix: String): File? = runCatching {
        val outDir = File(context.filesDir, "maps").apply { mkdirs() }
        val outFile = File(outDir, outName)
        if (!outFile.exists() || outFile.length() == 0L) {
            outDir.listFiles()?.forEach { f ->
                if (f.name.startsWith(cleanupPrefix) && f.name != outFile.name) f.delete()
            }
            val tmpFile = File(outDir, "$outName.tmp")
            context.assets.open(assetPath).use { input ->
                FileOutputStream(tmpFile).use { output -> input.copyTo(output, bufferSize = 32 * 1024) }
            }
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
        }
        outFile
    }.getOrNull()

    private fun loadRecentSearches(): List<String> =
        prefs.getString("recent_searches", null)
            ?.split("\n")
            ?.map { it.trim() }
            ?.filter { it.length >= 2 }
            ?.take(10)
            .orEmpty()

    private fun saveRecentSearches(items: List<String>) {
        prefs.edit().putString("recent_searches", items.joinToString("\n")).apply()
    }

    private fun loadSavedHomeGlobal(fallbackAreaId: String): SavedHomePlace? {
        val raw = prefs.getString("home_global", null)
        if (!raw.isNullOrBlank()) {
            val parts = raw.split('|')
            val lat = parts.getOrNull(0)?.toDoubleOrNull()
            val lng = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat != null && lng != null) {
                val label = parts.getOrNull(2).orEmpty().ifBlank { "My House" }
                val area = parts.getOrNull(3)?.takeIf { it.isNotBlank() } ?: FeaturedAreaRegistry.areaFor(lat, lng)
                return SavedHomePlace(lat, lng, label, area)
            }
        }
        // Migrate legacy per-city home pin seamlessly
        for (aid in listOf(fallbackAreaId, "phnom_penh", "siem_reap")) {
            val leg = prefs.getString("home_$aid", null) ?: continue
            val parts = leg.split(',')
            val lat = parts.getOrNull(0)?.toDoubleOrNull() ?: continue
            val lng = parts.getOrNull(1)?.toDoubleOrNull() ?: continue
            return SavedHomePlace(lat, lng, "My House", aid)
        }
        return null
    }

    private fun saveHomeGlobal(place: SavedHomePlace) {
        val safeLabel = place.label.replace('|', ' ').trim().ifBlank { "My House" }
        prefs.edit()
            .putString("home_global", "${place.lat}|${place.lng}|$safeLabel|${place.areaId.orEmpty()}")
            .apply()
    }

    private fun ensureMbtilesFile(areaId: String): File {
        val packMbtiles = File(MapPackManager.packDir(context, areaId), "tiles.mbtiles")
        if (packMbtiles.exists() && packMbtiles.length() > 10_000L) {
            return packMbtiles
        }
        val outDir = File(context.filesDir, "maps").apply { mkdirs() }
        val outFile = File(outDir, "${areaId}_v$MBTILES_VERSION.mbtiles")
        if (!outFile.exists() || outFile.length() == 0L) {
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

    suspend fun ensurePeerMbtilesPath(areaId: String): String? = withContext(Dispatchers.IO) {
        runCatching { ensureMbtilesFile(areaId).absolutePath }.getOrNull()
    }

    fun onSwitchArea(areaId: String) {
        if (areaId == controls.value.activeAreaId && controls.value.geoData?.manifest?.id == areaId) return
        val cur = controls.value
        val keepRoute = cur.activeRoute != null
        if (!keepRoute) offRouteSinceMs = 0L
        controls.value = cur.copy(
            activeAreaId = areaId,
            selectedPlaceId = null,
            selectedBuilding = null,
            selectedPoi = null,
            selectedProvince = null,
            selectedPoiCategory = null,
            droppedPin = null,
            activeRoute = if (keepRoute) cur.activeRoute else null,
            isSimulating = if (keepRoute) cur.isSimulating else false,
            followUser = if (keepRoute) cur.followUser else false,
            liveSpeedKmh = if (keepRoute) cur.liveSpeedKmh else 0.0,
            activeSpeedLimitKmh = if (keepRoute) cur.activeSpeedLimitKmh else null,
            upcomingAlert = if (keepRoute) cur.upcomingAlert else null,
            lastSnappedSegIndex = if (keepRoute) cur.lastSnappedSegIndex else 0,
            lastSnappedT = if (keepRoute) cur.lastSnappedT else 0.0,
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
            if (pendingNavigateHomeAfterSwitch) {
                pendingNavigateHomeAfterSwitch = false
                controls.value.homePlace?.let { h ->
                    val fallback = FeaturedAreaRegistry.getArea(areaId)
                    onStartNavigation(h.lat, h.lng, h.label, fallback?.fallbackStartLat ?: h.lat, fallback?.fallbackStartLng ?: h.lng)
                }
            }
            return
        }
        viewModelScope.launch {
            controls.value = controls.value.copy(isLoading = true, errorMessage = null)
            val fastResult = withContext(Dispatchers.IO) {
                runCatching {
                    val base = "maps/$areaId"
                    val mbtilesFile = ensureMbtilesFile(areaId)
                    val manifestRaw = MapPackManager.readPackText(context, areaId, "manifest.json")
                        ?: error("Missing manifest for $areaId")
                    val manifest = FeaturedArea3DStyle.json.decodeFromString<FeaturedAreaManifest>(manifestRaw)
                    val labelsRaw = MapPackManager.readPackText(context, areaId, "street_labels.json") ?: "[]"
                    val labels = FeaturedRoadRouter.parseStreetLabels(labelsRaw)
                    val realSignsRaw = MapPackManager.readPackText(context, areaId, "road_signs.json") ?: "[]"
                    val realSigns = FeaturedRoadRouter.parseRealOsmSigns(realSignsRaw)
                    val medianSignsRaw = MapPackManager.readPackText(context, areaId, "median_signs.geojson")
                        ?: FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION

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
                        medianSignsGeoJson = medianSignsRaw,
                    )
                }
            }
            val baseData = fastResult.getOrElse { err ->
                controls.value = controls.value.copy(isLoading = false, errorMessage = err.message ?: "Failed to load map tiles")
                return@launch
            }
            if (controls.value.activeAreaId == areaId) {
                controls.value = controls.value.copy(isLoading = false, geoData = baseData, errorMessage = null)
            }

            val enriched = withContext(Dispatchers.IO) {
                val base = "maps/$areaId"
                val namedRaw = runCatching { context.assets.open("$base/search_index.json").bufferedReader().use { it.readText() } }.getOrDefault("[]")
                val named = runCatching { FeaturedArea3DStyle.json.decodeFromString<List<NamedBuildingEntry>>(namedRaw) }.getOrDefault(emptyList())
                val router = runCatching { context.assets.open("$base/routing_graph.bin").use { FeaturedRoadRouter.fromBinaryStream(it) } }.getOrDefault(FeaturedRoadRouter.empty())
                val treesRaw = runCatching { context.assets.open("$base/trees_3d.geojson").bufferedReader().use { it.readText() } }.getOrDefault(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
                val cityDetailsRaw = runCatching { context.assets.open("$base/city_details.geojson").bufferedReader().use { it.readText() } }.getOrDefault(FeaturedArea3DStyle.EMPTY_FEATURE_COLLECTION)
                val worldEnvRaw = runCatching { context.assets.open("$base/world_env.json").bufferedReader().use { it.readText() } }.getOrDefault("{}")
                val worldEnv = WorldEnvironmentEngine.parseWorldEnv(worldEnvRaw, cityDetailsRaw)
                val curbSignalsJson = if (worldEnv.trafficSignals.isNotEmpty()) {
                    WorldEnvironmentEngine.buildCurbTrafficSignalsGeoJson(worldEnv.trafficSignals)
                } else {
                    baseData.trafficLightsGeoJson
                }
                val heroBridgesBin = MapPackManager.readPackBytes(context, areaId, "hero_bridges_3d.bin")
                val poisRaw = MapPackManager.readPackText(context, areaId, "pois.json") ?: "[]"
                val pois = MapPoiHelper.parsePoisJson(poisRaw)

                baseData.copy(
                    namedBuildings = named,
                    roadRouter = router,
                    treesGeoJson = treesRaw,
                    heroBridgesMeshBytes = heroBridgesBin,
                    trafficLightsGeoJson = curbSignalsJson,
                    worldEnv = worldEnv,
                    pois = pois,
                ).also { FeaturedAreaCache.areas[areaId] = it }
            }
            if (controls.value.activeAreaId == areaId) {
                controls.value = controls.value.copy(geoData = enriched)
                if (pendingNavigateHomeAfterSwitch) {
                    pendingNavigateHomeAfterSwitch = false
                    controls.value.homePlace?.let { h ->
                        val fallback = FeaturedAreaRegistry.getArea(areaId)
                        onStartNavigation(h.lat, h.lng, h.label, fallback?.fallbackStartLat ?: h.lat, fallback?.fallbackStartLng ?: h.lng)
                    }
                }
            }
        }
    }

    /** Finds nearest street name or district label for any dropped pin or Home location. */
    private fun nearestLabelFor(lat: Double, lng: Double): String {
        val geo = controls.value.geoData
        val nearestRoad = geo?.roadSigns
            ?.asSequence()
            ?.map { it.name to FeaturedRoadRouter.distanceMeters(lat, lng, it.lat, it.lng) }
            ?.filter { it.second <= 180.0 }
            ?.minByOrNull { it.second }
            ?.first
        if (!nearestRoad.isNullOrBlank()) return nearestRoad
        val nearestSpot = geo?.manifest?.spots
            ?.asSequence()
            ?.map { it.name to FeaturedRoadRouter.distanceMeters(lat, lng, it.lat, it.lng) }
            ?.filter { it.second <= 1200.0 }
            ?.minByOrNull { it.second }
            ?.first
        if (!nearestSpot.isNullOrBlank()) return nearestSpot
        return String.format(Locale.US, "%.4f, %.4f", lat, lng)
    }

    fun search(query: String): List<MapSearchResult> {
        val q = query.trim().lowercase()
        val state = uiState.value
        val results = ArrayList<MapSearchResult>(40)
        val refLat = state.userLocation?.lat ?: state.geoData?.manifest?.defaultCenter?.lat ?: 11.5564
        val refLng = state.userLocation?.lng ?: state.geoData?.manifest?.defaultCenter?.lng ?: 104.9282
        fun distLabel(lat: Double, lng: Double): String =
            MapPoiHelper.formatDistance(MapPoiHelper.distanceMeters(refLat, refLng, lat, lng))

        // Direct coordinate entry (e.g. "11.556, 104.928") lets users navigate anywhere!
        val coordMatch = Regex("^(-?\\d{1,2}(?:\\.\\d+)?)\\s*[,\\s]\\s*(-?\\d{1,3}(?:\\.\\d+)?)$").find(query.trim())
        if (coordMatch != null) {
            val lat = coordMatch.groupValues[1].toDoubleOrNull()
            val lng = coordMatch.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null && lat in -85.0..85.0 && lng in -180.0..180.0) {
                results.add(
                    MapSearchResult(
                        id = "coord_${lat}_$lng",
                        title = String.format(Locale.US, "%.5f, %.5f", lat, lng),
                        subtitle = if (FeaturedAreaRegistry.areaFor(lat, lng) != null) "Dropped coordinates" else "Outside offline city (Google Maps)",
                        lat = lat,
                        lng = lng,
                        kind = "pin",
                        distanceLabel = distLabel(lat, lng),
                    ),
                )
            }
        }

        state.homePlace?.let { home ->
            if (q.isEmpty() || "home".contains(q) || "house".contains(q) || "my house".contains(q) || "ផ្ទះ".contains(q) || "家".contains(q) || home.label.lowercase().contains(q)) {
                results.add(
                    MapSearchResult(
                        id = "home",
                        title = home.label,
                        subtitle = "Saved Home",
                        lat = home.lat,
                        lng = home.lng,
                        kind = "home",
                        distanceLabel = distLabel(home.lat, home.lng),
                    ),
                )
            }
        }

        // All 25 Cambodia provinces searchable from anywhere!
        if (q.isNotEmpty()) {
            CambodiaProvincesRegistry.all
                .filter {
                    it.nameEn.lowercase().contains(q) ||
                        it.capitalEn.lowercase().contains(q) ||
                        it.nameKm.contains(q, ignoreCase = true) ||
                        it.nameZh.contains(q, ignoreCase = true) ||
                        it.regionEn.lowercase().contains(q)
                }
                .take(8)
                .forEach { prov ->
                    val badge = if (prov.builtIn3dAreaId != null) "3D city ready" else "${prov.regionEn} province"
                    results.add(
                        MapSearchResult(
                            id = "prov_${prov.id}",
                            title = prov.nameEn,
                            subtitle = if (prov.nameKm.isNotBlank()) "${prov.nameKm}  $badge" else badge,
                            lat = prov.lat,
                            lng = prov.lng,
                            kind = "province",
                            provinceId = prov.id,
                            distanceLabel = distLabel(prov.lat, prov.lng),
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
                        distanceLabel = distLabel(place.latitude, place.longitude),
                    ),
                )
            }

        // Real offline OSM POIs sorted nearest-first!
        val activePois = state.geoData?.pois.orEmpty()
        if (activePois.isNotEmpty() && (q.isNotEmpty() || state.selectedPoiCategory != null)) {
            MapPoiHelper.filterPois(activePois, if (q.isEmpty()) state.selectedPoiCategory else null, q, refLat, refLng, limit = 18)
                .forEach { (poi, meters) ->
                    val catLabel = poi.category?.labelEn ?: poi.c
                    results.add(
                        MapSearchResult(
                            id = "poi_${poi.id}",
                            title = poi.n,
                            subtitle = if (!poi.nk.isNullOrBlank()) "$catLabel  ${poi.nk}" else catLabel,
                            lat = poi.lat,
                            lng = poi.lng,
                            kind = "poi",
                            poiId = poi.id,
                            distanceLabel = MapPoiHelper.formatDistance(meters),
                            hours = poi.oh,
                        ),
                    )
                }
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
                            distanceLabel = distLabel(spot.lat, spot.lng),
                        ),
                    )
                }
            }

        if (q.isNotEmpty()) {
            state.geoData?.roadSigns.orEmpty()
                .asSequence()
                .filter { it.name.lowercase().contains(q) }
                .distinctBy { it.name.lowercase() }
                .take(6)
                .forEach { st ->
                    results.add(
                        MapSearchResult(
                            id = "st_${st.name}_${st.lat}",
                            title = st.name,
                            subtitle = "Street",
                            lat = st.lat,
                            lng = st.lng,
                            kind = "street",
                            distanceLabel = distLabel(st.lat, st.lng),
                        ),
                    )
                }

            state.geoData?.namedBuildings.orEmpty()
                .asSequence()
                .filter { it.n.lowercase().contains(q) }
                .sortedByDescending { it.h }
                .take(8)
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
                            distanceLabel = distLabel(b.lat, b.lng),
                        ),
                    )
                }

            // Nationwide offline search across ALL other 31 city/island packs (POIs, buildings, streets)
            if (q.length >= 2) {
                val existingTitles = results.asSequence().map { it.title.lowercase() }.toHashSet()
                nationwideSearchIndex?.search(
                    query = q,
                    excludeAreaId = state.activeAreaId,
                    refLat = refLat,
                    refLng = refLng,
                    limit = 14,
                )?.forEach { hit ->
                    if (existingTitles.add("${hit.title.lowercase()}|${hit.subtitle.lowercase()}")) {
                        results.add(hit)
                    }
                }
            }
        }
        return results
    }

    fun onDropPin(lat: Double, lng: Double, labelOverride: String? = null) {
        val label = labelOverride?.takeIf { it.isNotBlank() } ?: nearestLabelFor(lat, lng)
        val b = controls.value.geoData?.manifest?.bounds
        val outside = b != null && !(lat in b.south..b.north && lng in b.west..b.east)
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = null,
            droppedPin = DroppedPinInfo(lat = lat, lng = lng, label = label, isOutsideCity = outside),
        )
    }

    fun onStartPickHome() {
        controls.value = controls.value.copy(isPickingHomeOnMap = true)
    }

    fun onCancelPickHome() {
        controls.value = controls.value.copy(isPickingHomeOnMap = false)
    }

    fun onSetHomeLocation(lat: Double, lng: Double, labelOverride: String? = null) {
        val label = labelOverride?.takeIf { it.isNotBlank() } ?: "My House"
        val areaId = FeaturedAreaRegistry.areaFor(lat, lng) ?: controls.value.activeAreaId
        val saved = SavedHomePlace(lat = lat, lng = lng, label = label, areaId = areaId)
        saveHomeGlobal(saved)
        controls.value = controls.value.copy(
            homePlace = saved,
            isPickingHomeOnMap = false,
            droppedPin = null,
        )
    }

    fun onClearHome() {
        prefs.edit().remove("home_global").remove("home_phnom_penh").remove("home_siem_reap").apply()
        controls.value = controls.value.copy(homePlace = null, isPickingHomeOnMap = false)
    }

    fun onNavigateHome(): Boolean {
        val home = controls.value.homePlace ?: return false
        val homeArea = home.areaId ?: FeaturedAreaRegistry.areaFor(home.lat, home.lng)
        if (homeArea != null && homeArea != controls.value.activeAreaId) {
            pendingNavigateHomeAfterSwitch = true
            onSwitchArea(homeArea)
            return true
        }
        val fallback = FeaturedAreaRegistry.getArea(controls.value.activeAreaId)
        onStartNavigation(
            destLat = home.lat,
            destLng = home.lng,
            destName = home.label,
            fallbackStartLat = fallback?.fallbackStartLat ?: home.lat,
            fallbackStartLng = fallback?.fallbackStartLng ?: home.lng,
        )
        return true
    }

    fun onSetRouteOriginOverride(origin: RouteOriginOverride?) {
        controls.value = controls.value.copy(routeOriginOverride = origin)
    }

    fun onSelectAlternateRoute() {
        val cur = controls.value
        val active = cur.activeRoute ?: return
        val alt = active.alternateRoute ?: return
        controls.value = cur.copy(
            activeRoute = alt.copy(alternateRoute = active.copy(alternateRoute = null)),
            lastSnappedSegIndex = 0,
            lastSnappedT = 0.0,
        )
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
        val cur = controls.value
        controls.value = cur.copy(selectedAvatar = avatar)
        // Dynamically re-route with the newly selected vehicle's optimal lanes & speeds!
        val active = cur.activeRoute
        if (active != null && !cur.isSimulating) {
            val fallback = FeaturedAreaRegistry.getArea(cur.activeAreaId)
            onStartNavigation(
                destLat = active.destLat,
                destLng = active.destLng,
                destName = active.destinationName,
                fallbackStartLat = fallback?.fallbackStartLat ?: active.points.firstOrNull()?.lat ?: active.destLat,
                fallbackStartLng = fallback?.fallbackStartLng ?: active.points.firstOrNull()?.lng ?: active.destLng,
                isReroute = true,
            )
        }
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

    fun onSetAvoidDirtRoads(enabled: Boolean) {
        prefs.edit().putBoolean("avoid_dirt_roads", enabled).apply()
        controls.value = controls.value.copy(avoidDirtRoads = enabled)
    }

    fun onSetGraphicsQuality(quality: MapGraphicsQuality) {
        val (trees, shadows, atmo) = when (quality) {
            MapGraphicsQuality.LOW -> arrayOf(false, false, false)
            MapGraphicsQuality.BALANCED -> arrayOf(true, false, true)
            MapGraphicsQuality.HIGH -> arrayOf(true, true, true)
            MapGraphicsQuality.CUSTOM -> {
                val c = controls.value
                arrayOf(c.showParkTrees, c.showShadows, c.showAtmosphere)
            }
        }
        prefs.edit()
            .putString("graphics_quality", quality.name)
            .putBoolean("show_park_trees", trees)
            .putBoolean("show_shadows", shadows)
            .putBoolean("show_atmosphere", atmo)
            .apply()
        controls.value = controls.value.copy(graphicsQuality = quality, showParkTrees = trees, showShadows = shadows, showAtmosphere = atmo)
    }

    fun onSetShowParkTrees(enabled: Boolean) {
        prefs.edit().putBoolean("show_park_trees", enabled).putString("graphics_quality", MapGraphicsQuality.CUSTOM.name).apply()
        controls.value = controls.value.copy(showParkTrees = enabled, graphicsQuality = MapGraphicsQuality.CUSTOM)
    }

    fun onSetShowShadows(enabled: Boolean) {
        prefs.edit().putBoolean("show_shadows", enabled).putString("graphics_quality", MapGraphicsQuality.CUSTOM.name).apply()
        controls.value = controls.value.copy(showShadows = enabled, graphicsQuality = MapGraphicsQuality.CUSTOM)
    }

    fun onSetShowAtmosphere(enabled: Boolean) {
        prefs.edit().putBoolean("show_atmosphere", enabled).putString("graphics_quality", MapGraphicsQuality.CUSTOM.name).apply()
        controls.value = controls.value.copy(showAtmosphere = enabled, graphicsQuality = MapGraphicsQuality.CUSTOM)
    }

    fun onSetTimeOfDay(mode: MapTimeOfDay) {
        prefs.edit().putString("time_of_day", mode.name).apply()
        controls.value = controls.value.copy(timeOfDay = mode)
    }

    fun onSetShowCityLights(enabled: Boolean) {
        prefs.edit().putBoolean("show_city_lights", enabled).apply()
        controls.value = controls.value.copy(showCityLights = enabled)
    }

    fun syncSignPrefs() {
        val street = prefs.getBoolean("show_street_signs", true)
        val driving = prefs.getBoolean("show_driving_signs", false)
        val cur = controls.value
        if (cur.showStreetSigns != street || cur.showDrivingSigns != driving) {
            controls.value = cur.copy(showStreetSigns = street, showDrivingSigns = driving)
        }
    }

    fun onSetShowTraffic(enabled: Boolean) {
        // Session-only toggle: always resets OFF on exit/relaunch to save TomTom quota
        controls.value = controls.value.copy(showTraffic = enabled)
    }

    @Volatile
    private var nationalRouterCache: FeaturedRoadRouter? = null

    @Volatile
    private var nationwideSearchIndex: NationwideSearchIndex? = null

    private val peerRouterCache = object : LinkedHashMap<String, FeaturedRoadRouter>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, FeaturedRoadRouter>?): Boolean = size > 2
    }

    private fun getOrLoadNationalRouter(): FeaturedRoadRouter {
        nationalRouterCache?.let { return it }
        return synchronized(this) {
            nationalRouterCache ?: runCatching {
                context.assets.open("maps/cambodia_routing_graph.bin").use {
                    FeaturedRoadRouter.fromBinaryStream(it)
                }
            }.getOrDefault(FeaturedRoadRouter.empty()).also { nationalRouterCache = it }
        }
    }

    private fun getOrLoadCityRouter(areaId: String): FeaturedRoadRouter? {
        if (controls.value.geoData?.manifest?.id == areaId) {
            val activeRouter = controls.value.geoData?.roadRouter
            if (activeRouter != null && activeRouter.segmentAvailableHint()) return activeRouter
        }
        FeaturedAreaCache.areas[areaId]?.roadRouter?.takeIf { it.segmentAvailableHint() }?.let { return it }
        synchronized(peerRouterCache) {
            peerRouterCache[areaId]?.let { return it }
        }
        val loaded = runCatching {
            val bytes = MapPackManager.readPackBytes(context, areaId, "routing_graph.bin") ?: return null
            bytes.inputStream().use { FeaturedRoadRouter.fromBinaryStream(it) }
        }.getOrNull() ?: return null
        if (!loaded.segmentAvailableHint()) return null
        synchronized(peerRouterCache) {
            peerRouterCache[areaId] = loaded
        }
        return loaded
    }

    fun onSetShowClouds(enabled: Boolean) {
        prefs.edit().putBoolean("show_clouds", enabled).apply()
        controls.value = controls.value.copy(showClouds = enabled)
    }

    fun onSetShowSandAndDetails(enabled: Boolean) {
        prefs.edit().putBoolean("show_sand_details", enabled).apply()
        controls.value = controls.value.copy(showSandAndDetails = enabled)
    }

    fun onSetShowShopLabels(enabled: Boolean) {
        prefs.edit().putBoolean("show_shop_labels", enabled).apply()
        controls.value = controls.value.copy(showShopLabels = enabled)
    }

    fun onRefreshPackCatalog() {
        viewModelScope.launch {
            val catalog = MapPackManager.fetchRemoteCatalog()
            val states = withContext(Dispatchers.IO) { MapPackManager.inspectStates(context, catalog) }
            controls.value = controls.value.copy(packCatalog = catalog, packStates = states)
        }
    }

    fun onDownloadPack(entry: MapPackCatalogEntry) {
        if (controls.value.packStates[entry.id] is PackInstallState.Downloading) return
        viewModelScope.launch {
            controls.value = controls.value.copy(
                packStates = controls.value.packStates + (entry.id to PackInstallState.Downloading(0.05f)),
            )
            val result = MapPackManager.downloadAndInstallPack(context, entry) { progress ->
                controls.value = controls.value.copy(
                    packStates = controls.value.packStates + (entry.id to PackInstallState.Downloading(progress)),
                )
            }
            val nextState = result.fold(
                onSuccess = { PackInstallState.Installed(MapPackManager.installedSizeBytes(context, entry.id)) },
                onFailure = { PackInstallState.Error(it.message ?: "Download failed") },
            )
            controls.value = controls.value.copy(
                packStates = controls.value.packStates + (entry.id to nextState),
            )
        }
    }

    fun onDeletePack(areaId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            MapPackManager.deletePack(context, areaId)
            FeaturedAreaCache.areas.remove(areaId)
            val states = MapPackManager.inspectStates(context, controls.value.packCatalog)
            controls.value = controls.value.copy(packStates = states)
        }
    }

    fun onSetFollowUser(follow: Boolean) {
        controls.value = controls.value.copy(followUser = follow)
    }

    fun onToggleSimulate() {
        val cur = controls.value
        val next = !cur.isSimulating
        controls.value = cur.copy(
            isSimulating = next,
            followUser = if (next) true else cur.followUser,
            liveSpeedKmh = if (!next) 0.0 else cur.liveSpeedKmh,
            lastSnappedSegIndex = if (next) 0 else cur.lastSnappedSegIndex,
            lastSnappedT = if (next) 0.0 else cur.lastSnappedT,
        )
    }

    fun onStopSimulation() {
        val cur = controls.value
        if (!cur.isSimulating && cur.liveSpeedKmh == 0.0) return
        controls.value = cur.copy(isSimulating = false, liveSpeedKmh = 0.0)
    }

    /** Compass-only heading update when standing still (`speed < 1.2 m/s`) or walking (`HUMAN`). */
    fun onUpdateCompassBearing(azimuthDeg: Float) {
        val cur = controls.value
        if (cur.isSimulating) return
        if (cur.activeRoute != null && cur.liveSpeedKmh >= 4.5 && cur.selectedAvatar != TravelAvatar.HUMAN) return
        val smooth = smoothAngleDeg(cur.userBearingDeg, azimuthDeg, alpha = 0.25f)
        if (abs(FeaturedRoadRouter.normalizeSignedAngleDeg((smooth - cur.userBearingDeg).toDouble())) >= 3.5) {
            controls.value = cur.copy(userBearingDeg = smooth)
        }
    }

    fun onUpdateUserLocation(
        lat: Double,
        lng: Double,
        bearingDeg: Float? = null,
        speedMps: Float? = null,
        accuracyMeters: Float? = null,
        fromNetworkProvider: Boolean = false,
    ) {
        val cur = controls.value
        val now = System.currentTimeMillis()
        // Accuracy gate: ignore blurry cell-tower jumps when a crisp GPS fix arrived recently!
        if (fromNetworkProvider && !cur.isSimulating) {
            val recentGps = (now - lastGpsFixMs) < 8_000L
            if (recentGps || (accuracyMeters != null && accuracyMeters > 55f)) return
        } else if (!cur.isSimulating && (accuracyMeters == null || accuracyMeters <= 60f)) {
            lastGpsFixMs = now
        }

        val route = cur.activeRoute
        val smoothedKmh = if (speedMps != null) {
            if (speedMps >= 0.45f) {
                val rawKmh = speedMps * 3.6
                if (cur.liveSpeedKmh <= 0.5) rawKmh else (0.35 * rawKmh + 0.65 * cur.liveSpeedKmh)
            } else {
                cur.liveSpeedKmh * 0.65
            }
        } else {
            cur.liveSpeedKmh
        }
        val curSpeedMps = smoothedKmh / 3.6

        // Heading-aware monotonic snap (never snaps onto opposing carriageway of divided boulevards!)
        val snap = route?.snapToRoute(
            lat = lat,
            lng = lng,
            headingDeg = bearingDeg ?: cur.userBearingDeg,
            lastSegIndex = if (cur.isSimulating || cur.lastSnappedSegIndex > 0) cur.lastSnappedSegIndex else null,
            speedMps = curSpeedMps,
        )
        val onRoute = snap != null && snap.distanceFromRouteMeters < 35.0
        val finalLat = if (onRoute) snap.snappedLat else lat
        val finalLng = if (onRoute) snap.snappedLng else lng
        val dispLat = if (onRoute) snap.displayLat else lat
        val dispLng = if (onRoute) snap.displayLng else lng

        // Smooth bearing: trust S-curve lane tangent when locked on route; ignore noisy GPS bearing when stopped!
        val rawBearing = when {
            onRoute -> snap.displayBearingDeg.toFloat()
            bearingDeg != null && (cur.isSimulating || curSpeedMps >= 1.2) -> bearingDeg
            else -> cur.userBearingDeg
        }
        val nextBearing = if (cur.isSimulating) rawBearing else smoothAngleDeg(cur.userBearingDeg, rawBearing, alpha = 0.35f)

        // Speed limit strictly from current routed edge `maxspeed` first, then city + national OSM signs
        val edgeLimit = if (onRoute) route.speedLimitKmhAt(snap.nearestSegIndex) else null
        val nearLimit = edgeLimit ?: run {
            var bestLimit: Int? = null
            var bestDist = 90.0
            val citySigns = cur.geoData?.drivingSigns
            if (citySigns != null) {
                for (i in citySigns.indices) {
                    val s = citySigns[i]
                    if (s.kind != DrivingSignKind.SPEED || s.value <= 0) continue
                    val d = FeaturedRoadRouter.distanceMeters(finalLat, finalLng, s.lat, s.lng)
                    if (d < bestDist) {
                        bestDist = d
                        bestLimit = s.value
                    }
                }
            }
            val natSigns = cur.nationalDrivingSigns
            for (i in natSigns.indices) {
                val s = natSigns[i]
                if (s.kind != DrivingSignKind.SPEED || s.value <= 0) continue
                val d = FeaturedRoadRouter.distanceMeters(finalLat, finalLng, s.lat, s.lng)
                if (d < bestDist) {
                    bestDist = d
                    bestLimit = s.value
                }
            }
            bestLimit
        }

        val updatedRoute = if (route != null && onRoute) {
            val dynamicTurn = route.nextTurnFrom(snap.nearestSegIndex, finalLat, finalLng)
            if (dynamicTurn != null) route.copy(nextTurn = dynamicTurn) else route
        } else {
            route
        }

        // Real upcoming OSM sign/hazard ahead along vehicle heading (city + nationwide National Roads!)
        val nextAlert: UpcomingRoadAlert? = if (route != null && onRoute) {
            if (nearLimit != null && smoothedKmh > nearLimit + 3.0) {
                UpcomingRoadAlert(kind = DrivingSignKind.SPEED, distanceMeters = 0, speedKmh = nearLimit)
            } else {
                var bestAlert: UpcomingRoadAlert? = null
                var bestPriority = Int.MAX_VALUE
                fun checkSign(sign: DrivingSignPoint) {
                    val (maxDist, prio) = when (sign.kind) {
                        DrivingSignKind.CAMERA -> 350.0 to 0
                        DrivingSignKind.POLICE, DrivingSignKind.CHECKPOINT -> 260.0 to 1
                        DrivingSignKind.TOLL -> 300.0 to 2
                        DrivingSignKind.SIGNAL -> 160.0 to 2
                        DrivingSignKind.BUMP -> 120.0 to 3
                        DrivingSignKind.STOP -> 110.0 to 3
                        DrivingSignKind.CROSSWALK -> 110.0 to 4
                        else -> return
                    }
                    val d = FeaturedRoadRouter.distanceMeters(finalLat, finalLng, sign.lat, sign.lng)
                    if (d !in 12.0..maxDist) return
                    val brgToSign = FeaturedRoadRouter.bearingDegrees(finalLat, finalLng, sign.lat, sign.lng)
                    if (abs(FeaturedRoadRouter.normalizeSignedAngleDeg(brgToSign - nextBearing)) > 48.0) return
                    val isBetter = prio < bestPriority || (prio == bestPriority && d < (bestAlert?.distanceMeters ?: Int.MAX_VALUE))
                    if (isBetter) {
                        bestPriority = prio
                        bestAlert = UpcomingRoadAlert(kind = sign.kind, distanceMeters = d.toInt(), speedKmh = sign.value)
                    }
                }
                cur.geoData?.drivingSigns?.forEach(::checkSign)
                cur.nationalDrivingSigns.forEach(::checkSign)
                bestAlert
            }
        } else {
            null
        }

        controls.value = cur.copy(
            activeRoute = updatedRoute,
            userLocation = RoutePoint(finalLat, finalLng),
            userDisplayLocation = RoutePoint(dispLat, dispLng),
            userAccuracyMeters = accuracyMeters ?: cur.userAccuracyMeters,
            userBearingDeg = nextBearing,
            liveSpeedKmh = if (smoothedKmh < 0.8) 0.0 else smoothedKmh,
            activeSpeedLimitKmh = nearLimit,
            upcomingAlert = nextAlert,
            lastSnappedSegIndex = snap?.nearestSegIndex ?: 0,
            lastSnappedT = snap?.tOnSegment ?: 0.0,
        )

        // Seamless 3D -> 3D city handoff when driving or simulating into another 3D city pack
        if (route != null && onRoute && (now - lastAutoSwitchMs) >= 3_000L) {
            val enteredArea = FeaturedAreaRegistry.areaFor(finalLat, finalLng)
            if (enteredArea != null && enteredArea != cur.activeAreaId) {
                lastAutoSwitchMs = now
                onSwitchArea(enteredArea)
                return
            }
        }

        // Off-route reroute hysteresis: require moving off-route > 38m for >= 4s (no bogus red-light reroutes!)
        if (route != null && !cur.isSimulating && route.usedLiveGps && snap != null) {
            val farOff = snap.distanceFromRouteMeters > 38.0 && (curSpeedMps >= 1.2 || snap.distanceFromRouteMeters > 65.0)
            if (farOff) {
                if (offRouteSinceMs == 0L) offRouteSinceMs = now
                else if (now - offRouteSinceMs >= 4_000L) {
                    offRouteSinceMs = 0L
                    onStartNavigation(route.destLat, route.destLng, route.destinationName, lat, lng, isReroute = true)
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
            selectedPoi = if (placeId != null) null else controls.value.selectedPoi,
            selectedProvince = if (placeId != null) null else controls.value.selectedProvince,
            droppedPin = if (placeId != null) null else controls.value.droppedPin,
        )
    }

    fun onSelectPoi(poi: MapPoiEntry) {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = null,
            selectedProvince = null,
            droppedPin = null,
            selectedPoi = poi,
        )
    }

    fun onSelectProvince(province: CambodiaProvinceEntry) {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = null,
            selectedPoi = null,
            droppedPin = null,
            selectedProvince = province,
        )
    }

    fun onTogglePoiCategory(category: MapPoiCategory) {
        val next = if (controls.value.selectedPoiCategory == category) null else category
        controls.value = controls.value.copy(
            selectedPoiCategory = next,
            selectedPoi = null,
            selectedProvince = null,
        )
    }

    fun onRecordRecentSearch(query: String) {
        val updated = MapPoiHelper.addRecentSearch(controls.value.recentSearches, query)
        saveRecentSearches(updated)
        controls.value = controls.value.copy(recentSearches = updated)
    }

    fun onClearRecentSearches() {
        saveRecentSearches(emptyList())
        controls.value = controls.value.copy(recentSearches = emptyList())
    }

    fun onSelectBuilding(info: SelectedBuildingInfo) {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedPoi = null,
            selectedProvince = null,
            selectedBuilding = info,
            droppedPin = null,
        )
    }

    fun onSelectNamedBuilding(entry: NamedBuildingEntry) {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedPoi = null,
            selectedProvince = null,
            droppedPin = null,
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
        isReroute: Boolean = false,
    ) {
        val curSnap = controls.value
        val geo = curSnap.geoData ?: return
        val bounds = geo.manifest.bounds
        val originOverride = curSnap.routeOriginOverride?.point
        val gps = curSnap.userLocation
        val gpsInsideArea = gps != null && gps.lat in bounds.south..bounds.north && gps.lng in bounds.west..bounds.east

        val startLat = originOverride?.lat ?: gps?.lat ?: (curSnap.homePlace?.lat ?: fallbackStartLat)
        val startLng = originOverride?.lng ?: gps?.lng ?: (curSnap.homePlace?.lng ?: fallbackStartLng)
        val startInsideCity = startLat in bounds.south..bounds.north && startLng in bounds.west..bounds.east
        val destInsideCity = destLat in bounds.south..bounds.north && destLng in bounds.west..bounds.east
        val useNational = !startInsideCity || !destInsideCity
        val usedLive = originOverride == null && (if (useNational) gps != null else gpsInsideArea)

        viewModelScope.launch {
            val route = withContext(Dispatchers.Default) {
                if (!useNational) {
                    return@withContext geo.roadRouter.route(
                        startLat = startLat,
                        startLng = startLng,
                        endLat = destLat,
                        endLng = destLng,
                        destinationName = destName,
                        usedLiveGps = usedLive,
                        avatar = curSnap.selectedAvatar,
                        startHeadingDeg = if (usedLive && curSnap.liveSpeedKmh >= 4.0) curSnap.userBearingDeg else null,
                        avoidDirt = curSnap.avoidDirtRoads,
                        computeAlternate = true,
                    )
                }

                // 3-leg hybrid door-to-door routing: origin city graph → cambodia_routing_graph.bin → dest city graph
                val nationalRouter = getOrLoadNationalRouter()
                val nationalLeg = nationalRouter.route(
                    startLat = startLat,
                    startLng = startLng,
                    endLat = destLat,
                    endLng = destLng,
                    destinationName = destName,
                    usedLiveGps = usedLive,
                    avatar = curSnap.selectedAvatar,
                    startHeadingDeg = if (usedLive && curSnap.liveSpeedKmh >= 4.0) curSnap.userBearingDeg else null,
                    avoidDirt = curSnap.avoidDirtRoads,
                    computeAlternate = false,
                )
                if (nationalLeg.points.size < 2 || nationalLeg.segmentEdges.isEmpty()) {
                    return@withContext nationalLeg
                }

                val legs = ArrayList<ActiveRoadRoute>(3)
                val originPt = nationalLeg.points.first()
                val originGap = FeaturedRoadRouter.distanceMeters(startLat, startLng, originPt.lat, originPt.lng)
                val originArea = FeaturedAreaRegistry.areaFor(startLat, startLng)
                if (originArea != null && originGap > 80.0) {
                    val oRouter = getOrLoadCityRouter(originArea)
                    val oLeg = oRouter?.route(
                        startLat = startLat,
                        startLng = startLng,
                        endLat = originPt.lat,
                        endLng = originPt.lng,
                        destinationName = destName,
                        usedLiveGps = usedLive,
                        avatar = curSnap.selectedAvatar,
                        startHeadingDeg = if (usedLive && curSnap.liveSpeedKmh >= 4.0) curSnap.userBearingDeg else null,
                        avoidDirt = curSnap.avoidDirtRoads,
                        computeAlternate = false,
                    )
                    if (oLeg != null && oLeg.segmentEdges.isNotEmpty() && oLeg.distanceMeters <= maxOf(2_500.0, originGap * 2.8)) {
                        legs.add(oLeg)
                    }
                }

                legs.add(nationalLeg)

                val destPt = nationalLeg.points.last()
                val destGap = FeaturedRoadRouter.distanceMeters(destPt.lat, destPt.lng, destLat, destLng)
                val destArea = FeaturedAreaRegistry.areaFor(destLat, destLng)
                if (destArea != null && destGap > 80.0) {
                    val dRouter = getOrLoadCityRouter(destArea)
                    val dLeg = dRouter?.route(
                        startLat = destPt.lat,
                        startLng = destPt.lng,
                        endLat = destLat,
                        endLng = destLng,
                        destinationName = destName,
                        usedLiveGps = usedLive,
                        avatar = curSnap.selectedAvatar,
                        startHeadingDeg = null,
                        avoidDirt = curSnap.avoidDirtRoads,
                        computeAlternate = false,
                    )
                    if (dLeg != null && dLeg.segmentEdges.isNotEmpty() && dLeg.distanceMeters <= maxOf(2_500.0, destGap * 2.8)) {
                        legs.add(dLeg)
                    }
                }

                if (legs.size == 1) nationalLeg
                else FeaturedRoadRouter.stitchRoutes(legs, destName, destLat, destLng, usedLive, curSnap.selectedAvatar)
            }
            if (route.points.isEmpty()) return@launch
            val cur = controls.value
            val startDisp = route.displayPoints.firstOrNull() ?: route.points.firstOrNull()
            // Preserve real GPS location when previewing a custom From -> To route override
            val keepRealGps = originOverride != null && cur.userLocation != null
            controls.value = cur.copy(
                activeRoute = route,
                userLocation = if (isReroute || keepRealGps) cur.userLocation else (route.points.firstOrNull() ?: cur.userLocation),
                userDisplayLocation = if (isReroute) (cur.userDisplayLocation ?: startDisp) else (startDisp ?: cur.userDisplayLocation),
                userBearingDeg = if (isReroute) cur.userBearingDeg else route.startBearingDeg.toFloat(),
                lastSnappedSegIndex = 0,
                lastSnappedT = 0.0,
                isSimulating = if (isReroute) cur.isSimulating else false,
                followUser = if (useNational && !isReroute) false else true,
                selectedPlaceId = null,
                selectedBuilding = null,
                selectedPoi = null,
                selectedProvince = null,
                droppedPin = null,
                cameraMode = if (isReroute) cur.cameraMode else FeaturedCameraMode.VIEW_3D,
            )
        }
    }

    fun onStopNavigation() {
        offRouteSinceMs = 0L
        controls.value = controls.value.copy(
            activeRoute = null,
            followUser = false,
            isSimulating = false,
            liveSpeedKmh = 0.0,
            upcomingAlert = null,
            lastSnappedSegIndex = 0,
            lastSnappedT = 0.0,
            userDisplayLocation = controls.value.userLocation,
        )
    }

    fun onClearSelection() {
        controls.value = controls.value.copy(
            selectedPlaceId = null,
            selectedBuilding = null,
            selectedPoi = null,
            selectedProvince = null,
            droppedPin = null,
        )
    }

    private fun smoothAngleDeg(fromDeg: Float, toDeg: Float, alpha: Float): Float {
        val delta = FeaturedRoadRouter.normalizeSignedAngleDeg((toDeg - fromDeg).toDouble()).toFloat()
        return ((fromDeg + delta * alpha) + 360f) % 360f
    }

    private companion object {
        const val PREFS_NAME = "featured_3d_prefs"
        const val DEFAULT_AREA_ID = "phnom_penh"
        const val MBTILES_VERSION = 23
        const val CAMBODIA_BASE_VERSION = 5
        const val CAMBODIA_BUILDINGS_VERSION = 1
        const val CAMBODIA_DEM_VERSION = 1
    }
}
