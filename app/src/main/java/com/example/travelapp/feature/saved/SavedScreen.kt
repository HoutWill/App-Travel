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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppTextField
import com.example.travelapp.core.designsystem.component.BrandTopBar
import com.example.travelapp.core.designsystem.component.ConfirmDialog
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.PlaceCard
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.UserRole

@Composable
fun SavedScreen(
    contentPadding: PaddingValues,
    onOpenPlace: (Long) -> Unit,
    onEditPlace: (Long) -> Unit,
    onAddPlace: () -> Unit,
    onReplayIntro: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: SavedViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = TravelAppTheme.colors
    var authorDraft by remember(state.defaultAuthorName) { mutableStateOf(state.defaultAuthorName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "title", contentType = "title") {
            BrandTopBar(
                title = stringResource(R.string.nav_saved),
                profileName = state.currentUserName,
                onProfileClick = onOpenProfile,
                horizontalPadding = 0.dp,
            )
        }

        // Calm borderless tonal Settings panel
        item(key = "settings", contentType = "settings") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.mutedSurface,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.section_settings),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    SettingRow(label = stringResource(R.string.theme_label)) {
                        SegmentedToggle(
                            options = ThemeMode.entries,
                            selected = state.themeMode,
                            labelOf = { it.label },
                            onSelect = viewModel::onThemeModeChange,
                            expandOptions = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SettingRow(label = stringResource(R.string.currency_label)) {
                        SegmentedToggle(
                            options = listOf(false, true),
                            selected = state.showKhrPrimary,
                            labelOf = { isKhr ->
                                if (isKhr) "Riel (៛)" else "USD ($)"
                            },
                            onSelect = viewModel::onCurrencyChange,
                            expandOptions = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SettingRow(label = stringResource(R.string.setting_role)) {
                        SegmentedToggle(
                            options = UserRole.entries,
                            selected = state.userRole,
                            labelOf = { it.label },
                            onSelect = viewModel::onUserRoleChange,
                            expandOptions = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppTextField(
                            value = authorDraft,
                            onValueChange = { authorDraft = it },
                            label = stringResource(R.string.setting_author),
                            modifier = Modifier.weight(1f),
                        )
                        if (authorDraft.trim() != state.defaultAuthorName) {
                            TextButton(
                                onClick = { viewModel.onDefaultAuthorChange(authorDraft) },
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Text(stringResource(R.string.action_save))
                            }
                        }
                    }

                    TextButton(
                        onClick = onReplayIntro,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(
                            text = stringResource(R.string.action_replay_intro),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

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

@Composable
private fun SettingRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}
