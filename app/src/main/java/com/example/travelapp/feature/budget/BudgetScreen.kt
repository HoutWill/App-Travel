package com.example.travelapp.feature.budget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.data.local.travel.CambodiaEssentialsData
import com.example.travelapp.data.local.travel.CategoryPriceGuide
import com.example.travelapp.data.local.travel.ExpenseTier

@Composable
fun BudgetScreen(
    onBack: () -> Unit,
    onPlanTripWithBudget: (Double) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = tr("Expenses", "ចំណាយ", "费用估算"), onBack = onBack) },
    ) { innerPadding ->
        BudgetEstimatorContent(
            topPadding = innerPadding.calculateTopPadding() + 8.dp,
            bottomPadding = innerPadding.calculateBottomPadding() + 32.dp,
            onPlanTripWithBudget = onPlanTripWithBudget,
        )
    }
}

@Composable
fun BudgetEstimatorContent(
    onPlanTripWithBudget: (Double) -> Unit,
    topPadding: androidx.compose.ui.unit.Dp = 8.dp,
    bottomPadding: androidx.compose.ui.unit.Dp = 32.dp,
) {
    val colors = TravelAppTheme.colors
    var days by rememberSaveable { mutableIntStateOf(3) }
    var people by rememberSaveable { mutableIntStateOf(2) }
    var foodTier by rememberSaveable { mutableStateOf(ExpenseTier.NORMAL) }
    var hotelTier by rememberSaveable { mutableStateOf(ExpenseTier.NORMAL) }
    var transportTier by rememberSaveable { mutableStateOf(ExpenseTier.NORMAL) }

    val nights = (days - 1).coerceAtLeast(1)
    val rooms = (people + 1) / 2

    val foodTotal = CambodiaEssentialsData.foodGuide.amountFor(foodTier) * days * people
    val hotelTotal = CambodiaEssentialsData.hotelGuide.amountFor(hotelTier) * nights * rooms
    val transportTotal = CambodiaEssentialsData.transportGuide.amountFor(transportTier) * days * people
    val grandTotal = foodTotal + hotelTotal + transportTotal
    val perPerson = grandTotal / people.coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = topPadding,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
            // Total Summary Hero Card
            item(key = "total", contentType = "total") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = tr("ESTIMATED TRIP TOTAL", "ចំណាយដំណើរសរុបប៉ាន់ស្មាន", "预计行程总费用"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                        )
                        Text(
                            text = "$${grandTotal}",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = tr(
                                "${CurrencyFormatter.formatKhr(grandTotal.toDouble())}   $${perPerson} per person",
                                "${CurrencyFormatter.formatKhr(grandTotal.toDouble())}   $${perPerson} ក្នុងម្នាក់",
                                "${CurrencyFormatter.formatKhr(grandTotal.toDouble())}   人均 $${perPerson}",
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                        )

                        Spacer(Modifier.height(4.dp))
                        // Proportional stacked breakdown bar (high-contrast onPrimary shades)
                        val safeTotal = grandTotal.coerceAtLeast(1).toFloat()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight((foodTotal / safeTotal).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.onPrimary),
                            )
                            Box(
                                modifier = Modifier
                                    .weight((hotelTotal / safeTotal).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight((transportTotal / safeTotal).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = tr("Food $$foodTotal", "ម្ហូប $$foodTotal", "餐饮 $$foodTotal"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tr("Hotel $$hotelTotal", "សណ្ឋាគារ $$hotelTotal", "住宿 $$hotelTotal"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tr("Transport $$transportTotal", "ដឹកជញ្ជូន $$transportTotal", "交通 $$transportTotal"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Days & People steppers
            item(key = "counters", contentType = "counters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StepperCard(
                        label = tr("Days", "ថ្ងៃ", "天数"),
                        value = days,
                        subtitle = tr("$nights nights", "$nights យប់", "${nights}晚"),
                        onMinus = { if (days > 1) days-- },
                        onPlus = { if (days < 14) days++ },
                        modifier = Modifier.weight(1f),
                    )
                    StepperCard(
                        label = tr("People", "មនុស្ស", "人数"),
                        value = people,
                        subtitle = if (rooms == 1) {
                            tr("1 room", "1 បន្ទប់", "1间房")
                        } else {
                            tr("$rooms rooms", "$rooms បន្ទប់", "${rooms}间房")
                        },
                        onMinus = { if (people > 1) people-- },
                        onPlus = { if (people < 10) people++ },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Quick Preset Tier row
            item(key = "presets", contentType = "presets") {
                val budgetPresetLabel = tr("Budget", "សន្សំ", "经济")
                val normalPresetLabel = tr("Normal", "ធម្មតា", "标准")
                val premiumPresetLabel = tr("Premium", "ប្រណីត", "高端")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr("Travel style", "រចនាប័ទ្មដំណើរ", "旅行风格"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    SegmentedToggle(
                        options = ExpenseTier.entries,
                        selected = if (foodTier == hotelTier && hotelTier == transportTier) foodTier else ExpenseTier.NORMAL,
                        labelOf = { tier ->
                            when (tier) {
                                ExpenseTier.BUDGET -> budgetPresetLabel
                                ExpenseTier.NORMAL -> normalPresetLabel
                                ExpenseTier.PREMIUM -> premiumPresetLabel
                            }
                        },
                        onSelect = { tier ->
                            foodTier = tier
                            hotelTier = tier
                            transportTier = tier
                        },
                        expandOptions = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Individual Category Tier Pickers (Low -> Normal -> High)
            item(key = "food", contentType = "tier_card") {
                CategoryTierCard(
                    icon = Icons.Rounded.Restaurant,
                    categoryTitle = tr("Food", "ម្ហូបអាហារ", "餐饮"),
                    guide = CambodiaEssentialsData.foodGuide,
                    selectedTier = foodTier,
                    computedTotal = foodTotal,
                    accentColor = colors.star,
                    onSelectTier = { foodTier = it },
                )
            }

            item(key = "hotel", contentType = "tier_card") {
                CategoryTierCard(
                    icon = Icons.Rounded.Hotel,
                    categoryTitle = tr("Hotel", "សណ្ឋាគារ", "住宿"),
                    guide = CambodiaEssentialsData.hotelGuide,
                    selectedTier = hotelTier,
                    computedTotal = hotelTotal,
                    accentColor = colors.visitorText,
                    onSelectTier = { hotelTier = it },
                )
            }

            item(key = "transport", contentType = "tier_card") {
                CategoryTierCard(
                    icon = Icons.AutoMirrored.Rounded.DirectionsBike,
                    categoryTitle = tr("Transport", "ការធ្វើដំណើរ", "交通"),
                    guide = CambodiaEssentialsData.transportGuide,
                    selectedTier = transportTier,
                    computedTotal = transportTotal,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onSelectTier = { transportTier = it },
                )
            }

            item(key = "note", contentType = "note") {
                val rateLabel = CurrencyFormatter.formatKhr(1.0)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = tr(
                            "Average USD rates ($rateLabel = $1), 2 people/room.",
                            "អត្រាជាមធ្យម ($rateLabel = $1), 2 នាក់/បន្ទប់។",
                            "参考美元汇率 ($rateLabel = $1)，按2人/间计算。",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    AppButton(
                        text = tr(
                            "Plan a trip with $$grandTotal",
                            "រៀបចំដំណើរដោយថវិកា $$grandTotal",
                            "使用 $$grandTotal 预算规划行程",
                        ),
                        onClick = { onPlanTripWithBudget(grandTotal.toDouble()) },
                    )
                }
            }
        }
}

@Composable
private fun StepperCard(
    label: String,
    value: Int,
    subtitle: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = TravelAppTheme.colors.mutedSurface,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = tr("Decrease $label", "បន្ថយ $label", "减少$label"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = tr("Increase $label", "បង្កើន $label", "增加$label"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
        }
    }
}

@Composable
private fun CategoryTierCard(
    icon: ImageVector,
    categoryTitle: String,
    guide: CategoryPriceGuide,
    selectedTier: ExpenseTier,
    computedTotal: Int,
    accentColor: Color,
    onSelectTier: (ExpenseTier) -> Unit,
) {
    val activeNote = when (selectedTier) {
        ExpenseTier.BUDGET -> guide.budgetNote
        ExpenseTier.NORMAL -> guide.normalNote
        ExpenseTier.PREMIUM -> guide.premiumNote
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = TravelAppTheme.colors.mutedSurface,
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text(
                            text = categoryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = guide.unitLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = "$$computedTotal",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // 2-line tier pills prevent truncation at 125% zoom & Khmer/Chinese
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpenseTier.entries.forEach { tier ->
                    val selected = tier == selectedTier
                    val tierName = when (tier) {
                        ExpenseTier.BUDGET -> tr("Budget", "សន្សំ", "经济")
                        ExpenseTier.NORMAL -> tr("Normal", "ធម្មតា", "标准")
                        ExpenseTier.PREMIUM -> tr("Premium", "ប្រណីត", "高端")
                    }
                    Surface(
                        selected = selected,
                        onClick = { onSelectTier(tier) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, TravelAppTheme.colors.border),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = tierName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$${guide.amountFor(tier)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Text(
                text = activeNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
