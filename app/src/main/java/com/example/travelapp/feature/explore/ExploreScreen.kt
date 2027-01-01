package com.example.travelapp.feature.explore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.BrandTopBar
import com.example.travelapp.core.designsystem.component.CategoryChipRow
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.PlaceCard
import com.example.travelapp.core.designsystem.component.PlaceMiniCard
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.data.local.travel.SearchHistoryStore
import com.example.travelapp.domain.model.PlaceSortOption
import com.example.travelapp.domain.model.PriceFilter
import androidx.compose.material.icons.rounded.Tune

private val POPULAR_SEARCHES = listOf(
    "Angkor Wat",
    "Koh Rong",
    "Khnang Phsa",
    "Kampot",
    "Kep Crab",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    contentPadding: PaddingValues,
    onOpenPlace: (Long) -> Unit,
    onAddPlace: () -> Unit,
    onOpenSaved: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenMap: () -> Unit = {},
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    var recentSearches by remember { mutableStateOf(SearchHistoryStore.load(context)) }
    var showSortSheet by remember { mutableStateOf(false) }

    fun submitQuery(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.length >= 2) {
            recentSearches = SearchHistoryStore.add(context, trimmed)
        }
    }

    fun selectSearchTerm(term: String) {
        viewModel.onQueryChange(term)
        recentSearches = SearchHistoryStore.add(context, term)
    }

    val activeProvinceName = remember(state.criteria.provinceId, state.provinces) {
        state.provinces.firstOrNull { it.id == state.criteria.provinceId }?.name
    }
    val hasActiveChips = activeProvinceName != null ||
        state.criteria.priceFilter != PriceFilter.ALL ||
        state.criteria.minRating != null ||
        state.criteria.sortBy != PlaceSortOption.BEST_MATCH

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pinned top header + sticky search bar + category chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(top = contentPadding.calculateTopPadding() + 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BrandTopBar(
                    title = stringResource(R.string.nav_search),
                    profileName = state.currentUserName,
                    onProfileClick = onOpenProfile,
                    onSavedClick = onOpenSaved,
                    savedCount = state.savedCount,
                )

                val activeCount = state.criteria.sheetFilterCount
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppSearchBar(
                        query = state.criteria.query,
                        onQueryChange = viewModel::onQueryChange,
                        placeholder = stringResource(R.string.search_hint),
                        onSearchSubmit = { submitQuery(state.criteria.query) },
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = viewModel::onOpenFilterSheet,
                        modifier = Modifier.size(52.dp),
                        shape = CircleShape,
                        color = if (activeCount > 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            colors.mutedSurface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (activeCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else colors.border,
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BadgedBox(
                                badge = {
                                    if (activeCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) {
                                            Text(activeCount.toString())
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = stringResource(R.string.action_filter),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                CategoryChipRow(
                    selected = state.criteria.category,
                    onSelect = viewModel::onCategorySelect,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                )
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 14.dp,
                        bottom = contentPadding.calculateBottomPadding() + 92.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Removable active filter chips
                    if (hasActiveChips) {
                        item(key = "active_filters", contentType = "active_filters") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                activeProvinceName?.let { name ->
                                    item(key = "chip_prov") {
                                        RemovableFilterChip(
                                            label = localizedProvince(name),
                                            onRemove = { viewModel.onProvinceSelect(null) },
                                        )
                                    }
                                }
                                if (state.criteria.priceFilter != PriceFilter.ALL) {
                                    item(key = "chip_price") {
                                        RemovableFilterChip(
                                            label = state.criteria.priceFilter.localizedLabel(),
                                            onRemove = { viewModel.onPriceFilterSelect(PriceFilter.ALL) },
                                        )
                                    }
                                }
                                state.criteria.minRating?.let { rating ->
                                    item(key = "chip_rating") {
                                        RemovableFilterChip(
                                            label = "${rating}+ ★",
                                            onRemove = { viewModel.onMinRatingSelect(null) },
                                        )
                                    }
                                }
                                if (state.criteria.sortBy != PlaceSortOption.BEST_MATCH) {
                                    item(key = "chip_sort") {
                                        RemovableFilterChip(
                                            label = state.criteria.sortBy.localizedLabel(),
                                            onRemove = { viewModel.onSortSelect(PlaceSortOption.BEST_MATCH) },
                                        )
                                    }
                                }
                                item(key = "chip_clear_all") {
                                    TextButton(onClick = viewModel::onClearFilters) {
                                        Text(
                                            text = tr("Clear all", "សម្អាតទាំងអស់", "清除全部"),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recent & Popular quick searches (shown when no active query)
                    if (state.criteria.query.isBlank() && !hasActiveChips && state.criteria.category == null) {
                        if (recentSearches.isNotEmpty()) {
                            item(key = "recent_searches", contentType = "recent") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = tr("Recent", "ថ្មីៗ", "最近搜索"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = tr("Clear", "សម្អាត", "清除"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.clickable {
                                                recentSearches = SearchHistoryStore.clear(context)
                                            },
                                        )
                                    }
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(items = recentSearches, key = { "recent_$it" }) { term ->
                                            Surface(
                                                onClick = { selectSearchTerm(term) },
                                                shape = RoundedCornerShape(50),
                                                color = colors.mutedSurface,
                                                border = BorderStroke(1.dp, colors.border),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.History,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                    Text(
                                                        text = term,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Remove",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier
                                                            .size(15.dp)
                                                            .clickable {
                                                                recentSearches = SearchHistoryStore.remove(context, term)
                                                            },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "popular_searches", contentType = "popular") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = tr("Popular searches", "ការស្វែងរកពេញនិយម", "热门搜索"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(items = POPULAR_SEARCHES, key = { "pop_$it" }) { term ->
                                        Surface(
                                            onClick = { selectSearchTerm(term) },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, colors.border),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                                    contentDescription = null,
                                                    tint = colors.coral,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = term,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    item(key = "pop_free") {
                                        Surface(
                                            onClick = { viewModel.onPriceFilterSelect(PriceFilter.FREE_ONLY) },
                                            shape = RoundedCornerShape(50),
                                            color = colors.localBg,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        ) {
                                            Text(
                                                text = tr("Free entry", "ចូលឥតគិតថ្លៃ", "免费入场"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.showForYou) {
                        item(key = "for_you_title", contentType = "section_title") {
                            Text(
                                text = stringResource(R.string.section_for_you),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }

                        item(key = "for_you_row", contentType = "for_you_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                items(
                                    items = state.recommendedPlaces,
                                    key = { "rec_${it.place.id}" },
                                    contentType = { "story_card" },
                                ) { rec ->
                                    PlaceMiniCard(
                                        place = rec.place,
                                        travelerMode = state.travelerMode,
                                        showKhrPrimary = state.showKhrPrimary,
                                        reason = rec.reason,
                                        onClick = { onOpenPlace(rec.place.id) },
                                        onToggleFavorite = {
                                            viewModel.onToggleFavorite(rec.place.id, rec.place.isFavorite)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Result count + Quick Sort + Map view pill
                    item(key = "results_bar", contentType = "results_bar") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr(
                                    if (state.places.size == 1) "1 place" else "${state.places.size} places",
                                    "${state.places.size} កន្លែង",
                                    "${state.places.size} 个景点",
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = { showSortSheet = true },
                                    shape = RoundedCornerShape(50),
                                    color = if (state.criteria.sortBy != PlaceSortOption.BEST_MATCH) {
                                        colors.localBg
                                    } else {
                                        colors.mutedSurface
                                    },
                                    border = BorderStroke(1.dp, colors.border),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = "Sort",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = state.criteria.sortBy.localizedLabel(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onOpenMap,
                                    shape = RoundedCornerShape(50),
                                    color = colors.mutedSurface,
                                    border = BorderStroke(1.dp, colors.border),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = "Open map",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.nav_map),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.places.isEmpty()) {
                        item(key = "empty", contentType = "empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                EmptyStateView(
                                    icon = Icons.Rounded.SearchOff,
                                    title = stringResource(R.string.empty_search_title),
                                    body = stringResource(R.string.empty_search_body),
                                    actionLabel = if (state.criteria.hasAnyFilter) {
                                        stringResource(R.string.action_clear)
                                    } else {
                                        null
                                    },
                                    onAction = viewModel::onClearFilters,
                                )
                                Text(
                                    text = "Try instead",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    listOf("Siem Reap", "Kampot", "Koh Rong").forEach { suggestion ->
                                        Surface(
                                            onClick = {
                                                viewModel.onClearFilters()
                                                selectSearchTerm(suggestion)
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = colors.mutedSurface,
                                            border = BorderStroke(1.dp, colors.border),
                                        ) {
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            viewModel.onClearFilters()
                                            viewModel.onPriceFilterSelect(PriceFilter.FREE_ONLY)
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = colors.localBg,
                                    ) {
                                        Text(
                                            text = "Free places",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = state.places,
                            key = { it.id },
                            contentType = { "place_card" },
                        ) { place ->
                            PlaceCard(
                                place = place,
                                travelerMode = state.travelerMode,
                                showKhrPrimary = state.showKhrPrimary,
                                onClick = {
                                    submitQuery(state.criteria.query)
                                    onOpenPlace(place.id)
                                },
                                onToggleFavorite = {
                                    viewModel.onToggleFavorite(place.id, place.isFavorite)
                                },
                                modifier = Modifier.padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    bottom = 6.dp,
                                ),
                            )
                        }
                    }
                }
            }
        }

        if (state.userRole.isAdmin) {
            ExtendedFloatingActionButton(
                onClick = onAddPlace,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_add)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 20.dp,
                        bottom = contentPadding.calculateBottomPadding() + 16.dp,
                    ),
            )
        }
    }

    if (state.isFilterSheetOpen) {
        FilterSheet(
            current = state.criteria,
            provinces = state.provinces,
            onApply = viewModel::onApplyFilters,
            onDismiss = viewModel::onDismissFilterSheet,
            matchCountProvider = viewModel::countMatching,
        )
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Sort places",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                PlaceSortOption.entries.forEach { option ->
                    val selected = state.criteria.sortBy == option
                    Surface(
                        onClick = {
                            viewModel.onSortSelect(option)
                            showSortSheet = false
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) colors.localBg else MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else colors.border,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun RemovableFilterChip(
    label: String,
    onRemove: () -> Unit,
) {
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(50),
        color = TravelAppTheme.colors.localBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove $label",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
