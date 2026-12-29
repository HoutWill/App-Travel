package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.theme.TravelAppTheme

@Composable
fun PriceTag(
    priceUsd: Double,
    showKhrPrimary: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val isFree = priceUsd <= 0.0
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (isFree) colors.freeBg else colors.mutedSurface,
    ) {
        Text(
            text = if (isFree) {
                stringResource(R.string.price_free_label)
            } else {
                CurrencyFormatter.formatPrimary(priceUsd, showKhrPrimary)
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (isFree) colors.freeText else MaterialTheme.colorScheme.onSurface,
        )
    }
}
