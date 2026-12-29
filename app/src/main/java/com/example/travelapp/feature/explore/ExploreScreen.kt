package com.example.travelapp.feature.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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

@Composable
fun ExploreScreen(
    contentPadding: PaddingValues,
    onOpenPlace: (Long) -> Unit,
    onAddPlace: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = TravelAppTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding() + 18.dp,
                    bottom = contentPadding.calculateBottomPadding() + 92.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                item(key = "header", contentType = "header") {
                    BrandTopBar(
                        title = stringResource(R.string.nav_search),
                        profileName = state.currentUserName,
                        onProfileClick = onOpenProfile,
                    )
                }

                item(key = "search", contentType = "search") {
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
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = viewModel::onOpenFilterSheet,
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            color = if (activeCount > 0) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                colors.mutedSurface
                            },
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
                }

                item(key = "categories", contentType = "categories") {
                    CategoryChipRow(
                        selected = state.criteria.category,
                        onSelect = viewModel::onCategorySelect,
                        contentPadding = PaddingValues(horizontal = 20.dp),
                    )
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

                item(key = "places_title", contentType = "section_title") {
                    Text(
                        text = stringResource(R.string.section_places),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }

                if (state.places.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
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
                            onClick = { onOpenPlace(place.id) },
                            onToggleFavorite = {
                                viewModel.onToggleFavorite(place.id, place.isFavorite)
                            },
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 8.dp,
                            ),
                        )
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
        )
    }
}
