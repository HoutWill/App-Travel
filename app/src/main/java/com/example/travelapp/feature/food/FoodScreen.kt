package com.example.travelapp.feature.food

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.data.local.travel.CambodiaFoodData
import com.example.travelapp.data.local.travel.FoodDish
import com.example.travelapp.data.local.travel.FoodGroup
import com.example.travelapp.data.local.travel.FoodStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodScreen(
    onBack: () -> Unit,
    onOpenPlace: (Long) -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    var selectedGroup by rememberSaveable { mutableStateOf(FoodGroup.KHMER) }
    var selectedStyle by rememberSaveable { mutableStateOf<FoodStyle?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var khmerCardDish by remember { mutableStateOf<FoodDish?>(null) }

    val availableStyles = remember(selectedGroup) {
        CambodiaFoodData.dishes
            .filter { it.group == selectedGroup }
            .map { it.style }
            .distinct()
    }

    val filteredDishes = remember(selectedGroup, selectedStyle, query) {
        val q = query.trim().lowercase()
        CambodiaFoodData.dishes.filter { dish ->
            val groupMatch = q.isNotBlank() || dish.group == selectedGroup
            val styleMatch = selectedStyle == null || dish.style == selectedStyle
            val queryMatch = q.isBlank() ||
                dish.name.lowercase().contains(q) ||
                dish.nameKm.contains(q) ||
                dish.description.lowercase().contains(q) ||
                dish.bestWhere.lowercase().contains(q)
            groupMatch && styleMatch && queryMatch
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Full-bleed Editorial Food Hero
            item(key = "hero", contentType = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp),
                ) {
                    AsyncImage(
                        model = if (selectedGroup == FoodGroup.KHMER) R.drawable.dish_fish_amok
                        else R.drawable.dish_seafood_bbq,
                        contentDescription = "Cambodia food",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.heroScrim.copy(alpha = 0.45f),
                                    0.45f to Color.Transparent,
                                    1f to colors.heroScrim.copy(alpha = 0.92f),
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding()
                            .padding(start = 16.dp, top = 10.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.photoButtonBg)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("Back", "ត្រឡប់ក្រោយ", "返回"),
                            tint = colors.onPhoto,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = tr("TASTE OF CAMBODIA", "រសជាតិម្ហូបកម្ពុជា", "品味柬埔寨"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                            color = colors.coral,
                        )
                        Text(
                            text = if (selectedGroup == FoodGroup.KHMER) {
                                tr("Khmer Kitchen", "ម្ហូបខ្មែរ", "高棉美食")
                            } else {
                                tr("Cafes & More", "ហាងកាហ្វេ និងម្ហូបផ្សេងៗ", "咖啡与多元餐饮")
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 27.sp),
                            color = colors.onPhoto,
                        )
                        Text(
                            text = if (selectedGroup == FoodGroup.KHMER) {
                                tr(
                                    "10 signature dishes with Khmer order cards",
                                    "មុខម្ហូបប្រពៃណី 10 មុខ ជាមួយកាតបង្ហាញការកុម្ម៉ង់",
                                    "10 道地道特色菜，附高棉语点餐卡",
                                )
                            } else {
                                tr(
                                    "Coffee, seafood BBQ, veggie, halal & more",
                                    "កាហ្វេ អាំងសមុទ្រ បួស ហាឡាល់ និងច្រើនទៀត",
                                    "咖啡、海鲜烧烤、素食、清真等更多风味",
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onPhoto.copy(alpha = 0.86f),
                        )
                    }
                }
            }

            // Group Switch + Search
            item(key = "controls", contentType = "controls") {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val khmerFoodLabel = tr("Khmer Food", "ម្ហូបខ្មែរ", "高棉菜")
                    val otherFoodLabel = tr("Other Food", "ម្ហូបផ្សេងៗ", "其他美食")
                    SegmentedToggle(
                        options = FoodGroup.entries,
                        selected = selectedGroup,
                        labelOf = { if (it == FoodGroup.KHMER) khmerFoodLabel else otherFoodLabel },
                        onSelect = {
                            selectedGroup = it
                            selectedStyle = null
                        },
                        expandOptions = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AppSearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = tr("Search Khmer or other food", "ស្វែងរកម្ហូបខ្មែរ ឬម្ហូបផ្សេងៗ", "搜索高棉菜或其他美食"),
                    )

                    if (query.isNotBlank()) {
                        val trimmedQuery = query.trim()
                        Surface(
                            onClick = {
                                MapIntentHelper.searchNearby(context, "$trimmedQuery food Cambodia")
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
                                    text = tr(
                                        "Find \"$trimmedQuery\" nearby on Maps",
                                        "ស្វែងរក \"$trimmedQuery\" ក្បែរនេះលើផែនទី",
                                        "在地图上查找附近的“$trimmedQuery”",
                                    ),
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

            // Style chips
            item(key = "style_chips", contentType = "chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "style_all", contentType = "style_chip") {
                        SelectableChip(
                            label = tr("All", "ទាំងអស់", "全部"),
                            selected = selectedStyle == null,
                            onClick = { selectedStyle = null },
                        )
                    }
                    items(
                        items = availableStyles,
                        key = { it.name },
                        contentType = { "style_chip" },
                    ) { style ->
                        SelectableChip(
                            label = style.label,
                            selected = selectedStyle == style,
                            onClick = {
                                selectedStyle = if (selectedStyle == style) null else style
                            },
                        )
                    }
                }
            }

            // Famous Food Markets photo strip
            if (query.isBlank() && selectedStyle == null) {
                item(key = "food_markets", contentType = "markets") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = tr("Famous food markets", "ផ្សារម្ហូបល្បីៗ", "人气美食市场"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = CambodiaFoodData.foodMarkets,
                                key = { "market_${it.placeId}" },
                                contentType = { "market_tile" },
                            ) { spot ->
                                Box(
                                    modifier = Modifier
                                        .width(164.dp)
                                        .height(108.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onOpenPlace(spot.placeId) },
                                ) {
                                    AsyncImage(
                                        model = spot.imageRes,
                                        contentDescription = spot.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0.2f to Color.Transparent,
                                                    1f to colors.heroScrim.copy(alpha = 0.88f),
                                                ),
                                            ),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp),
                                    ) {
                                        Text(
                                            text = spot.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.onPhoto,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = spot.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.photoGold,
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

            if (filteredDishes.isEmpty()) {
                item(key = "empty_food", contentType = "empty") {
                    EmptyStateView(
                        icon = Icons.Rounded.SearchOff,
                        title = tr("No dishes found", "រកមិនឃើញមុខម្ហូបទេ", "未找到菜品"),
                        body = tr(
                            "Try another word or search on Maps above.",
                            "សាកល្បងពាក្យផ្សេង ឬស្វែងរកលើផែនទីខាងលើ។",
                            "请换个关键词，或在上方地图中搜索。",
                        ),
                        actionLabel = tr("Clear", "សម្អាត", "清除"),
                        onAction = {
                            query = ""
                            selectedStyle = null
                        },
                    )
                }
            } else {
                items(
                    items = filteredDishes,
                    key = { it.id },
                    contentType = { "food_photo_card" },
                ) { dish ->
                    FoodPhotoCard(
                        dish = dish,
                        onShowKhmer = { khmerCardDish = dish },
                        onFindNearby = { MapIntentHelper.searchNearby(context, dish.mapQuery) },
                        onOpenPlace = dish.linkedPlaceId?.let { id -> { onOpenPlace(id) } },
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }

    khmerCardDish?.let { dish ->
        ModalBottomSheet(
            onDismissRequest = { khmerCardDish = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = dish.imageRes,
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )
                Text(
                    text = tr("SHOW TO ORDER", "បង្ហាញដើម្បីកុម្ម៉ង់", "出示点餐"),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = colors.coral,
                )
                Text(
                    text = dish.nameKm,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                AppButton(
                    text = tr("Done", "រួចរាល់", "完成"),
                    onClick = { khmerCardDish = null },
                )
                Spacer(Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun FoodPhotoCard(
    dish: FoodDish,
    onShowKhmer: () -> Unit,
    onFindNearby: () -> Unit,
    onOpenPlace: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val priceText = "${CurrencyFormatter.formatUsd(dish.minPriceUsd)}–${CurrencyFormatter.formatUsd(dish.maxPriceUsd)}"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column {
            // Crisp dish photo with floating tags & overlaid title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(186.dp)
                    .clickable(onClick = onShowKhmer),
            ) {
                AsyncImage(
                    model = dish.imageRes,
                    contentDescription = dish.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to colors.heroScrim.copy(alpha = 0.25f),
                                0.45f to Color.Transparent,
                                1f to colors.heroScrim.copy(alpha = 0.88f),
                            ),
                        ),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.photoTagBg,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = dish.style.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPhoto,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.heroScrim.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                ) {
                    Text(
                        text = priceText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onPhoto,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = dish.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onPhoto,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${dish.nameKm}   ${dish.bestWhere}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.photoGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = dish.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onShowKhmer,
                        shape = RoundedCornerShape(50),
                        color = colors.mutedSurface,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tr("Order in Khmer", "កុម្ម៉ង់ជាខ្មែរ", "高棉语点餐"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        onClick = onFindNearby,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tr("Find nearby", "ស្វែងរកក្បែរនេះ", "查找附近"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (onOpenPlace != null) {
                    Surface(
                        onClick = onOpenPlace,
                        shape = RoundedCornerShape(14.dp),
                        color = colors.localBg,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr("See matching place in guide", "មើលទីកន្លែងពាក់ព័ន្ធ", "查看相关景点"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
