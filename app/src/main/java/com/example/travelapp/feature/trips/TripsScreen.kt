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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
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
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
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
        topBar = { AppTopBar(title = tr("Trips", "ដំណើរកម្សាន្ត", "行程"), onBack = onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onPlanNewTrip,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(tr("Plan a trip", "រៀបចំដំណើរ", "规划行程")) },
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
                    actionLabel = tr("Use trip", "ប្រើដំណើរ", "使用行程"),
                    autoAdvanceMs = if (state.autoSlideHero) 4_000L else 0L,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            // 2. Starter Trips — Displayed as Hero Display Cards with Category Filters
            item(key = "starters_header", contentType = "starters_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = tr(
                                "Starter trips (${CAMBODIA_STARTER_TRIPS.size})",
                                "គំរូដំណើរ (${CAMBODIA_STARTER_TRIPS.size})",
                                "精选行程 (${CAMBODIA_STARTER_TRIPS.size})",
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = tr(
                                "Tap a trip to customize",
                                "ចុចលើដំណើរណាមួយដើម្បីកែសម្រួល",
                                "点击任意行程即可自定义",
                            ),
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
                            val tagLabel = when (tag) {
                                "All" -> tr("All", "ទាំងអស់", "全部")
                                "Highland" -> tr("Highland", "តំបន់ភ្នំ", "高原")
                                "Heritage" -> tr("Heritage", "បេតិកភណ្ឌ", "古迹")
                                "Beach" -> tr("Beach", "ឆ្នេរ", "海滩")
                                "Coast" -> tr("Coast", "ឆ្នេរសមុទ្រ", "海岸")
                                "Nature" -> tr("Nature", "ធម្មជាតិ", "自然")
                                "Culture" -> tr("Culture", "វប្បធម៌", "文化")
                                "Adventure" -> tr("Adventure", "ផ្សងព្រេង", "探险")
                                "City" -> tr("City", "ទីក្រុង", "城市")
                                "Island" -> tr("Island", "កោះ", "海岛")
                                else -> tag
                            }
                            SelectableChip(
                                label = tagLabel,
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
                    text = tr(
                        "Your trips (${state.trips.size})",
                        "ដំណើររបស់អ្នក (${state.trips.size})",
                        "我的行程 (${state.trips.size})",
                    ),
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
                            title = tr("No saved trips yet", "មិនទាន់មានដំណើរដែលបានរក្សាទុកទេ", "暂无已保存的行程"),
                            body = tr(
                                "Tap any starter trip hero above or plan a custom trip.",
                                "ចុចលើគំរូដំណើរខាងលើ ឬបង្កើតដំណើរផ្ទាល់ខ្លួនរបស់អ្នក។",
                                "点击上方精选行程或创建专属行程。",
                            ),
                            actionLabel = tr("Add Khnang Phsa trip", "បន្ថែមដំណើរខ្នងផ្សារ", "添加克农萨山行程"),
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
                            AsyncImage(
                                model = provinceCoverImage(trip.provinceId ?: 11L),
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
                                val daysLabel = tr("${trip.days}d", "${trip.days} ថ្ងៃ", "${trip.days}天")
                                val peopleLabel = if (trip.effectivePeopleCount == 1) {
                                    tr("1 person", "1 នាក់", "1人")
                                } else {
                                    tr("${trip.effectivePeopleCount} people", "${trip.effectivePeopleCount} នាក់", "${trip.effectivePeopleCount}人")
                                }
                                val metaLine = buildList {
                                    if (datePart != null) add(datePart)
                                    add(daysLabel)
                                    add(peopleLabel)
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
                                        tr(
                                            "${trip.stopCount} stops  Shared (${trip.members.size})",
                                            "${trip.stopCount} កន្លែង  ចែករំលែក (${trip.members.size})",
                                            "${trip.stopCount} 站  多人共享 (${trip.members.size})",
                                        )
                                    } else {
                                        tr(
                                            "${trip.stopCount} stops  Solo",
                                            "${trip.stopCount} កន្លែង  តែឯង",
                                            "${trip.stopCount} 站  单人",
                                        )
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
            title = tr("Delete trip?", "លុបដំណើរនេះ?", "删除行程？"),
            body = tr(
                "This removes the trip and its saved stops.",
                "សកម្មភាពនេះនឹងលុបដំណើរ និងកន្លែងដែលបានរក្សាទុក។",
                "这将删除该行程及已保存的景点。",
            ),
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
        AsyncImage(
            model = template.coverRes,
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
                    text = localizedProvince(template.provinceName).uppercase(),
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
                    text = tr(
                        "${template.days}d  $${template.budgetUsd.toInt()}",
                        "${template.days} ថ្ងៃ  $${template.budgetUsd.toInt()}",
                        "${template.days}天  $${template.budgetUsd.toInt()}",
                    ),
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
                        text = tr("Start", "ចាប់ផ្តើម", "开始"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
