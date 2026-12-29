package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.TravelerMode

@Composable
fun TravelerBadge(
    mode: TravelerMode,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val bg = if (mode == TravelerMode.LOCAL) colors.localBg else colors.visitorBg
    val fg = if (mode == TravelerMode.LOCAL) colors.localText else colors.visitorText

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = mode.label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
        )
    }
}
