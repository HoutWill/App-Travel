package com.example.travelapp.feature.social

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.util.SocialPlatform
import com.example.travelapp.core.util.SocialSearchHelper
import com.example.travelapp.data.local.travel.CambodiaSocialData
import com.example.travelapp.data.local.travel.CreatorTopic
import com.example.travelapp.data.local.travel.TravelCreatorSpotlight
import com.example.travelapp.data.local.travel.TrendingSpotVideo

@Composable
fun SocialScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    var query by rememberSaveable { mutableStateOf("") }
    var selectedTopic by rememberSaveable { mutableStateOf(CreatorTopic.ALL) }
    var preferredPlatform by rememberSaveable { mutableStateOf(SocialPlatform.TIKTOK) }

    val filteredCreators = remember(query, selectedTopic) {
        CambodiaSocialData.creators.filter { creator ->
            val topicOk = selectedTopic == CreatorTopic.ALL || creator.topic == selectedTopic
            val q = query.trim().lowercase()
            val queryOk = q.isEmpty() ||
                creator.name.lowercase().contains(q) ||
                creator.provinces.lowercase().contains(q) ||
                creator.bio.lowercase().contains(q) ||
                creator.handle.lowercase().contains(q)
            topicOk && queryOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Social Creators", onBack = onBack) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Hero Banner
            item(key = "hero", contentType = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(196.dp)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.beach_koh_rong),
                        contentDescription = "Travel Creators",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.heroScrim.copy(alpha = 0.22f),
                                    0.45f to colors.heroScrim.copy(alpha = 0.45f),
                                    1f to colors.heroScrim.copy(alpha = 0.90f),
                                ),
                            ),
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp),
                        shape = RoundedCornerShape(50),
                        color = colors.photoTagBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = colors.photoGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "WATCH BEFORE YOU GO",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                color = colors.onPhoto,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Cambodia Travel Creators",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onPhoto,
                        )
                        Text(
                            text = "Find real local vlogs, trail updates, and food reviews",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPhoto.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            // Search + Direct Platform Search
            item(key = "search", contentType = "search") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search creator, Khnang Phsa, food, island...",
                    )
                    if (query.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SocialPlatform.entries.forEach { platform ->
                                Surface(
                                    onClick = {
                                        SocialSearchHelper.openPlatform(
                                            context,
                                            platform,
                                            "${query.trim()} Cambodia",
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = platform.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Trending Destinations Watch Strip
            item(key = "trending", contentType = "trending") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Watch by destination",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    SegmentedToggle(
                        options = SocialPlatform.entries,
                        selected = preferredPlatform,
                        labelOf = { it.label },
                        onSelect = { preferredPlatform = it },
                        expandOptions = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = CambodiaSocialData.trendingSpots,
                            key = { it.id },
                            contentType = { "spot_video" },
                        ) { spot ->
                            TrendingVideoTile(
                                spot = spot,
                                platformLabel = preferredPlatform.label,
                                onClick = {
                                    SocialSearchHelper.openPlatform(context, preferredPlatform, spot.query)
                                },
                            )
                        }
                    }
                }
            }

            // Creator Directory + Topic Filter
            item(key = "creators_header", contentType = "creators_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = "Creators & channels",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Tap TikTok, YouTube, or Facebook to explore their latest posts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = CreatorTopic.entries,
                            key = { "topic_${it.name}" },
                            contentType = { "topic_chip" },
                        ) { topic ->
                            SelectableChip(
                                label = topic.label,
                                selected = selectedTopic == topic,
                                onClick = { selectedTopic = topic },
                            )
                        }
                    }
                }
            }

            items(
                items = filteredCreators,
                key = { "creator_${it.id}" },
                contentType = { "creator_card" },
            ) { creator ->
                CreatorSpotlightCard(
                    creator = creator,
                    onOpenPlatform = { platform ->
                        SocialSearchHelper.openPlatform(context, platform, creator.searchQuery)
                    },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun TrendingVideoTile(
    spot: TrendingSpotVideo,
    platformLabel: String,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = Modifier
            .width(156.dp)
            .height(206.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = painterResource(id = spot.coverRes),
            contentDescription = spot.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to colors.heroScrim.copy(alpha = 0.20f),
                        1f to colors.heroScrim.copy(alpha = 0.86f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.photoButtonBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Watch on $platformLabel",
                tint = colors.onPhoto,
                modifier = Modifier.size(26.dp),
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(50),
            color = colors.photoTagBg,
        ) {
            Text(
                text = platformLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPhoto,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = spot.title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = spot.province,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPhoto.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CreatorSpotlightCard(
    creator: TravelCreatorSpotlight,
    onOpenPlatform: (SocialPlatform) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
            ) {
                Image(
                    painter = painterResource(id = creator.coverRes),
                    contentDescription = creator.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to colors.heroScrim.copy(alpha = 0.12f),
                                1f to colors.heroScrim.copy(alpha = 0.84f),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.photoTagBg,
                    ) {
                        Text(
                            text = creator.topic.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.photoGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.photoTagBg,
                    ) {
                        Text(
                            text = creator.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPhoto,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Text(
                        text = creator.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onPhoto,
                    )
                    Text(
                        text = "${creator.handle}   ${creator.bestPlatform}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPhoto.copy(alpha = 0.85f),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = creator.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = creator.provinces,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SocialPlatform.entries.forEach { platform ->
                        Surface(
                            onClick = { onOpenPlatform(platform) },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.mutedSurface,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = platform.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
