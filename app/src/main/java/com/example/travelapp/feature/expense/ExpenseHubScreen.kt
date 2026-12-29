package com.example.travelapp.feature.expense

import android.content.Intent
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
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.EmptyStateView
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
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
                title = "Expense",
                onBack = onBack,
                actions = {
                    if (state.selectedTab == ExpenseHubTab.TRACKER && state.selectedTrip != null) {
                        IconButton(
                            onClick = {
                                val summaryText = viewModel.buildShareSummaryText() ?: return@IconButton
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summaryText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share expenses"))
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
                    text = { Text("Add expense") },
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
            SegmentedToggle(
                options = ExpenseHubTab.entries,
                selected = state.selectedTab,
                labelOf = { it.label },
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
                                        title = "Start tracking expenses",
                                        body = "Log USD or Riel spending, split fairly with friends, and watch your budget live.",
                                        actionLabel = "Start tracking now",
                                        onAction = viewModel::onCreateQuickWallet,
                                    )
                                }
                            }
                        } else {
                            // Tracker-App Style Ocean & Coral Hero Summary Card
                            item(key = "summary_hero", contentType = "summary_hero") {
                                val cashTotal = state.expenses
                                    .filter { it.paymentMethod == PaymentMethod.CASH }
                                    .sumOf { it.amountUsd }
                                val bankTotal = state.expenses
                                    .filter { it.paymentMethod == PaymentMethod.BANK }
                                    .sumOf { it.amountUsd }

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
                                                            text = "Budget $${activeTrip.budgetUsd.toInt()}",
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
                                                    progress >= 0.8f -> colors.photoGold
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
                                                            "Over by $${String.format(Locale.US, "%.0f", -summary.remainingUsd)}"
                                                        } else {
                                                            "$${String.format(Locale.US, "%.0f", summary.remainingUsd)} remaining"
                                                        }
                                                        Text(
                                                            text = statusText,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                        )
                                                        Text(
                                                            text = "${(progress * 100).toInt()}% used",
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
                                                    label = "Cash",
                                                    amountUsd = cashTotal,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                PaymentSummaryPill(
                                                    icon = Icons.Rounded.AccountBalance,
                                                    label = "Bank / QR",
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
                                                text = "Spending by category",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            val safeTotal = summary.totalSpentUsd.coerceAtLeast(0.01)
                                            summary.categoryTotalsUsd.entries
                                                .sortedByDescending { it.value }
                                                .forEach { (cat, total) ->
                                                    val frac = (total / safeTotal).toFloat().coerceIn(0.04f, 1f)
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                        ) {
                                                            Text(
                                                                text = cat.label,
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
                                                    text = if (activeTrip.isSharedGroup) "Group split" else "Solo or shared?",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (activeTrip.isSharedGroup) {
                                                        "$${String.format(Locale.US, "%.2f", summary.perPersonShareUsd)} per person"
                                                    } else {
                                                        "Add friends to split costs automatically"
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
                                                        text = "Add friend",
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
                                                                        tint = colors.coral,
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
                                                                    color = colors.coral,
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
                                        text = "Transactions (${state.expenses.size})",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    TextButton(onClick = { onOpenTrip(activeTrip.id) }) {
                                        Text("Open trip", color = MaterialTheme.colorScheme.primary)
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
                                            text = "No expenses logged yet. Tap Add expense below to record USD or Riel spending.",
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
            title = { Text("Trip budget (USD)") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) draft = s },
                    label = { Text("Target budget ($)") },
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
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showAddMemberDialog) {
        var nameDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add friend to split") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Friend name") },
                    placeholder = { Text("Sokha, Dara, Alex...") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.onAddMember(nameDraft)
                        showAddMemberDialog = false
                    },
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemberDialog = false }) { Text("Cancel") }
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
                    text = "Shortcuts",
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
                        text = "Add",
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
                        Icon(
                            imageVector = shortcut.icon,
                            contentDescription = shortcut.label,
                            tint = shortcut.tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = shortcut.label,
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

private data class ExpenseShortcut(
    val label: String,
    val category: TripExpenseCategory,
    val icon: ImageVector,
    val tint: Color,
)

private val DEFAULT_EXPENSE_SHORTCUTS = listOf(
    ExpenseShortcut("Food", TripExpenseCategory.FOOD, Icons.Rounded.Restaurant, Color(0xFF2563EB)),
    ExpenseShortcut("Drink", TripExpenseCategory.FOOD, Icons.Rounded.LocalCafe, Color(0xFFE11D48)),
    ExpenseShortcut("Transport", TripExpenseCategory.TRANSPORT, Icons.Rounded.DirectionsCar, Color(0xFFD97706)),
    ExpenseShortcut("Bike", TripExpenseCategory.MOTORBIKE, Icons.Rounded.TwoWheeler, Color(0xFF0E7490)),
    ExpenseShortcut("Hotel", TripExpenseCategory.HOTEL, Icons.Rounded.Hotel, Color(0xFF4F46E5)),
    ExpenseShortcut("Tickets", TripExpenseCategory.TICKETS, Icons.Rounded.ConfirmationNumber, Color(0xFF7C3AED)),
    ExpenseShortcut("Shop", TripExpenseCategory.SHOPPING, Icons.Rounded.ShoppingCart, Color(0xFFDB2777)),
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
                val meta = buildList {
                    add(expense.category.label)
                    add(expense.paymentMethod.label)
                    expense.paidBy?.takeIf { it.isNotBlank() }?.let { add("By $it") }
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
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete expense",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
