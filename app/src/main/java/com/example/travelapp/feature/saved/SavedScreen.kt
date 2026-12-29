package com.example.travelapp.feature.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.ConfirmDialog
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.PlaceCard
import com.example.travelapp.core.designsystem.component.SegmentedToggle

@Composable
fun SavedScreen(
    onBack: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    onEditPlace: (Long) -> Unit,
    onAddPlace: () -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.nav_saved),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (state.userRole.isAdmin) {
                item(key = "tabs", contentType = "tabs") {
                    SegmentedToggle(
                        options = SavedTab.entries,
                        selected = state.selectedTab,
                        labelOf = { tab ->
                            val count = if (tab == SavedTab.FAVORITES) state.favorites.size else state.allPlaces.size
                            "${tab.label} ($count)"
                        },
                        onSelect = viewModel::onTabSelect,
                        expandOptions = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                item(key = "saved_header", contentType = "section_header") {
                    Text(
                        text = "${stringResource(R.string.tab_favorites)} (${state.favorites.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (state.userRole.isAdmin && state.selectedTab == SavedTab.MANAGE) {
                item(key = "admin_add", contentType = "admin_add") {
                    AppButton(
                        text = stringResource(R.string.add_place_title),
                        icon = Icons.Rounded.Add,
                        onClick = onAddPlace,
                    )
                }
            }

            val itemsToShow = if (state.userRole.isAdmin && state.selectedTab == SavedTab.MANAGE) {
                state.allPlaces
            } else {
                state.favorites
            }

            if (itemsToShow.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    if (state.selectedTab == SavedTab.FAVORITES || !state.userRole.isAdmin) {
                        EmptyStateView(
                            icon = Icons.Rounded.BookmarkBorder,
                            title = stringResource(R.string.empty_saved_title),
                            body = stringResource(R.string.empty_saved_body),
                        )
                    } else {
                        EmptyStateView(
                            icon = Icons.Rounded.AddLocationAlt,
                            title = stringResource(R.string.empty_manage_title),
                            body = stringResource(R.string.empty_manage_body),
                            actionLabel = stringResource(R.string.action_add),
                            onAction = onAddPlace,
                        )
                    }
                }
            } else {
                items(
                    items = itemsToShow,
                    key = { "saved_${state.selectedTab.name}_${it.id}" },
                    contentType = { "saved_place" },
                ) { place ->
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PlaceCard(
                            place = place,
                            travelerMode = state.travelerMode,
                            showKhrPrimary = state.showKhrPrimary,
                            onClick = { onOpenPlace(place.id) },
                            onToggleFavorite = { viewModel.onToggleFavorite(place.id, place.isFavorite) },
                        )
                        if (state.userRole.isAdmin && state.selectedTab == SavedTab.MANAGE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { onEditPlace(place.id) }) {
                                    Text(stringResource(R.string.action_edit))
                                }
                                TextButton(onClick = { viewModel.onRequestDelete(place) }) {
                                    Text(
                                        text = stringResource(R.string.action_delete),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.placeToDelete != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_place_title),
            body = stringResource(R.string.delete_place_body),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete,
            isDanger = true,
        )
    }
}
