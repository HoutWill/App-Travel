package com.example.travelapp.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.BrandTopBar
import com.example.travelapp.core.designsystem.component.LoopingTripHeroCarousel
import com.example.travelapp.core.designsystem.component.PhotoActionCard
import com.example.travelapp.core.designsystem.component.PhotoTileCard
import com.example.travelapp.core.designsystem.component.PlaceHeroBanner
import com.example.travelapp.core.designsystem.component.PlaceMiniCard
import com.example.travelapp.core.designsystem.component.ShortcutIconTile
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.localizedRegion
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import java.util.Calendar
import com.example.travelapp.data.local.travel.OnboardingHintsStore
import com.example.travelapp.data.local.travel.RecentlyViewedStore
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.feature.trips.CAMBODIA_STARTER_TRIPS

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenSearch: () -> Unit,
    onPlanTrip: () -> Unit,
    onPlanTripForProvince: (Long) -> Unit,
    onOpenTrips: () -> Unit,
    onOpenTrip: (Long) -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenExpense: () -> Unit,
    onOpenFood: () -> Unit,
    onOpenRent: () -> Unit,
    onOpenSos: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSocial: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenPlatforms: () -> Unit,
    onOpenCategory: (PlaceCategory) -> Unit,
    onOpenProvince: (Long) -> Unit,
    onOpenPlace: (Long) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = TravelAppTheme.colors
    var showDestinationFinder by remember { mutableStateOf(false) }
    var recentPlaceIds by remember { mutableStateOf(RecentlyViewedStore.load(context)) }
    var showStartHereGuide by remember {
        mutableStateOf(OnboardingHintsStore.shouldShow(context, OnboardingHintsStore.KEY_HOME_START_HERE))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                recentPlaceIds = RecentlyViewedStore.load(context)
                showStartHereGuide = OnboardingHintsStore.shouldShow(
                    context,
                    OnboardingHintsStore.KEY_HOME_START_HERE,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val recentlyViewedPlaces = remember(recentPlaceIds, state.allPlaces) {
        val byId = state.allPlaces.associateBy { it.id }
        recentPlaceIds.mapNotNull { byId[it] }
    }

    val heroSlides = remember {
        CAMBODIA_STARTER_TRIPS.map { it.toHeroSlide() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // Non-stop looping animated Trip Hero Display + straddling search pill
        item(key = "hero", contentType = "hero") {
            Box(
                modifier = Modifier.fillMaxWidth(),
            ) {
                LoopingTripHeroCarousel(
                    slides = heroSlides,
                    onSlideClick = { onOpenTrips() },
                    height = 402.dp,
                    bottomContentPadding = 66.dp,
                    actionLabel = tr("Trips", "ដំណើរ", "行程"),
                    autoAdvanceMs = if (state.autoSlideHero) 4_200L else 0L,
                    topOverlay = {
                        BrandTopBar(
                            title = stringResource(R.string.app_name),
                            profileName = state.currentUserName,
                            onProfileClick = onOpenProfile,
                            onSavedClick = onOpenSaved,
                            savedCount = state.savedCount,
                            overlayOnPhoto = true,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 4.dp),
                        )
                    },
                )

                // Straddling floating smart Destination Finder pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 368.dp, start = 20.dp, end = 20.dp)
                        .heightIn(min = 62.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = colors.heroScrim.copy(alpha = 0.25f),
                            spotColor = colors.heroScrim.copy(alpha = 0.25f),
                        )
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, colors.border.copy(alpha = 0.85f), RoundedCornerShape(50))
                        .clickable { showDestinationFinder = true }
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.localBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = tr("Where should I go?", "គួរទៅណា?", "去哪儿玩？"),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tr("Pick what you're into", "ជ្រើសរើសអ្វីដែលអ្នកចូលចិត្ត", "选择你的兴趣偏好"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr("Match", "ស្វែងរក", "匹配"),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // 0. First-time user dismissible Start Here card
        if (showStartHereGuide) {
            item(key = "start_here_guide", contentType = "start_here_guide") {
                FirstTimeStartHereCard(
                    onMatchClick = { showDestinationFinder = true },
                    onPlanTripClick = onPlanTrip,
                    onTipsClick = onOpenTips,
                    onDismiss = {
                        OnboardingHintsStore.dismiss(context, OnboardingHintsStore.KEY_HOME_START_HERE)
                        showStartHereGuide = false
                    },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        // 1. Continue your active/upcoming trip card (personal priority #1 when present)
        state.activeTrip?.let { trip ->
            item(key = "active_trip_card", contentType = "active_trip") {
                ActiveTripResumeCard(
                    trip = trip,
                    onClick = { onOpenTrip(trip.id) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        // 2. Primary Photo Action Cards (Trips & Routes) + Swipeable Shortcuts (most important first)
        item(key = "quick_actions", contentType = "quick_actions") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PhotoActionCard(
                        imageRes = R.drawable.mountain_bokor_park,
                        icon = Icons.Rounded.Luggage,
                        title = tr("Trips", "ដំណើរកម្សាន្ត", "行程"),
                        subtitle = tr("Plan & starter trips", "រៀបចំផែនការដំណើរ", "规划与精选行程"),
                        onClick = onOpenTrips,
                        modifier = Modifier.weight(1f),
                    )
                    PhotoActionCard(
                        imageRes = R.drawable.mountain_aural,
                        icon = Icons.Rounded.Route,
                        title = tr("Routes", "ផ្លូវធ្វើដំណើរ", "交通路线"),
                        subtitle = tr("Bus & taxi guide", "ឡានក្រុង និងតាក់ស៊ី", "巴士与打车指南"),
                        onClick = onOpenRoutes,
                        modifier = Modifier.weight(1f),
                    )
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "shortcut_expense") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = tr("Expense", "ចំណាយ", "记账"),
                            highlighted = true,
                            tileSize = 62.dp,
                            onClick = onOpenExpense,
                        )
                    }
                    item(key = "shortcut_food") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.Restaurant,
                            label = tr("Food", "ម្ហូប", "美食"),
                            tileSize = 62.dp,
                            onClick = onOpenFood,
                        )
                    }
                    item(key = "shortcut_rent") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.TwoWheeler,
                            label = tr("Rent", "ជួលម៉ូតូ", "租摩托"),
                            tileSize = 62.dp,
                            onClick = onOpenRent,
                        )
                    }
                    item(key = "shortcut_sos") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.Shield,
                            label = tr("SOS", "សង្គ្រោះ", "急救"),
                            tileSize = 62.dp,
                            onClick = onOpenSos,
                        )
                    }
                    item(key = "shortcut_calendar") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.CalendarMonth,
                            label = tr("Calendar", "ប្រតិទិន", "日历"),
                            tileSize = 62.dp,
                            onClick = onOpenCalendar,
                        )
                    }
                    item(key = "shortcut_history") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.HistoryEdu,
                            label = tr("History", "ប្រវត្តិសាស្ត្រ", "历史"),
                            tileSize = 62.dp,
                            onClick = onOpenHistory,
                        )
                    }
                    item(key = "shortcut_social") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.PlayCircle,
                            label = tr("Social", "វីដេអូ", "视频"),
                            tileSize = 62.dp,
                            onClick = onOpenSocial,
                        )
                    }
                    item(key = "shortcut_tips") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.Lightbulb,
                            label = tr("Tips", "គួរដឹង", "贴士"),
                            tileSize = 62.dp,
                            onClick = onOpenTips,
                        )
                    }
                    item(key = "shortcut_apps") {
                        ShortcutIconTile(
                            icon = Icons.Rounded.Apps,
                            label = tr("Apps", "កម្មវិធី", "实用应用"),
                            tileSize = 62.dp,
                            onClick = onOpenPlatforms,
                        )
                    }
                }
            }
        }

        // 3. Best Right Now (Month-aware seasonal picks — highest-value timely info first)
        if (state.seasonalPicks.isNotEmpty()) {
            item(key = "seasonal_section", contentType = "seasonal_section") {
                val (seasonTitle, seasonSubtitle) = localizedSeasonalHeader()
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = seasonTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = seasonSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = state.seasonalPicks,
                            key = { "season_${it.id}" },
                            contentType = { "season_card" },
                        ) { place ->
                            PlaceMiniCard(
                                place = place,
                                travelerMode = state.travelerMode,
                                showKhrPrimary = state.showKhrPrimary,
                                reason = localizedProvince(place.provinceName),
                                onClick = { onOpenPlace(place.id) },
                                onToggleFavorite = {
                                    viewModel.onToggleFavorite(place.id, place.isFavorite)
                                },
                                cardWidth = 178.dp,
                                cardHeight = 232.dp,
                            )
                        }
                    }
                }
            }
        }

        // 4. Top picks (big portrait magazine story cards with 1-tap Save)
        if (state.topPicks.isNotEmpty()) {
            item(key = "top_picks_section", contentType = "top_picks_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.home_top_picks),
                        actionLabel = stringResource(R.string.home_see_all),
                        onAction = onOpenSearch,
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(
                            items = state.topPicks,
                            key = { "home_pick_${it.place.id}" },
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
        }

        // 5. Provinces
        if (state.provinces.isNotEmpty()) {
            item(key = "provinces_section", contentType = "provinces_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = stringResource(R.string.home_provinces),
                        actionLabel = stringResource(R.string.home_see_all),
                        onAction = onOpenSearch,
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = state.provinces,
                            key = { "prov_${it.id}" },
                            contentType = { "province_photo_card" },
                        ) { province ->
                            PhotoTileCard(
                                imageRes = provinceCoverImage(province.id),
                                title = localizedProvince(province.name),
                                subtitle = localizedRegion(province.region),
                                onClick = { onOpenProvince(province.id) },
                                width = 168.dp,
                                height = 216.dp,
                                cornerRadius = 22.dp,
                            )
                        }
                    }
                }
            }
        }

        // 7. Browse by type
        item(key = "categories_section", contentType = "categories_section") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.home_browse_type),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = PlaceCategory.entries,
                        key = { "cat_tile_${it.name}" },
                        contentType = { "photo_tile" },
                    ) { category ->
                        PhotoTileCard(
                            imageRes = categoryCoverImage(category),
                            title = category.localizedLabel(),
                            onClick = { onOpenCategory(category) },
                            width = 168.dp,
                            height = 136.dp,
                            cornerRadius = 20.dp,
                        )
                    }
                }
            }
        }

        // 8. Jump back in (Recently viewed places — only shown once user opens a place)
        if (recentlyViewedPlaces.isNotEmpty()) {
            item(key = "recently_viewed", contentType = "recently_viewed") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = tr("Jump back in", "មើលថ្មីៗ", "最近浏览"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = recentlyViewedPlaces,
                            key = { "recent_place_${it.id}" },
                            contentType = { "recent_place" },
                        ) { place ->
                            Surface(
                                onClick = { onOpenPlace(place.id) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                                modifier = Modifier.width(214.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PlaceHeroBanner(
                                        placeId = place.id,
                                        category = place.category,
                                        imageUri = place.imageUri,
                                        contentDescription = place.name,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp)),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = place.localizedTitle(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = localizedProvince(place.provinceName),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDestinationFinder) {
        DestinationFinderSheet(
            allPlaces = state.allPlaces,
            onOpenPlace = { placeId ->
                showDestinationFinder = false
                onOpenPlace(placeId)
            },
            onPlanTripForProvince = { provinceId ->
                showDestinationFinder = false
                onPlanTripForProvince(provinceId)
            },
            onDismiss = { showDestinationFinder = false },
        )
    }
}

@DrawableRes
private fun categoryCoverImage(category: PlaceCategory): Int = when (category) {
    PlaceCategory.NATURE -> R.drawable.mountain_bokor_park
    PlaceCategory.BEACH -> R.drawable.beach_koh_rong
    PlaceCategory.TEMPLE -> R.drawable.temple_angkor_wat
    PlaceCategory.CULTURE -> R.drawable.culture_royal_palace
    PlaceCategory.FOOD -> R.drawable.food_kep_crab_market
    PlaceCategory.HIDDEN_GEM -> R.drawable.nature_peam_krasop
}

@DrawableRes
fun provinceCoverImage(provinceId: Long): Int = when (provinceId) {
    1L -> R.drawable.temple_angkor_wat
    2L -> R.drawable.culture_royal_palace
    3L -> R.drawable.beach_koh_rong
    4L -> R.drawable.mountain_bokor_park_2
    5L -> R.drawable.food_kep_crab_market_landmark
    6L -> R.drawable.battambang_phnom_sampeau
    7L -> R.drawable.mondulkiri_misty_hills
    8L -> R.drawable.nature_kampi_dolphins
    9L -> R.drawable.lake_yeak_laom
    10L -> R.drawable.temple_banteay_chhmar
    11L -> R.drawable.mountain_khnang_phsa
    12L -> R.drawable.waterfall_tatai
    else -> R.drawable.mountain_khnang_veal
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ActiveTripResumeCard(
    trip: Trip,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val today = TripDateFormatter.todayEpochDay()
    val statusBadge = trip.startDateEpochDay?.let { start ->
        val diff = start - today
        when {
            diff > 0L -> tr("In ${diff}d", "នៅសល់ ${diff} ថ្ងៃ", "${diff}天后")
            diff + trip.days > 0L -> tr("Ongoing", "កំពុងធ្វើដំណើរ", "进行中")
            else -> tr("${trip.days}d", "${trip.days} ថ្ងៃ", "${trip.days}天")
        }
    } ?: tr("${trip.days}d", "${trip.days} ថ្ងៃ", "${trip.days}天")
    val dateRange = TripDateFormatter.formatRange(trip.startDateEpochDay, trip.days)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = provinceCoverImage(trip.provinceId ?: 1L),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = tr("CONTINUE TRIP", "បន្តដំណើរកម្សាន្ត", "继续行程"),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = colors.coral,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.localBg,
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val daysText = tr("${trip.days} days", "${trip.days} ថ្ងៃ", "${trip.days}天")
                val meta = buildList {
                    if (dateRange != null) add(dateRange)
                    else add(daysText)
                    if (trip.budgetUsd > 0.0) add(CurrencyFormatter.formatUsd(trip.budgetUsd))
                }.joinToString("   ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = tr("Open trip", "បើកដំណើរ", "打开行程"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun localizedSeasonalHeader(): Pair<String, String> {
    val month = Calendar.getInstance().get(Calendar.MONTH)
    val monthLabel = when (month) {
        Calendar.JANUARY -> tr("January", "មករា", "1月")
        Calendar.FEBRUARY -> tr("February", "កុម្ភៈ", "2月")
        Calendar.MARCH -> tr("March", "មីនា", "3月")
        Calendar.APRIL -> tr("April", "មេសា", "4月")
        Calendar.MAY -> tr("May", "ឧសភា", "5月")
        Calendar.JUNE -> tr("June", "មិថុនា", "6月")
        Calendar.JULY -> tr("July", "កក្កដា", "7月")
        Calendar.AUGUST -> tr("August", "សីហា", "8月")
        Calendar.SEPTEMBER -> tr("September", "កញ្ញា", "9月")
        Calendar.OCTOBER -> tr("October", "តុលា", "10月")
        Calendar.NOVEMBER -> tr("November", "វិច្ឆិកា", "11月")
        else -> tr("December", "ធ្នូ", "12月")
    }
    val title = tr("Best in $monthLabel", "ល្អបំផុតក្នុងខែ$monthLabel", "${monthLabel}精选好去处")
    val subtitle = when (month) {
        Calendar.NOVEMBER, Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> tr(
            "Cool dry season — clear skies for temples & beaches",
            "រដូវប្រាំងត្រជាក់ — ល្អសម្រាប់ប្រាសាទ និងឆ្នេរសមុទ្រ",
            "凉爽旱季 — 游览古寺与海岛的黄金季节",
        )
        Calendar.MARCH, Calendar.APRIL, Calendar.MAY -> tr(
            "Warm sunny days — head for islands & mountain escapes",
            "អាកាសធាតុក្តៅ — ល្អសម្រាប់កោះ និងតំបន់ភ្នំត្រជាក់",
            "晴热季节 — 适合海岛度假与山地避暑",
        )
        else -> tr(
            "Lush green season — full waterfalls & vibrant highlands",
            "រដូវវស្សាខៀវស្រងាត់ — ទឹកជ្រោះពេញទឹក និងភ្នំស្រស់ស្អាត",
            "翠绿雨季 — 瀑布水量充沛，高原满目苍翠",
        )
    }
    return title to subtitle
}

@Composable
private fun FirstTimeStartHereCard(
    onMatchClick: () -> Unit,
    onPlanTripClick: () -> Unit,
    onTipsClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr("NEW HERE? START HERE", "អ្នកប្រើថ្មី? ចាប់ផ្តើមទីនេះ", "新手入门"),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = colors.coral,
                    )
                    Text(
                        text = tr("3 easy ways to begin", "3 ជំហានងាយៗដើម្បីចាប់ផ្តើម", "3 步快速上手"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.mutedSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("Dismiss guide", "បិទការណែនាំ", "关闭引导"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StartStepPill(
                    step = "1",
                    label = tr("Match spot", "រកកន្លែង", "匹配景点"),
                    onClick = onMatchClick,
                    modifier = Modifier
                        .widthIn(min = 84.dp)
                        .weight(1f),
                )
                StartStepPill(
                    step = "2",
                    label = tr("Plan trip", "រៀបចំដំណើរ", "规划行程"),
                    onClick = onPlanTripClick,
                    modifier = Modifier
                        .widthIn(min = 84.dp)
                        .weight(1f),
                )
                StartStepPill(
                    step = "3",
                    label = tr("Local tips", "គន្លឹះក្នុងស្រុក", "当地贴士"),
                    onClick = onTipsClick,
                    modifier = Modifier
                        .widthIn(min = 84.dp)
                        .weight(1f),
                )
            }

            Text(
                text = tr(
                    "Tip: swipe the shortcut row below left for Food, Rent, SOS & History.",
                    "គន្លឹះ៖ អូសផ្លូវកាត់ខាងក្រោមទៅឆ្វេងសម្រាប់ ម្ហូប ជួលម៉ូតូ SOS និងប្រវត្តិ។",
                    "提示：向左滑动下方快捷图标，即可使用美食、租摩托、急救和历史。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StartStepPill(
    step: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        color = colors.localBg,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
