package com.example.travelapp.feature.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.data.local.travel.CambodiaHistoryData
import com.example.travelapp.data.local.travel.HistoryEra
import com.example.travelapp.data.local.travel.LocalHistoryStory
import com.example.travelapp.data.local.travel.TimelinePlaceRec

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onExploreProvince: (Long) -> Unit,
    onOpenPlace: ((Long) -> Unit)? = null,
    initialProvinceId: Long? = null,
) {
    val colors = TravelAppTheme.colors
    var expandedEraId by rememberSaveable { mutableStateOf(CambodiaHistoryData.eras[1].id) } // Default: Angkor Empire
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProvinceId by rememberSaveable(initialProvinceId) {
        mutableLongStateOf(initialProvinceId ?: 0L)
    }
    var activeStory by remember { mutableStateOf<LocalHistoryStory?>(null) }

    val provinceFilters = remember {
        listOf(0L to "All") + CambodiaHistoryData.stories.map { it.provinceId to it.provinceName }
    }
    val visibleStories = remember(selectedProvinceId, searchQuery) {
        val q = searchQuery.trim().lowercase()
        CambodiaHistoryData.stories.filter { story ->
            val provOk = selectedProvinceId == 0L || story.provinceId == selectedProvinceId
            val qOk = q.isEmpty() ||
                story.title.lowercase().contains(q) ||
                story.provinceName.lowercase().contains(q) ||
                story.shortStory.lowercase().contains(q)
            provOk && qOk
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // 1. Edge-to-Edge Immersive Museum Hero Header
            item(key = "immersive_hero", contentType = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(312.dp),
                ) {
                    AsyncImage(
                        model = R.drawable.temple_angkor_wat,
                        contentDescription = "Cambodia History",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.heroScrim.copy(alpha = 0.45f),
                                    0.38f to Color.Transparent,
                                    0.72f to colors.heroScrim.copy(alpha = 0.55f),
                                    1f to colors.heroScrim.copy(alpha = 0.94f),
                                ),
                            ),
                    )

                    // Floating frosted Back button
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = 16.dp, top = 8.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.photoButtonBg),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Back", "ត្រឡប់ក្រោយ", "返回"),
                            tint = colors.onPhoto,
                        )
                    }

                    // Bottom Hero Editorial Typography
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.photoTagBg,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HistoryEdu,
                                        contentDescription = null,
                                        tint = colors.photoGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = tr("HERITAGE GUIDE", "មគ្គុទ្ទេសក៍បេតិកភណ្ឌ", "历史文化遗产"),
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                        color = colors.photoGold,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.photoTagBg,
                            ) {
                                Text(
                                    text = tr(
                                        "${CambodiaHistoryData.eras.size} eras   ${CambodiaHistoryData.stories.size} provinces",
                                        "${CambodiaHistoryData.eras.size} សម័យ   ${CambodiaHistoryData.stories.size} ខេត្ត",
                                        "${CambodiaHistoryData.eras.size} 个时期   ${CambodiaHistoryData.stories.size} 个省份",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onPhoto,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Text(
                            text = tr("History of Cambodia", "ប្រវត្តិសាស្ត្រកម្ពុជា", "柬埔寨历史"),
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                            color = colors.onPhoto,
                        )
                        Text(
                            text = tr(
                                "Local stories behind Cambodia's places",
                                "រឿងរ៉ាវក្នុងស្រុកនៅពីក្រោយទីកន្លែងល្បីៗរបស់កម្ពុជា",
                                "探寻柬埔寨名胜背后的历史故事",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onPhoto.copy(alpha = 0.88f),
                        )
                    }

                    // Overlapping top-rounded canvas cap
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(MaterialTheme.colorScheme.background),
                    )
                }
            }

            // 2. Interactive Connected Vertical Timeline
            item(key = "timeline_section", contentType = "timeline") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tr("Timeline", "ខ្សែបន្ទាត់ពេលវេលា", "历史时间线"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = tr(
                                "Tap any era to expand the chapter",
                                "ចុចលើសម័យណាមួយដើម្បីអានបន្ថែម",
                                "点击任意历史时期展开阅读",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Column {
                        CambodiaHistoryData.eras.forEachIndexed { idx, era ->
                            InteractiveTimelineRow(
                                era = era,
                                isFirst = idx == 0,
                                isLast = idx == CambodiaHistoryData.eras.lastIndex,
                                expanded = expandedEraId == era.id,
                                onToggle = { expandedEraId = era.id },
                            )
                        }
                    }
                }
            }

            // 2b. Live Recommended Places Based on the Selected Timeline Era!
            item(key = "era_recommendations", contentType = "era_recs") {
                val activeEra = CambodiaHistoryData.eras.firstOrNull { it.id == expandedEraId }
                    ?: CambodiaHistoryData.eras[1]
                AnimatedContent(
                    targetState = activeEra,
                    label = "era_recs",
                ) { era ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = tr("RECOMMENDED FROM THIS PERIOD", "ណែនាំពីសម័យនេះ", "该时期精选地点"),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                                color = colors.coral,
                            )
                            Text(
                                text = tr(
                                    "Places from ${era.title}",
                                    "ទីកន្លែងពី ${era.title}",
                                    "来自 ${era.title} 的名胜",
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = era.recommendations,
                                key = { "rec_${era.id}_${it.placeId}" },
                                contentType = { "era_rec_card" },
                            ) { rec ->
                                EraRecommendationCard(
                                    rec = rec,
                                    onClick = { onOpenPlace?.invoke(rec.placeId) },
                                )
                            }
                        }
                    }
                }
            }

            // 3. Local Province Stories Filter Header
            item(key = "stories_header", contentType = "stories_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = tr("Local stories", "រឿងរ៉ាវក្នុងស្រុក", "当地故事"),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = tr("Tap a card to read", "ចុចលើកាតដើម្បីអាន", "点击卡片阅读"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = tr("Search province or story", "ស្វែងរកខេត្ត ឬរឿងរ៉ាវ", "搜索省份或故事"),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = provinceFilters,
                            key = { "hf_${it.first}" },
                            contentType = { "province_chip" },
                        ) { (id, label) ->
                            SelectableChip(
                                label = if (id == 0L) tr("All", "ទាំងអស់", "全部") else localizedProvince(label),
                                selected = selectedProvinceId == id,
                                onClick = { selectedProvinceId = id },
                            )
                        }
                    }
                }
            }

            // 4. Full-Bleed Magazine Story Cards (borderless big photography!)
            items(
                items = visibleStories,
                key = { "mag_story_${it.id}" },
                contentType = { "magazine_story_card" },
            ) { story ->
                MagazineStoryCard(
                    story = story,
                    onClick = { activeStory = story },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // 5. Refined "More Coming Soon" Editorial Card
            item(key = "coming_soon", contentType = "coming_soon") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = colors.localBg,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = tr("More coming soon", "មានច្រើនទៀតឆាប់ៗនេះ", "更多内容即将推出"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = tr("New chapters added over time", "ជំពូកថ្មីៗនឹងត្រូវបានបន្ថែមជាបន្តបន្ទាប់", "新篇章将持续更新"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ComingSoonPill(tr("Audio guides", "មគ្គុទ្ទេសក៍សំឡេង", "语音导览"), Modifier.weight(1f))
                            ComingSoonPill(tr("All 25 provinces", "គ្រប់ 25 ខេត្ត", "覆盖全柬25省"), Modifier.weight(1f))
                            ComingSoonPill(tr("Legends", "រឿងព្រេង", "传说故事"), Modifier.weight(1f))
                        }

                        Text(
                            text = tr(
                                "More Khmer audio, local stories, and festival guides coming soon.",
                                "សំឡេងជាភាសាខ្មែរ រឿងរ៉ាវក្នុងស្រុក និងមគ្គុទ្ទេសក៍ពិធីបុណ្យជាច្រើនទៀតនឹងមកដល់ឆាប់ៗនេះ។",
                                "更多高棉语语音导览、当地故事与节庆指南即将上线。",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    activeStory?.let { story ->
        StoryReaderSheet(
            story = story,
            onExplore = {
                activeStory = null
                onExploreProvince(story.provinceId)
            },
            onDismiss = { activeStory = null },
        )
    }
}

@Composable
private fun InteractiveTimelineRow(
    era: HistoryEra,
    isFirst: Boolean,
    isLast: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .animateContentSize(),
    ) {
        // Left connected vertical rail + node
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight(),
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(18.dp)
                    .background(if (isFirst) Color.Transparent else colors.border),
            )
            Box(
                modifier = Modifier
                    .size(if (expanded) 16.dp else 12.dp)
                    .clip(CircleShape)
                    .background(if (expanded) colors.coral else MaterialTheme.colorScheme.primary)
                    .border(
                        width = if (expanded) 3.dp else 2.dp,
                        color = if (expanded) colors.coralBg else colors.localBg,
                        shape = CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(if (isLast) Color.Transparent else colors.border),
            )
        }

        Spacer(Modifier.width(10.dp))

        // Right expandable chapter card
        Surface(
            onClick = onToggle,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 12.dp),
            shape = RoundedCornerShape(22.dp),
            color = if (expanded) MaterialTheme.colorScheme.surface else colors.mutedSurface,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = era.period.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                            color = if (expanded) colors.coral else MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = era.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = era.imageRes,
                            contentDescription = era.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )
                        Text(
                            text = era.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MagazineStoryCard(
    story: LocalHistoryStory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(238.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = story.imageRes,
            contentDescription = story.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.22f),
                        0.40f to Color.Transparent,
                        0.68f to colors.heroScrim.copy(alpha = 0.56f),
                        1f to colors.heroScrim.copy(alpha = 0.94f),
                    ),
                ),
        )

        // Floating Top Tags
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
                    text = localizedProvince(story.provinceName).uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
                    color = colors.photoGold,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.photoTagBg,
            ) {
                Text(
                    text = story.era,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPhoto,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }

        // Bottom Editorial Caption
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = story.title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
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
                    text = story.shortStory,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onPhoto.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = tr("Read story", "អានរឿង", "阅读故事"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StoryReaderSheet(
    story: LocalHistoryStory,
    onExplore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = TravelAppTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                AsyncImage(
                    model = story.imageRes,
                    contentDescription = story.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.35f to Color.Transparent,
                                1f to colors.heroScrim.copy(alpha = 0.78f),
                            ),
                        ),
                )
                val localizedProv = localizedProvince(story.provinceName)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(shape = RoundedCornerShape(50), color = colors.photoTagBg) {
                        Text(
                            text = localizedProv,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.photoGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = colors.photoTagBg) {
                        Text(
                            text = story.era,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPhoto,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Text(
                text = story.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = story.shortStory,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.coralBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = colors.visitorText,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tr("Did you know?", "តើអ្នកដឹងទេ?", "你知道吗？"),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.visitorText,
                        )
                        Text(
                            text = story.keyFact,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = tr(
                        "More stories & Khmer audio coming soon",
                        "រឿងរ៉ាវ និងសំឡេងជាភាសាខ្មែរជាច្រើនទៀតនឹងមកដល់ឆាប់ៗនេះ",
                        "更多故事与高棉语语音即将推出",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            val provinceNameLocalized = localizedProvince(story.provinceName)
            AppButton(
                text = tr(
                    "Explore $provinceNameLocalized places",
                    "ស្វែងរកទីកន្លែងនៅ$provinceNameLocalized",
                    "探索${provinceNameLocalized}景点",
                ),
                onClick = onExplore,
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun EraRecommendationCard(
    rec: TimelinePlaceRec,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = Modifier
            .width(208.dp)
            .height(242.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = rec.imageRes,
            contentDescription = rec.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.16f),
                        0.45f to Color.Transparent,
                        1f to colors.heroScrim.copy(alpha = 0.92f),
                    ),
                ),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(50),
            color = colors.photoTagBg,
        ) {
            Text(
                text = localizedProvince(rec.provinceName),
                style = MaterialTheme.typography.labelSmall,
                color = colors.photoGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = rec.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = rec.reason,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPhoto.copy(alpha = 0.86f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ComingSoonPill(
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        )
    }
}
