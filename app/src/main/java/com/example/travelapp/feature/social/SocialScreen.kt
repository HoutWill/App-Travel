package com.example.travelapp.feature.social

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.SocialSearchHelper
import com.example.travelapp.data.local.travel.CambodiaSocialData
import com.example.travelapp.data.local.travel.PinterestVideoPin

@Composable
fun SocialScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    var query by rememberSaveable { mutableStateOf("") }
    var selectedProvince by rememberSaveable { mutableStateOf("All") }
    var activeVideo by remember { mutableStateOf<PinterestVideoPin?>(null) }

    val provinces = remember { CambodiaSocialData.availableProvinces }
    val filteredVideos = remember(query, selectedProvince) {
        val q = query.trim().lowercase()
        CambodiaSocialData.pinterestVideos.filter { pin ->
            val provinceOk = selectedProvince == "All" || pin.province == selectedProvince
            val queryOk = q.isEmpty() ||
                pin.title.lowercase().contains(q) ||
                pin.province.lowercase().contains(q) ||
                pin.creatorName.lowercase().contains(q) ||
                pin.creatorHandle.lowercase().contains(q) ||
                pin.description.lowercase().contains(q)
            provinceOk && queryOk
        }
    }

    val videoRows = remember(filteredVideos) { filteredVideos.chunked(2) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tr("Social Videos", "វីដេអូទេសចរណ៍", "旅行视频"),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Pinterest Videos Hero Banner
            item(key = "hero", contentType = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(184.dp)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.temple_angkor_wat,
                        contentDescription = "Pinterest Cambodia Videos",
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
                                tint = colors.coral,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = tr("PINTEREST VIDEOS", "វីដេអូ PINTEREST", "PINTEREST 视频"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.1.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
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
                            text = tr("Explore Cambodia Clips", "មើលវីដេអូទេសចរណ៍កម្ពុជា", "浏览柬埔寨旅行视频"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onPhoto,
                        )
                        Text(
                            text = tr(
                                "Curated Pinterest videos across provinces",
                                "វីដេអូ Pinterest ជ្រើសរើសតាមខេត្ត",
                                "按省份精选的 Pinterest 旅行视频",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPhoto.copy(alpha = 0.88f),
                        )
                    }
                }
            }

            // Search Bar + Open Pinterest Video Search
            item(key = "search", contentType = "search") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = tr(
                            "Search Pinterest videos",
                            "ស្វែងរកវីដេអូ Pinterest",
                            "搜索 Pinterest 视频",
                        ),
                    )
                    if (query.isNotBlank()) {
                        Surface(
                            onClick = {
                                SocialSearchHelper.openPinterestSearch(
                                    context,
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
                                    text = "Search \"${query.trim()}\" on Pinterest",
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

            // Province Filter Chips + Header
            item(key = "province_filter", contentType = "province_filter") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column {
                            Text(
                                text = tr(
                                    "Pinterest Videos (${filteredVideos.size})",
                                    "វីដេអូ Pinterest (${filteredVideos.size})",
                                    "Pinterest 视频 (${filteredVideos.size})",
                                ),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = tr(
                                    "Tap any clip to play right inside the app",
                                    "ចុចលើវីដេអូណាមួយដើម្បីមើលក្នុងកម្មវិធី",
                                    "点击任意视频即可在应用内播放",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = provinces,
                            key = { "prov_$it" },
                            contentType = { "prov_chip" },
                        ) { province ->
                            SelectableChip(
                                label = province,
                                selected = selectedProvince == province,
                                onClick = { selectedProvince = province },
                            )
                        }
                    }
                }
            }

            if (filteredVideos.isEmpty()) {
                item(key = "empty_videos", contentType = "empty_videos") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.mutedSurface,
                    ) {
                        Text(
                            text = "No Pinterest videos match this search yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(
                    items = videoRows,
                    key = { row -> "row_${row.first().id}" },
                    contentType = { "video_grid_row" },
                ) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { video ->
                            PinterestVideoCard(
                                video = video,
                                onClick = { activeVideo = video },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Helpful Pinterest-only note
            item(key = "pinterest_note", contentType = "note") {
                Surface(
                    onClick = {
                        SocialSearchHelper.openPinterestSearch(context, "Cambodia travel aesthetic")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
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
                                .background(colors.coralBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = colors.coral,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Browse more on Pinterest", "មើលបន្ថែមលើ Pinterest", "在 Pinterest 浏览更多"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "More provinces are being added as clips are selected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = colors.coral,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    activeVideo?.let { video ->
        InAppMediaSheet(
            title = video.title,
            subtitle = "${video.creatorHandle}  ${video.province}",
            badgeLabel = "Pinterest",
            source = InAppMediaSource.PinterestEmbed(video.pinId),
            externalActionLabel = "Open on Pinterest",
            onOpenExternal = { SocialSearchHelper.openPinterestPin(context, video.pinId) },
            onDismiss = { activeVideo = null },
        )
    }
}

@Composable
private fun PinterestVideoCard(
    video: PinterestVideoPin,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = modifier
            .height(240.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = video.coverRes,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.14f),
                        0.45f to colors.heroScrim.copy(alpha = 0.24f),
                        1f to colors.heroScrim.copy(alpha = 0.92f),
                    ),
                ),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            shape = RoundedCornerShape(50),
            color = colors.photoTagBg,
        ) {
            Text(
                text = video.province,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onPhoto,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(46.dp)
                .clip(CircleShape)
                .background(colors.photoButtonBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play ${video.title}",
                tint = colors.onPhoto,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onPhoto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = video.creatorHandle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onPhoto.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
