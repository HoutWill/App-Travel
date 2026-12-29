package com.example.travelapp.feature.tripdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.SegmentedToggle
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripExpenseCategory

private val QUICK_USD = listOf(2.0, 5.0, 10.0, 20.0, 35.0)
private val QUICK_KHR = listOf(4000.0, 10000.0, 20000.0, 40000.0, 80000.0)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TripExpenseSheet(
    editing: TripExpense?,
    members: List<String>,
    defaultDateEpochDay: Long,
    errorMessage: String?,
    onSave: (
        title: String,
        amount: Double,
        currency: ExpenseCurrency,
        category: TripExpenseCategory,
        paymentMethod: PaymentMethod,
        paidBy: String?,
        expenseDateEpochDay: Long,
        note: String,
    ) -> Unit,
    onDismiss: () -> Unit,
    initialTitle: String = "",
    initialCategory: TripExpenseCategory = TripExpenseCategory.FOOD,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = TravelAppTheme.colors

    var title by remember(editing, initialTitle) { mutableStateOf(editing?.title ?: initialTitle) }
    var currency by remember(editing) { mutableStateOf(editing?.currency ?: ExpenseCurrency.USD) }
    var amountText by remember(editing) {
        mutableStateOf(
            editing?.originalAmount?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            } ?: ""
        )
    }
    var category by remember(editing, initialCategory) {
        mutableStateOf(editing?.category ?: initialCategory)
    }
    var paymentMethod by remember(editing) { mutableStateOf(editing?.paymentMethod ?: PaymentMethod.CASH) }
    var paidBy by remember(editing, members) {
        mutableStateOf(editing?.paidBy ?: members.firstOrNull())
    }
    var note by remember(editing) { mutableStateOf(editing?.note ?: "") }

    val quickAmounts = if (currency == ExpenseCurrency.KHR) QUICK_KHR else QUICK_USD

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (editing == null) "Add expense" else "Edit expense",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // USD / KHR currency toggle (Tracker-App pattern)
            SegmentedToggle(
                options = ExpenseCurrency.entries,
                selected = currency,
                labelOf = { if (it == ExpenseCurrency.USD) "USD ($)" else "Riel (៛)" },
                onSelect = { newCurr ->
                    currency = newCurr
                },
                expandOptions = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What did you pay for?") },
                placeholder = { Text("Lunch, guesthouse, fuel, ferry...") },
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

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.all { it.isDigit() || it == '.' }) amountText = input
                },
                label = { Text("Amount (${currency.symbol})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.background,
                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = colors.border,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            // Quick amount chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickAmounts.forEach { preset ->
                    val label = if (currency == ExpenseCurrency.KHR) {
                        "${preset.toLong()}៛"
                    } else {
                        "$${preset.toInt()}"
                    }
                    SelectableChip(
                        label = label,
                        selected = amountText.toDoubleOrNull() == preset,
                        onClick = { amountText = preset.toLong().toString() },
                    )
                }
            }

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TripExpenseCategory.entries.forEach { cat ->
                    SelectableChip(
                        label = cat.label,
                        selected = category == cat,
                        onClick = { category = cat },
                    )
                }
            }

            if (members.size >= 2) {
                Text(
                    text = "Paid by",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    members.forEach { member ->
                        SelectableChip(
                            label = member,
                            selected = paidBy == member,
                            onClick = { paidBy = member },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SegmentedToggle(
                    options = PaymentMethod.entries,
                    selected = paymentMethod,
                    labelOf = { it.label },
                    onSelect = { paymentMethod = it },
                    expandOptions = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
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

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            AppButton(
                text = if (editing == null) "Save expense" else "Update expense",
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    onSave(
                        title,
                        amount,
                        currency,
                        category,
                        paymentMethod,
                        if (members.size >= 2) paidBy else null,
                        editing?.expenseDateEpochDay ?: defaultDateEpochDay.takeIf { it > 0L }
                            ?: TripDateFormatter.todayEpochDay(),
                        note,
                    )
                },
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}
