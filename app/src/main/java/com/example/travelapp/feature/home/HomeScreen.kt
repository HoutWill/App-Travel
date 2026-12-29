package com.example.travelapp.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.BrandTopBar
import com.example.travelapp.core.designsystem.component.FeaturedSpotlightCard
import com.example.travelapp.core.designsystem.component.LoopingTripHeroCarousel
import com.example.travelapp.core.designsystem.component.PhotoActionCard
import com.example.travelapp.core.designsystem.component.PhotoTileCard
import com.example.travelapp.core.designsystem.component.PlaceMiniCard
import com.example.travelapp.core.designsystem.component.ShortcutIconTile
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.util.ExternalLinkHelper
import com.example.travelapp.data.local.partners.CambodiaPartnersData
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.feature.trips.CAMBODIA_STARTER_TRIPS

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenSearch: () -> Unit,
    onOpenTrips: () -> Unit,
    onOpenRoutes: () -> Unit,
    onOpenExpense: () -> Unit,
    onOpenRent: () -> Unit,
    onOpenSos: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSocial: () -> Unit,
    onOpenCategory: (PlaceCategory) -> Unit,
    onOpenProvince: (Long) -> Unit,
    onOpenPlace: (Long) -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
            ) {
                LoopingTripHeroCarousel(
                    slides = heroSlides,
                    onSlideClick = { onOpenTrips() },
                    height = 402.dp,
                    bottomContentPadding = 66.dp,
                    actionLabel = "Trips",
                    autoAdvanceMs = 4_200L,
                    topOverlay = {
                        BrandTopBar(
                            title = stringResource(R.string.app_name),
                            profileName = state.currentUserName,
                            onProfileClick = onOpenProfile,
                            overlayOnPhoto = true,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 4.dp),
                        )
                    },
                )

                // Straddling floating pill search bar
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(56.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(50),
                            ambientColor = colors.heroScrim.copy(alpha = 0.25f),
                            spotColor = colors.heroScrim.copy(alpha = 0.25f),
                        )
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, colors.border.copy(alpha = 0.8f), RoundedCornerShape(50))
                        .clickable(onClick = onOpenSearch)
                        .padding(start = 20.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.home_search_cta),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.mutedSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Primary Photo Action Cards (Trips & Routes) + 5 Utility Hubs (Expense, Rent, SOS, Calendar, Social)
        item(key = "quick_actions", contentType = "quick_actions") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PhotoActionCard(
                        imageRes = R.drawable.mountain_bokor_park,
                        icon = Icons.Rounded.Luggage,
                        title = "Trips",
                        subtitle = "Plan & starter trips",
                        onClick = onOpenTrips,
                        modifier = Modifier.weight(1f),
                    )
                    PhotoActionCard(
                        imageRes = R.drawable.mountain_aural,
                        icon = Icons.Rounded.Route,
                        title = "Routes",
                        subtitle = "Bus & taxi guide",
                        onClick = onOpenRoutes,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ShortcutIconTile(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        label = "Expense",
                        highlighted = true,
                        onClick = onOpenExpense,
                        modifier = Modifier.weight(1f),
                    )
                    ShortcutIconTile(
                        icon = Icons.Rounded.TwoWheeler,
                        label = "Rent",
                        onClick = onOpenRent,
                        modifier = Modifier.weight(1f),
                    )
                    ShortcutIconTile(
                        icon = Icons.Rounded.Shield,
                        label = "SOS",
                        onClick = onOpenSos,
                        modifier = Modifier.weight(1f),
                    )
                    ShortcutIconTile(
                        icon = Icons.Rounded.CalendarMonth,
                        label = "Calendar",
                        onClick = onOpenCalendar,
                        modifier = Modifier.weight(1f),
                    )
                    ShortcutIconTile(
                        icon = Icons.Rounded.PlayCircle,
                        label = "Social",
                        onClick = onOpenSocial,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Top picks (big portrait magazine story cards)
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
                            )
                        }
                    }
                }
            }
        }

        // Highland Spotlight card
        item(key = "spotlight", contentType = "spotlight") {
            FeaturedSpotlightCard(
                imageRes = R.drawable.mountain_aural,
                kicker = "HIGHLAND PICK",
                title = "Aural Mountain",
                subtitle = "Cambodia's highest peak at 1,813 m",
                onClick = { onOpenPlace(22L) },
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        // Browse by type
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
                            title = category.label,
                            onClick = { onOpenCategory(category) },
                            width = 168.dp,
                            height = 136.dp,
                            cornerRadius = 20.dp,
                        )
                    }
                }
            }
        }

        // Provinces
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
                                title = province.name,
                                subtitle = province.region,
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

        // Good to know
        item(key = "facts", contentType = "facts") {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_good_to_know),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FactCard(
                        title = stringResource(R.string.fact_currency_title),
                        value = stringResource(R.string.fact_currency_value),
                        modifier = Modifier.weight(1f),
                    )
                    FactCard(
                        title = stringResource(R.string.fact_season_title),
                        value = stringResource(R.string.fact_season_value),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FactCard(
                        title = stringResource(R.string.fact_dress_title),
                        value = stringResource(R.string.fact_dress_value),
                        modifier = Modifier.weight(1f),
                    )
                    FactCard(
                        title = stringResource(R.string.fact_emergency_title),
                        value = stringResource(R.string.fact_emergency_value),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Trusted local platforms
        item(key = "partners_section", contentType = "partners_section") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Local platforms",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = CambodiaPartnersData.all,
                        key = { "partner_${it.id}" },
                        contentType = { "partner_card" },
                    ) { partner ->
                        Surface(
                            modifier = Modifier
                                .width(214.dp)
                                .clickable { ExternalLinkHelper.openUrl(context, partner.url) },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.border),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        painter = painterResource(id = partner.logoRes),
                                        contentDescription = "${partner.name} logo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.mutedSurface)
                                            .padding(4.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = partner.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = partner.type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open ${partner.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = partner.shortNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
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
    4L -> R.drawable.mountain_bokor_park
    5L -> R.drawable.beach_kep
    6L -> R.drawable.culture_bamboo_train
    7L -> R.drawable.waterfall_bou_sra
    8L -> R.drawable.nature_kampi_dolphins
    9L -> R.drawable.lake_yeak_laom
    10L -> R.drawable.temple_banteay_srei
    11L -> R.drawable.mountain_khnang_phsa
    12L -> R.drawable.nature_peam_krasop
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
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun FactCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, TravelAppTheme.colors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
