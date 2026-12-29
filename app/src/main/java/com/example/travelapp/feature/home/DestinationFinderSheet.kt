package com.example.travelapp.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TempleBuddhist
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.PlaceHeroBanner
import com.example.travelapp.core.designsystem.component.bundledPlaceImageRes
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import java.util.Locale
import kotlin.math.roundToInt

private enum class VibeInterest(val label: String, val icon: ImageVector) {
    HISTORY("History", Icons.Rounded.HistoryEdu),
    ADVENTURE("Adventure", Icons.Rounded.Hiking),
    BEACH("Beaches & Islands", Icons.Rounded.BeachAccess),
    NATURE("Mountains & Nature", Icons.Rounded.Forest),
    TEMPLE("Temples", Icons.Rounded.TempleBuddhist),
    FOOD("Food & Markets", Icons.Rounded.Restaurant),
    CULTURE("City & Culture", Icons.Rounded.Museum),
    HIDDEN_GEM("Hidden Gems", Icons.Rounded.AutoAwesome),
}

private val HISTORY_PLACE_IDS = setOf(1L, 2L, 3L, 4L, 5L, 7L, 8L, 10L)
private val ADVENTURE_PLACE_IDS = setOf(5L, 13L, 17L, 18L, 21L, 22L, 23L, 24L, 25L, 26L)

private fun Place.matchesVibe(vibe: VibeInterest): Boolean = when (vibe) {
    VibeInterest.HISTORY -> {
        id in HISTORY_PLACE_IDS ||
            category == PlaceCategory.TEMPLE ||
            category == PlaceCategory.CULTURE ||
            description.contains("history", ignoreCase = true) ||
            description.contains("museum", ignoreCase = true) ||
            description.contains("ancient", ignoreCase = true) ||
            description.contains("palace", ignoreCase = true)
    }
    VibeInterest.ADVENTURE -> {
        id in ADVENTURE_PLACE_IDS ||
            description.contains("hike", ignoreCase = true) ||
            description.contains("trek", ignoreCase = true) ||
            description.contains("trail", ignoreCase = true) ||
            description.contains("climb", ignoreCase = true) ||
            description.contains("waterfall", ignoreCase = true) ||
            description.contains("mountain", ignoreCase = true)
    }
    VibeInterest.BEACH -> category == PlaceCategory.BEACH
    VibeInterest.NATURE -> category == PlaceCategory.NATURE
    VibeInterest.TEMPLE -> category == PlaceCategory.TEMPLE
    VibeInterest.FOOD -> category == PlaceCategory.FOOD
    VibeInterest.CULTURE -> category == PlaceCategory.CULTURE
    VibeInterest.HIDDEN_GEM -> category == PlaceCategory.HIDDEN_GEM
}

private data class ScoredDestination(
    val place: Place,
    val matchPercent: Int,
    val reason: String,
)

