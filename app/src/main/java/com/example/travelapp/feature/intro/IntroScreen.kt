package com.example.travelapp.feature.intro

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.LocalAppLanguage
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.AppLanguage
import kotlinx.coroutines.launch

private data class IntroSlide(
    @param:DrawableRes val imageRes: Int,
    val kicker: String,
    val title: String,
    val body: String,
    val highlights: List<String>,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntroScreen(
    onFinish: () -> Unit,
    viewModel: IntroViewModel = hiltViewModel(),
) {
    val colors = TravelAppTheme.colors
    val currentLanguage = LocalAppLanguage.current

    val slides = listOf(
        IntroSlide(
            imageRes = R.drawable.mountain_khnang_phsa,
            kicker = tr("STEP 1 OF 3   DISCOVER OFFLINE", "ជំហាន ១/៣   ស្វែងរកក្រៅបណ្តាញ", "第 1 步 / 3   离线探索"),
            title = tr(
                "Explore Cambodia\nwith ease",
                "ស្វែងរកកម្ពុជា\nដោយងាយស្រួល",
                "轻松畅游\n柬埔寨",
            ),
            body = tr(
                "Browse top temples, beaches, mountains, and an interactive province map — even without internet.",
                "ស្វែងរកប្រាសាទ ឆ្នេរសមុទ្រ ភ្នំ និងផែនទីខេត្តដ៏ងាយស្រួល ទោះគ្មានអ៊ីនធឺណិតក៏ប្រើបាន។",
                "离线浏览吴哥古寺、海岛沙滩、高原秘境和交互式省份地图。",
            ),
            highlights = listOf(
                tr("30 Places", "30 កន្លែង", "30 个景点"),
                tr("12 Provinces", "12 ខេត្ត", "12 个省份"),
                tr("Offline Map", "ផែនទីក្រៅបណ្តាញ", "离线地图"),
            ),
        ),
        IntroSlide(
            imageRes = R.drawable.beach_koh_rong,
            kicker = tr("STEP 2 OF 3   PLAN FAST", "ជំហាន ២/៣   រៀបចំដំណើរឆាប់រហ័ស", "第 2 步 / 3   快速规划"),
            title = tr(
                "Build your trip\n& compare routes",
                "រៀបចំដំណើរ\nនិងប្រៀបធៀបផ្លូវ",
                "定制行程\n与交通路线",
            ),
            body = tr(
                "Pick where to go, set your budget in USD or Riel, and compare bus, van, motorbike, and taxi options.",
                "ជ្រើសរើសគោលដៅ កំណត់ថវិកា និងប្រៀបធៀបឡានក្រុង ឡានវ៉ែន ម៉ូតូ ឬតាក់ស៊ី។",
                "选择目的地与预算，一键对比大巴、商务车、租摩托与包车价格。",
            ),
            highlights = listOf(
                tr("Trip Wizard", "រៀបចំផែនការ", "行程向导"),
                tr("Bus, Van & Bike", "ឡានក្រុង និងម៉ូតូ", "大巴与租摩托"),
                tr("Day Stops", "កន្លែងប្រចាំថ្ងៃ", "每日站点"),
            ),
        ),
        IntroSlide(
            imageRes = R.drawable.mountain_aural,
            kicker = tr("STEP 3 OF 3   LOCAL TOOLS", "ជំហាន ៣/៣   ឧបករណ៍ក្នុងស្រុក", "第 3 步 / 3   实用工具"),
            title = tr(
                "Food, expenses\n& offline SOS",
                "ម្ហូប ចំណាយ\nនិងសង្គ្រោះបន្ទាន់",
                "美食、记账\n与紧急求助",
            ),
            body = tr(
                "Split group bills, show Khmer order cards at restaurants, and keep 117 / 118 / 119 emergency lines one tap away.",
                "គណនាចែកចំណាយ បង្ហាញកាតកុម្ម៉ង់ម្ហូបជាខ្មែរ និងលេខសង្គ្រោះបន្ទាន់ 117 / 118 / 119។",
                "支持多人AA分账、高棉语点餐卡，以及一键拨打 117/118/119 急救热线。",
            ),
            highlights = listOf(
                tr("Expense Split", "ចែកចំណាយ", "账单AA"),
                tr("Khmer Food Cards", "កាតកុម្ម៉ង់ម្ហូប", "高棉语点餐"),
                tr("SOS 117/118/119", "SOS 117/118/119", "急救热线"),
            ),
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
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slide = slides[page]
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = slide.imageRes,
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to colors.heroScrim.copy(alpha = 0.50f),
                                0.35f to Color.Transparent,
                                0.58f to colors.heroScrim.copy(alpha = 0.38f),
                                1f to colors.heroScrim.copy(alpha = 0.94f),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 152.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = slide.kicker,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = colors.photoGold,
                    )
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.onPhoto,
                    )
                    Text(
                        text = slide.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onPhoto.copy(alpha = 0.90f),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        slide.highlights.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.photoTagBg,
                                border = BorderStroke(1.dp, colors.onPhoto.copy(alpha = 0.22f)),
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onPhoto,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top bar: Brand + Language pills + Skip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            color = colors.onPhoto.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Instant language switcher so first-time users pick English / ខ្មែរ / 中文 right away
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    val selected = lang == currentLanguage
                    Surface(
                        onClick = { viewModel.setAppLanguage(lang) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaterialTheme.colorScheme.primary else colors.photoTagBg,
                        border = if (selected) null else BorderStroke(1.dp, colors.onPhoto.copy(alpha = 0.28f)),
                    ) {
                        Text(
                            text = lang.displayName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.onPhoto,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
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
                                else colors.onPhoto.copy(alpha = 0.35f),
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
