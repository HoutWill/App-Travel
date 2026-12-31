package com.example.travelapp.feature.tripdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.PlaceHeroBanner
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.AppStorageHelper
import com.example.travelapp.core.util.ExternalLinkHelper
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.data.local.routes.CambodiaRoutesData
import com.example.travelapp.data.local.travel.CambodiaAreaGuideData
import com.example.travelapp.data.local.travel.AreaStayOption
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.feature.home.provinceCoverImage
import java.util.Locale

@Composable
fun TripDetailScreen(
    onBack: () -> Unit,
    onGoHome: () -> Unit,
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (trip != null) {
                ExtendedFloatingActionButton(
                    modifier = Modifier.navigationBarsPadding(),
                    onClick = viewModel::onOpenAddStop,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = tr("Add stop", "បន្ថែមកន្លែង", "添加景点"),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(20.dp),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Back", "ត្រឡប់", "返回"),
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = tr("Trip not found", "រកមិនឃើញដំណើរនេះទេ", "未找到该行程"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            else -> {
                // Single unified layout: adaptive-height hero + rounded sheet with Plan & Area guide
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                ) {
                    val shareTripLabel = tr("Share trip", "ចែករំលែកដំណើរ", "分享行程")
                    TripDetailHero(
                        trip = trip,
                        state = state,
                        onBack = onBack,
                        onShare = {
                            val text = viewModel.buildShareSummaryText() ?: return@TripDetailHero
                            AppStorageHelper.shareText(context, shareTripLabel, text)
                        },
                        onOpenMap = { onOpenTripMap(trip.id, state.selectedDay) },
                        onGoHome = onGoHome,
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        UnifiedTripPlanContent(
                            state = state,
                            trip = trip,
                            onSelectDay = viewModel::onSelectDay,
                            onEditBudget = { showBudgetDialog = true },
                            onOpenPlace = onOpenPlace,
                            onOpenMap = { onOpenTripMap(trip.id, state.selectedDay) },
                            onAddStop = { placeId -> viewModel.onAddStop(placeId) },
                            onOpenAddStopSheet = viewModel::onOpenAddStop,
                            onDeleteStop = viewModel::onDeleteStop,
                            onOpenRoutesToCity = onOpenRoutesToCity,
                            onOpenEssentials = onOpenEssentials,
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

    if (showBudgetDialog && trip != null) {
        var draft by remember(trip.budgetUsd) {
            mutableStateOf(if (trip.budgetUsd > 0.0) trip.budgetUsd.toInt().toString() else "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("Target trip budget (USD)", "ថវិកាដំណើរគោលដៅ (USD)", "目标行程预算 (USD)")) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) draft = s },
                    label = { Text(tr("Target budget ($)", "ថវិកាគោលដៅ ($)", "目标预算 ($)")) },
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
                    Text(tr("Save", "រក្សាទុក", "保存"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text(tr("Cancel", "បោះបង់", "取消"))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripDetailHero(
    trip: Trip,
    state: TripDetailUiState,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onOpenMap: () -> Unit,
    onGoHome: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    val province = state.destinationProvince
    val firstStopPlace = state.stops.firstOrNull()?.place

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 268.dp),
    ) {
        when {
            province != null -> {
                AsyncImage(
                    model = provinceCoverImage(province.id),
                    contentDescription = localizedProvince(province.name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }

            firstStopPlace != null -> {
                PlaceHeroBanner(
                    placeId = firstStopPlace.id,
                    category = firstStopPlace.category,
                    imageUri = firstStopPlace.imageUri,
                    contentDescription = trip.title,
                    modifier = Modifier.matchParentSize(),
                )
            }

            else -> {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.56f),
                        0.32f to colors.heroScrim.copy(alpha = 0.14f),
                        0.58f to colors.heroScrim.copy(alpha = 0.42f),
                        1f to colors.heroScrim.copy(alpha = 0.90f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 268.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Floating glass toolbar over status bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeroCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = tr("Back", "ត្រឡប់", "返回"),
                    onClick = onBack,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    HeroCircleButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = tr("Share trip", "ចែករំលែកដំណើរ", "分享行程"),
                        onClick = onShare,
                    )
                    HeroCircleButton(
                        icon = Icons.Rounded.Map,
                        contentDescription = stringResource(R.string.nav_map),
                        onClick = onOpenMap,
                    )
                    HeroCircleButton(
                        icon = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.nav_home),
                        onClick = onGoHome,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Wrap-safe hero title + metadata pills + rounded sheet transition cap
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (trip.days == 1) {
                            tr("DAY TRIP ITINERARY", "កាលវិភាគដំណើរ 1 ថ្ងៃ", "一日游行程")
                        } else {
                            tr(
                                "${trip.days}-DAY ITINERARY",
                                "កាលវិភាគដំណើរ ${trip.days} ថ្ងៃ",
                                "${trip.days}天行程",
                            )
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.photoGold,
                    )
                    Text(
                        text = trip.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                        ),
                        color = colors.onPhoto,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        province?.name?.let { name ->
                            HeroMetaPill(
                                icon = Icons.Rounded.LocationOn,
                                label = localizedProvince(name),
                            )
                        }
                        TripDateFormatter.formatRange(trip.startDateEpochDay, trip.days)?.let { range ->
                            HeroMetaPill(
                                icon = Icons.Rounded.CalendarMonth,
                                label = range,
                            )
                        }
                        HeroMetaPill(
                            icon = Icons.Rounded.Group,
                            label = if (trip.effectivePeopleCount == 1) {
                                tr("1 person", "1 នាក់", "1人")
                            } else {
                                tr(
                                    "${trip.effectivePeopleCount} people",
                                    "${trip.effectivePeopleCount} នាក់",
                                    "${trip.effectivePeopleCount}人",
                                )
                            },
                        )
                        if (trip.budgetUsd > 0.0) {
                            HeroMetaPill(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                label = formatUsdShort(trip.budgetUsd),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(MaterialTheme.colorScheme.background),
                )
            }
        }
    }
}

@Composable
private fun HeroCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.photoButtonBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.onPhoto,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun HeroMetaPill(
    icon: ImageVector,
    label: String,
) {
    val colors = TravelAppTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.photoTagBg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onPhoto.copy(alpha = 0.90f),
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onPhoto,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedTripPlanContent(
    state: TripDetailUiState,
    trip: Trip,
    onSelectDay: (Int) -> Unit,
    onEditBudget: () -> Unit,
    onOpenPlace: (Long) -> Unit,
    onOpenMap: () -> Unit,
    onAddStop: (Long) -> Unit,
    onOpenAddStopSheet: () -> Unit,
    onDeleteStop: (Long) -> Unit,
    onOpenRoutesToCity: (String) -> Unit,
    onOpenEssentials: () -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    val dayStops = state.stopsForSelectedDay
    val province = state.destinationProvince
    val areaGuide = CambodiaAreaGuideData.forProvince(
        provinceId = province?.id,
        provinceName = province?.name ?: "Cambodia",
    )
    val routeCity = (province?.name?.let { CambodiaRoutesData.cityForProvince(it) }
        ?: state.stops.mapNotNull { it.place?.provinceName }
            .mapNotNull { CambodiaRoutesData.cityForProvince(it) }
            .firstOrNull { !it.equals("Phnom Penh", ignoreCase = true) })
    val localPlaces = remember(state.allPlaces, province?.id) {
        if (province == null) state.allPlaces.take(6)
        else state.allPlaces.filter { it.provinceId == province.id }
    }
    val stopCountsByDay = remember(state.stops) {
        state.stops.groupingBy { it.dayNumber }.eachCount()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
    ) {
        // 1. Compact Trip Quick Stats Strip (no Expenses tab link)
        item(key = "quick_stats", contentType = "stats") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickStatTile(
                    value = "${state.stops.size}",
                    label = if (state.stops.size == 1) {
                        tr("Stop planned", "កន្លែងដែលបានគ្រោង", "已规划景点")
                    } else {
                        tr("Stops planned", "កន្លែងដែលបានគ្រោង", "已规划景点")
                    },
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                QuickStatTile(
                    value = "${trip.days}",
                    label = if (trip.days == 1) tr("Day", "ថ្ងៃ", "天") else tr("Days", "ថ្ងៃ", "天"),
                    accent = colors.coral,
                    modifier = Modifier.weight(0.75f),
                )
                QuickStatTile(
                    value = if (trip.budgetUsd > 0.0) formatUsdShort(trip.budgetUsd) else tr("Set", "កំណត់", "设置"),
                    label = tr("Target budget", "ថវិកាគោលដៅ", "目标预算"),
                    accent = colors.freeText,
                    onClick = onEditBudget,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 2. Calendar-style Day Selector cards with stop counts
        item(key = "days", contentType = "days") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    count = trip.days,
                    key = { "day_${it + 1}" },
                    contentType = { "day_card" },
                ) { idx ->
                    val dayNum = idx + 1
                    val count = stopCountsByDay[dayNum] ?: 0
                    val selected = state.selectedDay == dayNum
                    val dateLabel = trip.startDateEpochDay?.let {
                        TripDateFormatter.formatShort(it + (dayNum - 1))
                    }
                    Surface(
                        onClick = { onSelectDay(dayNum) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, colors.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = tr("DAY $dayNum", "ថ្ងៃ $dayNum", "第 $dayNum 天"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (count > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                                else colors.localBg,
                                            )
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else colors.localText,
                                        )
                                    }
                                }
                            }
                            if (dateLabel != null) {
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Day Itinerary Header with 1-tap Map pill
        item(key = "itinerary_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(
                            "Day ${state.selectedDay} itinerary",
                            "កាលវិភាគថ្ងៃទី ${state.selectedDay}",
                            "第 ${state.selectedDay} 天行程",
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = when (dayStops.size) {
                            0 -> tr("Ready to plan", "ត្រៀមរៀបចំផែនការ", "准备开始规划")
                            1 -> tr("1 stop scheduled", "បានកំណត់ 1 កន្លែង", "已安排 1 个景点")
                            else -> tr(
                                "${dayStops.size} stops scheduled",
                                "បានកំណត់ ${dayStops.size} កន្លែង",
                                "已安排 ${dayStops.size} 个景点",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (dayStops.isNotEmpty()) {
                    Surface(
                        onClick = onOpenMap,
                        shape = RoundedCornerShape(50),
                        color = colors.localBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                tint = colors.localText,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = tr("Map", "ផែនទី", "地图"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.localText,
                            )
                        }
                    }
                }
            }
        }

        // 4. Numbered Itinerary Timeline
        if (dayStops.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                EmptyStateView(
                    icon = Icons.Rounded.Place,
                    title = tr(
                        "No stops for Day ${state.selectedDay}",
                        "មិនទាន់មានកន្លែងសម្រាប់ថ្ងៃទី ${state.selectedDay}",
                        "第 ${state.selectedDay} 天暂无景点",
                    ),
                    body = tr(
                        "Pick a suggestion below or tap Add stop.",
                        "ជ្រើសការណែនាំខាងក្រោម ឬចុច បន្ថែមកន្លែង។",
                        "从下方推荐选择或点击“添加景点”。",
                    ),
                    actionLabel = tr("Add stop", "បន្ថែមកន្លែង", "添加景点"),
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
                            .width(28.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 28.dp)
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(3.dp, colors.localBg, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .padding(vertical = 4.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 12.dp)
                            .clickable(enabled = place != null) {
                                if (place != null) onOpenPlace(place.id)
                            },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.border),
                        shadowElevation = 1.dp,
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
                                    .size(74.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = place?.localizedTitle() ?: tr("Place removed", "កន្លែងត្រូវបានដកចេញ", "景点已移除"),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (place != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.mutedSurface)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = place.category.localizedLabel(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                        val isFree = place.visitorPriceUsd <= 0.0
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isFree) colors.freeBg else colors.coralBg)
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = if (isFree) {
                                                    tr("Free", "ឥតគិតថ្លៃ", "免费")
                                                } else {
                                                    formatUsdShort(place.visitorPriceUsd)
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = if (isFree) colors.freeText else colors.visitorText,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    Text(
                                        text = localizedProvince(place.provinceName),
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
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                            ) {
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
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(colors.localBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Directions,
                                                contentDescription = stringResource(R.string.action_directions),
                                                tint = colors.localText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteStop(stop.id) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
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

        // 5. Smart Suggestions ("Where to go next")
        if (state.suggestions.isNotEmpty()) {
            item(key = "suggestions_section", contentType = "suggestions") {
                Column(
                    modifier = Modifier.padding(top = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = tr("Where to go next", "កន្លែងគួរទៅបន្ទាប់", "下一站去哪儿"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = tr(
                                "Smart picks for Day ${state.selectedDay}",
                                "ជម្រើសណែនាំសម្រាប់ថ្ងៃទី ${state.selectedDay}",
                                "第 ${state.selectedDay} 天精选推荐",
                            ),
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

        // 6. Divider + Destination Guide (Area moved right into Plan!)
        item(key = "area_divider", contentType = "divider") {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                color = colors.border,
            )
        }

        item(key = "area_header", contentType = "area_header") {
            val areaName = localizedProvince(areaGuide.provinceName)
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = colors.coral,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = tr("DESTINATION GUIDE", "មគ្គុទ្ទេសក៍តំបន់", "目的地攻略"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.coral,
                    )
                }
                Text(
                    text = tr("Explore $areaName", "ស្វែងយល់ពី $areaName", "探索$areaName"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = areaGuide.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 7. Side-by-side Transport & Motorbike Quick Action Cards
        item(key = "area_transport", contentType = "transport") {
            val showRoutes = routeCity != null && !routeCity.equals("Phnom Penh", ignoreCase = true)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showRoutes) {
                    val localizedCity = localizedProvince(routeCity)
                    AreaActionCard(
                        icon = Icons.Rounded.Route,
                        iconTint = colors.visitorText,
                        iconBg = colors.coralBg,
                        title = tr("Get to $localizedCity", "ធ្វើដំណើរទៅ $localizedCity", "前往$localizedCity"),
                        subtitle = tr("Bus, van & taxi fares", "តម្លៃឡានក្រុង ឡានវ៉ែន និងតាក់ស៊ី", "大巴、商务车与包车票价"),
                        onClick = { onOpenRoutesToCity(routeCity) },
                        modifier = Modifier.weight(1f),
                    )
                }
                AreaActionCard(
                    icon = Icons.Rounded.TwoWheeler,
                    iconTint = colors.localText,
                    iconBg = colors.localBg,
                    title = tr("Rent a motorbike", "ជួលម៉ូតូ", "租摩托车"),
                    subtitle = areaGuide.motorbikeRateNote,
                    onClick = onOpenEssentials,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 8. Horizontal Hotels & Stays Carousel (Airbnb/Booking style)
        item(key = "area_stays_hdr", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Hotel, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text(
                        text = tr("Where to stay", "កន្លែងស្នាក់នៅ", "住宿推荐"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(14.dp))
                }
            }
        }

        item(key = "area_stays_row", contentType = "stays_row") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = areaGuide.stays,
                    key = { "stay_${it.name}" },
                    contentType = { "stay_card" },
                ) { stay ->
                    StayCarouselCard(
                        stay = stay,
                        onClick = {
                            ExternalLinkHelper.openUrl(
                                context,
                                CambodiaAreaGuideData.agodaSearchUrl("${stay.name} ${areaGuide.provinceName}"),
                            )
                        },
                    )
                }
            }
        }

        // 9. Local Food Highlights (clean wrapped pills)
        item(key = "area_food", contentType = "food_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.coralBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Restaurant, null, tint = colors.visitorText, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            val areaName = localizedProvince(areaGuide.provinceName)
                            Text(
                                text = tr("Local food to try", "ម្ហូបក្នុងស្រុកគួរសាក", "当地必尝美食"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr("Signature flavors in $areaName", "រសជាតិពិសេសនៅ $areaName", "$areaName 特色风味"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        areaGuide.localFoodHighlights.forEach { dish ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.mutedSurface,
                            ) {
                                Text(
                                    text = dish,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 9b. Best Season & Responsible Travel (Leave No Trace)
        item(key = "area_responsible", contentType = "responsible_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    province?.bestTimeToVisit?.takeIf { it.isNotBlank() }?.let { season ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.localBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.WbSunny, null, tint = colors.localText, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text(
                                    text = tr("Best time to visit", "ពេលវេលាល្អបំផុតដើម្បីទៅលេង", "最佳旅行季节"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = season,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        HorizontalDivider(color = colors.border)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.freeBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Eco, null, tint = colors.freeText, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = tr("Travel responsibly", "ទេសចរណ៍ប្រកបដោយការទទួលខុសត្រូវ", "负责任旅行"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr("Leave No Trace across Cambodia", "កុំទុកសំរាមនៅគ្រប់ទីកន្លែងក្នុងកម្ពុជា", "在柬埔寨践行无痕旅行"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            tr("Pack out all trash", "ប្រមូលសំរាមយកទៅវិញ", "带走所有垃圾"),
                            tr("Support local guides", "គាំទ្រមគ្គុទ្ទេសក៍ក្នុងស្រុក", "支持当地向导"),
                            tr("Respect temples & wildlife", "គោរពប្រាសាទ និងសត្វព្រៃ", "尊重寺庙与野生动物"),
                        ).forEach { tip ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.freeBg,
                            ) {
                                Text(
                                    text = tip,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.freeText,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 10. Top Places in this Province with 1-tap add
        if (localPlaces.isNotEmpty()) {
            item(key = "local_places_hdr", contentType = "header") {
                val areaName = localizedProvince(areaGuide.provinceName)
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp)) {
                    Text(
                        text = tr("Top places in $areaName", "កន្លែងល្បីៗនៅ $areaName", "$areaName 热门景点"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = tr(
                            "Tap + to add directly to Day ${state.selectedDay}",
                            "ចុច + ដើម្បីបន្ថែមទៅថ្ងៃទី ${state.selectedDay}",
                            "点击 + 直接添加到第 ${state.selectedDay} 天",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(
                items = localPlaces,
                key = { "loc_${it.id}" },
                contentType = { "local_place" },
            ) { place ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                        .clickable { onOpenPlace(place.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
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
                            contentDescription = place.localizedTitle(),
                            iconSize = 24.dp,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.localizedTitle(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val priceText = if (place.visitorPriceUsd <= 0.0) {
                                tr("Free", "ឥតគិតថ្លៃ", "免费")
                            } else {
                                CurrencyFormatter.formatUsd(place.visitorPriceUsd)
                            }
                            Text(
                                text = "${place.category.localizedLabel()}  $priceText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = { onAddStop(place.id) },
                            shape = RoundedCornerShape(50),
                            color = colors.localBg,
                            modifier = Modifier.heightIn(min = 40.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = tr("+ Day ${state.selectedDay}", "+ ថ្ងៃ ${state.selectedDay}", "+ 第${state.selectedDay}天"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.localText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = TravelAppTheme.colors
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.border),
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, colors.border),
            content = content,
        )
    }
}

@Composable
private fun AreaActionCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StayCarouselCard(
    stay: AreaStayOption,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.width(248.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.localBg,
                ) {
                    Text(
                        text = stay.tier.subtitle,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.localText,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = stay.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stay.priceRangeUsd,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.coral,
            )
            Text(
                text = stay.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
            .width(194.dp)
            .height(228.dp)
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
                        0f to colors.heroScrim.copy(alpha = 0.24f),
                        0.45f to Color.Transparent,
                        1f to colors.heroScrim.copy(alpha = 0.90f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .background(colors.photoTagBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = rec.reason,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onPhoto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onQuickAdd),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, colors.onPhoto.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = tr("Add ${rec.place.name}", "បន្ថែម ${rec.place.localizedTitle()}", "添加${rec.place.localizedTitle()}"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = rec.place.localizedTitle(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = localizedProvince(rec.place.provinceName),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPhoto.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val isFree = rec.place.visitorPriceUsd <= 0.0
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isFree) colors.freeBg else MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (isFree) {
                            tr("Free", "ឥតគិតថ្លៃ", "免费")
                        } else {
                            formatUsdShort(rec.place.visitorPriceUsd)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isFree) colors.freeText else MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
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
