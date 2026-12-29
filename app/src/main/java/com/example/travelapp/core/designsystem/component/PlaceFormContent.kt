package com.example.travelapp.core.designsystem.component

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Province

data class PlaceFormValues(
    val name: String = "",
    val nameKm: String = "",
    val provinceId: Long? = null,
    val category: PlaceCategory = PlaceCategory.NATURE,
    val description: String = "",
    val address: String = "",
    val visitorPriceUsd: String = "0",
    val localPriceUsd: String = "0",
    val priceNote: String = "",
    val openingHours: String = "",
    val dressCodeNote: String = "",
    val visitorTip: String = "",
    val latitude: String = "",
    val longitude: String = "",
    val imageUri: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceFormContent(
    values: PlaceFormValues,
    provinces: List<Province>,
    nameError: String?,
    descriptionError: String?,
    submitError: String?,
    isSaving: Boolean,
    submitLabel: String,
    onNameChange: (String) -> Unit,
    onNameKmChange: (String) -> Unit,
    onProvinceSelect: (Province) -> Unit,
    onCategorySelect: (PlaceCategory) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onVisitorPriceChange: (String) -> Unit,
    onLocalPriceChange: (String) -> Unit,
    onPriceNoteChange: (String) -> Unit,
    onOpeningHoursChange: (String) -> Unit,
    onDressCodeChange: (String) -> Unit,
    onVisitorTipChange: (String) -> Unit,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onImageUriChange: (String?) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Non-persistable URI still works for the current session.
            }
            onImageUriChange(uri.toString())
        }
    }

    var provinceExpanded by remember { mutableStateOf(false) }
    val selectedProvince = provinces.firstOrNull { it.id == values.provinceId }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Optional photo picker preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, TravelAppTheme.colors.border),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)),
                ) {
                    PlaceHeroBanner(
                        category = values.category,
                        imageUri = values.imageUri,
                        contentDescription = values.name.ifBlank { "Place photo" },
                        iconSize = 48.dp,
                        modifier = Modifier.matchParentSize(),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    ) {
                        Text(
                            text = stringResource(
                                if (values.imageUri == null) R.string.action_add_photo
                                else R.string.action_change_photo
                            ),
                        )
                    }
                    if (values.imageUri != null) {
                        TextButton(onClick = { onImageUriChange(null) }) {
                            Text(
                                text = stringResource(R.string.action_remove_photo),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        AppTextField(
            value = values.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.field_name),
            error = nameError,
        )
        AppTextField(
            value = values.nameKm,
            onValueChange = onNameKmChange,
            label = stringResource(R.string.field_name_km),
        )

        // Province picker
        ExposedDropdownMenuBox(
            expanded = provinceExpanded,
            onExpandedChange = { provinceExpanded = it },
        ) {
            OutlinedTextField(
                value = selectedProvince?.name ?: "",
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.field_province)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = TravelAppTheme.colors.border,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(
                expanded = provinceExpanded,
                onDismissRequest = { provinceExpanded = false },
            ) {
                provinces.forEach { province ->
                    DropdownMenuItem(
                        text = { Text(province.name) },
                        onClick = {
                            onProvinceSelect(province)
                            provinceExpanded = false
                        },
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.field_category),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        CategoryChipRow(
            selected = values.category,
            onSelect = { cat -> if (cat != null) onCategorySelect(cat) },
            includeAll = false,
            contentPadding = PaddingValues(0.dp),
        )

        AppTextField(
            value = values.description,
            onValueChange = onDescriptionChange,
            label = stringResource(R.string.field_description),
            error = descriptionError,
            singleLine = false,
            minLines = 3,
            maxLines = 5,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppTextField(
                value = values.visitorPriceUsd,
                onValueChange = onVisitorPriceChange,
                label = stringResource(R.string.field_visitor_price),
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
            )
            AppTextField(
                value = values.localPriceUsd,
                onValueChange = onLocalPriceChange,
                label = stringResource(R.string.field_local_price),
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
            )
        }

        AppTextField(
            value = values.priceNote,
            onValueChange = onPriceNoteChange,
            label = stringResource(R.string.field_price_note),
        )
        AppTextField(
            value = values.address,
            onValueChange = onAddressChange,
            label = stringResource(R.string.field_address),
        )
        AppTextField(
            value = values.openingHours,
            onValueChange = onOpeningHoursChange,
            label = stringResource(R.string.field_hours),
        )
        AppTextField(
            value = values.dressCodeNote,
            onValueChange = onDressCodeChange,
            label = stringResource(R.string.field_dress),
        )
        AppTextField(
            value = values.visitorTip,
            onValueChange = onVisitorTipChange,
            label = stringResource(R.string.field_tip),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppTextField(
                value = values.latitude,
                onValueChange = onLatitudeChange,
                label = stringResource(R.string.field_latitude),
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
            )
            AppTextField(
                value = values.longitude,
                onValueChange = onLongitudeChange,
                label = stringResource(R.string.field_longitude),
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.weight(1f),
            )
        }

        if (!submitError.isNullOrBlank()) {
            Text(
                text = submitError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        AppButton(
            text = submitLabel,
            onClick = onSubmit,
            enabled = !isSaving,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
    }
}
