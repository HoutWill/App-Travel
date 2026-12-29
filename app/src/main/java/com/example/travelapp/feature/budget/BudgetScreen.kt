package com.example.travelapp.feature.budget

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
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
        topBar = { AppTopBar(title = "Expenses", onBack = onBack) },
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
                            text = "ESTIMATED TRIP TOTAL",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                        )
                        Text(
                            text = "$${grandTotal}",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = "${CurrencyFormatter.formatKhr(grandTotal.toDouble())}   $${perPerson} per person",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                        )

                        Spacer(Modifier.height(4.dp))
                        // Proportional stacked breakdown bar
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
                                    .background(colors.photoGold),
                            )
                            Box(
                                modifier = Modifier
                                    .weight((hotelTotal / safeTotal).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(colors.onPhoto.copy(alpha = 0.90f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight((transportTotal / safeTotal).coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .background(colors.onPhoto.copy(alpha = 0.50f)),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Food $$foodTotal",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.photoGold,
                            )
                            Text(
                                text = "Hotel $$hotelTotal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = "Transport $$transportTotal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f),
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
                        label = "Days",
                        value = days,
                        subtitle = "$nights nights",
                        onMinus = { if (days > 1) days-- },
                        onPlus = { if (days < 14) days++ },
                        modifier = Modifier.weight(1f),
                    )
                    StepperCard(
                        label = "People",
                        value = people,
                        subtitle = "$rooms room${if (rooms > 1) "s" else ""}",
                        onMinus = { if (people > 1) people-- },
                        onPlus = { if (people < 10) people++ },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Quick Preset Tier row
            item(key = "presets", contentType = "presets") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Travel style",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    SegmentedToggle(
                        options = ExpenseTier.entries,
                        selected = if (foodTier == hotelTier && hotelTier == transportTier) foodTier else ExpenseTier.NORMAL,
                        labelOf = { it.subtitle },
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
                    guide = CambodiaEssentialsData.transportGuide,
                    selectedTier = transportTier,
                    computedTotal = transportTotal,
                    accentColor = MaterialTheme.colorScheme.primary,
                    onSelectTier = { transportTier = it },
                )
            }

            item(key = "note", contentType = "note") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Tip: Rates are typical Cambodia averages in USD (at 4,100៛ = $1). Hotel rooms assume 2 people per room.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    AppButton(
                        text = "Plan a trip with $$grandTotal",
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
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CategoryTierCard(
    icon: ImageVector,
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
                            text = guide.category,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = guide.unitLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "$$computedTotal",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            SegmentedToggle(
                options = ExpenseTier.entries,
                selected = selectedTier,
                labelOf = { tier -> "${tier.label} $${guide.amountFor(tier)}" },
                onSelect = onSelectTier,
                expandOptions = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = activeNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
