package com.example.travelapp.feature.editplace

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.designsystem.component.PlaceFormValues
import com.example.travelapp.core.navigation.EditPlaceRoute
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.usecase.place.EditPlaceUseCase
import com.example.travelapp.domain.usecase.place.GetPlaceDetailUseCase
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
class EditPlaceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPlacesUseCase: GetPlacesUseCase,
    private val getPlaceDetailUseCase: GetPlaceDetailUseCase,
    private val editPlaceUseCase: EditPlaceUseCase,
) : ViewModel() {

    private val placeId: Long = savedStateHandle.toRoute<EditPlaceRoute>().placeId
    private val _uiState = MutableStateFlow(EditPlaceUiState())
    val uiState: StateFlow<EditPlaceUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val provinces = getPlacesUseCase.observeProvinces().first()
            val place = getPlaceDetailUseCase.observePlace(placeId).first()
            if (place != null) {
                _uiState.value = EditPlaceUiState(
                    isLoading = false,
                    originalPlace = place,
                    provinces = provinces,
                    values = PlaceFormValues(
                        name = place.name,
                        nameKm = place.nameKm.orEmpty(),
                        provinceId = place.provinceId,
                        category = place.category,
                        description = place.description,
                        address = place.address,
                        visitorPriceUsd = formatPrice(place.visitorPriceUsd),
                        localPriceUsd = formatPrice(place.localPriceUsd),
                        priceNote = place.priceNote.orEmpty(),
                        openingHours = place.openingHours,
                        dressCodeNote = place.dressCodeNote.orEmpty(),
                        visitorTip = place.visitorTip.orEmpty(),
                        latitude = String.format(Locale.US, "%.4f", place.latitude),
                        longitude = String.format(Locale.US, "%.4f", place.longitude),
                        imageUri = place.imageUri,
                    ),
                )
            } else {
                _uiState.value = EditPlaceUiState(
                    isLoading = false,
                    provinces = provinces,
                    submitError = "Place not found",
                )
            }
        }
    }

    fun onNameChange(value: String) = updateValues { it.copy(name = value) }
    fun onNameKmChange(value: String) = updateValues { it.copy(nameKm = value) }
    fun onProvinceSelect(province: Province) = updateValues { it.copy(provinceId = province.id) }
    fun onCategorySelect(category: PlaceCategory) = updateValues { it.copy(category = category) }
    fun onDescriptionChange(value: String) = updateValues { it.copy(description = value) }
    fun onAddressChange(value: String) = updateValues { it.copy(address = value) }
    fun onVisitorPriceChange(value: String) = updateValues { it.copy(visitorPriceUsd = value) }
    fun onLocalPriceChange(value: String) = updateValues { it.copy(localPriceUsd = value) }
    fun onPriceNoteChange(value: String) = updateValues { it.copy(priceNote = value) }
    fun onOpeningHoursChange(value: String) = updateValues { it.copy(openingHours = value) }
    fun onDressCodeChange(value: String) = updateValues { it.copy(dressCodeNote = value) }
    fun onVisitorTipChange(value: String) = updateValues { it.copy(visitorTip = value) }
    fun onLatitudeChange(value: String) = updateValues { it.copy(latitude = value) }
    fun onLongitudeChange(value: String) = updateValues { it.copy(longitude = value) }
    fun onImageUriChange(uri: String?) = updateValues { it.copy(imageUri = uri) }

    fun onSave() {
        val state = _uiState.value
        val original = state.originalPlace ?: return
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
        val provinceId = v.provinceId ?: original.provinceId

        if (lat == null || lng == null) {
            _uiState.update { it.copy(submitError = "Enter valid coordinates") }
            return
        }

        _uiState.update { it.copy(isSaving = true, submitError = null) }
        viewModelScope.launch {
            val updated = original.copy(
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
            )
            editPlaceUseCase(updated)
                .onSuccess {
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isSaving = false, submitError = error.message) }
                }
        }
    }

    private fun updateValues(transform: (PlaceFormValues) -> PlaceFormValues) {
        _uiState.update {
            it.copy(
                values = transform(it.values),
                nameError = null,
                descriptionError = null,
                submitError = null,
            )
        }
    }

    private fun formatPrice(price: Double): String =
        if (price % 1.0 == 0.0) price.toInt().toString() else String.format(Locale.US, "%.2f", price)
}
