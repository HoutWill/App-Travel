package com.example.travelapp.feature.editplace

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.PlaceFormContent

@Composable
fun EditPlaceScreen(
    onBack: () -> Unit,
    viewModel: EditPlaceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.edit_place_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            PlaceFormContent(
                values = state.values,
                provinces = state.provinces,
                nameError = state.nameError,
                descriptionError = state.descriptionError,
                submitError = state.submitError,
                isSaving = state.isSaving,
                submitLabel = stringResource(R.string.action_save),
                onNameChange = viewModel::onNameChange,
                onNameKmChange = viewModel::onNameKmChange,
                onProvinceSelect = viewModel::onProvinceSelect,
                onCategorySelect = viewModel::onCategorySelect,
                onDescriptionChange = viewModel::onDescriptionChange,
                onAddressChange = viewModel::onAddressChange,
                onVisitorPriceChange = viewModel::onVisitorPriceChange,
                onLocalPriceChange = viewModel::onLocalPriceChange,
                onPriceNoteChange = viewModel::onPriceNoteChange,
                onOpeningHoursChange = viewModel::onOpeningHoursChange,
                onDressCodeChange = viewModel::onDressCodeChange,
                onVisitorTipChange = viewModel::onVisitorTipChange,
                onLatitudeChange = viewModel::onLatitudeChange,
                onLongitudeChange = viewModel::onLongitudeChange,
                onImageUriChange = viewModel::onImageUriChange,
                onSubmit = viewModel::onSave,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
