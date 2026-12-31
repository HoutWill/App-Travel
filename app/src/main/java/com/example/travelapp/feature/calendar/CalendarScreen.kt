package com.example.travelapp.feature.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.Trip

private data class CambodiaFestival(
    val monthZeroBased: Int, // 0 = Jan .. 11 = Dec
    val startDay: Int,
    val endDay: Int,
    val title: String,
    val titleKm: String,
    val titleZh: String,
    val note: String,
    val noteKm: String,
    val noteZh: String,
)

private val CAMBODIA_FESTIVALS = listOf(
    CambodiaFestival(
        monthZeroBased = 0,
        startDay = 1,
        endDay = 1,
        title = "New Year's Day",
        titleKm = "ទិវាចូលឆ្នាំសកល",
        titleZh = "元旦",
        note = "Great cool weather for highlands & islands.",
        noteKm = "អាកាសធាតុត្រជាក់ល្អសម្រាប់តំបន់ភ្នំ និងកោះ។",
        noteZh = "气候凉爽，非常适合前往高原和海岛。",
    ),
    CambodiaFestival(
        monthZeroBased = 3,
        startDay = 14,
        endDay = 16,
        title = "Khmer New Year (Choul Chnam Thmey)",
        titleKm = "ពិធីបុណ្យចូលឆ្នាំថ្មីប្រពៃណីជាតិ",
        titleZh = "柬埔寨新年",
        note = "Nationwide celebrations, water games & pagoda visits.",
        noteKm = "ពិធីអបអរទូទាំងប្រទេស ល្បែងប្រជាប្រិយ និងទៅវត្ត។",
        noteZh = "全国欢庆、泼水互动和寺庙祈福。",
    ),
    CambodiaFestival(
        monthZeroBased = 4,
        startDay = 14,
        endDay = 14,
        title = "King's Birthday",
        titleKm = "ព្រះរាជពិធីបុណ្យចម្រើនព្រះជន្មព្រះមហាក្សត្រ",
        titleZh = "国王华诞",
        note = "Public holiday; illuminated riverside in Phnom Penh.",
        noteKm = "ថ្ងៃឈប់សម្រាកសាធារណៈ មានភ្លើងពណ៌តាមមាត់ទន្លេភ្នំពេញ។",
        noteZh = "公共假日，金边河畔夜景璀璨。",
    ),
    CambodiaFestival(
        monthZeroBased = 9,
        startDay = 10,
        endDay = 12,
        title = "Pchum Ben Season",
        titleKm = "ពិធីបុណ្យភ្ជុំបិណ្ឌ",
        titleZh = "亡人节",
        note = "Ancestors' festival; peaceful pagodas & family travel.",
        noteKm = "ពិធីបុណ្យឧទ្ទិសកុសលជូនដូនតា និងការជួបជុំគ្រួសារ។",
        noteZh = "缅怀祖先的传统节日，寺庙宁静祥和。",
    ),
    CambodiaFestival(
        monthZeroBased = 10,
        startDay = 9,
        endDay = 9,
        title = "Independence Day",
        titleKm = "ទិវាបុណ្យឯករាជ្យជាតិ",
        titleZh = "独立日",
        note = "Ceremonies at Independence Monument, Phnom Penh.",
        noteKm = "ពិធីរំលឹកខួបនៅវិមានឯករាជ្យ រាជធានីភ្នំពេញ។",
        noteZh = "金边独立纪念碑举行庆祝仪式。",
    ),
    CambodiaFestival(
        monthZeroBased = 10,
        startDay = 23,
        endDay = 25,
        title = "Water Festival (Bon Om Touk)",
        titleKm = "ព្រះរាជពិធីបុណ្យអុំទូក",
        titleZh = "送水节",
        note = "Boat races on Tonle Sap river & evening fireworks.",
        noteKm = "ការប្រណាំងទូកងលើទន្លេសាប និងបាញ់កាំជ្រួចពេលល្ងាច។",
        noteZh = "洞里萨河龙舟赛与夜间烟花表演。",
    ),
)

@Composable
private fun seasonForMonth(monthZeroBased: Int): Pair<String, String> = when (monthZeroBased) {
    10, 11, 0, 1 -> tr("Cool & Dry Season", "រដូវប្រាំងត្រជាក់", "凉爽旱季") to tr(
        "Best all-round weather for Khnang Phsa, Angkor & islands",
        "អាកាសធាតុល្អបំផុតសម្រាប់ខ្នងផ្សារ អង្គរ និងកោះ",
        "游览克农萨山、吴哥和海岛的最佳天气",
    )
    2, 3, 4 -> tr("Warm & Sunny Season", "រដូវក្តៅមានពន្លឺថ្ងៃ", "晴热季节") to tr(
        "Clear coastal water; hike early morning or visit beaches",
        "ទឹកសមុទ្រថ្លា ល្អសម្រាប់ឡើងភ្នំពេលព្រឹក ឬលេងឆ្នេរ",
        "海水清澈，适合清晨徒步或海滩度假",
    )
    else -> tr("Green & Lush Season", "រដូវវស្សាខៀវស្រងាត់", "翠绿雨季") to tr(
        "Misty mountain clouds, full waterfalls & fewer crowds",
        "ពពកលើភ្នំ ទឹកជ្រោះពេញទឹក និងមិនសូវមានមនុស្សច្រើន",
        "山间云雾缭绕、瀑布丰沛且游人更少",
    )
}

