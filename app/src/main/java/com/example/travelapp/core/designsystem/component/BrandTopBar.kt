package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.theme.TravelAppTheme

/**
 * Minimal top bar containing Logo + Title on the left and Saved + Profile actions on the right.
 */
@Composable
fun BrandTopBar(
    title: String,
    profileName: String?,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSavedClick: (() -> Unit)? = null,
    savedCount: Int = 0,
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
            .heightIn(min = 60.dp)
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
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

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onSavedClick != null) {
                val savedBg = if (overlayOnPhoto) colors.photoButtonBg else colors.mutedSurface
                val savedTint = when {
                    savedCount > 0 && !overlayOnPhoto -> MaterialTheme.colorScheme.primary
                    overlayOnPhoto -> colors.onPhoto
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(savedBg)
                        .clickable(role = Role.Button, onClick = onSavedClick)
                        .semantics { contentDescription = "Saved places" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (savedCount > 0) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = null,
                        tint = savedTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(avatarBg)
                    .clickable(role = Role.Button, onClick = onProfileClick)
                    .semantics {
                        contentDescription = if (initial != null) "Profile: $profileName" else "Profile"
                        role = Role.Button
                    },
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
                        contentDescription = null,
                        tint = avatarTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
