package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import java.util.Locale

@Composable
fun RatingInline(
    rating: Double,
    modifier: Modifier = Modifier,
    reviewCount: Int? = null,
    iconSize: Dp = 15.dp,
) {
    val starColor = TravelAppTheme.colors.star
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = starColor,
            modifier = Modifier.size(iconSize),
        )
        val text = when {
            reviewCount == 0 || rating <= 0.0 -> "New"
            reviewCount != null -> "${String.format(Locale.US, "%.1f", rating)} ($reviewCount)"
            else -> String.format(Locale.US, "%.1f", rating)
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun RatingStarsDisplay(
    rating: Int,
    modifier: Modifier = Modifier,
    iconSize: Dp = 14.dp,
) {
    val starColor = TravelAppTheme.colors.star
    val emptyColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (i <= rating) starColor else emptyColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
fun RatingSelector(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val starColor = TravelAppTheme.colors.star
    val emptyColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (value in 1..5) {
            IconButton(onClick = { onRatingSelected(value) }) {
                Icon(
                    imageVector = if (value <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "$value stars",
                    tint = if (value <= rating) starColor else emptyColor,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}
