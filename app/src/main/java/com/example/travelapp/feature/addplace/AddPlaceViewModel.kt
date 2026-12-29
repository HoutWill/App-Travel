package com.example.travelapp.feature.addplace

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.navigation.AddPlaceRoute
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.usecase.place.AddPlaceUseCase
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class AddPlaceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPlacesUseCase: GetPlacesUseCase,
    private val addPlaceUseCase: AddPlaceUseCase,
) : ViewModel() {

    private val route: AddPlaceRoute = savedStateHandle.toRoute<AddPlaceRoute>()
    private val _uiState = MutableStateFlow(AddPlaceUiState())
    val uiState: StateFlow<AddPlaceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val provinces = getPlacesUseCase.observeProvinces().first()
            val defaultProvince = provinces.firstOrNull()
            val initLat = route.initialLat ?: defaultProvince?.centerLat ?: 11.5564
            val initLng = route.initialLng ?: defaultProvince?.centerLng ?: 104.9282
            _uiState.update { state ->
                state.copy(
                    provinces = provinces,
                    hasCustomCoordinates = route.initialLat != null && route.initialLng != null,
                    values = state.values.copy(
                        provinceId = defaultProvince?.id,
                        latitude = formatCoord(initLat),
                        longitude = formatCoord(initLng),
                    ),
                )
            }
        }
    }

    fun onNameChange(value: String) = updateValues { it.copy(name = value) }
    fun onNameKmChange(value: String) = updateValues { it.copy(nameKm = value) }
    fun onCategorySelect(category: PlaceCategory) = updateValues { it.copy(category = category) }
    fun onDescriptionChange(value: String) = updateValues { it.copy(description = value) }
    fun onAddressChange(value: String) = updateValues { it.copy(address = value) }
    fun onVisitorPriceChange(value: String) = updateValues { it.copy(visitorPriceUsd = value) }
    fun onLocalPriceChange(value: String) = updateValues { it.copy(localPriceUsd = value) }
    fun onPriceNoteChange(value: String) = updateValues { it.copy(priceNote = value) }
    fun onOpeningHoursChange(value: String) = updateValues { it.copy(openingHours = value) }
    fun onDressCodeChange(value: String) = updateValues { it.copy(dressCodeNote = value) }
    fun onVisitorTipChange(value: String) = updateValues { it.copy(visitorTip = value) }
    fun onImageUriChange(uri: String?) = updateValues { it.copy(imageUri = uri) }

    fun onProvinceSelect(province: Province) {
        _uiState.update { state ->
            val updated = if (!state.hasCustomCoordinates) {
                state.values.copy(
                    provinceId = province.id,
                    latitude = formatCoord(province.centerLat),
                    longitude = formatCoord(province.centerLng),
                )
            } else {
                state.values.copy(provinceId = province.id)
            }
            state.copy(values = updated, submitError = null)
        }
    }

    fun onLatitudeChange(value: String) {
        _uiState.update {
            it.copy(
                values = it.values.copy(latitude = value),
                hasCustomCoordinates = true,
                submitError = null,
            )
        }
    }

    fun onLongitudeChange(value: String) {
        _uiState.update {
            it.copy(
                values = it.values.copy(longitude = value),
                hasCustomCoordinates = true,
                submitError = null,
            )
        }
    }

    fun onSave() {
        val state = _uiState.value
        val v = state.values
        val nameError = if (v.name.isBlank()) "Enter a place name" else null
        val descError = if (v.description.isBlank()) "Add a short description" else null
        if (nameError != null || descError != null) {
            _uiState.update { it.copy(nameError = nameError, descriptionError = descError) }
            return
        }

        val visitorPrice = v.visitorPriceUsd.trim().toDoubleOrNull() ?: 0.0
        val localPrice = v.localPriceUsd.trim().toDoubleOrNull() ?: 0.0
        val lat = v.latitude.trim().toDoubleOrNull()
        val lng = v.longitude.trim().toDoubleOrNull()
        val provinceId = v.provinceId ?: state.provinces.firstOrNull()?.id ?: 0L

        if (lat == null || lng == null) {
            _uiState.update { it.copy(submitError = "Enter valid coordinates") }
            return
        }

        _uiState.update { it.copy(isSaving = true, submitError = null) }
        viewModelScope.launch {
            val place = Place(
                provinceId = provinceId,
                name = v.name,
                nameKm = v.nameKm.ifBlank { null },
                category = v.category,
                description = v.description,
                address = v.address,
                latitude = lat,
                longitude = lng,
                visitorPriceUsd = visitorPrice,
                localPriceUsd = localPrice,
                priceNote = v.priceNote.ifBlank { null },
                openingHours = v.openingHours,
                dressCodeNote = v.dressCodeNote.ifBlank { null },
                visitorTip = v.visitorTip.ifBlank { null },
                imageUri = v.imageUri,
                isUserAdded = true,
            )
            addPlaceUseCase(place)
                .onSuccess { newId ->
                    _uiState.update { it.copy(isSaving = false, savedPlaceId = newId) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSaving = false, submitError = error.message) }
                }
        }
    }

    private fun updateValues(
        transform: (com.example.travelapp.core.designsystem.component.PlaceFormValues) -> com.example.travelapp.core.designsystem.component.PlaceFormValues,
    ) {
        _uiState.update {
            it.copy(
                values = transform(it.values),
                nameError = null,
                descriptionError = null,
                submitError = null,
            )
        }
    }

    private fun formatCoord(value: Double): String = String.format(Locale.US, "%.4f", value)
}
