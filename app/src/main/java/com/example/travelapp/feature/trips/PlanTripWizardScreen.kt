package com.example.travelapp.feature.trips

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.data.local.travel.CambodiaAreaGuideData
import com.example.travelapp.data.local.travel.CambodiaEssentialsData
import com.example.travelapp.data.local.travel.ExpenseTier
import com.example.travelapp.domain.model.Province
import com.example.travelapp.feature.home.provinceCoverImage

private enum class PlanStep(val stepNum: Int, val shortLabel: String, val headline: String) {
    WHERE(1, "Where", "Where do you want to go?"),
    BUDGET(2, "Budget", "Choose your trip budget"),
    PEOPLE(3, "How many", "Who is coming along?"),
    DATES(4, "From when", "When is your trip?"),
}

private enum class GroupMode(val label: String) {
    SOLO("Solo"),
    SHARED("Shared group"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlanTripWizardScreen(
    initialBudgetUsd: Double?,
    initialStartDateEpochDay: Long? = null,
    initialProvinceId: Long? = null,
    onBack: () -> Unit,
    onTripCreated: (Long) -> Unit,
    viewModel: PlanTripViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = TravelAppTheme.colors

    // If destination province is already chosen (e.g. from Routes), skip duplicate Step 1!
    var currentStep by rememberSaveable(initialProvinceId) {
        mutableStateOf(if (initialProvinceId != null) PlanStep.BUDGET else PlanStep.WHERE)
    }
    var areaQuery by rememberSaveable { mutableStateOf("") }
    var selectedProvinceId by rememberSaveable { mutableStateOf<Long?>(initialProvinceId ?: 11L) }

    var people by rememberSaveable { mutableIntStateOf(2) }
    var rooms by rememberSaveable { mutableIntStateOf(1) }
    var groupMode by rememberSaveable { mutableStateOf(GroupMode.SOLO) }
    var friendDraft by rememberSaveable { mutableStateOf("") }
    var friends by rememberSaveable(
        stateSaver = listSaver(
            save = { it },
            restore = { it },
        ),
    ) { mutableStateOf(emptyList<String>()) }

    val defaultStartDay = remember(initialStartDateEpochDay) {
        initialStartDateEpochDay ?: TripDateFormatter.todayEpochDay()
    }
    var startEpochDay by rememberSaveable { mutableLongStateOf(defaultStartDay) }
    var days by rememberSaveable { mutableIntStateOf(3) }
    var startDateInput by rememberSaveable {
        mutableStateOf(TripDateFormatter.formatInputDate(defaultStartDay))
    }
    var daysInput by rememberSaveable { mutableStateOf("3") }
    var showCalendarDialog by remember { mutableStateOf(false) }

    var budgetTier by rememberSaveable { mutableStateOf(ExpenseTier.NORMAL) }
    var customBudgetInput by rememberSaveable {
        mutableStateOf(
            if (initialBudgetUsd != null && initialBudgetUsd > 0.0) initialBudgetUsd.toInt().toString()
            else "",
        )
    }
    var customTitle by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state.createdTripId) {
        val newId = state.createdTripId
        if (newId != null) {
            viewModel.onCreatedNavigated()
            onTripCreated(newId)
        }
    }

    val selectedProvince: Province? = state.provinces.firstOrNull { it.id == selectedProvinceId }
    val filteredProvinces = remember(state.provinces, areaQuery) {
        if (areaQuery.isBlank()) {
            state.provinces
        } else {
            val q = areaQuery.trim().lowercase()
            state.provinces.filter {
                it.name.lowercase().contains(q) ||
                    it.region.lowercase().contains(q) ||
                    (it.nameKm?.contains(q) == true)
            }
        }
    }

    val nights = (days - 1).coerceAtLeast(1)
    val effectivePeople = if (groupMode == GroupMode.SHARED) {
        (friends.size + 1).coerceAtLeast(people)
    } else {
        people
    }

    fun budgetForTier(tier: ExpenseTier): Double = (
        CambodiaEssentialsData.foodGuide.amountFor(tier) * days * effectivePeople +
            CambodiaEssentialsData.hotelGuide.amountFor(tier) * nights * rooms +
            CambodiaEssentialsData.transportGuide.amountFor(tier) * days * effectivePeople
        ).toDouble()

    val suggestedBudgetUsd = budgetForTier(budgetTier)
    val finalBudgetUsd = customBudgetInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: suggestedBudgetUsd
    val defaultTitle = selectedProvince?.let { "${it.name} Trip" } ?: "Cambodia Trip"
    val finalTitle = customTitle.trim().ifEmpty { defaultTitle }

    val progressFraction by animateFloatAsState(
        targetValue = currentStep.stepNum / 4f,
        animationSpec = tween(260),
        label = "step_progress",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tr("Plan a trip", "រៀបចំដំណើរ", "规划行程"),
                onBack = {
                    when (currentStep) {
                        PlanStep.WHERE -> onBack()
                        PlanStep.BUDGET -> currentStep = PlanStep.WHERE
                        PlanStep.PEOPLE -> currentStep = PlanStep.BUDGET
                        PlanStep.DATES -> currentStep = PlanStep.PEOPLE
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = colors.border)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Live compact trip summary strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val guestsText = if (effectivePeople == 1) {
                                tr("1 guest", "1 នាក់", "1人")
                            } else {
                                tr("$effectivePeople guests", "$effectivePeople នាក់", "${effectivePeople}人")
                            }
                            Text(
                                text = listOfNotNull(
                                    selectedProvince?.let { localizedProvince(it.name) },
                                    guestsText,
                                    tr("${days}d", "${days} ថ្ងៃ", "${days}天"),
                                ).joinToString("   "),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "$${finalBudgetUsd.toInt()}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        state.error?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (currentStep != PlanStep.WHERE) {
                                Surface(
                                    onClick = {
                                        currentStep = when (currentStep) {
                                            PlanStep.BUDGET -> PlanStep.WHERE
                                            PlanStep.PEOPLE -> PlanStep.BUDGET
                                            PlanStep.DATES -> PlanStep.PEOPLE
                                            PlanStep.WHERE -> PlanStep.WHERE
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = colors.mutedSurface,
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .widthIn(min = 92.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = tr("Back", "ត្រឡប់", "返回"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            AppButton(
                                text = when (currentStep) {
                                    PlanStep.WHERE -> tr("Continue to budget", "បន្តទៅថវិកា", "下一步：预算")
                                    PlanStep.BUDGET -> tr("Continue to guests", "បន្តទៅចំនួនមនុស្ស", "下一步：人数")
                                    PlanStep.PEOPLE -> tr("Continue to dates", "បន្តទៅកាលបរិច្ឆេទ", "下一步：日期")
                                    PlanStep.DATES -> if (state.isSaving) {
                                        tr("Creating...", "កំពុងបង្កើត...", "创建中...")
                                    } else {
                                        tr("Create trip", "បង្កើតដំណើរ", "创建行程")
                                    }
                                },
                                enabled = !state.isSaving,
                                onClick = {
                                    when (currentStep) {
                                        PlanStep.WHERE -> currentStep = PlanStep.BUDGET
                                        PlanStep.BUDGET -> currentStep = PlanStep.PEOPLE
                                        PlanStep.PEOPLE -> currentStep = PlanStep.DATES
                                        PlanStep.DATES -> {
                                            val memberList = if (groupMode == GroupMode.SHARED) {
                                                listOf(state.defaultMeName) + friends.map { it.replace(",", "").trim() }.filter { it.isNotBlank() }
                                            } else {
                                                emptyList()
                                            }
                                            viewModel.onCreateTrip(
                                                title = finalTitle,
                                                provinceId = selectedProvinceId,
                                                startDateEpochDay = startEpochDay,
                                                days = days,
                                                peopleCount = effectivePeople,
                                                roomsCount = rooms,
                                                budgetUsd = finalBudgetUsd,
                                                members = memberList,
                                                autoSeedTopStops = true,
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            // Premium 4-Step Progress Bar & Step Selector Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlanStep.entries.forEach { step ->
                        val active = step == currentStep
                        val completed = step.stepNum < currentStep.stepNum
                        Surface(
                            onClick = { currentStep = step },
                            shape = RoundedCornerShape(50),
                            color = when {
                                active -> MaterialTheme.colorScheme.primary
                                completed -> colors.localBg
                                else -> colors.mutedSurface
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            val stepShort = when (step) {
                                PlanStep.WHERE -> tr("Where", "ទៅណា", "目的地")
                                PlanStep.BUDGET -> tr("Budget", "ថវិកា", "预算")
                                PlanStep.PEOPLE -> tr("Guests", "មនុស្ស", "人数")
                                PlanStep.DATES -> tr("Dates", "ថ្ងៃ", "日期")
                            }
                            Text(
                                text = stepShort,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = when {
                                    active -> MaterialTheme.colorScheme.onPrimary
                                    completed -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.mutedSurface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }

            val provincePairs = remember(filteredProvinces) { filteredProvinces.chunked(2) }
            val placeCountsByProvince = remember(state.allPlaces) {
                state.allPlaces.groupingBy { it.provinceId }.eachCount()
            }

            AnimatedContent(
                targetState = currentStep,
                label = "plan_step_content",
                modifier = Modifier.weight(1f),
            ) { step ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 10.dp,
                        bottom = innerPadding.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "headline", contentType = "headline") {
                        val headline = when (step) {
                            PlanStep.WHERE -> tr("Where do you want to go?", "តើអ្នកចង់ទៅណា?", "你想去哪里？")
                            PlanStep.BUDGET -> tr("Choose your trip budget", "ជ្រើសរើសថវិកាដំណើរ", "设置行程预算")
                            PlanStep.PEOPLE -> tr("Who is coming along?", "មានមនុស្សប៉ុន្មាននាក់?", "同行有几位？")
                            PlanStep.DATES -> tr("When is your trip?", "តើអ្នកទៅថ្ងៃណា?", "计划何时出发？")
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr(
                                    "STEP ${step.stepNum} OF 4",
                                    "ជំហានទី ${step.stepNum} ក្នុងចំណោម 4",
                                    "第 ${step.stepNum} 步 / 共 4 步",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = colors.coral,
                            )
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }

                    when (step) {
                        // STEP 1: Where to go? (Shows full Province cards with names!)
                        PlanStep.WHERE -> {
                            item(key = "search_area", contentType = "search") {
                                AppSearchBar(
                                    query = areaQuery,
                                    onQueryChange = { areaQuery = it },
                                    placeholder = tr("Search province", "ស្វែងរកខេត្ត", "搜索省份"),
                                )
                            }

                            // 2-Column Visual Province Grid clearly displaying each Province Name
                            items(
                                count = provincePairs.size,
                                key = { idx -> "prov_row_${provincePairs[idx].first().id}" },
                                contentType = { "province_row" },
                            ) { idx ->
                                val pair = provincePairs[idx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    pair.forEach { province ->
                                        val placeCount = placeCountsByProvince[province.id] ?: 0
                                        ProvinceSelectCard(
                                            province = province,
                                            placeCount = placeCount,
                                            selected = province.id == selectedProvinceId,
                                            onClick = { selectedProvinceId = province.id },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }

                            // Live Area Snapshot Card for the picked province
                            if (selectedProvince != null) {
                                item(key = "area_snapshot", contentType = "area_snapshot") {
                                    val areaGuide = CambodiaAreaGuideData.forProvince(
                                        provinceId = selectedProvince.id,
                                        provinceName = selectedProvince.name,
                                    )
                                    val localizedAreaName = localizedProvince(selectedProvince.name)
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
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
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = tr("$localizedAreaName snapshot", "សង្ខេប $localizedAreaName", "$localizedAreaName 概览"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    text = tr(
                                                        "Best: ${selectedProvince.bestTimeToVisit}",
                                                        "ល្អបំផុត៖ ${selectedProvince.bestTimeToVisit}",
                                                        "最佳：${selectedProvince.bestTimeToVisit}",
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Text(
                                                text = areaGuide.tagline,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            AreaQuickInfoRow(
                                                icon = Icons.Rounded.Hotel,
                                                label = tr("Stays", "កន្លែងស្នាក់", "住宿"),
                                                value = "${areaGuide.stays.first().priceRangeUsd} to ${areaGuide.stays.last().priceRangeUsd}",
                                            )
                                            AreaQuickInfoRow(
                                                icon = Icons.Rounded.Restaurant,
                                                label = tr("Food", "ម្ហូប", "美食"),
                                                value = areaGuide.localFoodHighlights.take(2).joinToString(", "),
                                            )
                                            AreaQuickInfoRow(
                                                icon = Icons.Rounded.TwoWheeler,
                                                label = tr("Bikes", "ម៉ូតូ", "摩托"),
                                                value = areaGuide.motorbikeRateNote,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: How many people? (Travelers, rooms & Solo vs Shared Group)
                        PlanStep.PEOPLE -> {
                            item(key = "steppers", contentType = "steppers") {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    GuestRowCard(
                                        title = tr("Travelers", "អ្នកធ្វើដំណើរ", "同行人数"),
                                        subtitle = tr(
                                            "Adults & friends joining this trip",
                                            "មនុស្សពេញវ័យ និងមិត្តភក្តិ",
                                            "参与行程的成人和朋友",
                                        ),
                                        value = people,
                                        onMinus = { if (people > 1) people-- },
                                        onPlus = { if (people < 15) people++ },
                                    )
                                    GuestRowCard(
                                        title = tr("Rooms", "បន្ទប់", "房间数"),
                                        subtitle = tr(
                                            "Hotel rooms or tents needed",
                                            "បន្ទប់សណ្ឋាគារ ឬតង់",
                                            "预计需要的酒店房间或帐篷",
                                        ),
                                        value = rooms,
                                        onMinus = { if (rooms > 1) rooms-- },
                                        onPlus = { if (rooms < 8) rooms++ },
                                    )
                                }
                            }

                            item(key = "group_mode", contentType = "group_mode") {
                                val soloLabel = tr("Solo", "តែឯង", "独自")
                                val sharedLabel = tr("Shared group", "ក្រុមចែករំលែក", "多人AA")
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = tr("Expense mode", "របៀបចំណាយ", "费用模式"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    SegmentedToggle(
                                        options = GroupMode.entries,
                                        selected = groupMode,
                                        labelOf = { if (it == GroupMode.SOLO) soloLabel else sharedLabel },
                                        onSelect = { groupMode = it },
                                        expandOptions = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    if (groupMode == GroupMode.SHARED) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(22.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, colors.border),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Text(
                                                    text = tr(
                                                        "Add friends to split bills with",
                                                        "បន្ថែមមិត្តភក្តិដើម្បីចែករំលែកចំណាយ",
                                                        "添加好友一起AA分账",
                                                    ),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    OutlinedTextField(
                                                        value = friendDraft,
                                                        onValueChange = { friendDraft = it },
                                                        placeholder = {
                                                            Text(
                                                                tr(
                                                                    "Friend name (Sokha, Dara...)",
                                                                    "ឈ្មោះមិត្តភក្តិ (សុខា, តារា...)",
                                                                    "好友姓名 (例如：Sokha, Dara...)",
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        },
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedContainerColor = MaterialTheme.colorScheme.background,
                                                            unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                            unfocusedBorderColor = colors.border,
                                                        ),
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            val clean = friendDraft.replace(",", "").trim()
                                                            if (clean.isNotEmpty() && !friends.contains(clean) && !clean.equals(state.defaultMeName, true)) {
                                                                val updated = friends + clean
                                                                friends = updated
                                                                if (people < updated.size + 1) people = updated.size + 1
                                                                friendDraft = ""
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Add,
                                                            contentDescription = tr("Add member", "បន្ថែមសមាជិក", "添加成员"),
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                        )
                                                    }
                                                }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    val youSuffix = tr("You", "អ្នក", "你")
                                                    MemberChip(name = "${state.defaultMeName} ($youSuffix)", removable = false, onRemove = {})
                                                    friends.forEach { friend ->
                                                        MemberChip(
                                                            name = friend,
                                                            removable = true,
                                                            onRemove = { friends = friends - friend },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 3: From when? (Visual Calendar Picker + Direct Date & Days Input!)
                        PlanStep.DATES -> {
                            item(key = "calendar_trigger", contentType = "calendar_trigger") {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showCalendarDialog = true },
                                    shape = RoundedCornerShape(22.dp),
                                    color = colors.localBg,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = TripDateFormatter.formatRange(startEpochDay, days) ?: tr("Pick dates", "ជ្រើសរើសថ្ងៃ", "选择日期"),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = tr(
                                                    "$days days  $nights nights  Tap to pick on calendar",
                                                    "$days ថ្ងៃ  $nights យប់  ចុចដើម្បីជ្រើសលើប្រតិទិន",
                                                    "${days}天 ${nights}晚  点击在日历中选择",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }

                            // Direct Date & Duration Input Card (same crisp input style as budget!)
                            item(key = "direct_date_inputs", contentType = "direct_date_inputs") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Text(
                                            text = tr(
                                                "Or type date & duration directly",
                                                "ឬវាយបញ្ចូលកាលបរិច្ឆេទ និងចំនួនថ្ងៃផ្ទាល់",
                                                "或直接输入出发日期与天数",
                                            ),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            OutlinedTextField(
                                                value = startDateInput,
                                                onValueChange = { raw ->
                                                    startDateInput = raw
                                                    val parsed = TripDateFormatter.parseInputDateOrNull(raw)
                                                    if (parsed != null) startEpochDay = parsed
                                                },
                                                label = {
                                                    Text(
                                                        tr("Start date", "ថ្ងៃចាប់ផ្តើម", "出发日期"),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                placeholder = { Text("YYYY-MM-DD") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                    unfocusedBorderColor = colors.border,
                                                ),
                                                modifier = Modifier.weight(1.25f),
                                            )
                                            OutlinedTextField(
                                                value = daysInput,
                                                onValueChange = { raw ->
                                                    if (raw.all { it.isDigit() } && raw.length <= 2) {
                                                        daysInput = raw
                                                        val parsedDays = raw.toIntOrNull()
                                                        if (parsedDays != null && parsedDays in 1..30) {
                                                            days = parsedDays
                                                        }
                                                    }
                                                },
                                                label = {
                                                    Text(
                                                        tr("Days", "ចំនួនថ្ងៃ", "天数"),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                    unfocusedBorderColor = colors.border,
                                                ),
                                                modifier = Modifier.weight(0.95f),
                                            )
                                        }

                                        Text(
                                            text = tr("Quick length", "រយៈពេលរហ័ស", "快速选择天数"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            listOf(2, 3, 4, 5, 7).forEach { presetDays ->
                                                SelectableChip(
                                                    label = tr("$presetDays days", "$presetDays ថ្ងៃ", "${presetDays}天"),
                                                    selected = days == presetDays,
                                                    onClick = {
                                                        days = presetDays
                                                        daysInput = presetDays.toString()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: Budget (Direct USD input FIRST, then Suggested tiers underneath)
                        PlanStep.BUDGET -> {
                            item(key = "custom_budget_card", contentType = "custom_budget") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column {
                                                Text(
                                                    text = tr("Your trip budget", "ថវិកាដំណើររបស់អ្នក", "你的行程预算"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = CurrencyFormatter.formatKhr(finalBudgetUsd),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            Text(
                                                text = "$${finalBudgetUsd.toInt()}",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        OutlinedTextField(
                                            value = customBudgetInput,
                                            onValueChange = { input ->
                                                if (input.all { it.isDigit() || it == '.' }) {
                                                    customBudgetInput = input
                                                }
                                            },
                                            label = { Text(tr("Enter your budget (USD)", "បញ្ចូលថវិកា (USD)", "输入预算 (USD)")) },
                                            placeholder = { Text("e.g. ${suggestedBudgetUsd.toInt()}") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = colors.border,
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        OutlinedTextField(
                                            value = customTitle,
                                            onValueChange = { customTitle = it },
                                            label = { Text(tr("Trip name", "ឈ្មោះដំណើរ", "行程名称")) },
                                            placeholder = { Text(defaultTitle) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = colors.border,
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            item(key = "tier_choices", contentType = "tier_choices") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = tr("Suggested budgets", "ថវិកាដែលណែនាំ", "推荐预算"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    ExpenseTier.entries.forEach { tier ->
                                        val est = budgetForTier(tier)
                                        val selected = (customBudgetInput.isBlank() && budgetTier == tier) ||
                                            customBudgetInput.toDoubleOrNull()?.toInt() == est.toInt()
                                        val tierTitle = when (tier) {
                                            ExpenseTier.BUDGET -> tr("Budget", "សន្សំសំចៃ", "经济型")
                                            ExpenseTier.NORMAL -> tr("Standard", "ធម្មតា", "舒适型")
                                            ExpenseTier.PREMIUM -> tr("Premium", "ប្រណីត", "高端型")
                                        }
                                        val desc = when (tier) {
                                            ExpenseTier.BUDGET -> tr(
                                                "Hostels, local street food, shared bus or basic scooter",
                                                "ផ្ទះសំណាក់ អាហារតាមផ្លូវ ឡានក្រុង ឬម៉ូតូធម្មតា",
                                                "青旅、街头美食、大巴或普通踏板摩托",
                                            )
                                            ExpenseTier.NORMAL -> tr(
                                                "AC boutique stay, Khmer restaurants, comfortable scooter or minivan",
                                                "សណ្ឋាគារស្អាត ភោជនីយដ្ឋានខ្មែរ ម៉ូតូល្អ ឬឡានវ៉ែន",
                                                "精品空调酒店、高棉餐厅、舒适摩托或商务车",
                                            )
                                            ExpenseTier.PREMIUM -> tr(
                                                "Resorts, rooftop dining, private car or adventure dirt bike",
                                                "រីសត ភោជនីយដ្ឋានប្រណីត ឡានឯកជន ឬម៉ូតូធំ",
                                                "度假村、精致餐饮、专车包车或越野摩托",
                                            )
                                        }
                                        BudgetChoiceCard(
                                            title = tierTitle,
                                            subtitle = desc,
                                            amountUsd = est,
                                            selected = selected,
                                            onClick = {
                                                budgetTier = tier
                                                customBudgetInput = est.toInt().toString()
                                            },
                                        )
                                    }
                                }
                            }

                            if (!state.error.isNullOrBlank()) {
                                item(key = "err", contentType = "error") {
                                    Text(
                                        text = state.error!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCalendarDialog) {
        val initialStartMillis = TripDateFormatter.epochDayToMillis(startEpochDay)
        val initialEndMillis = TripDateFormatter.epochDayToMillis(startEpochDay + (days - 1))
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialStartMillis,
            initialSelectedEndDateMillis = initialEndMillis,
        )
        DatePickerDialog(
            onDismissRequest = { showCalendarDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val sMillis = rangeState.selectedStartDateMillis
                        val eMillis = rangeState.selectedEndDateMillis ?: sMillis
                        if (sMillis != null && eMillis != null) {
                            val sDay = TripDateFormatter.millisToEpochDay(sMillis)
                            val eDay = TripDateFormatter.millisToEpochDay(eMillis)
                            startEpochDay = sDay
                            days = (eDay - sDay + 1).toInt().coerceIn(1, 30)
                            startDateInput = TripDateFormatter.formatInputDate(sDay)
                            daysInput = days.toString()
                        }
                        showCalendarDialog = false
                    },
                ) {
                    Text(tr("Apply", "អនុវត្ត", "应用"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalendarDialog = false }) {
                    Text(tr("Cancel", "បោះបង់", "取消"))
                }
            },
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        text = tr("Select trip dates", "ជ្រើសថ្ងៃដំណើរ", "选择行程日期"),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                    )
                },
            )
        }
    }
}

@Composable
private fun ProvinceSelectCard(
    province: Province,
    placeCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Box(
        modifier = modifier
            .height(136.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(
                if (selected) {
                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = provinceCoverImage(province.id),
            contentDescription = province.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.14f),
                        0.45f to colors.heroScrim.copy(alpha = 0.28f),
                        1f to colors.heroScrim.copy(alpha = 0.88f),
                    ),
                ),
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = tr("Selected", "បានជ្រើស", "已选择"),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = localizedProvince(province.name),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                color = colors.onPhoto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val spotsWord = tr("$placeCount spots", "$placeCount កន្លែង", "$placeCount 个景点")
            val sub = buildList {
                if (placeCount > 0) add(spotsWord)
            }.joinToString("  ")
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPhoto.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GuestRowCard(
    title: String,
    subtitle: String,
    value: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.mutedSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = tr("Decrease $title", "បន្ថយ $title", "减少$title"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = tr("Increase $title", "បង្កើន $title", "增加$title"),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetChoiceCard(
    title: String,
    subtitle: String,
    amountUsd: Double,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (selected) colors.localBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else colors.border,
        ),
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${amountUsd.toInt()}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = CurrencyFormatter.formatKhr(amountUsd),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AreaQuickInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MemberChip(
    name: String,
    removable: Boolean,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = TravelAppTheme.colors.mutedSurface,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = if (removable) 0.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (removable) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Remove $name", "ដក $name ចេញ", "移除$name"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