private fun rankDestinations(
    allPlaces: List<Place>,
    vibes: Set<VibeInterest>,
): List<ScoredDestination> {
    if (allPlaces.isEmpty()) return emptyList()
    return allPlaces.map { place ->
        val matched = vibes.filter { place.matchesVibe(it) }
        val ratingScore = (place.averageRating / 5.0) * 15.0

        val rawScore = if (vibes.isEmpty()) {
            70.0 + ratingScore
        } else {
            val vibeRatio = matched.size.toDouble() / vibes.size.toDouble()
            (vibeRatio * 84.0) + ratingScore
        }

        val pct = rawScore.roundToInt().coerceIn(58, 99)
        val reasonText = if (matched.isNotEmpty()) {
            matched.take(2).joinToString("   ") { it.label }
        } else {
            "Top-rated in ${place.provinceName}"
        }
        ScoredDestination(place = place, matchPercent = pct, reason = reasonText)
    }
        .sortedWith(
            compareByDescending<ScoredDestination> { it.matchPercent }
                .thenByDescending { it.place.averageRating },
        )
        .take(5)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DestinationFinderSheet(
    allPlaces: List<Place>,
    onOpenPlace: (Long) -> Unit,
    onPlanTripForProvince: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = TravelAppTheme.colors

    val selectedVibes = remember { mutableStateListOf<VibeInterest>() }
    var showResults by remember { mutableStateOf(false) }

    val matches = remember(allPlaces, selectedVibes.toList(), showResults) {
        if (showResults) rankDestinations(allPlaces, selectedVibes.toSet())
        else emptyList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        AnimatedContent(
            targetState = showResults,
            label = "finder_state",
        ) { showingResults ->
            if (!showingResults) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("FIND YOUR SPOT", "ស្វែងរកកន្លែងសមស្រប", "发现好去处"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = colors.coral,
                        )
                        Text(
                            text = tr("What are you into?", "តើអ្នកចូលចិត្តអ្វី?", "你对什么感兴趣？"),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = tr(
                                "Pick what you like to see top matches.",
                                "ជ្រើសរើសអ្វីដែលអ្នកចូលចិត្តដើម្បីមើលកន្លែងល្អបំផុត។",
                                "选择你的喜好，为你推荐最佳景点。",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VibeInterest.entries.forEach { opt ->
                            val selected = opt in selectedVibes
                            Surface(
                                onClick = {
                                    if (selected) selectedVibes.remove(opt)
                                    else selectedVibes.add(opt)
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.primary else colors.mutedSurface,
                                border = if (selected) null else BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = opt.icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    val vibeLabel = when (opt) {
                                        VibeInterest.HISTORY -> tr("History", "ប្រវត្តិសាស្ត្រ", "历史古迹")
                                        VibeInterest.ADVENTURE -> tr("Adventure", "ផ្សងព្រេង", "探险徒步")
                                        VibeInterest.BEACH -> tr("Beaches & Islands", "ឆ្នេរ និងកោះ", "海滩海岛")
                                        VibeInterest.NATURE -> tr("Mountains & Nature", "ភ្នំ និងធម្មជាតិ", "山川自然")
                                        VibeInterest.TEMPLE -> tr("Temples", "ប្រាសាទ", "古寺庙宇")
                                        VibeInterest.FOOD -> tr("Food & Markets", "ម្ហូប និងផ្សារ", "美食夜市")
                                        VibeInterest.CULTURE -> tr("City & Culture", "ទីក្រុង និងវប្បធម៌", "城市文化")
                                        VibeInterest.HIDDEN_GEM -> tr("Hidden Gems", "កន្លែងលាក់ខ្លួន", "小众秘境")
                                    }
                                    Text(
                                        text = vibeLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    AppButton(
                        text = if (selectedVibes.isEmpty()) {
                            tr("Show top places", "បង្ហាញកន្លែងពេញនិយម", "查看热门景点")
                        } else {
                            tr("Show my best matches", "បង្ហាញកន្លែងសមស្របបំផុត", "查看最佳推荐")
                        },
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = { showResults = true },
                    )
                    Spacer(Modifier.height(14.dp))
                }
            } else {
                // Ranked Results View
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("YOUR TOP MATCHES", "កន្លែងសមស្របបំផុត", "为你精选"),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = colors.coral,
                            )
                            Text(
                                text = tr("Best places for you", "កន្លែងល្អបំផុតសម្រាប់អ្នក", "最适合你的地方"),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        TextButton(onClick = { showResults = false }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Edit", "កែសម្រួល", "修改"))
                        }
                    }

                    matches.forEachIndexed { idx, rec ->
                        val isTop = idx == 0
                        val imgRes = bundledPlaceImageRes(rec.place.id)
                        Surface(
                            onClick = { onOpenPlace(rec.place.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (isTop) 2.dp else 1.dp,
                                color = if (isTop) MaterialTheme.colorScheme.primary else colors.border,
                            ),
                        ) {
                            if (isTop && imgRes != null) {
                                // Spotlight #1 Best Match Card
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(168.dp),
                                    ) {
                                        AsyncImage(
                                            model = imgRes,
                                            contentDescription = rec.place.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        0.25f to Color.Transparent,
                                                        1f to colors.heroScrim.copy(alpha = 0.88f),
                                                    ),
                                                ),
                                        )
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(shape = RoundedCornerShape(50), color = colors.coral) {
                                                Text(
                                                    text = tr("#1 BEST MATCH", "#1 សមស្របបំផុត", "#1 最佳匹配"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                            Surface(shape = RoundedCornerShape(50), color = colors.photoTagBg) {
                                                Text(
                                                    text = "${rec.matchPercent}%",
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
                                                text = rec.place.localizedTitle(),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = colors.onPhoto,
                                            )
                                            Text(
                                                text = "${localizedProvince(rec.place.provinceName)}   ${CurrencyFormatter.formatUsd(rec.place.visitorPriceUsd)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.photoGold,
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = rec.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Surface(
                                            onClick = { onPlanTripForProvince(rec.place.provinceId) },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CalendarMonth,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = tr("Plan trip", "រៀបចំដំណើរ", "规划行程"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Clean Ranked Match Row (#2..#5)
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    PlaceHeroBanner(
                                        placeId = rec.place.id,
                                        category = rec.place.category,
                                        imageUri = rec.place.imageUri,
                                        contentDescription = rec.place.name,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(16.dp)),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = rec.place.localizedTitle(),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${localizedProvince(rec.place.provinceName)}   ${CurrencyFormatter.formatUsd(rec.place.visitorPriceUsd)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = rec.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Surface(shape = RoundedCornerShape(50), color = colors.localBg) {
                                            Text(
                                                text = "${rec.matchPercent}%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = colors.star,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f", rec.place.averageRating),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}
