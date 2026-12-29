package com.example.travelapp.feature.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.ConfirmDialog
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.LoopingTripHeroCarousel
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.feature.home.provinceCoverImage

@Composable
fun TripsScreen(
    onBack: () -> Unit,
    onOpenTrip: (Long) -> Unit,
    onPlanNewTrip: () -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = TravelAppTheme.colors

    var selectedTag by rememberSaveable { mutableStateOf("All") }
    val heroSlides = remember { CAMBODIA_STARTER_TRIPS.map { it.toHeroSlide() } }
    val tags = remember { listOf("All") + CAMBODIA_STARTER_TRIPS.map { it.tag }.distinct() }
    val visibleStarters = remember(selectedTag) {
        if (selectedTag == "All") CAMBODIA_STARTER_TRIPS
        else CAMBODIA_STARTER_TRIPS.filter { it.tag == selectedTag }
    }

    LaunchedEffect(state.createdTripId) {
        val newId = state.createdTripId
        if (newId != null) {
            viewModel.onCreatedNavigated()
            onOpenTrip(newId)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Trips", onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onPlanNewTrip,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Plan a trip") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // 1. Looping Animated Hero Content Display for Trips
            item(key = "trips_hero", contentType = "trips_hero") {
                LoopingTripHeroCarousel(
                    slides = heroSlides,
                    onSlideClick = { slide ->
                        val template = CAMBODIA_STARTER_TRIPS.firstOrNull { it.id == slide.id }
                            ?: CAMBODIA_STARTER_TRIPS.first()
                        viewModel.onCreateStarterTrip(template)
                    },
                    height = 290.dp,
                    bottomContentPadding = 38.dp,
                    cornerRadius = 26.dp,
                    actionLabel = "Use trip",
                    autoAdvanceMs = 4_000L,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // 2. Quick Custom Trip Builder Banner
            item(key = "plan_banner", contentType = "plan_banner") {
                Surface(
                    onClick = onPlanNewTrip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.localBg,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Build your own trip",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Pick province, people, dates & budget in 4 easy steps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Plan a trip",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // 3. Starter Trips — Displayed as Hero Display Cards with Category Filters
            item(key = "starters_header", contentType = "starters_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Starter trips (${CAMBODIA_STARTER_TRIPS.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Ready-made Cambodia routes — tap any hero card to customize",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = tags,
                            key = { "tag_$it" },
                            contentType = { "tag_chip" },
                        ) { tag ->
                            SelectableChip(
                                label = tag,
                                selected = selectedTag == tag,
                                onClick = { selectedTag = tag },
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(
                            items = visibleStarters,
                            key = { "starter_hero_${it.id}" },
                            contentType = { "starter_hero_card" },
                        ) { template ->
                            StarterHeroCard(
                                template = template,
                                onClick = { viewModel.onCreateStarterTrip(template) },
                            )
                        }
                    }
                }
            }

            // 4. Saved User Trips
            item(key = "your_trips_header", contentType = "header") {
                Text(
                    text = "Your trips (${state.trips.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            if (state.trips.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        EmptyStateView(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "No saved trips yet",
                            body = "Tap any starter trip hero above or plan a custom trip.",
                            actionLabel = "Add Khnang Phsa trip",
                            onAction = { viewModel.onCreateStarterTrip() },
                        )
                    }
                }
            } else {
                items(
                    items = state.trips,
                    key = { it.id },
                    contentType = { "trip_card" },
                ) { trip ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clickable { onOpenTrip(trip.id) },
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Image(
                                painter = painterResource(
                                    id = provinceCoverImage(trip.provinceId ?: 11L),
                                ),
                                contentDescription = trip.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = trip.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val datePart = TripDateFormatter.formatRange(trip.startDateEpochDay, trip.days)
                                val metaLine = buildList {
                                    if (datePart != null) add(datePart)
                                    add("${trip.days}d")
                                    add("${trip.effectivePeopleCount} ${if (trip.effectivePeopleCount == 1) "person" else "people"}")
                                    if (trip.budgetUsd > 0.0) add("$${trip.budgetUsd.toInt()}")
                                }.joinToString("  ")
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (trip.isSharedGroup) {
                                        "${trip.stopCount} stops  Shared (${trip.members.size})"
                                    } else {
                                        "${trip.stopCount} stops  Solo"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = { viewModel.onRequestDelete(trip) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showAddDialog) {
        AddTripDialog(
            errorMessage = state.error,
            onCreate = viewModel::onCreateTrip,
            onDismiss = viewModel::onDismissAddDialog,
        )
    }

    if (state.tripToDelete != null) {
        ConfirmDialog(
            title = "Delete trip?",
            body = "This removes the trip and its saved stops.",
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = viewModel::onConfirmDelete,
            onDismiss = viewModel::onDismissDelete,
            isDanger = true,
        )
    }
}

@Composable
private fun StarterHeroCard(
    template: StarterTripTemplate,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = Modifier
            .width(292.dp)
            .height(228.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(id = template.coverRes),
            contentDescription = template.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.24f),
                        0.42f to Color.Transparent,
                        1f to colors.heroScrim.copy(alpha = 0.90f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.photoTagBg,
            ) {
                Text(
                    text = template.provinceName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                    color = colors.photoGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.photoTagBg,
            ) {
                Text(
                    text = "${template.days}d  $${template.budgetUsd.toInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.onPhoto,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = template.title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = template.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPhoto.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = "Start",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
