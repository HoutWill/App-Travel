package com.example.travelapp.feature.rent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.ConfirmDialog
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.core.util.PhoneDialHelper
import com.example.travelapp.data.local.travel.CambodiaEssentialsData
import com.example.travelapp.data.local.travel.MotorbikeRentalShop
import com.example.travelapp.data.local.travel.RentHistoryAction
import com.example.travelapp.data.local.travel.RentHistoryEntry
import com.example.travelapp.data.local.travel.RentHistoryStore
import com.example.travelapp.data.local.travel.VehicleRentalTier
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class RentTab(val label: String) {
    SHOPS("Shops"),
    HISTORY("History"),
}

@Composable
fun RentScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    var selectedTab by rememberSaveable { mutableStateOf(RentTab.SHOPS) }
    var history by remember { mutableStateOf(RentHistoryStore.load(context)) }
    var showLogDialog by remember { mutableStateOf(false) }
    var prefillShop by remember { mutableStateOf<MotorbikeRentalShop?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val provinces = remember {
        listOf("All") + CambodiaEssentialsData.rentalShops.map { it.province }.distinct()
    }
    var selectedProvince by rememberSaveable { mutableStateOf("All") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredShops = remember(selectedProvince, searchQuery) {
        val q = searchQuery.trim().lowercase()
        CambodiaEssentialsData.rentalShops.filter { shop ->
            val provinceMatch = selectedProvince == "All" || shop.province == selectedProvince
            val queryMatch = q.isEmpty() ||
                shop.name.lowercase().contains(q) ||
                shop.province.lowercase().contains(q) ||
                shop.bikes.lowercase().contains(q) ||
                shop.address.lowercase().contains(q)
            provinceMatch && queryMatch
        }
    }

    fun recordShopAction(shop: MotorbikeRentalShop, action: RentHistoryAction) {
        history = RentHistoryStore.add(
            context,
            RentHistoryEntry(
                id = UUID.randomUUID().toString(),
                shopName = shop.name,
                province = shop.province,
                bikes = shop.bikes,
                dailyPriceLabel = shop.dailyPrice,
                phone = shop.phone,
                latitude = shop.latitude,
                longitude = shop.longitude,
                action = action,
            ),
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tr("Rent Motor", "ជួលម៉ូតូ", "租摩托车"),
                onBack = onBack,
                actions = {
                    if (selectedTab == RentTab.HISTORY && history.isNotEmpty()) {
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text(tr("Clear", "សម្អាត", "清除"), color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (selectedTab == RentTab.HISTORY) {
                ExtendedFloatingActionButton(
                    onClick = {
                        prefillShop = null
                        showLogDialog = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(tr("Log rental", "កត់ត្រាការជួល", "记录租车")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            val shopsTabLabel = tr("Shops", "ហាងជួល", "门店")
            val historyTabLabel = tr("History", "ប្រវត្តិ", "记录")
            SegmentedToggle(
                options = RentTab.entries,
                selected = selectedTab,
                labelOf = { tab ->
                    if (tab == RentTab.HISTORY) {
                        if (history.isNotEmpty()) "$historyTabLabel (${history.size})" else historyTabLabel
                    } else {
                        shopsTabLabel
                    }
                },
                onSelect = { selectedTab = it },
                expandOptions = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )

            when (selectedTab) {
                RentTab.SHOPS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = innerPadding.calculateBottomPadding() + 32.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        item(key = "hero", contentType = "hero") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .height(178.dp)
                                    .clip(RoundedCornerShape(26.dp)),
                            ) {
                                AsyncImage(
                                    model = R.drawable.mountain_bokor_park,
                                    contentDescription = "Motorbike rental",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0f to colors.heroScrim.copy(alpha = 0.24f),
                                                0.45f to colors.heroScrim.copy(alpha = 0.46f),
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
                                            imageVector = Icons.Rounded.TwoWheeler,
                                            contentDescription = null,
                                            tint = colors.photoGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = tr(
                                                "${CambodiaEssentialsData.rentalShops.size} VERIFIED SHOPS",
                                                "ហាងដែលបានផ្ទៀងផ្ទាត់ ${CambodiaEssentialsData.rentalShops.size}",
                                                "${CambodiaEssentialsData.rentalShops.size} 家认证门店",
                                            ),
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
                                        text = tr("Motorbike Rentals", "សេវាកម្មជួលម៉ូតូ", "摩托车租赁"),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = colors.onPhoto,
                                    )
                                    Text(
                                        text = tr("From $5/day", "ចាប់ពី $5/ថ្ងៃ", "$5/天起"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onPhoto.copy(alpha = 0.88f),
                                    )
                                }
                            }
                        }

                        item(key = "filters", contentType = "filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AppSearchBar(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    placeholder = tr("Search shop or province", "ស្វែងរកហាង ឬខេត្ត", "搜索门店或省份"),
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(
                                        items = provinces,
                                        key = { "rent_prov_$it" },
                                        contentType = { "province_chip" },
                                    ) { province ->
                                        SelectableChip(
                                            label = if (province == "All") tr("All", "ទាំងអស់", "全部") else localizedProvince(province),
                                            selected = selectedProvince == province,
                                            onClick = { selectedProvince = province },
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "shops_header", contentType = "shops_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (selectedProvince == "All") {
                                        tr(
                                            "Rental shops (${filteredShops.size})",
                                            "ហាងជួលម៉ូតូ (${filteredShops.size})",
                                            "租车门店 (${filteredShops.size})",
                                        )
                                    } else {
                                        "${localizedProvince(selectedProvince)} (${filteredShops.size})"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = tr("Daily rates", "តម្លៃប្រចាំថ្ងៃ", "日租参考价"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }

                        if (filteredShops.isEmpty()) {
                            item(key = "empty", contentType = "empty") {
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.TwoWheeler,
                                        title = tr("No rental shops found", "រកមិនឃើញហាងជួលម៉ូតូទេ", "未找到租车门店"),
                                        body = tr(
                                            "Try another word or switch province to All.",
                                            "សាកល្បងពាក្យផ្សេង ឬជ្រើសរើសខេត្តទាំងអស់។",
                                            "请换个关键词或将省份切换为全部。",
                                        ),
                                        actionLabel = tr("Show all shops", "បង្ហាញហាងទាំងអស់", "显示全部门店"),
                                        onAction = {
                                            searchQuery = ""
                                            selectedProvince = "All"
                                        },
                                    )
                                }
                            }
                        } else {
                            items(
                                items = filteredShops,
                                key = { "shop_${it.id}" },
                                contentType = { "rental_shop_card" },
                            ) { shop ->
                                RentalShopCard(
                                    shop = shop,
                                    onLogRental = {
                                        prefillShop = shop
                                        showLogDialog = true
                                    },
                                    onCall = shop.phone?.let { phone ->
                                        {
                                            recordShopAction(shop, RentHistoryAction.CALLED)
                                            PhoneDialHelper.dial(context, phone)
                                        }
                                    },
                                    onDirections = {
                                        recordShopAction(shop, RentHistoryAction.DIRECTIONS)
                                        MapIntentHelper.openDirections(
                                            context = context,
                                            latitude = shop.latitude,
                                            longitude = shop.longitude,
                                            label = "${shop.name}, ${shop.province}",
                                        )
                                    },
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                )
                            }
                        }

                        item(key = "tiers_section", contentType = "tiers_section") {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    Text(
                                        text = tr("Typical daily rates", "តម្លៃជួលប្រចាំថ្ងៃទូទៅ", "常见日租价格"),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = tr(
                                            "Quick guide by bike type across Cambodia",
                                            "តម្លៃប៉ាន់ស្មានតាមប្រភេទម៉ូតូនៅកម្ពុជា",
                                            "柬埔寨各车型快速参考价",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(
                                        items = CambodiaEssentialsData.vehicleTiers,
                                        key = { "tier_${it.id}" },
                                        contentType = { "vehicle_tier_card" },
                                    ) { tier ->
                                        VehicleTierCard(tier = tier)
                                    }
                                }
                            }
                        }

                        item(key = "checklist", contentType = "checklist") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.coralBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = colors.visitorText,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = tr("Before you ride", "មុនពេលជិះម៉ូតូ", "骑行前检查"),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = tr(
                                                    "Simple checks to protect your deposit",
                                                    "ការត្រួតពិនិត្យងាយៗដើម្បីការពារប្រាក់កក់របស់អ្នក",
                                                    "简单检查，保障您的押金安全",
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    CambodiaEssentialsData.ridingTips.forEach { tip ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircleOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(18.dp),
                                            )
                                            Text(
                                                text = tip,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                RentTab.HISTORY -> {
                    RentHistoryTabContent(
                        entries = history,
                        bottomPadding = innerPadding.calculateBottomPadding() + 92.dp,
                        onLogRental = {
                            prefillShop = null
                            showLogDialog = true
                        },
                        onCall = { entry ->
                            entry.phone?.let { PhoneDialHelper.dial(context, it) }
                        },
                        onDirections = { entry ->
                            if (entry.latitude != null && entry.longitude != null) {
                                MapIntentHelper.openDirections(
                                    context = context,
                                    latitude = entry.latitude,
                                    longitude = entry.longitude,
                                    label = "${entry.shopName}, ${entry.province}",
                                )
                            }
                        },
                        onDelete = { entry ->
                            history = RentHistoryStore.delete(context, entry.id)
                        },
                    )
                }
            }
        }
    }

    if (showLogDialog) {
        LogRentalDialog(
            prefill = prefillShop,
            onSave = { entry ->
                history = RentHistoryStore.add(context, entry)
                showLogDialog = false
                prefillShop = null
                selectedTab = RentTab.HISTORY
            },
            onDismiss = {
                showLogDialog = false
                prefillShop = null
            },
        )
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = tr("Clear rental history?", "លុបប្រវត្តិជួលម៉ូតូទាំងអស់?", "清除租车记录？"),
            body = tr(
                "This removes all saved rentals, calls, and map lookups.",
                "វានឹងលុបការកត់ត្រាជួល ការហៅទូរសព្ទ និងការមើលផែនទីទាំងអស់។",
                "这将删除所有已保存的租车、通话和导航记录。",
            ),
            confirmLabel = tr("Clear", "លុប", "清除"),
            onConfirm = {
                history = RentHistoryStore.clear(context)
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false },
            isDanger = true,
        )
    }
}

@Composable
private fun RentHistoryAction.localizedActionLabel(): String = when (this) {
    RentHistoryAction.RENTED -> tr("Rented", "បានជួល", "已租车")
    RentHistoryAction.CALLED -> tr("Called", "បានហៅ", "已拨号")
    RentHistoryAction.DIRECTIONS -> tr("Directions", "ទិសដៅ", "已导航")
}

@Composable
private fun RentHistoryTabContent(
    entries: List<RentHistoryEntry>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onLogRental: () -> Unit,
    onCall: (RentHistoryEntry) -> Unit,
    onDirections: (RentHistoryEntry) -> Unit,
    onDelete: (RentHistoryEntry) -> Unit,
) {
    val colors = TravelAppTheme.colors
    var actionFilter by rememberSaveable { mutableStateOf<RentHistoryAction?>(null) }
    val filtered = remember(entries, actionFilter) {
        if (actionFilter == null) entries else entries.filter { it.action == actionFilter }
    }
    val rentedEntries = remember(entries) { entries.filter { it.action == RentHistoryAction.RENTED } }
    val totalRentedUsd = remember(rentedEntries) { rentedEntries.sumOf { it.estimatedTotalUsd ?: 0.0 } }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "rent_hist_summary", contentType = "rent_hist_summary") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary,
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = tr("RENTAL HISTORY", "ប្រវត្តិជួលម៉ូតូ", "租车记录"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f),
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%.2f", totalRentedUsd)}",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = tr(
                                "${rentedEntries.size} logged rentals   ${entries.size} total items",
                                "បានកត់ត្រា ${rentedEntries.size} ដង   សរុប ${entries.size}",
                                "已记录 ${rentedEntries.size} 次租车   共 ${entries.size} 条",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }

        item(key = "rent_hist_chips", contentType = "rent_hist_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all", contentType = "action_chip") {
                    SelectableChip(
                        label = tr("All", "ទាំងអស់", "全部"),
                        selected = actionFilter == null,
                        onClick = { actionFilter = null },
                    )
                }
                items(
                    items = RentHistoryAction.entries,
                    key = { "act_${it.name}" },
                    contentType = { "action_chip" },
                ) { act ->
                    SelectableChip(
                        label = act.localizedActionLabel(),
                        selected = actionFilter == act,
                        onClick = { actionFilter = if (actionFilter == act) null else act },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "rent_hist_empty", contentType = "empty") {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    EmptyStateView(
                        icon = Icons.Rounded.History,
                        title = tr("No rental history yet", "មិនទាន់មានប្រវត្តិជួលទេ", "暂无租车记录"),
                        body = tr(
                            "Call a shop, open directions, or tap Log rental to track your bikes and deposits.",
                            "ហៅទៅហាង បើកទិសដៅ ឬចុចកត់ត្រាការជួលដើម្បីតាមដានម៉ូតូ និងប្រាក់កក់របស់អ្នក។",
                            "拨打门店电话、查看导航或点击“记录租车”，以跟踪车辆与押金。",
                        ),
                        actionLabel = tr("Log rental", "កត់ត្រាការជួល", "记录租车"),
                        onAction = onLogRental,
                    )
                }
            }
        } else {
            items(
                items = filtered,
                key = { "rh_${it.id}" },
                contentType = { "rent_history_card" },
            ) { entry ->
                val badgeBg = when (entry.action) {
                    RentHistoryAction.RENTED -> colors.freeBg
                    RentHistoryAction.CALLED -> colors.localBg
                    RentHistoryAction.DIRECTIONS -> colors.coralBg
                }
                val badgeFg = when (entry.action) {
                    RentHistoryAction.RENTED -> colors.freeText
                    RentHistoryAction.CALLED -> MaterialTheme.colorScheme.primary
                    RentHistoryAction.DIRECTIONS -> colors.visitorText
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeBg,
                            ) {
                                Text(
                                    text = entry.action.localizedActionLabel(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = dateFmt.format(Date(entry.timestampMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                IconButton(
                                    onClick = { onDelete(entry) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = tr("Delete history entry", "លុបប្រវត្តិនេះ", "删除记录"),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = entry.shopName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = listOf(localizedProvince(entry.province), entry.bikes).filter { it.isNotBlank() }.joinToString("   "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        entry.estimatedTotalUsd?.let { total ->
                            val daysLabel = tr(
                                "${entry.days} ${if (entry.days > 1) "days" else "day"}",
                                "${entry.days} ថ្ងៃ",
                                "${entry.days} 天",
                            )
                            Text(
                                text = "$daysLabel   $${String.format(Locale.US, "%.2f", total)} (${CurrencyFormatter.formatKhr(total)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (entry.note.isNotBlank()) {
                            Text(
                                text = entry.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (entry.phone != null || (entry.latitude != null && entry.longitude != null)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (entry.phone != null) {
                                    Surface(
                                        onClick = { onCall(entry) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.mutedSurface,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(Icons.Rounded.Call, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = tr("Call", "ហៅ", "拨打"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                if (entry.latitude != null && entry.longitude != null) {
                                    Surface(
                                        onClick = { onDirections(entry) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.localBg,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(Icons.Rounded.Directions, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = tr("Directions", "ទិសដៅ", "导航"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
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
    }
}

@Composable
private fun LogRentalDialog(
    prefill: MotorbikeRentalShop?,
    onSave: (RentHistoryEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    var shopName by remember(prefill) { mutableStateOf(prefill?.name ?: "") }
    var province by remember(prefill) { mutableStateOf(prefill?.province ?: "Kampot") }
    var bikeModel by remember(prefill) { mutableStateOf(prefill?.bikes ?: "Honda Click 125") }
    var rateText by remember { mutableStateOf("8") }
    var daysText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(tr("Log motorbike rental", "កត់ត្រាការជួលម៉ូតូ", "记录租车")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text(tr("Shop name", "ឈ្មោះហាង", "门店名称")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = province,
                    onValueChange = { province = it },
                    label = { Text(tr("Province", "ខេត្ត", "省份")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bikeModel,
                    onValueChange = { bikeModel = it },
                    label = { Text(tr("Bike model", "ម៉ូដែលម៉ូតូ", "车型")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) rateText = s },
                        label = { Text(tr("$/day", "$/ថ្ងៃ", "$/天")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { s -> if (s.all { it.isDigit() }) daysText = s },
                        label = { Text(tr("Days", "ចំនួនថ្ងៃ", "天数")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(tr("Deposit / note (optional)", "ប្រាក់កក់ / កំណត់ចំណាំ (ជាជម្រើស)", "押金 / 备注（可选）")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = shopName.trim().ifEmpty { "Motorbike Rental" }
                    val rate = rateText.toDoubleOrNull()?.takeIf { it > 0.0 }
                    val days = (daysText.toIntOrNull() ?: 1).coerceAtLeast(1)
                    onSave(
                        RentHistoryEntry(
                            id = UUID.randomUUID().toString(),
                            shopName = cleanName,
                            province = province.trim().ifEmpty { "Cambodia" },
                            bikes = bikeModel.trim(),
                            dailyPriceLabel = rate?.let { "$${it.toInt()} / day" } ?: "Custom",
                            dailyRateUsd = rate,
                            days = days,
                            note = note.trim(),
                            phone = prefill?.phone,
                            latitude = prefill?.latitude,
                            longitude = prefill?.longitude,
                            action = RentHistoryAction.RENTED,
                        ),
                    )
                },
            ) { Text(tr("Save", "រក្សាទុក", "保存")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Cancel", "បោះបង់", "取消")) }
        },
    )
}

@Composable
private fun RentalShopCard(
    shop: MotorbikeRentalShop,
    onLogRental: () -> Unit,
    onCall: (() -> Unit)?,
    onDirections: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.localBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TwoWheeler,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = localizedProvince(shop.province),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.coralBg,
                ) {
                    Text(
                        text = shop.dailyPrice,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.visitorText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.DirectionsBike,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                )
                Text(
                    text = shop.bikes,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(16.dp),
                )
                Text(
                    text = shop.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (shop.note.isNotBlank()) {
                Text(
                    text = shop.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onLogRental,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.mutedSurface,
                    modifier = Modifier
                        .size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = tr("Log rental from ${shop.name}", "កត់ត្រាការជួលពី ${shop.name}", "记录在 ${shop.name} 的租车"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (onCall != null && shop.phone != null) {
                    Surface(
                        onClick = onCall,
                        shape = RoundedCornerShape(14.dp),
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
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("Call", "ហៅ", "拨打"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Surface(
                    onClick = onDirections,
                    shape = RoundedCornerShape(14.dp),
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
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("Directions", "ទិសដៅ", "导航"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleTierCard(tier: VehicleRentalTier) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = Modifier.width(228.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.localBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsBike,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.localBg,
                ) {
                    Text(
                        text = tier.priceRange,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = tier.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tier.models,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tier.bestFor,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = tr(
                    "Deposit: ${tier.depositNote}",
                    "ប្រាក់កក់៖ ${tier.depositNote}",
                    "押金：${tier.depositNote}",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
