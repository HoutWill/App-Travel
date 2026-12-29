package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.TravelerMode

@Composable
fun PriceComparisonCard(
    visitorPriceUsd: Double,
    localPriceUsd: Double,
    priceNote: String?,
    activeMode: TravelerMode,
    showKhrPrimary: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.mutedSurface,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PriceColumn(
                    label = stringResource(R.string.mode_visitor),
                    labelColor = colors.visitorText,
                    priceUsd = visitorPriceUsd,
                    showKhrPrimary = showKhrPrimary,
                    fallbackSubtext = null,
                    isHighlighted = activeMode == TravelerMode.VISITOR,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(52.dp)
                        .background(colors.border),
                )
                PriceColumn(
                    label = stringResource(R.string.mode_local),
                    labelColor = colors.localText,
                    priceUsd = localPriceUsd,
                    showKhrPrimary = showKhrPrimary,
                    fallbackSubtext = if (localPriceUsd <= 0.0 && visitorPriceUsd > 0.0) {
                        stringResource(R.string.price_local_id_note)
                    } else {
                        null
                    },
                    isHighlighted = activeMode == TravelerMode.LOCAL,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!priceNote.isNullOrBlank()) {
                Text(
                    text = priceNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PriceColumn(
    label: String,
    labelColor: androidx.compose.ui.graphics.Color,
    priceUsd: Double,
    showKhrPrimary: Boolean,
    fallbackSubtext: String?,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val isFree = priceUsd <= 0.0
    val secondary = if (isFree) {
        fallbackSubtext
    } else {
        CurrencyFormatter.formatSecondary(priceUsd, showKhrPrimary)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isHighlighted) labelColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = CurrencyFormatter.formatPrimary(priceUsd, showKhrPrimary),
            style = MaterialTheme.typography.titleLarge,
            color = if (isFree) colors.freeText else MaterialTheme.colorScheme.onSurface,
        )
        if (!secondary.isNullOrBlank()) {
            Text(
                text = secondary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
