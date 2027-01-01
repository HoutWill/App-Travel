package com.example.travelapp.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.util.AppStorageHelper
import com.example.travelapp.data.local.travel.RentHistoryStore
import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.repository.TripRepository
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

private data class StorageStats(
    val cacheSizeLabel: String = "0.0 MB",
    val rentalHistoryCount: Int = 0,
    val showDrivingSigns: Boolean = false,
    val showStreetSigns: Boolean = true,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context,
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val tripRepository: TripRepository,
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
) : ViewModel() {

    private val mapPrefs = appContext.getSharedPreferences(MAP_PREFS_NAME, Context.MODE_PRIVATE)
    private val storageStatsFlow = MutableStateFlow(
        StorageStats(
            showDrivingSigns = mapPrefs.getBoolean(KEY_SHOW_DRIVING_SIGNS, false),
            showStreetSigns = mapPrefs.getBoolean(KEY_SHOW_STREET_SIGNS, true),
        ),
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        getPlacesUseCase.observeAll(),
        tripRepository.observeTrips(),
        getUserPreferencesUseCase(),
        storageStatsFlow,
    ) { places, trips, prefs, storage ->
        SettingsUiState(
            themeMode = prefs.themeMode,
            appLanguage = prefs.appLanguage,
            travelerMode = prefs.travelerMode,
            showKhrPrimary = prefs.showKhrPrimary,
            khrRate = prefs.khrRate,
            largeTextEnabled = prefs.largeTextEnabled,
            displayZoom = prefs.displayZoom,
            autoSlideHero = prefs.autoSlideHero,
            showKhmerNames = prefs.showKhmerNames,
            useMiles = prefs.useMiles,
            offlineMapCache = prefs.offlineMapCache,
            defaultStartCity = prefs.defaultStartCity,
            defaultAuthorName = prefs.defaultAuthorName,
            currentUserName = prefs.currentUserName.takeIf { prefs.isSignedIn },
            savedCount = places.count { it.isFavorite },
            totalPlaces = places.size,
            tripsCount = trips.size,
            cacheSizeLabel = storage.cacheSizeLabel,
            rentalHistoryCount = storage.rentalHistoryCount,
            showDrivingSigns = storage.showDrivingSigns,
            showStreetSigns = storage.showStreetSigns,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) {
                val bytes = AppStorageHelper.calculateCacheBytes(appContext)
                val rentals = RentHistoryStore.load(appContext).size
                StorageStats(
                    cacheSizeLabel = AppStorageHelper.formatBytes(bytes),
                    rentalHistoryCount = rentals,
                    showDrivingSigns = mapPrefs.getBoolean(KEY_SHOW_DRIVING_SIGNS, false),
                    showStreetSigns = mapPrefs.getBoolean(KEY_SHOW_STREET_SIGNS, true),
                )
            }
            storageStatsFlow.value = stats
        }
    }

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch { updateUserPreferencesUseCase.setThemeMode(mode) }
    }

    fun onAppLanguageChange(language: AppLanguage) {
        viewModelScope.launch { updateUserPreferencesUseCase.setAppLanguage(language) }
    }

    fun onTravelerModeChange(mode: TravelerMode) {
        viewModelScope.launch { updateUserPreferencesUseCase.setTravelerMode(mode) }
    }

    fun onCurrencyChange(showKhr: Boolean) {
        viewModelScope.launch { updateUserPreferencesUseCase.setShowKhrPrimary(showKhr) }
    }

    fun onKhrRateChange(rate: Int) {
        viewModelScope.launch { updateUserPreferencesUseCase.setKhrRate(rate) }
    }

    fun onLargeTextChange(enabled: Boolean) {
        viewModelScope.launch { updateUserPreferencesUseCase.setLargeTextEnabled(enabled) }
    }

    fun onDisplayZoomChange(zoom: Float) {
        val rounded = (kotlin.math.round(zoom * 20f) / 20f).coerceIn(0.85f, 1.25f)
        viewModelScope.launch { updateUserPreferencesUseCase.setDisplayZoom(rounded) }
    }

    fun onAutoSlideHeroChange(enabled: Boolean) {
        viewModelScope.launch { updateUserPreferencesUseCase.setAutoSlideHero(enabled) }
    }

    fun onShowKhmerNamesChange(enabled: Boolean) {
        viewModelScope.launch { updateUserPreferencesUseCase.setShowKhmerNames(enabled) }
    }

    fun onUseMilesChange(useMiles: Boolean) {
        viewModelScope.launch { updateUserPreferencesUseCase.setUseMiles(useMiles) }
    }

    fun onOfflineMapCacheChange(enabled: Boolean) {
        viewModelScope.launch { updateUserPreferencesUseCase.setOfflineMapCache(enabled) }
    }

    fun onDefaultStartCityChange(city: String) {
        viewModelScope.launch { updateUserPreferencesUseCase.setDefaultStartCity(city) }
    }

    fun onDefaultAuthorChange(name: String) {
        viewModelScope.launch { updateUserPreferencesUseCase.setDefaultAuthorName(name) }
    }

    fun onClearCache(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                AppStorageHelper.clearAppCache(appContext)
            }
            refreshStorageStats()
            onResult("Cleared ${AppStorageHelper.formatBytes(freed)}")
        }
    }

    fun onClearRentalHistory(onResult: (String) -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                RentHistoryStore.clear(appContext)
            }
            refreshStorageStats()
            onResult("Rental history cleared")
        }
    }

    fun onExportTripsBackup(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                val trips = tripRepository.observeTrips().first()
                if (trips.isEmpty()) {
                    "Tov Na Backup\nNo trips saved yet."
                } else {
                    buildString {
                        appendLine("Tov Na Backup (${trips.size} trips)")
                        appendLine()
                        trips.forEachIndexed { idx, trip ->
                            val expenses = tripRepository.observeExpensesForTrip(trip.id).first()
                            val spentUsd = expenses.sumOf { it.amountUsd }
                            appendLine("${idx + 1}. ${trip.title}")
                            appendLine("   Days: ${trip.days}  People: ${trip.effectivePeopleCount}  Budget: ${CurrencyFormatter.formatUsdAmount(trip.budgetUsd)}")
                            appendLine("   Spent: ${CurrencyFormatter.formatUsdAmount(spentUsd)} (${expenses.size} expenses)")
                            if (expenses.isNotEmpty()) {
                                expenses.take(15).forEach { e ->
                                    val detail = e.note?.takeIf { it.isNotBlank() } ?: e.paidBy?.takeIf { it.isNotBlank() }
                                    val suffix = if (detail != null) " ($detail)" else ""
                                    appendLine("   - ${e.category.label}: ${CurrencyFormatter.formatUsdAmount(e.amountUsd)}$suffix")
                                }
                            }
                            appendLine()
                        }
                    }.trim()
                }
            }
            onReady(summary)
        }
    }

    fun onShowDrivingSignsChange(enabled: Boolean) {
        mapPrefs.edit().putBoolean(KEY_SHOW_DRIVING_SIGNS, enabled).apply()
        storageStatsFlow.value = storageStatsFlow.value.copy(showDrivingSigns = enabled)
    }

    fun onShowStreetSignsChange(enabled: Boolean) {
        mapPrefs.edit().putBoolean(KEY_SHOW_STREET_SIGNS, enabled).apply()
        storageStatsFlow.value = storageStatsFlow.value.copy(showStreetSigns = enabled)
    }

    fun onResetSettings() {
        mapPrefs.edit()
            .putBoolean(KEY_SHOW_DRIVING_SIGNS, false)
            .putBoolean(KEY_SHOW_STREET_SIGNS, true)
            .apply()
        storageStatsFlow.value = storageStatsFlow.value.copy(
            showDrivingSigns = false,
            showStreetSigns = true,
        )
        viewModelScope.launch { updateUserPreferencesUseCase.resetSettings() }
    }

    private companion object {
        const val MAP_PREFS_NAME = "featured_3d_prefs"
        const val KEY_SHOW_DRIVING_SIGNS = "show_driving_signs"
        const val KEY_SHOW_STREET_SIGNS = "show_street_signs"
    }
}
