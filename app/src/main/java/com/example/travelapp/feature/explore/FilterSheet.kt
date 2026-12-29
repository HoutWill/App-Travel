package com.example.travelapp.feature.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.PlaceFilterCriteria
import com.example.travelapp.domain.model.PlaceSortOption
import com.example.travelapp.domain.model.PriceFilter
import com.example.travelapp.domain.model.Province

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    current: PlaceFilterCriteria,
    provinces: List<Province>,
    onApply: (PlaceFilterCriteria) -> Unit,
    onDismiss: () -> Unit,
    matchCountProvider: ((PlaceFilterCriteria) -> Int)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(current) { mutableStateOf(current) }
    val matchCount = remember(draft, matchCountProvider) {
        matchCountProvider?.invoke(draft)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.action_filter),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(
                    onClick = {
                        draft = PlaceFilterCriteria(query = draft.query, category = draft.category)
                    },
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            }

            // Sort
            FilterSectionLabel(stringResource(R.string.filter_sort))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlaceSortOption.entries.forEach { option ->
                    SelectableChip(
                        label = option.localizedLabel(),
                        selected = draft.sortBy == option,
                        onClick = { draft = draft.copy(sortBy = option) },
                    )
                }
            }

            // Price (uses active Visitor / Local price)
            FilterSectionLabel(stringResource(R.string.filter_price))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PriceFilter.entries.forEach { price ->
                    SelectableChip(
                        label = price.localizedLabel(),
                        selected = draft.priceFilter == price,
                        onClick = { draft = draft.copy(priceFilter = price) },
                    )
                }
            }

            // Rating
            FilterSectionLabel(stringResource(R.string.filter_rating))
            val ratings = listOf(
                null to stringResource(R.string.rating_any),
                4.0 to stringResource(R.string.rating_4_plus),
                4.5 to stringResource(R.string.rating_4_5_plus),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ratings.forEach { (value, label) ->
                    SelectableChip(
                        label = label,
                        selected = draft.minRating == value,
                        onClick = { draft = draft.copy(minRating = value) },
                    )
                }
            }

            // Province
            if (provinces.isNotEmpty()) {
                FilterSectionLabel(stringResource(R.string.filter_province))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectableChip(
                        label = stringResource(R.string.cat_all),
                        selected = draft.provinceId == null,
                        onClick = { draft = draft.copy(provinceId = null) },
                    )
                    provinces.forEach { province ->
                        SelectableChip(
                            label = localizedProvince(province.name),
                            selected = draft.provinceId == province.id,
                            onClick = {
                                draft = draft.copy(
                                    provinceId = if (draft.provinceId == province.id) null else province.id
                                )
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            val applyLabel = when (matchCount) {
                null -> stringResource(R.string.action_apply)
                0 -> tr("No matching places", "គ្មានកន្លែងត្រូវគ្នា", "没有匹配的景点")
                1 -> tr("Show 1 place", "បង្ហាញ 1 កន្លែង", "显示 1 个景点")
                else -> tr("Show $matchCount places", "បង្ហាញ $matchCount កន្លែង", "显示 $matchCount 个景点")
            }
            AppButton(
                text = applyLabel,
                onClick = { onApply(draft) },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FilterSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