@Composable
fun CalendarScreen(
    onBack: () -> Unit,
    onOpenTrip: (Long) -> Unit,
    onPlanTripForDate: (Long) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = TravelAppTheme.colors

    val todayEpoch = remember { TripDateFormatter.todayEpochDay() }
    val (todayYear, todayMonth, _) = remember(todayEpoch) { TripDateFormatter.yearMonthDay(todayEpoch) }

    var displayYear by rememberSaveable { mutableIntStateOf(todayYear) }
    var displayMonth by rememberSaveable { mutableIntStateOf(todayMonth) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(todayEpoch) }

    val daysCount = remember(displayYear, displayMonth) {
        TripDateFormatter.daysInMonth(displayYear, displayMonth)
    }
    val startOffset = remember(displayYear, displayMonth) {
        TripDateFormatter.firstDayOfWeekOffset(displayYear, displayMonth)
    }
    val monthLabel = remember(displayYear, displayMonth) {
        TripDateFormatter.monthTitle(displayYear, displayMonth)
    }
    val (seasonTitle, seasonNote) = seasonForMonth(displayMonth)

    val tripsOnSelectedDay = remember(state.trips, selectedEpochDay) {
        state.trips.filter { trip ->
            val start = trip.startDateEpochDay ?: return@filter false
            selectedEpochDay in start until (start + trip.days)
        }
    }
    val (_, selMonth, selDay) = remember(selectedEpochDay) { TripDateFormatter.yearMonthDay(selectedEpochDay) }
    val festivalsOnSelectedDay = remember(selMonth, selDay) {
        CAMBODIA_FESTIVALS.filter { it.monthZeroBased == selMonth && selDay in it.startDay..it.endDay }
    }
    val monthFestivals = remember(displayMonth) {
        CAMBODIA_FESTIVALS.filter { it.monthZeroBased == displayMonth }
    }
    val tripDaysSet = remember(state.trips, displayYear, displayMonth, daysCount) {
        val monthStart = TripDateFormatter.epochDayOf(displayYear, displayMonth, 1)
        val monthEnd = monthStart + daysCount - 1
        buildSet {
            state.trips.forEach { trip ->
                val start = trip.startDateEpochDay ?: return@forEach
                val end = start + trip.days - 1
                val from = maxOf(start, monthStart)
                val to = minOf(end, monthEnd)
                for (day in from..to) {
                    add(day)
                }
            }
        }
    }
    val festivalDaysSet = remember(monthFestivals) {
        buildSet {
            monthFestivals.forEach { fest ->
                for (day in fest.startDay..fest.endDay) {
                    add(day)
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tr("Calendar", "ប្រតិទិន", "日历"),
                onBack = onBack,
                actions = {
                    TextButton(
                        onClick = {
                            displayYear = todayYear
                            displayMonth = todayMonth
                            selectedEpochDay = todayEpoch
                        },
                    ) {
                        Text(
                            text = tr("Today", "ថ្ងៃនេះ", "今天"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Cambodia Season Insight Banner
            item(key = "season", contentType = "season") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.localBg,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = seasonTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = seasonNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Interactive Month Calendar Card
            item(key = "calendar_card", contentType = "calendar_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Month Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    if (displayMonth == 0) {
                                        displayMonth = 11
                                        displayYear -= 1
                                    } else {
                                        displayMonth -= 1
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.mutedSurface),
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronLeft,
                                    contentDescription = tr("Previous month", "ខែមុន", "上个月"),
                                )
                            }
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            IconButton(
                                onClick = {
                                    if (displayMonth == 11) {
                                        displayMonth = 0
                                        displayYear += 1
                                    } else {
                                        displayMonth += 1
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(colors.mutedSurface),
                            ) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = tr("Next month", "ខែបន្ទាប់", "下个月"),
                                )
                            }
                        }

                        // Weekday headers
                        val weekDays = listOf(
                            tr("Sun", "អា", "日"),
                            tr("Mon", "ច", "一"),
                            tr("Tue", "អ", "二"),
                            tr("Wed", "ព", "三"),
                            tr("Thu", "ព្រ", "四"),
                            tr("Fri", "សុ", "五"),
                            tr("Sat", "ស", "六"),
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekDays.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Month Grid (up to 6 rows of 7 cells)
                        val totalCells = startOffset + daysCount
                        val rows = (totalCells + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (row in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    for (col in 0 until 7) {
                                        val cellIndex = row * 7 + col
                                        val dayNum = cellIndex - startOffset + 1
                                        if (dayNum !in 1..daysCount) {
                                            Box(modifier = Modifier.weight(1f).heightIn(min = 40.dp))
                                        } else {
                                            val epochDay = TripDateFormatter.epochDayOf(displayYear, displayMonth, dayNum)
                                            val isSelected = epochDay == selectedEpochDay
                                            val isToday = epochDay == todayEpoch
                                            val hasTrip = epochDay in tripDaysSet
                                            val hasFestival = dayNum in festivalDaysSet

                                            val bgColor = when {
                                                isSelected -> MaterialTheme.colorScheme.primary
                                                hasTrip -> colors.localBg
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                            val textColor = when {
                                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                                hasTrip -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 40.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(bgColor)
                                                    .then(
                                                        if (isToday && !isSelected) {
                                                            Modifier.border(
                                                                1.5.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                RoundedCornerShape(14.dp),
                                                            )
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .clickable { selectedEpochDay = epochDay }
                                                    .padding(vertical = 4.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                ) {
                                                    Text(
                                                        text = "$dayNum",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = if (isSelected || isToday || hasTrip) FontWeight.Bold else FontWeight.Medium,
                                                        ),
                                                        color = textColor,
                                                    )
                                                    if (hasTrip || hasFestival) {
                                                        Spacer(Modifier.height(2.dp))
                                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            if (hasTrip) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                            else MaterialTheme.colorScheme.primary,
                                                                        ),
                                                                )
                                                            }
                                                            if (hasFestival) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected) colors.photoGold else colors.coral,
                                                                        ),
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

                        // Legend
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LegendItem(
                                color = MaterialTheme.colorScheme.primary,
                                label = tr("Your trip", "ដំណើររបស់អ្នក", "你的行程"),
                            )
                            LegendItem(
                                color = colors.coral,
                                label = tr("Cambodia holiday", "ថ្ងៃបុណ្យជាតិកម្ពុជា", "柬埔寨节假日"),
                            )
                        }
                    }
                }
            }

            // Selected Day Details + Plan Trip CTA
            item(key = "selected_day", contentType = "selected_day") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = TripDateFormatter.formatFull(selectedEpochDay),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        festivalsOnSelectedDay.forEach { fest ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.coralBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = tr(fest.title, fest.titleKm, fest.titleZh),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.visitorText,
                                    )
                                    Text(
                                        text = tr(fest.note, fest.noteKm, fest.noteZh),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        if (tripsOnSelectedDay.isEmpty()) {
                            Text(
                                text = tr(
                                    "No trip scheduled on this day yet.",
                                    "មិនទាន់មានដំណើរកម្សាន្តក្នុងថ្ងៃនេះទេ។",
                                    "当天暂无已安排的行程。",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            tripsOnSelectedDay.forEach { trip ->
                                CalendarTripRow(trip = trip, onClick = { onOpenTrip(trip.id) })
                            }
                        }

                        val shortDate = TripDateFormatter.formatShort(selectedEpochDay)
                        AppButton(
                            text = tr(
                                "Plan trip from $shortDate",
                                "រៀបចំដំណើរចាប់ពី $shortDate",
                                "从 $shortDate 开始规划行程",
                            ),
                            icon = Icons.Rounded.Add,
                            onClick = { onPlanTripForDate(selectedEpochDay) },
                        )
                    }
                }
            }

            // Scheduled Trips Overview
            if (state.trips.isNotEmpty()) {
                item(key = "scheduled_header", contentType = "header") {
                    Text(
                        text = tr(
                            "Your scheduled trips (${state.trips.size})",
                            "ដំណើរដែលបានកំណត់ (${state.trips.size})",
                            "已安排的行程 (${state.trips.size})",
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                items(
                    items = state.trips,
                    key = { "cal_trip_${it.id}" },
                    contentType = { "cal_trip" },
                ) { trip ->
                    CalendarTripRow(trip = trip, onClick = { onOpenTrip(trip.id) })
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CalendarTripRow(
    trip: Trip,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.mutedSurface,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val daysLabel = tr("${trip.days} days", "${trip.days} ថ្ងៃ", "${trip.days} 天")
                val peopleLabel = tr(
                    "${trip.effectivePeopleCount} people",
                    "${trip.effectivePeopleCount} នាក់",
                    "${trip.effectivePeopleCount} 人",
                )
                val dateRange = TripDateFormatter.formatRange(trip.startDateEpochDay, trip.days) ?: daysLabel
                Text(
                    text = "$dateRange   $peopleLabel   $${trip.budgetUsd.toInt()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = tr("Open trip", "បើកដំណើរ", "打开行程"),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
