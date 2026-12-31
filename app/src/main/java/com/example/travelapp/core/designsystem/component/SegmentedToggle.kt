package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.travelapp.core.designsystem.theme.TravelAppTheme

@Composable
fun <T> SegmentedToggle(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    expandOptions: Boolean = false,
) {
    val itemShape = RoundedCornerShape(8.dp)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = TravelAppTheme.colors.mutedSurface,
    ) {
        Row(
            modifier = Modifier
                .selectableGroup()
                .padding(3.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val itemModifier = if (expandOptions) Modifier.weight(1f) else Modifier
                Surface(
                    modifier = itemModifier
                        .clip(itemShape)
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(option) },
                        ),
                    shape = itemShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = labelOf(option),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
