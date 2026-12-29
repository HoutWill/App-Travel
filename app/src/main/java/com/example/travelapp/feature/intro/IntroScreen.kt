package com.example.travelapp.feature.intro

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import kotlinx.coroutines.launch

private data class IntroSlide(
    @param:DrawableRes val imageRes: Int,
    val kicker: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val bodyRes: Int,
)

@Composable
fun IntroScreen(
    onFinish: () -> Unit,
    viewModel: IntroViewModel = hiltViewModel(),
) {
    val colors = TravelAppTheme.colors
    val slides = listOf(
        IntroSlide(
            imageRes = R.drawable.mountain_khnang_phsa,
            kicker = "HIGHLANDS AND COAST",
            titleRes = R.string.intro_slide1_title,
            bodyRes = R.string.intro_slide1_body,
        ),
        IntroSlide(
            imageRes = R.drawable.beach_koh_rong,
            kicker = "ISLANDS AND CITIES",
            titleRes = R.string.intro_slide2_title,
            bodyRes = R.string.intro_slide2_body,
        ),
        IntroSlide(
            imageRes = R.drawable.mountain_aural,
            kicker = "BUILT FOR THE TRAIL",
            titleRes = R.string.intro_slide3_title,
            bodyRes = R.string.intro_slide3_body,
        ),
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == slides.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.heroScrim),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slide = slides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = slide.imageRes),
                    contentDescription = stringResource(slide.titleRes),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to colors.heroScrim.copy(alpha = 0.45f),
                                0.35f to Color.Transparent,
                                0.65f to colors.heroScrim.copy(alpha = 0.35f),
                                1f to colors.heroScrim.copy(alpha = 0.92f),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 156.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = slide.kicker,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = colors.photoGold,
                    )
                    Text(
                        text = stringResource(slide.titleRes),
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.onPhoto,
                    )
                    Text(
                        text = stringResource(slide.bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onPhoto.copy(alpha = 0.88f),
                    )
                }
            }
        }

        // Minimal top overlay bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onPhoto,
            )
            if (!isLastPage) {
                TextButton(onClick = { viewModel.completeIntro(onFinish) }) {
                    Text(
                        text = stringResource(R.string.intro_skip),
                        color = colors.onPhoto.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        // Bottom indicators + full-width pill action
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(slides.size) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .width(if (active) 28.dp else 10.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) colors.onPhoto
                                else colors.onPhoto.copy(alpha = 0.35f)
                            ),
                    )
                }
            }
            AppButton(
                text = stringResource(if (isLastPage) R.string.intro_start else R.string.intro_next),
                onClick = {
                    if (isLastPage) {
                        viewModel.completeIntro(onFinish)
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
            )
        }
    }
}
