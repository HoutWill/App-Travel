package com.example.travelapp.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Museum
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TempleBuddhist
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.travelapp.R
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.PlaceCategory

@Composable
fun categoryTint(category: PlaceCategory): Color {
    val colors = TravelAppTheme.colors
    return when (category) {
        PlaceCategory.TEMPLE -> colors.templeBg
        PlaceCategory.BEACH -> colors.beachBg
        PlaceCategory.NATURE -> colors.natureBg
        PlaceCategory.CULTURE -> colors.cultureBg
        PlaceCategory.FOOD -> colors.foodBg
        PlaceCategory.HIDDEN_GEM -> colors.hiddenGemBg
    }
}

fun categoryIcon(category: PlaceCategory): ImageVector = when (category) {
    PlaceCategory.TEMPLE -> Icons.Rounded.TempleBuddhist
    PlaceCategory.BEACH -> Icons.Rounded.BeachAccess
    PlaceCategory.NATURE -> Icons.Rounded.Forest
    PlaceCategory.CULTURE -> Icons.Rounded.Museum
    PlaceCategory.FOOD -> Icons.Rounded.Restaurant
    PlaceCategory.HIDDEN_GEM -> Icons.Rounded.AutoAwesome
}

@DrawableRes
fun bundledPlaceImageRes(placeId: Long): Int? = when (placeId) {
    1L -> R.drawable.temple_angkor_wat
    2L -> R.drawable.temple_bayon
    3L -> R.drawable.temple_ta_prohm
    4L -> R.drawable.temple_banteay_srei
    5L -> R.drawable.mountain_phnom_kulen
    6L -> R.drawable.food_pub_street_market
    7L -> R.drawable.culture_royal_palace
    8L -> R.drawable.culture_national_museum
    9L -> R.drawable.food_central_market
    10L -> R.drawable.culture_tuol_sleng_museum
    11L -> R.drawable.beach_koh_rong
    12L -> R.drawable.beach_koh_rong_samloem
    13L -> R.drawable.mountain_bokor_park
    14L -> R.drawable.food_la_plantation_pepper
    15L -> R.drawable.food_kep_crab_market
    16L -> R.drawable.beach_kep
    17L -> R.drawable.culture_bamboo_train
    18L -> R.drawable.waterfall_bou_sra
    19L -> R.drawable.nature_kampi_dolphins
    20L -> R.drawable.lake_yeak_laom
    21L -> R.drawable.mountain_khnang_phsa
    22L -> R.drawable.mountain_aural
    23L -> R.drawable.mountain_khnang_veal
    24L -> R.drawable.nature_chi_phat_trail
    25L -> R.drawable.waterfall_tatai
    26L -> R.drawable.nature_peam_krasop
    else -> null
}

@Composable
fun PlaceHeroBanner(
    category: PlaceCategory,
    imageUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    placeId: Long = 0L,
    iconSize: Dp = 40.dp,
) {
    val bgColor = categoryTint(category)
    val iconTint = TravelAppTheme.colors.bannerIcon
    val bundledRes = if (imageUri.isNullOrBlank()) bundledPlaceImageRes(placeId) else null

    Box(
        modifier = modifier.background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !imageUri.isNullOrBlank() -> {
                AsyncImage(
                    model = imageUri,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            bundledRes != null -> {
                Image(
                    painter = painterResource(id = bundledRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}
