package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.theme.TravelAppTheme

/**
 * Minimal top bar containing strictly Logo, Title on the left and Profile on the right.
 */
@Composable
fun BrandTopBar(
    title: String,
    profileName: String?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    overlayOnPhoto: Boolean = false,
    horizontalPadding: Dp = 20.dp,
) {
    val colors = TravelAppTheme.colors
    val titleColor = if (overlayOnPhoto) colors.onPhoto else MaterialTheme.colorScheme.onBackground
    val avatarBg = when {
        !profileName.isNullOrBlank() -> MaterialTheme.colorScheme.primary
        overlayOnPhoto -> colors.photoButtonBg
        else -> colors.mutedSurface
    }
    val avatarTint = when {
        !profileName.isNullOrBlank() -> MaterialTheme.colorScheme.onPrimary
        overlayOnPhoto -> colors.onPhoto
        else -> MaterialTheme.colorScheme.onSurface
    }
    val initial = profileName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_brand_logo),
                contentDescription = title,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(avatarBg)
                .clickable(onClick = onProfileClick),
            contentAlignment = Alignment.Center,
        ) {
            if (initial != null) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = avatarTint,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.PersonOutline,
                    contentDescription = "Profile",
                    tint = avatarTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
