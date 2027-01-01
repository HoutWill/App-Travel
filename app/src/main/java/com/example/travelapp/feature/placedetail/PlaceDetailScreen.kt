package com.example.travelapp.feature.placedetail

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppOutlinedButton
import com.example.travelapp.core.designsystem.component.PlaceGalleryPhoto
import com.example.travelapp.core.designsystem.component.PlaceHeroBanner
import com.example.travelapp.core.designsystem.component.PlaceMiniCard
import com.example.travelapp.core.designsystem.component.PriceComparisonCard
import com.example.travelapp.core.designsystem.component.RatingInline
import com.example.travelapp.core.designsystem.component.RatingStarsDisplay
import com.example.travelapp.core.designsystem.component.bundledPlaceGallery
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.ExternalLinkHelper
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.core.util.SocialSearchHelper
import com.example.travelapp.data.local.partners.CambodiaPartnersData
import com.example.travelapp.data.local.travel.CambodiaHistoryData
import com.example.travelapp.data.local.travel.RecentlyViewedStore
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Review
import com.example.travelapp.feature.featuredmap.FeaturedAreaRegistry
import kotlinx.coroutines.launch

@Composable
fun PlaceDetailScreen(
    onBack: () -> Unit,
    onEditPlace: (Long) -> Unit,
    onOpenPlace: (Long) -> Unit,
    onOpenHistoryProvince: ((Long) -> Unit)? = null,
    onOpen3DMap: ((Place) -> Unit)? = null,
    viewModel: PlaceDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = TravelAppTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var showDriverCard by remember { mutableStateOf(false) }
    var lightboxIndex by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onBack()
    }

    LaunchedEffect(state.place?.id) {
        state.place?.id?.let { RecentlyViewedStore.record(context, it) }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.onStatusMessageShown()
        }
    }

    val place = state.place
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (place != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(thickness = 1.dp, color = colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppOutlinedButton(
                                text = tr("Add to trip", "បន្ថែមក្នុងដំណើរ", "加入行程"),
                                icon = Icons.Rounded.CalendarMonth,
                                onClick = viewModel::onOpenPickTrip,
                                modifier = Modifier.weight(1f),
                            )
                            AppButton(
                                text = stringResource(R.string.action_directions),
                                icon = Icons.Rounded.Directions,
                                onClick = {
                                    MapIntentHelper.openDirections(
                                        context = context,
                                        latitude = place.latitude,
                                        longitude = place.longitude,
                                        label = place.name,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            place == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Place not found",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            else -> {
                val galleryPhotos: List<PlaceGalleryPhoto> = remember(place.id, place.imageUri) {
                    if (place.imageUri.isNullOrBlank()) bundledPlaceGallery(place.id) else emptyList()
                }
                val hasMultiGallery = galleryPhotos.size > 1
                val heroPagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { galleryPhotos.size.coerceAtLeast(1) },
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    // 380dp swipeable multi-photo hero + overlapping 30dp rounded sheet header
                    item(key = "hero_and_header", contentType = "hero") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(380.dp),
                            ) {
                                if (galleryPhotos.isNotEmpty()) {
                                    HorizontalPager(
                                        state = heroPagerState,
                                        modifier = Modifier.fillMaxSize(),
                                    ) { page ->
                                        val photo = galleryPhotos[page]
                                        AsyncImage(
                                            model = photo.imageRes,
                                            contentDescription = "${place.name} - ${photo.caption}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { lightboxIndex = page },
                                        )
                                    }
                                } else {
                                    PlaceHeroBanner(
                                        placeId = place.id,
                                        category = place.category,
                                        imageUri = place.imageUri,
                                        contentDescription = place.name,
                                        iconSize = 72.dp,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                // Top bar legibility scrim
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                0f to colors.heroScrim.copy(alpha = 0.42f),
                                                1f to Color.Transparent,
                                            ),
                                        ),
                                )
                                // Bottom scrim so caption & counter pills read cleanly over bright photos
                                if (galleryPhotos.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(120.dp)
                                            .background(
                                                Brush.verticalGradient(
                                                    0f to Color.Transparent,
                                                    1f to colors.heroScrim.copy(alpha = 0.72f),
                                                ),
                                            ),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OverlayIconButton(
                                        onClick = onBack,
                                        contentDescription = stringResource(R.string.action_back),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = stringResource(R.string.action_back),
                                            tint = colors.onPhoto,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (onOpen3DMap != null && (place.id == 5L || FeaturedAreaRegistry.supports3D(place.latitude, place.longitude))) {
                                            OverlayIconButton(
                                                onClick = { onOpen3DMap(place) },
                                                contentDescription = tr("View in 3D", "មើល 3D", "3D 查看"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ViewInAr,
                                                    contentDescription = tr("View in 3D", "មើល 3D", "3D 查看"),
                                                    tint = colors.onPhoto,
                                                )
                                            }
                                        }
                                        if (state.userRole.isAdmin) {
                                            OverlayIconButton(
                                                onClick = { onEditPlace(place.id) },
                                                contentDescription = stringResource(R.string.action_edit),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.action_edit),
                                                    tint = colors.onPhoto,
                                                )
                                            }
                                            OverlayIconButton(
                                                onClick = viewModel::onOpenDeletePlaceDialog,
                                                contentDescription = stringResource(R.string.action_delete),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = stringResource(R.string.action_delete),
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                        OverlayIconButton(
                                            onClick = viewModel::onToggleFavorite,
                                            contentDescription = stringResource(
                                                if (place.isFavorite) R.string.action_unfavorite
                                                else R.string.action_favorite,
                                            ),
                                        ) {
                                            Icon(
                                                imageVector = if (place.isFavorite) {
                                                    Icons.Rounded.Favorite
                                                } else {
                                                    Icons.Rounded.FavoriteBorder
                                                },
                                                contentDescription = stringResource(
                                                    if (place.isFavorite) R.string.action_unfavorite
                                                    else R.string.action_favorite,
                                                ),
                                                tint = if (place.isFavorite) colors.photoGold else colors.onPhoto,
                                            )
                                        }
                                    }
                                }

                                // Caption + Animated Pill Indicators + Photo Counter above the sheet cap
                                if (galleryPhotos.isNotEmpty()) {
                                    val activePhoto = galleryPhotos[heroPagerState.currentPage.coerceIn(0, galleryPhotos.lastIndex)]
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(start = 20.dp, end = 20.dp, bottom = 42.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = activePhoto.caption,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.onPhoto,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (hasMultiGallery) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    galleryPhotos.forEachIndexed { idx, _ ->
                                                        val isSelected = idx == heroPagerState.currentPage
                                                        val pillW by animateDpAsState(
                                                            targetValue = if (isSelected) 22.dp else 7.dp,
                                                            animationSpec = tween(250),
                                                            label = "detail_pill",
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .width(pillW)
                                                                .height(5.dp)
                                                                .clip(RoundedCornerShape(50))
                                                                .background(
                                                                    if (isSelected) colors.photoGold
                                                                    else colors.onPhoto.copy(alpha = 0.50f),
                                                                ),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (hasMultiGallery) {
                                            Spacer(Modifier.width(10.dp))
                                            Surface(
                                                onClick = { lightboxIndex = heroPagerState.currentPage },
                                                shape = RoundedCornerShape(50),
                                                color = colors.photoTagBg,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PhotoLibrary,
                                                        contentDescription = null,
                                                        tint = colors.onPhoto,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = "${heroPagerState.currentPage + 1} / ${galleryPhotos.size}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onPhoto,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // 30dp overlapping top-rounded sheet cap
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                                        .background(MaterialTheme.colorScheme.background),
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = place.localizedTitle(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                if (state.showKhmerNames && !place.nameKm.isNullOrBlank() && place.localizedTitle() != place.nameKm) {
                                    Text(
                                        text = place.nameKm,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SoftTag(text = localizedProvince(place.provinceName))
                                    SoftTag(text = place.category.localizedLabel())
                                    RatingInline(
                                        rating = place.averageRating,
                                        reviewCount = place.reviewCount,
                                    )
                                }
                            }
                        }
                    }

                    // Visual "More photos" strip showing every distinct angle of this place
                    if (hasMultiGallery) {
                        item(key = "gallery_strip", contentType = "gallery_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = tr(
                                            "Photos (${galleryPhotos.size})",
                                            "រូបភាព (${galleryPhotos.size})",
                                            "图集 (${galleryPhotos.size})",
                                        ),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    TextButton(onClick = { lightboxIndex = heroPagerState.currentPage }) {
                                        Text(
                                            text = tr("View all", "មើលទាំងអស់", "查看全部"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    itemsIndexed(
                                        items = galleryPhotos,
                                        key = { idx, photo -> "gal_${idx}_${photo.imageRes}" },
                                        contentType = { _, _ -> "gallery_tile" },
                                    ) { idx, photo ->
                                        val isActive = idx == heroPagerState.currentPage
                                        Box(
                                            modifier = Modifier
                                                .width(172.dp)
                                                .height(124.dp)
                                                .clip(RoundedCornerShape(18.dp))
                                                .then(
                                                    if (isActive) {
                                                        Modifier.border(
                                                            2.5.dp,
                                                            MaterialTheme.colorScheme.primary,
                                                            RoundedCornerShape(18.dp),
                                                        )
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .clickable {
                                                    if (isActive) {
                                                        lightboxIndex = idx
                                                    } else {
                                                        scope.launch { heroPagerState.animateScrollToPage(idx) }
                                                    }
                                                },
                                        ) {
                                            AsyncImage(
                                                model = photo.imageRes,
                                                contentDescription = photo.caption,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            0.35f to Color.Transparent,
                                                            1f to colors.heroScrim.copy(alpha = 0.84f),
                                                        ),
                                                    ),
                                            )
                                            Text(
                                                text = photo.caption,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onPhoto,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "price", contentType = "price") {
                        PriceComparisonCard(
                            visitorPriceUsd = place.visitorPriceUsd,
                            localPriceUsd = place.localPriceUsd,
                            priceNote = place.priceNote,
                            activeMode = state.travelerMode,
                            showKhrPrimary = state.showKhrPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }

                    item(key = "about", contentType = "about") {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.section_about),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = place.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.mutedSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = tr("Before you go", "មុនពេលអ្នកទៅ", "行前须知"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (place.openingHours.isNotBlank()) {
                                        InfoLine(stringResource(R.string.info_hours), place.openingHours)
                                    }
                                    if (!place.dressCodeNote.isNullOrBlank()) {
                                        InfoLine(stringResource(R.string.info_dress), place.dressCodeNote)
                                    }
                                    if (!place.visitorTip.isNullOrBlank()) {
                                        InfoLine(stringResource(R.string.info_tip), place.visitorTip)
                                    }
                                    if (place.address.isNotBlank()) {
                                        InfoLine(stringResource(R.string.info_address), place.address)
                                    }
                                }
                            }
                            val localStory = CambodiaHistoryData.storyForProvince(place.provinceId)
                            if (localStory != null) {
                                Surface(
                                    onClick = { onOpenHistoryProvince?.invoke(place.provinceId) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.localBg,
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
                                            Icon(
                                                imageVector = Icons.Rounded.HistoryEdu,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Text(
                                                text = tr(
                                                    "Local history  ${localStory.provinceName}",
                                                    "ប្រវត្តិមូលដ្ឋាន  ${localizedProvince(localStory.provinceName)}",
                                                    "当地历史  ${localizedProvince(localStory.provinceName)}",
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = localStory.era,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            text = localStory.shortStory,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = tr(
                                                "More local stories coming soon",
                                                "រឿងរ៉ាវមូលដ្ឋានជាច្រើនទៀតនឹងមកដល់ឆាប់ៗ",
                                                "更多当地故事即将上线",
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            if (!place.nameKm.isNullOrBlank()) {
                                Surface(
                                    onClick = { showDriverCard = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.mutedSurface,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tr(
                                                    "Show driver in Khmer",
                                                    "បង្ហាញអ្នកបើកបរជាខ្មែរ",
                                                    "向司机出示高棉语地名",
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = place.nameKm,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = tr("Watch latest videos", "មើលវីដេអូថ្មីៗ", "观看最新视频"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    SocialChip(
                                        label = "TikTok",
                                        logoRes = R.drawable.ic_platform_tiktok,
                                        onClick = { SocialSearchHelper.openTikTok(context, "${place.name} Cambodia travel") },
                                        modifier = Modifier.weight(1f),
                                    )
                                    SocialChip(
                                        label = "YouTube",
                                        logoRes = R.drawable.ic_platform_youtube,
                                        onClick = { SocialSearchHelper.openYouTube(context, "${place.name} Cambodia") },
                                        modifier = Modifier.weight(1f),
                                    )
                                    SocialChip(
                                        label = "Facebook",
                                        logoRes = R.drawable.ic_platform_facebook,
                                        onClick = { SocialSearchHelper.openFacebook(context, "${place.name} Cambodia") },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            if (place.category == PlaceCategory.NATURE || place.category == PlaceCategory.HIDDEN_GEM) {
                                val solo = CambodiaPartnersData.soloLandscapes
                                Surface(
                                    onClick = { ExternalLinkHelper.openUrl(context, solo.url) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.localBg,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forest,
                                                contentDescription = null,
                                                tint = colors.localText,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Need a local guide?",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${solo.name} — ${solo.shortNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open ${solo.name}",
                                            tint = colors.localText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "reviews_header", contentType = "reviews_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.section_reviews),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            TextButton(onClick = viewModel::onOpenAddReview) {
                                Text(
                                    text = stringResource(R.string.action_write_review),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }

                    if (state.reviews.isEmpty()) {
                        item(key = "reviews_empty", contentType = "reviews_empty") {
                            Text(
                                text = stringResource(R.string.empty_reviews),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    } else {
                        items(
                            items = state.reviews,
                            key = { "review_${it.id}" },
                            contentType = { "review_row" },
                        ) { review ->
                            ReviewRow(
                                review = review,
                                dividerColor = colors.border,
                                onEdit = { viewModel.onOpenEditReview(review) },
                                onDelete = { viewModel.onOpenDeleteReview(review) },
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }

                    if (state.similarPlaces.isNotEmpty()) {
                        item(key = "similar_section", contentType = "similar_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = stringResource(R.string.section_similar),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(
                                        items = state.similarPlaces,
                                        key = { "sim_${it.place.id}" },
                                        contentType = { "story_card" },
                                    ) { rec ->
                                        PlaceMiniCard(
                                            place = rec.place,
                                            travelerMode = state.travelerMode,
                                            showKhrPrimary = state.showKhrPrimary,
                                            reason = rec.reason,
                                            onClick = { onOpenPlace(rec.place.id) },
                                            cardWidth = 196.dp,
                                            cardHeight = 256.dp,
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

    if (state.showAddReviewSheet) {
        AddReviewSheet(
            defaultAuthorName = state.defaultAuthorName,
            defaultMode = state.travelerMode,
            errorMessage = state.reviewError,
            onSubmit = viewModel::onSubmitAddReview,
            onDismiss = viewModel::onDismissAddReview,
        )
    }

    val editingReview = state.reviewToEdit
    if (editingReview != null) {
        EditReviewSheet(
            review = editingReview,
            errorMessage = state.reviewError,
            onSubmit = { name, type, rating, comment ->
                viewModel.onSubmitEditReview(editingReview, name, type, rating, comment)
            },
            onDismiss = viewModel::onDismissEditReview,
        )
    }

    if (state.reviewToDelete != null) {
        DeleteReviewDialog(
            onConfirm = viewModel::onConfirmDeleteReview,
            onDismiss = viewModel::onDismissDeleteReview,
        )
    }

    if (state.showDeletePlaceDialog) {
        DeletePlaceDialog(
            onConfirm = viewModel::onConfirmDeletePlace,
            onDismiss = viewModel::onDismissDeletePlaceDialog,
        )
    }

    if (state.showPickTripSheet && state.place != null) {
        PickTripSheet(
            placeName = state.place!!.name,
            trips = state.trips,
            onAddToTrip = viewModel::onAddToTrip,
            onCreateQuickTrip = viewModel::onCreateQuickTripAndAdd,
            onDismiss = viewModel::onDismissPickTrip,
        )
    }

    val openLightboxAt = lightboxIndex
    if (openLightboxAt != null && place != null) {
        val photos = remember(place.id) { bundledPlaceGallery(place.id) }
        if (photos.isNotEmpty()) {
            PlacePhotoLightbox(
                placeName = place.name,
                photos = photos,
                initialIndex = openLightboxAt,
                onDismiss = { lightboxIndex = null },
            )
        }
    }
    if (showDriverCard && state.place != null && !state.place!!.nameKm.isNullOrBlank()) {
        val p = state.place!!
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDriverCard = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "សូមជូនខ្ញុំទៅ",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = p.nameKm ?: p.name,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${p.name}  ${p.provinceName}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDriverCard = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun SocialChip(
    label: String,
    @androidx.annotation.DrawableRes logoRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = TravelAppTheme.colors.mutedSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OverlayIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(TravelAppTheme.colors.photoButtonBg)
            .clickable(
                role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun SoftTag(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = TravelAppTheme.colors.mutedSurface,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            modifier = Modifier.width(68.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ReviewRow(
    review: Review,
    dividerColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = review.authorName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            RatingStarsDisplay(rating = review.rating, iconSize = 15.dp)
        }
        Text(
            text = review.comment,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.action_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = dividerColor)
    }
}
