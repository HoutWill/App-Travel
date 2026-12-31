package com.example.travelapp.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.R
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.TravelerMode
import java.util.Locale

/**
 * Big borderless editorial photo card used on Search and Saved feeds.
 */
@Composable
fun PlaceCard(
    place: Place,
    travelerMode: TravelerMode,
    showKhrPrimary: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val priceUsd = place.priceFor(travelerMode)
    val isFree = priceUsd <= 0.0
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(248.dp)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            PlaceHeroBanner(
                placeId = place.id,
                category = place.category,
                imageUri = place.imageUri,
                contentDescription = place.name,
                iconSize = 48.dp,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to colors.heroScrim.copy(alpha = 0.56f),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.photoButtonBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (place.isFavorite) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.FavoriteBorder
                        },
                        contentDescription = stringResource(
                            if (place.isFavorite) R.string.action_unfavorite
                            else R.string.action_favorite
                        ),
                        tint = if (place.isFavorite) colors.photoGold else colors.onPhoto,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.photoTagBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = place.category.localizedLabel(),
                    color = colors.onPhoto,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = place.localizedTitle(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            RatingInline(rating = place.averageRating, reviewCount = place.reviewCount)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = localizedProvince(place.provinceName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isFree) colors.freeBg else colors.mutedSurface)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            ) {
                Text(
                    text = if (isFree) {
                        stringResource(R.string.price_free_label)
                    } else {
                        "${CurrencyFormatter.formatPrimary(priceUsd, showKhrPrimary)} ${tr("entry", "ចូល", "门票")}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isFree) colors.freeText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Big portrait magazine story card used in Home Top Picks and Place Detail Similar Places.
 */
@Composable
fun PlaceMiniCard(
    place: Place,
    travelerMode: TravelerMode,
    showKhrPrimary: Boolean,
    reason: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleFavorite: (() -> Unit)? = null,
    cardWidth: Dp = 220.dp,
    cardHeight: Dp = 296.dp,
) {
    val colors = TravelAppTheme.colors
    val priceUsd = place.priceFor(travelerMode)
    val badgeText = reason?.takeIf { it.isNotBlank() } ?: if (priceUsd <= 0.0) {
        stringResource(R.string.price_free_label)
    } else {
        place.category.localizedLabel()
    }
    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        PlaceHeroBanner(
            placeId = place.id,
            category = place.category,
            imageUri = place.imageUri,
            contentDescription = place.name,
            iconSize = 44.dp,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to colors.heroScrim.copy(alpha = 0.16f),
                        0.45f to Color.Transparent,
                        1f to colors.heroScrim.copy(alpha = 0.86f),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = if (onToggleFavorite != null) 8.dp else 0.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.photoTagBg)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPhoto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onToggleFavorite != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.photoButtonBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (place.isFavorite) {
                                Icons.Rounded.Favorite
                            } else {
                                Icons.Rounded.FavoriteBorder
                            },
                            contentDescription = stringResource(
                                if (place.isFavorite) R.string.action_unfavorite
                                else R.string.action_favorite
                            ),
                            tint = if (place.isFavorite) colors.photoGold else colors.onPhoto,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = place.localizedTitle(),
                color = colors.onPhoto,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = localizedProvince(place.provinceName),
                    color = colors.onPhoto.copy(alpha = 0.84f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = colors.photoGold,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = String.format(Locale.US, "%.1f", place.averageRating),
                    color = colors.onPhoto,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
