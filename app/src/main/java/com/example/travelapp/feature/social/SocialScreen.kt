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
import androidx.compose.material.icons.rounded.PlayCircle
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
import coil3.compose.AsyncImage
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
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.SocialPlatform
import com.example.travelapp.core.util.SocialSearchHelper
import com.example.travelapp.data.local.travel.CambodiaSocialData
import com.example.travelapp.data.local.travel.CreatorTopic
import com.example.travelapp.data.local.travel.CreatorVideo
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
    var selectedPlatform by rememberSaveable { mutableStateOf(SocialPlatform.TIKTOK) }
    var activeMedia by remember { mutableStateOf<ActiveMediaPayload?>(null) }

    val platformSpots = remember(selectedPlatform) {
        CambodiaSocialData.trendingSpots.filter { it.platform == selectedPlatform }
    }

    val filteredCreators = remember(query, selectedTopic, selectedPlatform) {
        CambodiaSocialData.creators.filter { creator ->
            val platformOk = creator.platform == selectedPlatform
            val topicOk = selectedTopic == CreatorTopic.ALL || creator.topic == selectedTopic
            val q = query.trim().lowercase()
            val queryOk = q.isEmpty() ||
                creator.name.lowercase().contains(q) ||
                creator.provinces.lowercase().contains(q) ||
                creator.bio.lowercase().contains(q) ||
                creator.handle.lowercase().contains(q) ||
                creator.videos.any { it.title.lowercase().contains(q) || it.province.lowercase().contains(q) }
            platformOk && topicOk && queryOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = tr("Social Creators", "អ្នកបង្កើតមាតិកាទេសចរណ៍", "旅行博主"), onBack = onBack) },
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
                        .height(188.dp)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.beach_koh_rong,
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
                                text = tr("REAL CAMBODIA CREATORS", "អ្នកបង្កើតមាតិកាពិតនៅកម្ពុជា", "柬埔寨真实旅行博主"),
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
                            text = tr("Watch by Social Platform", "មើលតាមបណ្តាញសង្គម", "按平台浏览视频"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onPhoto,
                        )
                        Text(
                            text = tr(
                                "TikTok, YouTube & Facebook travel accounts",
                                "គណនីទេសចរណ៍លើ TikTok, YouTube និង Facebook",
                                "TikTok、YouTube 和 Facebook 旅行账号",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPhoto.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            // Platform Switcher (Separates BOTH videos and creators by real platform)
            item(key = "platform_toggle", contentType = "platform_toggle") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SegmentedToggle(
                        options = SocialPlatform.entries,
                        selected = selectedPlatform,
                        labelOf = { it.label },
                        onSelect = {
                            selectedPlatform = it
                            selectedTopic = CreatorTopic.ALL
                        },
                        expandOptions = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    AppSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = tr(
                            "Search ${selectedPlatform.label} creators",
                            "ស្វែងរកគណនី ${selectedPlatform.label}",
                            "搜索 ${selectedPlatform.label} 博主",
                        ),
                    )
                    if (query.isNotBlank()) {
                        Surface(
                            onClick = {
                                SocialSearchHelper.openPlatform(
                                    context,
                                    selectedPlatform,
                                    "${query.trim()} Cambodia",
                                )
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Search \"${query.trim()}\" on ${selectedPlatform.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Featured Real Account Videos for the selected platform
            if (platformSpots.isNotEmpty()) {
                item(key = "trending_${selectedPlatform.name}", contentType = "trending") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Text(
                                text = when (selectedPlatform) {
                                    SocialPlatform.TIKTOK -> tr("Real TikTok Clips", "វីដេអូ TikTok ពិត", "精选 TikTok 短视频")
                                    SocialPlatform.YOUTUBE -> tr("Real YouTube Vlogs", "វីដេអូ YouTube ពិត", "精选 YouTube 游记")
                                    SocialPlatform.FACEBOOK -> tr("Official Facebook Pages", "ទំព័រ Facebook ផ្លូវការ", "官方 Facebook 主页")
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = when (selectedPlatform) {
                                    SocialPlatform.TIKTOK -> tr(
                                        "Tap any clip to play directly from the creator's TikTok",
                                        "ចុចដើម្បីមើលវីដេអូផ្ទាល់ពីគណនី TikTok",
                                        "点击即可播放博主原版 TikTok 视频",
                                    )
                                    SocialPlatform.YOUTUBE -> tr(
                                        "Tap any vlog to play directly from the creator's YouTube",
                                        "ចុចដើម្បីមើលវីដេអូផ្ទាល់ពីគណនី YouTube",
                                        "点击即可播放博主原版 YouTube 游记",
                                    )
                                    SocialPlatform.FACEBOOK -> tr(
                                        "Facebook requires login for video streams — opens official page",
                                        "Facebook តម្រូវឱ្យចូលគណនី — នឹងបើកទំព័រផ្លូវការ",
                                        "Facebook 视频需登录观看，点击将打开官方主页",
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = platformSpots,
                                key = { it.id },
                                contentType = { "spot_video" },
                            ) { spot ->
                                TrendingVideoTile(
                                    spot = spot,
                                    onClick = {
                                        if (spot.platform == SocialPlatform.FACEBOOK) {
                                            SocialSearchHelper.openFacebookPage(context, spot.accountSlug)
                                        } else {
                                            activeMedia = resolveSpotMedia(spot)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Creator Directory Header + Topic Filter
            item(key = "creators_header", contentType = "creators_header") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = when (selectedPlatform) {
                                SocialPlatform.TIKTOK -> tr(
                                    "TikTok Accounts (${filteredCreators.size})",
                                    "គណនី TikTok (${filteredCreators.size})",
                                    "TikTok 账号 (${filteredCreators.size})",
                                )
                                SocialPlatform.YOUTUBE -> tr(
                                    "YouTube Channels (${filteredCreators.size})",
                                    "ឆានែល YouTube (${filteredCreators.size})",
                                    "YouTube 频道 (${filteredCreators.size})",
                                )
                                SocialPlatform.FACEBOOK -> tr(
                                    "Facebook Pages (${filteredCreators.size})",
                                    "ទំព័រ Facebook (${filteredCreators.size})",
                                    "Facebook 主页 (${filteredCreators.size})",
                                )
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = when (selectedPlatform) {
                                SocialPlatform.TIKTOK -> "Tap any video below an account to watch their real TikTok"
                                SocialPlatform.YOUTUBE -> "Tap any video below a channel to watch their real YouTube video"
                                SocialPlatform.FACEBOOK -> "Tap any page to open their official Cambodia travel page"
                            },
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

            if (filteredCreators.isEmpty()) {
                item(key = "empty_creators", contentType = "empty_creators") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.mutedSurface,
                    ) {
                        Text(
                            text = "No ${selectedPlatform.label} accounts match this filter yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(
                    items = filteredCreators,
                    key = { "creator_${it.id}" },
                    contentType = { "creator_card" },
                ) { creator ->
                    CreatorSpotlightCard(
                        creator = creator,
                        onPlayVideo = { video ->
                            activeMedia = resolveCreatorVideo(creator, video)
                        },
                        onOpenAccount = {
                            when (creator.platform) {
                                SocialPlatform.TIKTOK ->
                                    SocialSearchHelper.openTikTokProfile(context, creator.accountSlug)
                                SocialPlatform.YOUTUBE ->
                                    SocialSearchHelper.openYouTubeChannel(context, creator.accountSlug)
                                SocialPlatform.FACEBOOK ->
                                    SocialSearchHelper.openFacebookPage(context, creator.accountSlug)
                            }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }

    activeMedia?.let { media ->
        InAppMediaSheet(
            title = media.title,
            subtitle = media.subtitle,
            badgeLabel = media.badgeLabel,
            source = media.source,
            externalActionLabel = media.externalActionLabel,
            onOpenExternal = { media.openExternal(context) },
            onDismiss = { activeMedia = null },
        )
    }
}

private data class ActiveMediaPayload(
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val source: InAppMediaSource,
    val externalActionLabel: String,
    val openExternal: (android.content.Context) -> Unit,
)

private fun resolveSpotMedia(spot: TrendingSpotVideo): ActiveMediaPayload {
    return when (spot.platform) {
        SocialPlatform.TIKTOK -> {
            val vid = spot.videoId
            if (vid != null) {
                ActiveMediaPayload(
                    title = spot.title,
                    subtitle = "${spot.creatorName}  ${spot.province}",
                    badgeLabel = "TikTok",
                    source = InAppMediaSource.TikTokEmbed(vid),
                    externalActionLabel = "Open on TikTok",
                    openExternal = { ctx ->
                        SocialSearchHelper.openTikTokVideo(ctx, spot.accountSlug, vid)
                    },
                )
            } else {
                ActiveMediaPayload(
                    title = spot.title,
                    subtitle = "${spot.creatorHandle}  ${spot.province}",
                    badgeLabel = "TikTok",
                    source = InAppMediaSource.WebPage("https://www.tiktok.com/@${spot.accountSlug}"),
                    externalActionLabel = "Open ${spot.creatorHandle}",
                    openExternal = { ctx ->
                        SocialSearchHelper.openTikTokProfile(ctx, spot.accountSlug)
                    },
                )
            }
        }
        SocialPlatform.YOUTUBE -> {
            val vid = spot.videoId
            if (vid != null) {
                ActiveMediaPayload(
                    title = spot.title,
                    subtitle = "${spot.creatorName}  ${spot.province}",
                    badgeLabel = "YouTube",
                    source = InAppMediaSource.YouTubeEmbed(vid),
                    externalActionLabel = "Open in YouTube",
                    openExternal = { ctx ->
                        SocialSearchHelper.openYouTubeVideo(ctx, vid)
                    },
                )
            } else {
                ActiveMediaPayload(
                    title = spot.title,
                    subtitle = "${spot.creatorHandle}  ${spot.province}",
                    badgeLabel = "YouTube",
                    source = InAppMediaSource.WebPage("https://m.youtube.com/@${spot.accountSlug}"),
                    externalActionLabel = "Open ${spot.creatorHandle}",
                    openExternal = { ctx ->
                        SocialSearchHelper.openYouTubeChannel(ctx, spot.accountSlug)
                    },
                )
            }
        }
        SocialPlatform.FACEBOOK -> ActiveMediaPayload(
            title = spot.title,
            subtitle = "${spot.creatorName}  ${spot.province}",
            badgeLabel = "Facebook",
            source = InAppMediaSource.WebPage("https://m.facebook.com/${spot.accountSlug}"),
            externalActionLabel = "Open in Facebook",
            openExternal = { ctx ->
                SocialSearchHelper.openFacebookPage(ctx, spot.accountSlug)
            },
        )
    }
}

private fun resolveCreatorVideo(
    creator: TravelCreatorSpotlight,
    video: CreatorVideo,
): ActiveMediaPayload {
    return when (creator.platform) {
        SocialPlatform.TIKTOK -> ActiveMediaPayload(
            title = video.title,
            subtitle = "${creator.name}  ${video.province}",
            badgeLabel = "TikTok",
            source = InAppMediaSource.TikTokEmbed(video.videoId),
            externalActionLabel = "Open on TikTok",
            openExternal = { ctx ->
                SocialSearchHelper.openTikTokVideo(ctx, creator.accountSlug, video.videoId)
            },
        )
        SocialPlatform.YOUTUBE -> ActiveMediaPayload(
            title = video.title,
            subtitle = "${creator.name}  ${video.province}",
            badgeLabel = "YouTube",
            source = InAppMediaSource.YouTubeEmbed(video.videoId),
            externalActionLabel = "Open in YouTube",
            openExternal = { ctx ->
                SocialSearchHelper.openYouTubeVideo(ctx, video.videoId)
            },
        )
        SocialPlatform.FACEBOOK -> ActiveMediaPayload(
            title = video.title,
            subtitle = "${creator.name} (${creator.handle})",
            badgeLabel = "Facebook",
            source = InAppMediaSource.WebPage("https://m.facebook.com/${creator.accountSlug}"),
            externalActionLabel = "Open in Facebook",
            openExternal = { ctx ->
                SocialSearchHelper.openFacebookPage(ctx, creator.accountSlug)
            },
        )
    }
}

@Composable
private fun TrendingVideoTile(
    spot: TrendingSpotVideo,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = Modifier
            .width(164.dp)
            .height(216.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = spot.coverRes,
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
                        0.45f to colors.heroScrim.copy(alpha = 0.22f),
                        1f to colors.heroScrim.copy(alpha = 0.90f),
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
                imageVector = if (spot.platform == SocialPlatform.FACEBOOK) {
                    Icons.AutoMirrored.Rounded.OpenInNew
                } else {
                    Icons.Rounded.PlayArrow
                },
                contentDescription = "Watch ${spot.title}",
                tint = colors.onPhoto,
                modifier = Modifier.size(if (spot.platform == SocialPlatform.FACEBOOK) 20.dp else 26.dp),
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
                text = spot.platform.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.photoGold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = spot.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = spot.creatorHandle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPhoto.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CreatorSpotlightCard(
    creator: TravelCreatorSpotlight,
    onPlayVideo: (CreatorVideo) -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val firstVideo = creator.videos.firstOrNull()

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
                    .height(142.dp)
                    .clickable {
                        if (firstVideo != null) {
                            onPlayVideo(firstVideo)
                        } else {
                            onOpenAccount()
                        }
                    },
            ) {
                AsyncImage(
                    model = creator.coverRes,
                    contentDescription = creator.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to colors.heroScrim.copy(alpha = 0.14f),
                                1f to colors.heroScrim.copy(alpha = 0.86f),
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
                            text = creator.platform.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.photoGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.photoTagBg,
                    ) {
                        Text(
                            text = creator.topic.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPhoto,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                if (firstVideo != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.photoButtonBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${firstVideo.title}",
                            tint = colors.onPhoto,
                            modifier = Modifier.size(22.dp),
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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onPhoto,
                    )
                    Text(
                        text = "${creator.handle}  ${creator.language}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPhoto.copy(alpha = 0.88f),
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

                // Creator's Own Real Account Videos
                if (creator.videos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        creator.videos.forEach { video ->
                            Surface(
                                onClick = { onPlayVideo(video) },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.mutedSurface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = "Play video",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${creator.handle}  ${video.province}",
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

                // Single Real Account Button
                Surface(
                    onClick = onOpenAccount,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.localBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Open ${creator.handle} on ${creator.platform.label}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
