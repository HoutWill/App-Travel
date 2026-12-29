package com.example.travelapp.feature.tripdetail

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.PlaceHeroBanner
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.util.ExternalLinkHelper
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.data.local.routes.CambodiaRoutesData
import com.example.travelapp.data.local.travel.CambodiaAreaGuideData
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import java.util.Locale

@Composable
fun TripDetailScreen(
    onBack: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    onOpenTripMap: (Long, Int) -> Unit,
    onOpenRoutesToCity: (String) -> Unit,
    onOpenEssentials: () -> Unit,
    viewModel: TripDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val trip = state.trip

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = trip?.title ?: "Trip",
                onBack = onBack,
                actions = {
                    if (trip != null) {
                        IconButton(
                            onClick = {
                                val text = viewModel.buildShareSummaryText() ?: return@IconButton
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share trip"))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share trip",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = { onOpenTripMap(trip.id, state.selectedDay) }) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = stringResource(R.string.nav_map),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (trip != null && state.selectedTab != TripDetailTab.AREA) {
                val isExpenses = state.selectedTab == TripDetailTab.EXPENSES
                ExtendedFloatingActionButton(
                    onClick = {
                        if (isExpenses) viewModel.onOpenAddExpense() else viewModel.onOpenAddStop()
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(if (isExpenses) "Add expense" else "Add stop") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            trip == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Trip not found",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding()),
                ) {
                    // Compact Trip Meta Strip + 3-Tab Workspace Switcher
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val dateText = TripDateFormatter.formatRange(trip.startDateEpochDay, trip.days)
                        val meta = buildList {
                            state.destinationProvince?.name?.let { add(it) }
                            if (dateText != null) add(dateText)
                            add("${trip.effectivePeopleCount} ${if (trip.effectivePeopleCount == 1) "person" else "people"}")
                            if (trip.budgetUsd > 0.0) add("Budget $${trip.budgetUsd.toInt()}")
                        }.joinToString("   ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        SegmentedToggle(
                            options = TripDetailTab.entries,
                            selected = state.selectedTab,
                            labelOf = { it.label },
                            onSelect = viewModel::onSelectTab,
                            expandOptions = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    when (state.selectedTab) {
                        TripDetailTab.PLAN -> TripPlanTab(
                            state = state,
                            trip = trip,
                            bottomPadding = innerPadding.calculateBottomPadding() + 92.dp,
                            onSelectDay = viewModel::onSelectDay,
                            onOpenPlace = onOpenPlace,
                            onAddStop = { placeId -> viewModel.onAddStop(placeId) },
                            onOpenAddStopSheet = viewModel::onOpenAddStop,
                            onDeleteStop = viewModel::onDeleteStop,
                            onOpenRoutesToCity = onOpenRoutesToCity,
                        )

                        TripDetailTab.EXPENSES -> TripExpensesTab(
                            state = state,
                            trip = trip,
                            bottomPadding = innerPadding.calculateBottomPadding() + 92.dp,
                            onEditBudget = { showBudgetDialog = true },
                            onAddMemberClick = { showAddMemberDialog = true },
                            onRemoveMember = viewModel::onRemoveMember,
                            onToggleSettled = viewModel::onToggleMemberSettled,
                            onAddExpense = viewModel::onOpenAddExpense,
                            onEditExpense = viewModel::onOpenEditExpense,
                            onDeleteExpense = viewModel::onDeleteExpense,
                        )

                        TripDetailTab.AREA -> TripAreaTab(
                            state = state,
                            bottomPadding = innerPadding.calculateBottomPadding() + 32.dp,
                            onOpenRoutesToCity = onOpenRoutesToCity,
                            onOpenEssentials = onOpenEssentials,
                            onOpenPlace = onOpenPlace,
                            onAddPlaceToDay = { placeId ->
                                viewModel.onAddStop(placeId)
                                viewModel.onSelectTab(TripDetailTab.PLAN)
                            },
                        )
                    }
                }
            }
        }
    }

    if (state.showAddStopSheet) {
        AddTripStopSheet(
            dayNumber = state.selectedDay,
            places = state.allPlaces,
            onPickPlace = viewModel::onAddStop,
            onDismiss = viewModel::onDismissAddStop,
        )
    }

    if (state.showExpenseSheet && trip != null) {
        val defaultDate = (trip.startDateEpochDay ?: TripDateFormatter.todayEpochDay()) +
            (state.selectedDay - 1)
        TripExpenseSheet(
            editing = state.editingExpense,
            members = trip.members,
            defaultDateEpochDay = defaultDate,
            errorMessage = state.expenseError,
            onSave = viewModel::onSaveExpense,
            onDismiss = viewModel::onDismissExpenseSheet,
        )
    }

    if (showBudgetDialog && trip != null) {
        var draft by remember(trip.budgetUsd) {
            mutableStateOf(if (trip.budgetUsd > 0.0) trip.budgetUsd.toInt().toString() else "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Trip budget (USD)") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) draft = s },
                    label = { Text("Target budget ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onUpdateBudget(draft.toDoubleOrNull() ?: 0.0)
                        showBudgetDialog = false
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showAddMemberDialog) {
        var nameDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add trip member") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Friend name") },
                    placeholder = { Text("Sokha, Dara, Emma...") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onAddMember(nameDraft)
                        showAddMemberDialog = false
                    },
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemberDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun TripPlanTab(
    state: TripDetailUiState,
    trip: Trip,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onSelectDay: (Int) -> Unit,
    onOpenPlace: (Long) -> Unit,
    onAddStop: (Long) -> Unit,
    onOpenAddStopSheet: () -> Unit,
    onDeleteStop: (Long) -> Unit,
    onOpenRoutesToCity: (String) -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    val dayStops = state.stopsForSelectedDay
    val destinationCity = (state.destinationProvince?.name?.let { CambodiaRoutesData.cityForProvince(it) }
        ?: state.stops.mapNotNull { it.place?.provinceName }
            .mapNotNull { CambodiaRoutesData.cityForProvince(it) }
            .firstOrNull { !it.equals("Phnom Penh", ignoreCase = true) })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding),
    ) {
        item(key = "days", contentType = "days") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    count = trip.days,
                    key = { "day_${it + 1}" },
                    contentType = { "day_chip" },
                ) { idx ->
                    val dayNum = idx + 1
                    SelectableChip(
                        label = TripDateFormatter.formatDayChip(trip.startDateEpochDay, dayNum),
                        selected = state.selectedDay == dayNum,
                        onClick = { onSelectDay(dayNum) },
                    )
                }
            }
        }

        if (destinationCity != null && !destinationCity.equals("Phnom Penh", ignoreCase = true)) {
            item(key = "route_link", contentType = "route_link") {
                Surface(
                    onClick = { onOpenRoutesToCity(destinationCity) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.localBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Route,
                            contentDescription = null,
                            tint = colors.localText,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "How to get to $destinationCity",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Compare bus, van, motorbike, and taxi prices",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = colors.localText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (dayStops.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EmptyStateView(
                    icon = Icons.Rounded.Place,
                    title = "No stops for Day ${state.selectedDay}",
                    body = "Pick a suggestion below or tap Add stop.",
                    actionLabel = "Add stop",
                    onAction = onOpenAddStopSheet,
                )
            }
        } else {
            itemsIndexed(
                items = dayStops,
                key = { _, stop -> "stop_${stop.id}" },
                contentType = { _, _ -> "stop_timeline_row" },
            ) { index, stop ->
                val place = stop.place
                val isLast = index == dayStops.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .width(30.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 24.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .padding(vertical = 4.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 14.dp)
                            .clickable(enabled = place != null) {
                                if (place != null) onOpenPlace(place.id)
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.mutedSurface,
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PlaceHeroBanner(
                                placeId = place?.id ?: 0L,
                                category = place?.category ?: PlaceCategory.NATURE,
                                imageUri = place?.imageUri,
                                contentDescription = place?.name ?: "Stop",
                                iconSize = 26.dp,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = place?.name ?: "Place removed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (place != null) {
                                    Text(
                                        text = place.provinceName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (!stop.note.isNullOrBlank()) {
                                    Text(
                                        text = stop.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (place != null) {
                                IconButton(
                                    onClick = {
                                        MapIntentHelper.openDirections(
                                            context = context,
                                            latitude = place.latitude,
                                            longitude = place.longitude,
                                            label = place.name,
                                        )
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Directions,
                                        contentDescription = stringResource(R.string.action_directions),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteStop(stop.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart TripSuggestionEngine ("Where to go next") linked directly to this Trip
        if (state.suggestions.isNotEmpty()) {
            item(key = "suggestions_section", contentType = "suggestions") {
                Column(
                    modifier = Modifier.padding(top = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = "Where to go next",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Smart picks for Day ${state.selectedDay} based on your route and budget",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = state.suggestions,
                            key = { "sug_${it.place.id}" },
                            contentType = { "suggestion_card" },
                        ) { rec ->
                            TripSuggestionCard(
                                rec = rec,
                                onOpen = { onOpenPlace(rec.place.id) },
                                onQuickAdd = { onAddStop(rec.place.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripSuggestionCard(
    rec: RecommendedPlace,
    onOpen: () -> Unit,
    onQuickAdd: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = Modifier
            .width(196.dp)
            .height(216.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen),
    ) {
        PlaceHeroBanner(
            placeId = rec.place.id,
            category = rec.place.category,
            imageUri = rec.place.imageUri,
            contentDescription = rec.place.name,
            iconSize = 38.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.14f),
                        0.45f to Color.Transparent,
                        1f to colors.heroScrim.copy(alpha = 0.88f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.photoTagBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = rec.reason,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPhoto,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onQuickAdd),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add ${rec.place.name}",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            Text(
                text = rec.place.name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${rec.place.provinceName}  ${CurrencyFormatter.formatUsd(rec.place.visitorPriceUsd)}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPhoto.copy(alpha = 0.84f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TripExpensesTab(
    state: TripDetailUiState,
    trip: Trip,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onEditBudget: () -> Unit,
    onAddMemberClick: () -> Unit,
    onRemoveMember: (String) -> Unit,
    onToggleSettled: (String) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (TripExpense) -> Unit,
    onDeleteExpense: (Long) -> Unit,
) {
    val colors = TravelAppTheme.colors
    val summary = state.splitSummary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Budget vs Spent Hero Card (Tracker-App inspired)
        item(key = "budget_hero", contentType = "budget_hero") {
            val containerColor = if (summary.isOverBudget) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            }
            val onContainer = if (summary.isOverBudget) {
                MaterialTheme.colorScheme.onError
            } else {
                MaterialTheme.colorScheme.onPrimary
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = containerColor,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (summary.isOverBudget) "OVER BUDGET" else "TRIP SPENT",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = onContainer.copy(alpha = 0.80f),
                        )
                        Surface(
                            onClick = onEditBudget,
                            shape = RoundedCornerShape(50),
                            color = onContainer.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Edit, null, tint = onContainer, modifier = Modifier.size(13.dp))
                                Text(
                                    text = if (summary.budgetUsd > 0.0) "Budget $${summary.budgetUsd.toInt()}" else "Set budget",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onContainer,
                                )
                            }
                        }
                    }

                    Text(
                        text = formatUsdShort(summary.totalSpentUsd),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                        color = onContainer,
                    )

                    val subLine = buildList {
                        if (summary.totalSpentUsd > 0.0) add(CurrencyFormatter.formatKhr(summary.totalSpentUsd))
                        add("${formatUsdShort(summary.perPersonShareUsd)} / person")
                    }.joinToString("   ")
                    Text(
                        text = subLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = onContainer.copy(alpha = 0.88f),
                    )

                    if (summary.budgetUsd > 0.0) {
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(onContainer.copy(alpha = 0.22f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(summary.progress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(if (summary.isOverBudget) onContainer else colors.photoGold),
                            )
                        }
                        val statusText = if (summary.isOverBudget) {
                            "${formatUsdShort(-summary.remainingUsd)} over target"
                        } else {
                            "${formatUsdShort(summary.remainingUsd)} left of ${formatUsdShort(summary.budgetUsd)}"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = onContainer.copy(alpha = 0.86f),
                        )
                    }
                }
            }
        }

        // Solo vs Shared Group Split Card
        item(key = "group_split", contentType = "group_split") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = colors.mutedSurface,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = if (trip.isSharedGroup) "Shared split (${trip.members.size})" else "Solo trip expenses",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (trip.isSharedGroup) {
                                    "Equal split: ${formatUsdShort(summary.perPersonShareUsd)} each"
                                } else {
                                    "Add friends anytime to split bills together"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onAddMemberClick,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = "Add member",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    if (trip.isSharedGroup) {
                        summary.memberBalances.forEach { bal ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bal.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Paid ${formatUsdShort(bal.paidUsd)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val netLabel = when {
                                        bal.isSettled -> "Settled"
                                        bal.netBalanceUsd > 0.01 -> "+${formatUsdShort(bal.netBalanceUsd)}"
                                        else -> "-${formatUsdShort(-bal.netBalanceUsd)}"
                                    }
                                    Surface(
                                        onClick = { onToggleSettled(bal.name) },
                                        shape = RoundedCornerShape(50),
                                        color = if (bal.isSettled) colors.freeBg else MaterialTheme.colorScheme.surface,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (bal.isSettled) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = colors.freeText,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                            Text(
                                                text = netLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    bal.isSettled -> colors.freeText
                                                    bal.netBalanceUsd > 0.01 -> MaterialTheme.colorScheme.primary
                                                    else -> MaterialTheme.colorScheme.error
                                                },
                                            )
                                        }
                                    }
                                    if (bal.name != state.defaultMeName) {
                                        IconButton(
                                            onClick = { onRemoveMember(bal.name) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove ${bal.name}",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (summary.settlements.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Who owes whom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    summary.settlements.forEach { s ->
                                        Text(
                                            text = "${s.fromMember} pays ${s.toMember} ${formatUsdShort(s.amountUsd)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category breakdown pills
        if (summary.categoryTotalsUsd.isNotEmpty()) {
            item(key = "cat_totals", contentType = "cat_totals") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = summary.categoryTotalsUsd.entries.sortedByDescending { it.value },
                        key = { "ct_${it.key.name}" },
                        contentType = { "cat_pill" },
                    ) { (cat, total) ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.mutedSurface,
                        ) {
                            Text(
                                text = "${cat.label}  ${formatUsdShort(total)}",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        // Expense list header
        item(key = "exp_header", contentType = "header") {
            Text(
                text = "Expenses (${state.expenses.size})",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (state.expenses.isEmpty()) {
            item(key = "exp_empty", contentType = "empty") {
                EmptyStateView(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    title = "No expenses logged yet",
                    body = "Log food, hotel, motorbike, or tickets in USD or Riel.",
                    actionLabel = "Add expense",
                    onAction = onAddExpense,
                )
            }
        } else {
            items(
                items = state.expenses,
                key = { "exp_${it.id}" },
                contentType = { "expense_row" },
            ) { expense ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditExpense(expense) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.mutedSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = expense.category.label.take(2).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = expense.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = buildList {
                                add(expense.category.label)
                                add(expense.paymentMethod.label)
                                expense.paidBy?.let { add("by $it") }
                                add(TripDateFormatter.formatShort(expense.expenseDateEpochDay))
                            }.joinToString("  ")
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatUsdShort(expense.amountUsd),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (expense.currency == ExpenseCurrency.KHR) {
                                Text(
                                    text = "${expense.originalAmount.toLong()}៛",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDeleteExpense(expense.id) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripAreaTab(
    state: TripDetailUiState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenRoutesToCity: (String) -> Unit,
    onOpenEssentials: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    onAddPlaceToDay: (Long) -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    val province = state.destinationProvince
    val areaGuide = CambodiaAreaGuideData.forProvince(
        provinceId = province?.id,
        provinceName = province?.name ?: "Cambodia",
    )
    val routeCity = province?.name?.let { CambodiaRoutesData.cityForProvince(it) }
    val localPlaces = remember(state.allPlaces, province?.id) {
        if (province == null) state.allPlaces.take(6)
        else state.allPlaces.filter { it.provinceId == province.id }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "area_intro", contentType = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = areaGuide.provinceName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = areaGuide.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Booking.com-style Hotels / Stays (Low -> Normal -> High)
        item(key = "stays_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Hotel, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Hotels & stays",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                TextButton(
                    onClick = {
                        ExternalLinkHelper.openUrl(
                            context,
                            CambodiaAreaGuideData.agodaSearchUrl(areaGuide.provinceName),
                        )
                    },
                ) {
                    Text("Agoda")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(15.dp))
                }
            }
        }

        items(
            items = areaGuide.stays,
            key = { "stay_${it.name}" },
            contentType = { "stay_card" },
        ) { stay ->
            Surface(
                onClick = {
                    ExternalLinkHelper.openUrl(
                        context,
                        CambodiaAreaGuideData.agodaSearchUrl("${stay.name} ${areaGuide.provinceName}"),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = colors.mutedSurface,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stay.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Text(
                                text = stay.tier.subtitle,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = stay.priceRangeUsd,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stay.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Local Food Highlights
        item(key = "food_card", contentType = "food_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.mutedSurface,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Restaurant, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Local food to try",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    areaGuide.localFoodHighlights.forEach { dish ->
                        Text(
                            text = dish,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Motorbike Rental & Transport links
        item(key = "transport_card", contentType = "transport_card") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    onClick = onOpenEssentials,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.localBg,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.TwoWheeler, null, tint = colors.localText, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rent a motorbike",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = areaGuide.motorbikeRateNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = colors.localText, modifier = Modifier.size(18.dp))
                    }
                }
                if (routeCity != null && !routeCity.equals("Phnom Penh", ignoreCase = true)) {
                    Surface(
                        onClick = { onOpenRoutesToCity(routeCity) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.mutedSurface,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Route, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Routes to $routeCity",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Bus, minivan, motorbike, and taxi options",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Local places in this province with 1-tap add
        if (localPlaces.isNotEmpty()) {
            item(key = "local_places_hdr", contentType = "header") {
                Text(
                    text = "Top places in ${areaGuide.provinceName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(
                items = localPlaces,
                key = { "loc_${it.id}" },
                contentType = { "local_place" },
            ) { place ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlace(place.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.mutedSurface,
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PlaceHeroBanner(
                            placeId = place.id,
                            category = place.category,
                            imageUri = place.imageUri,
                            contentDescription = place.name,
                            iconSize = 24.dp,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${place.category.label}   ${CurrencyFormatter.formatUsd(place.visitorPriceUsd)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { onAddPlaceToDay(place.id) }) {
                            Text("+ Day ${state.selectedDay}")
                        }
                    }
                }
            }
        }
    }
}

private fun formatUsdShort(usd: Double): String {
    if (usd <= 0.0) return "$0"
    val isWhole = kotlin.math.abs(usd - usd.toLong()) < 0.005
    return if (isWhole) "$${usd.toLong()}" else String.format(Locale.US, "$%.2f", usd)
}
