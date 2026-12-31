package com.example.travelapp.feature.expense

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.core.util.AppStorageHelper
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.TripExpenseCategory
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.feature.budget.BudgetEstimatorContent
import com.example.travelapp.feature.tripdetail.TripExpenseSheet
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseHubScreen(
    onBack: () -> Unit,
    onPlanTripWithBudget: (Double) -> Unit,
    onOpenTrip: (Long) -> Unit,
    openAddExpense: Boolean = false,
    quickAddExpenseNonce: Int = 0,
    onQuickAddExpenseHandled: () -> Unit = {},
    viewModel: ExpenseHubViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    var hasHandledQuickAdd by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openAddExpense, quickAddExpenseNonce) {
        if (quickAddExpenseNonce > 0) {
            hasHandledQuickAdd = true
            onQuickAddExpenseHandled()
            viewModel.onRequestQuickAddExpense()
        } else if (openAddExpense && !hasHandledQuickAdd) {
            hasHandledQuickAdd = true
            viewModel.onRequestQuickAddExpense()
        }
    }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tr("Expense", "ចំណាយ", "记账"),
                onBack = onBack,
                actions = {
                    if (state.selectedTab == ExpenseHubTab.TRACKER && state.selectedTrip != null) {
                        IconButton(
                            onClick = {
                                val summaryText = viewModel.buildShareSummaryText() ?: return@IconButton
                                AppStorageHelper.shareText(context, "Share expenses", summaryText)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share summary",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.selectedTab == ExpenseHubTab.TRACKER) {
                ExtendedFloatingActionButton(
                    onClick = viewModel::onOpenAddExpense,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(tr("Add expense", "បន្ថែមចំណាយ", "记一笔")) },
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
            val tabTracker = tr("Tracker", "កត់ត្រា", "记账")
            val tabHistory = tr("History", "ប្រវត្តិ", "记录")
            val tabEstimator = tr("Estimator", "ប៉ាន់ស្មាន", "估算")
            SegmentedToggle(
                options = ExpenseHubTab.entries,
                selected = state.selectedTab,
                labelOf = {
                    when (it) {
                        ExpenseHubTab.TRACKER -> tabTracker
                        ExpenseHubTab.HISTORY -> tabHistory
                        ExpenseHubTab.ESTIMATOR -> tabEstimator
                    }
                },
                onSelect = viewModel::onSelectTab,
                expandOptions = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )

            when (state.selectedTab) {
                ExpenseHubTab.TRACKER -> {
                    val activeTrip = state.selectedTrip
                    val summary = state.splitSummary

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = innerPadding.calculateBottomPadding() + 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (activeTrip == null || summary == null) {
                            item(key = "empty_wallet", contentType = "empty") {
                                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.AccountBalanceWallet,
                                        title = tr("Start tracking expenses", "ចាប់ផ្តើមកត់ត្រាចំណាយ", "开始记录旅行开支"),
                                        body = tr(
                                            "Log USD or Riel spending, split fairly with friends, and watch your budget live.",
                                            "កត់ត្រាចំណាយជា USD ឬរៀល ចែករំលែកជាមួយមិត្តភក្តិ និងតាមដានថវិកាផ្ទាល់។",
                                            "记录美元或瑞尔花销，与好友轻松AA分账，实时掌握预算进度。",
                                        ),
                                        actionLabel = tr("Start tracking now", "ចាប់ផ្តើមឥឡូវនេះ", "立即开始记账"),
                                        onAction = viewModel::onCreateQuickWallet,
                                    )
                                }
                            }
                        } else {
                            // Tracker-App Style Ocean & Coral Hero Summary Card
                            item(key = "summary_hero", contentType = "summary_hero") {
                                val cashTotal = remember(state.expenses) {
                                    state.expenses
                                        .filter { it.paymentMethod == PaymentMethod.CASH }
                                        .sumOf { it.amountUsd }
                                }
                                val bankTotal = remember(state.expenses) {
                                    state.expenses
                                        .filter { it.paymentMethod == PaymentMethod.BANK }
                                        .sumOf { it.amountUsd }
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    shape = RoundedCornerShape(26.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                                    ),
                                                ),
                                            )
                                            .padding(20.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = activeTrip.title.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Surface(
                                                    onClick = { showBudgetDialog = true },
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Edit,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                        Text(
                                                            text = tr(
                                                                "Budget $${activeTrip.budgetUsd.toInt()}",
                                                                "ថវិកា $${activeTrip.budgetUsd.toInt()}",
                                                                "预算 $${activeTrip.budgetUsd.toInt()}",
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                        )
                                                    }
                                                }
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "$${String.format(Locale.US, "%.2f", summary.totalSpentUsd)}",
                                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                                Text(
                                                    text = CurrencyFormatter.formatKhr(summary.totalSpentUsd),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                                                )
                                            }

                                            // Budget Progress Bar
                                            if (activeTrip.budgetUsd > 0.0) {
                                                val progress = (summary.totalSpentUsd / activeTrip.budgetUsd)
                                                    .toFloat()
                                                    .coerceIn(0f, 1f)
                                                val barColor = when {
                                                    summary.isOverBudget -> MaterialTheme.colorScheme.errorContainer
                                                    progress >= 0.8f -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                    else -> MaterialTheme.colorScheme.onPrimary
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(10.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(progress)
                                                                .fillMaxHeight()
                                                                .clip(RoundedCornerShape(50))
                                                                .background(barColor),
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                    ) {
                                                        val statusText = if (summary.isOverBudget) {
                                                            val over = String.format(Locale.US, "%.0f", -summary.remainingUsd)
                                                            tr("Over by $$over", "លើស $$over", "超支 $$over")
                                                        } else {
                                                            val rem = String.format(Locale.US, "%.0f", summary.remainingUsd)
                                                            tr("$$rem remaining", "នៅសល់ $$rem", "剩余 $$rem")
                                                        }
                                                        Text(
                                                            text = statusText,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                        )
                                                        Text(
                                                            text = tr(
                                                                "${(progress * 100).toInt()}% used",
                                                                "ប្រើ ${(progress * 100).toInt()}%",
                                                                "已用 ${(progress * 100).toInt()}%",
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
                                                        )
                                                    }
                                                }
                                            }

                                            // Cash vs Bank Split Pills
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                PaymentSummaryPill(
                                                    icon = Icons.Rounded.Payments,
                                                    label = PaymentMethod.CASH.localizedLabel(),
                                                    amountUsd = cashTotal,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                PaymentSummaryPill(
                                                    icon = Icons.Rounded.AccountBalance,
                                                    label = PaymentMethod.BANK.localizedLabel(),
                                                    amountUsd = bankTotal,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Trip Switcher Strip (Filter below display info card)
                            if (state.trips.isNotEmpty()) {
                                item(key = "trip_pills", contentType = "trip_pills") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(
                                            items = state.trips,
                                            key = { "exp_trip_${it.id}" },
                                            contentType = { "trip_pill" },
                                        ) { trip ->
                                            SelectableChip(
                                                label = trip.title,
                                                selected = trip.id == activeTrip.id,
                                                onClick = { viewModel.onSelectTrip(trip.id) },
                                            )
                                        }
                                    }
                                }
                            }

                            // In-app Quick-Add Expense Shortcuts strip
                            item(key = "expense_shortcuts", contentType = "expense_shortcuts") {
                                ExpenseShortcutsSection(
                                    onSelectShortcut = { shortcut ->
                                        viewModel.onOpenAddExpenseWithShortcut(
                                            label = shortcut.label,
                                            category = shortcut.category,
                                        )
                                    },
                                    onAddClick = viewModel::onOpenAddExpense,
                                )
                            }

                            // Category Breakdown Bars (Tracker-App analytics)
                            if (summary.categoryTotalsUsd.isNotEmpty()) {
                                item(key = "categories", contentType = "categories") {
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
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = tr("Spending by category", "ចំណាយតាមប្រភេទ", "分类支出"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            val safeTotal = summary.totalSpentUsd.coerceAtLeast(0.01)
                                            val sortedCategories = remember(summary.categoryTotalsUsd) {
                                                summary.categoryTotalsUsd.entries.sortedByDescending { it.value }
                                            }
                                            sortedCategories
                                                .forEach { (cat, total) ->
                                                    val frac = (total / safeTotal).toFloat().coerceIn(0.04f, 1f)
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                        ) {
                                                            Text(
                                                                text = cat.localizedLabel(),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            )
                                                            Text(
                                                                text = "$${String.format(Locale.US, "%.2f", total)}  (${(frac * 100).toInt()}%)",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.primary,
                                                            )
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(7.dp)
                                                                .clip(RoundedCornerShape(50))
                                                                .background(colors.mutedSurface),
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth(frac)
                                                                    .fillMaxHeight()
                                                                    .clip(RoundedCornerShape(50))
                                                                    .background(MaterialTheme.colorScheme.primary),
                                                            )
                                                        }
                                                    }
                                                }
                                        }
                                    }
                                }
                            }

                            // Solo / Shared Group Split Card
                            item(key = "group_split", contentType = "group_split") {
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
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (activeTrip.isSharedGroup) {
                                                        tr("Group split", "ចែករំលែកក្រុម", "多人AA分账")
                                                    } else {
                                                        tr("Solo or shared?", "តែឯង ឬចែករំលែក?", "独自还是AA分账？")
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (activeTrip.isSharedGroup) {
                                                        val per = String.format(Locale.US, "%.2f", summary.perPersonShareUsd)
                                                        tr("$$per per person", "$$per ក្នុងម្នាក់", "人均 $$per")
                                                    } else {
                                                        tr(
                                                            "Add friends to split costs automatically",
                                                            "បន្ថែមមិត្តភក្តិដើម្បីគណនាចំណាយដោយស្វ័យប្រវត្តិ",
                                                            "添加好友自动计算AA分账",
                                                        )
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Surface(
                                                onClick = { showAddMemberDialog = true },
                                                shape = RoundedCornerShape(50),
                                                color = colors.localBg,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PersonAdd,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Text(
                                                        text = tr("Add friend", "បន្ថែមមិត្ត", "添加好友"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                        }

                                        if (activeTrip.isSharedGroup) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                activeTrip.members.forEach { member ->
                                                    val settled = member in activeTrip.settledMembers
                                                    val paid = summary.memberBalances
                                                        .firstOrNull { it.name == member }?.paidUsd ?: 0.0
                                                    Surface(
                                                        onClick = { viewModel.onToggleMemberSettled(member) },
                                                        shape = RoundedCornerShape(50),
                                                        color = if (settled) colors.freeBg else colors.mutedSurface,
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            if (settled) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.CheckCircle,
                                                                    contentDescription = null,
                                                                    tint = colors.freeText,
                                                                    modifier = Modifier.size(15.dp),
                                                                )
                                                            }
                                                            Text(
                                                                text = "$member  $${String.format(Locale.US, "%.0f", paid)}",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (settled) colors.freeText else MaterialTheme.colorScheme.onSurface,
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            if (summary.settlements.isNotEmpty()) {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    summary.settlements.forEach { transfer ->
                                                        Surface(
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = colors.coralBg,
                                                            modifier = Modifier.fillMaxWidth(),
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    Text(
                                                                        text = transfer.fromMember,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                    )
                                                                    Icon(
                                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                                        contentDescription = null,
                                                                        tint = colors.visitorText,
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                    Text(
                                                                        text = transfer.toMember,
                                                                        style = MaterialTheme.typography.labelLarge,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                    )
                                                                }
                                                                Text(
                                                                    text = "$${String.format(Locale.US, "%.2f", transfer.amountUsd)}",
                                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = colors.visitorText,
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

                            // Expense History Header
                            item(key = "history_header", contentType = "header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = tr(
                                            "Transactions (${state.expenses.size})",
                                            "ប្រតិបត្តិការ (${state.expenses.size})",
                                            "账单明细 (${state.expenses.size})",
                                        ),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    TextButton(onClick = { onOpenTrip(activeTrip.id) }) {
                                        Text(tr("Open trip", "បើកដំណើរ", "打开行程"), color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            if (state.expenses.isEmpty()) {
                                item(key = "no_expenses", contentType = "empty") {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp),
                                        shape = RoundedCornerShape(20.dp),
                                        color = colors.mutedSurface,
                                    ) {
                                        Text(
                                            text = tr(
                                                "No expenses yet. Tap Add expense.",
                                                "មិនទាន់មានចំណាយទេ។ ចុច បន្ថែមចំណាយ។",
                                                "暂无账单，点击下方“记一笔”。",
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(18.dp),
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = state.expenses,
                                    key = { "tx_${it.id}" },
                                    contentType = { "tx_row" },
                                ) { expense ->
                                    ExpenseTransactionCard(
                                        expense = expense,
                                        onEdit = { viewModel.onOpenEditExpense(expense) },
                                        onDelete = { viewModel.onDeleteExpense(expense.id) },
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                ExpenseHubTab.HISTORY -> {
                    ExpenseHistoryTabContent(
                        history = state.allHistory,
                        bottomPadding = innerPadding.calculateBottomPadding() + 32.dp,
                        onEditExpense = { entry ->
                            viewModel.onSelectTrip(entry.tripId)
                            viewModel.onOpenEditExpense(entry.expense)
                        },
                        onDeleteExpense = { entry -> viewModel.onDeleteExpense(entry.expense.id) },
                        onOpenTrip = onOpenTrip,
                    )
                }

                ExpenseHubTab.ESTIMATOR -> {
                    BudgetEstimatorContent(
                        bottomPadding = innerPadding.calculateBottomPadding() + 32.dp,
                        onPlanTripWithBudget = onPlanTripWithBudget,
                    )
                }
            }
        }
    }

    if (state.showExpenseSheet && state.selectedTrip != null) {
        TripExpenseSheet(
            editing = state.editingExpense,
            members = state.selectedTrip!!.members,
            defaultDateEpochDay = TripDateFormatter.todayEpochDay(),
            errorMessage = state.expenseError,
            initialTitle = state.quickAddTitle,
            initialCategory = state.quickAddCategory,
            onSave = viewModel::onSaveExpense,
            onDismiss = viewModel::onDismissExpenseSheet,
        )
    }

    if (showBudgetDialog && state.selectedTrip != null) {
        val trip: Trip = state.selectedTrip!!
        var draft by remember(trip.budgetUsd) {
            mutableStateOf(if (trip.budgetUsd > 0.0) trip.budgetUsd.toInt().toString() else "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("Trip budget (USD)", "ថវិកាដំណើរ (USD)", "行程预算 (USD)")) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) draft = s },
                    label = { Text(tr("Target budget ($)", "ថវិកាគោលដៅ ($)", "目标预算 ($)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onUpdateBudget(draft.toDoubleOrNull() ?: 0.0)
                        showBudgetDialog = false
                    },
                ) { Text(tr("Save", "រក្សាទុក", "保存")) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text(tr("Cancel", "បោះបង់", "取消")) }
            },
        )
    }

    if (showAddMemberDialog) {
        var nameDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(tr("Add friend to split", "បន្ថែមមិត្តភក្តិដើម្បីចែករំលែក", "添加分账好友")) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text(tr("Friend name", "ឈ្មោះមិត្តភក្តិ", "好友姓名")) },
                    placeholder = { Text(tr("Sokha, Dara, Alex...", "សុខា, តារា, Alex...", "例如：Sokha, Dara...")) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onAddMember(nameDraft)
                        showAddMemberDialog = false
                    },
                ) { Text(tr("Add", "បន្ថែម", "添加")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemberDialog = false }) { Text(tr("Cancel", "បោះបង់", "取消")) }
            },
        )
    }
}

@Composable
private fun ExpenseShortcutsSection(
    onSelectShortcut: (ExpenseShortcut) -> Unit,
    onAddClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = tr("Shortcuts", "ផ្លូវកាត់", "快捷记账"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Surface(
                onClick = onAddClick,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = tr("Add", "បន្ថែម", "添加"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = DEFAULT_EXPENSE_SHORTCUTS,
                key = { "shortcut_${it.label}" },
                contentType = { "shortcut_tile" },
            ) { shortcut ->
                Surface(
                    onClick = { onSelectShortcut(shortcut) },
                    modifier = Modifier.width(88.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val shortcutTint = shortcut.resolveTint()
                        Icon(
                            imageVector = shortcut.icon,
                            contentDescription = null,
                            tint = shortcutTint,
                            modifier = Modifier.size(22.dp),
                        )
                        val shortcutLabel = when (shortcut.label) {
                            "Food" -> tr("Food", "ម្ហូប", "餐饮")
                            "Drink" -> tr("Drink", "ភេសជ្ជៈ", "饮品")
                            "Transport" -> tr("Transport", "ដឹកជញ្ជូន", "交通")
                            "Bike" -> tr("Bike", "ម៉ូតូ", "摩托")
                            "Hotel" -> tr("Hotel", "សណ្ឋាគារ", "住宿")
                            "Tickets" -> tr("Tickets", "សំបុត្រ", "门票")
                            "Shop" -> tr("Shop", "ទិញទំនិញ", "购物")
                            else -> shortcut.label
                        }
                        Text(
                            text = shortcutLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private enum class ShortcutTone {
    FOOD,
    DRINK,
    TRANSPORT,
    BIKE,
    HOTEL,
    TICKETS,
    SHOP,
}

private data class ExpenseShortcut(
    val label: String,
    val category: TripExpenseCategory,
    val icon: ImageVector,
    val tone: ShortcutTone,
)

@Composable
private fun ExpenseShortcut.resolveTint(): Color {
    val colors = TravelAppTheme.colors
    return when (tone) {
        ShortcutTone.FOOD -> colors.pinFood
        ShortcutTone.DRINK -> colors.coral
        ShortcutTone.TRANSPORT -> colors.pinBeach
        ShortcutTone.BIKE -> MaterialTheme.colorScheme.primary
        ShortcutTone.HOTEL -> colors.pinCulture
        ShortcutTone.TICKETS -> colors.pinTemple
        ShortcutTone.SHOP -> colors.pinHiddenGem
    }
}

private val DEFAULT_EXPENSE_SHORTCUTS = listOf(
    ExpenseShortcut("Food", TripExpenseCategory.FOOD, Icons.Rounded.Restaurant, ShortcutTone.FOOD),
    ExpenseShortcut("Drink", TripExpenseCategory.FOOD, Icons.Rounded.LocalCafe, ShortcutTone.DRINK),
    ExpenseShortcut("Transport", TripExpenseCategory.TRANSPORT, Icons.Rounded.DirectionsCar, ShortcutTone.TRANSPORT),
    ExpenseShortcut("Bike", TripExpenseCategory.MOTORBIKE, Icons.Rounded.TwoWheeler, ShortcutTone.BIKE),
    ExpenseShortcut("Hotel", TripExpenseCategory.HOTEL, Icons.Rounded.Hotel, ShortcutTone.HOTEL),
    ExpenseShortcut("Tickets", TripExpenseCategory.TICKETS, Icons.Rounded.ConfirmationNumber, ShortcutTone.TICKETS),
    ExpenseShortcut("Shop", TripExpenseCategory.SHOPPING, Icons.Rounded.ShoppingCart, ShortcutTone.SHOP),
)

@Composable
private fun PaymentSummaryPill(
    icon: ImageVector,
    label: String,
    amountUsd: Double,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                )
                Text(
                    text = "$${String.format(Locale.US, "%.2f", amountUsd)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun ExpenseHistoryTabContent(
    history: List<ExpenseHistoryEntry>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onEditExpense: (ExpenseHistoryEntry) -> Unit,
    onDeleteExpense: (ExpenseHistoryEntry) -> Unit,
    onOpenTrip: (Long) -> Unit,
) {
    val colors = TravelAppTheme.colors
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<TripExpenseCategory?>(null) }
    var selectedPayment by rememberSaveable { mutableStateOf<PaymentMethod?>(null) }

    val filtered = remember(history, searchQuery, selectedCategory, selectedPayment) {
        val q = searchQuery.trim().lowercase()
        history.filter { entry ->
            val catOk = selectedCategory == null || entry.expense.category == selectedCategory
            val payOk = selectedPayment == null || entry.expense.paymentMethod == selectedPayment
            val qOk = q.isEmpty() ||
                entry.expense.title.lowercase().contains(q) ||
                entry.tripTitle.lowercase().contains(q) ||
                (entry.expense.note?.lowercase()?.contains(q) == true) ||
                (entry.expense.paidBy?.lowercase()?.contains(q) == true)
            catOk && payOk && qOk
        }
    }

    val totalUsd = remember(filtered) { filtered.sumOf { it.expense.amountUsd } }
    val grouped = remember(filtered) {
        filtered.groupBy { it.expense.expenseDateEpochDay }
            .entries
            .sortedByDescending { it.key }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "hist_summary", contentType = "hist_summary") {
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
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = tr("EXPENSE HISTORY", "ប្រវត្តិចំណាយ", "支出记录"),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f),
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%.2f", totalUsd)}",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = tr(
                                "${CurrencyFormatter.formatKhr(totalUsd)}   ${filtered.size} items",
                                "${CurrencyFormatter.formatKhr(totalUsd)}   ${filtered.size} មុខ",
                                "${CurrencyFormatter.formatKhr(totalUsd)}   共 ${filtered.size} 笔",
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

        item(key = "hist_filters", contentType = "hist_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = tr("Search expenses", "ស្វែងរកចំណាយ", "搜索账单"),
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "cat_all", contentType = "filter_chip") {
                        SelectableChip(
                            label = tr("All", "ទាំងអស់", "全部"),
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                        )
                    }
                    items(
                        items = TripExpenseCategory.entries,
                        key = { "hist_cat_${it.name}" },
                        contentType = { "filter_chip" },
                    ) { cat ->
                        SelectableChip(
                            label = cat.localizedLabel(),
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "pay_all", contentType = "payment_chip") {
                        SelectableChip(
                            label = tr("All payments", "ការទូទាត់ទាំងអស់", "全部方式"),
                            selected = selectedPayment == null,
                            onClick = { selectedPayment = null },
                        )
                    }
                    items(
                        items = PaymentMethod.entries,
                        key = { "hist_pay_${it.name}" },
                        contentType = { "payment_chip" },
                    ) { method ->
                        SelectableChip(
                            label = method.localizedLabel(),
                            selected = selectedPayment == method,
                            onClick = { selectedPayment = if (selectedPayment == method) null else method },
                        )
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            item(key = "hist_empty", contentType = "hist_empty") {
                Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    EmptyStateView(
                        icon = Icons.Rounded.History,
                        title = tr("No expense history yet", "មិនទាន់មានប្រវត្តិចំណាយទេ", "暂无支出记录"),
                        body = if (history.isEmpty()) {
                            tr(
                                "Log an expense in Tracker and it will appear here by date.",
                                "កត់ត្រាចំណាយក្នុងផ្នែកកត់ត្រា ហើយវានឹងបង្ហាញតាមកាលបរិច្ឆេទនៅទីនេះ។",
                                "在记账页记录开支后，将按日期显示在此处。",
                            )
                        } else {
                            tr(
                                "No expenses match your search or filters.",
                                "មិនមានចំណាយត្រូវនឹងការស្វែងរក ឬតម្រងរបស់អ្នកទេ។",
                                "没有符合当前搜索或筛选条件的账单。",
                            )
                        },
                    )
                }
            }
        } else {
            grouped.forEach { (epochDay, entries) ->
                val dayTotal = entries.sumOf { it.expense.amountUsd }
                val today = TripDateFormatter.todayEpochDay()
                item(key = "day_hdr_$epochDay", contentType = "day_header") {
                    val dateHeading = when (epochDay) {
                        today -> tr("Today", "ថ្ងៃនេះ", "今天")
                        today - 1L -> tr("Yesterday", "ម្សិលមិញ", "昨天")
                        else -> TripDateFormatter.formatFull(epochDay)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = dateHeading,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "$${String.format(Locale.US, "%.2f", dayTotal)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                items(
                    items = entries,
                    key = { "hist_item_${it.expense.id}" },
                    contentType = { "hist_item" },
                ) { entry ->
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        ExpenseTransactionCard(
                            expense = entry.expense,
                            onEdit = { onEditExpense(entry) },
                            onDelete = { onDeleteExpense(entry) },
                        )
                        Surface(
                            onClick = { onOpenTrip(entry.tripId) },
                            shape = RoundedCornerShape(50),
                            color = colors.localBg,
                        ) {
                            Text(
                                text = entry.tripTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseTransactionCard(
    expense: TripExpense,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.localBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val catLabel = expense.category.localizedLabel()
                val payLabel = expense.paymentMethod.localizedLabel()
                val meta = buildList {
                    add(catLabel)
                    add(payLabel)
                    expense.paidBy?.takeIf { it.isNotBlank() }?.let { add(it) }
                    add(TripDateFormatter.formatShort(expense.expenseDateEpochDay))
                }.joinToString("  ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${String.format(Locale.US, "%.2f", expense.amountUsd)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (expense.currency == ExpenseCurrency.KHR) {
                    Text(
                        text = "${expense.originalAmount.toLong()}៛",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = tr("Delete expense", "លុបចំណាយ", "删除账单"),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
