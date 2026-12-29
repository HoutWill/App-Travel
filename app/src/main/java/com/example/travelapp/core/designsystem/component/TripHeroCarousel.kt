package com.example.travelapp.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import coil3.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

data class HeroTripSlide(
    val id: String,
    val kicker: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    @param:DrawableRes val imageRes: Int,
)

/**
 * Infinite auto-looping full-bleed Hero Display showcasing trips one by one
 * with subtle Ken-Burns motion, smooth pager transitions, and pill progress indicators.
 */
@Composable
fun LoopingTripHeroCarousel(
    slides: List<HeroTripSlide>,
    onSlideClick: (HeroTripSlide) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 396.dp,
    bottomContentPadding: Dp = 54.dp,
    cornerRadius: Dp = 0.dp,
    actionLabel: String? = null,
    autoAdvanceMs: Long = 4_200L,
    topOverlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    if (slides.isEmpty()) return
    val colors = TravelAppTheme.colors

    val pageCount = Int.MAX_VALUE
    val initialPage = remember(slides.size) {
        val mid = pageCount / 2
        mid - (mid % slides.size)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { pageCount },
    )

    // Non-stop smooth auto-looping animation; pauses briefly while user drags.
    LaunchedEffect(pagerState, slides.size, autoAdvanceMs) {
        if (slides.size <= 1 || autoAdvanceMs <= 0L) return@LaunchedEffect
        while (true) {
            delay(autoAdvanceMs)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage + 1,
                    animationSpec = tween(
                        durationMillis = 720,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
        }
    }

    val activeIndex = ((pagerState.currentPage % slides.size) + slides.size) % slides.size

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius)),
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slideIndex = ((page % slides.size) + slides.size) % slides.size
            val slide = slides[slideIndex]
            val isCurrent = page == pagerState.currentPage
            val zoomState = animateFloatAsState(
                targetValue = if (isCurrent && autoAdvanceMs > 0L) 1.05f else 1.0f,
                animationSpec = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
                label = "hero_zoom",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onSlideClick(slide) },
            ) {
                AsyncImage(
                    model = slide.imageRes,
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val z = zoomState.value
                            scaleX = z
                            scaleY = z
                        },
                )
                // Bottom legibility gradient in deep marine navy
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to colors.heroScrim.copy(alpha = 0.30f),
                                0.38f to Color.Transparent,
                                0.72f to colors.heroScrim.copy(alpha = 0.52f),
                                1f to colors.heroScrim.copy(alpha = 0.92f),
                            ),
                        ),
                )
                // Top bar legibility scrim when topOverlay is present
                if (topOverlay != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to colors.heroScrim.copy(alpha = 0.62f),
                                    0.65f to colors.heroScrim.copy(alpha = 0.24f),
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                }

                // Bottom hero copy
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.photoTagBg,
                        ) {
                            Text(
                                text = slide.kicker.uppercase(),
                                color = colors.photoGold,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.photoTagBg,
                        ) {
                            Text(
                                text = slide.badgeText,
                                color = colors.onPhoto,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = slide.title,
                        color = colors.onPhoto,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, lineHeight = 36.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = slide.subtitle,
                            color = colors.onPhoto.copy(alpha = 0.88f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (actionLabel != null) {
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = actionLabel,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top overlay (e.g. BrandTopBar on Home)
        if (topOverlay != null) {
            topOverlay()
        }

        // Animated looping pill progress indicators
        if (slides.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = (bottomContentPadding - 20.dp).coerceAtLeast(14.dp)),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                slides.forEachIndexed { idx, _ ->
                    val isSelected = idx == activeIndex
                    val pillFractionState = animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = tween(durationMillis = 240),
                        label = "pill_w",
                    )
                    Box(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val wDp = 7.dp + (17.dp * pillFractionState.value)
                                val wPx = wDp.toPx().roundToInt()
                                val placeable = measurable.measure(
                                    constraints.copy(minWidth = wPx, maxWidth = wPx),
                                )
                                layout(placeable.width, placeable.height) {
                                    placeable.placeRelative(0, 0)
                                }
                            }
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) colors.photoGold else colors.onPhoto.copy(alpha = 0.45f),
                            ),
                    )
                }
            }
        }
    }
}
