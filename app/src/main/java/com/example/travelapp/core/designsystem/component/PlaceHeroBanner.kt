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

data class PlaceGalleryPhoto(
    @param:DrawableRes val imageRes: Int,
    val caption: String,
)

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
fun bundledPlaceImageRes(placeId: Long): Int? =
    bundledPlaceGallery(placeId).firstOrNull()?.imageRes

/**
 * Distinct, verified multi-angle gallery for each seeded Cambodia destination.
 * Shown in the swipeable Hero, "More photos" strip, and full-screen Lightbox on PlaceDetailScreen.
 */
fun bundledPlaceGallery(placeId: Long): List<PlaceGalleryPhoto> = when (placeId) {
    1L -> listOf(
        PlaceGalleryPhoto(R.drawable.temple_angkor_wat, "Five towers & lotus moat"),
        PlaceGalleryPhoto(R.drawable.temple_angkor_wat_2, "Sandstone colonnade gallery"),
        PlaceGalleryPhoto(R.drawable.temple_angkor_wat_3, "Ancient bas-relief carvings"),
    )
    2L -> listOf(
        PlaceGalleryPhoto(R.drawable.temple_bayon, "Smiling stone tower faces"),
        PlaceGalleryPhoto(R.drawable.temple_bayon_2, "Upper terrace spires"),
        PlaceGalleryPhoto(R.drawable.temple_bayon_3, "Carved Angkor Thom towers"),
    )
    3L -> listOf(
        PlaceGalleryPhoto(R.drawable.temple_ta_prohm, "Giant silk-cotton roots"),
        PlaceGalleryPhoto(R.drawable.temple_ta_prohm_2, "Mossy sandstone doorway"),
    )
    4L -> listOf(
        PlaceGalleryPhoto(R.drawable.temple_banteay_srei, "Pink sandstone carvings"),
        PlaceGalleryPhoto(R.drawable.temple_banteay_srei_2, "Sanctuary towers & courtyard"),
        PlaceGalleryPhoto(R.drawable.temple_banteay_srei_3, "Ornate eastern entrance"),
    )
    5L -> listOf(
        PlaceGalleryPhoto(R.drawable.mountain_phnom_kulen, "Sacred jungle waterfall"),
        PlaceGalleryPhoto(R.drawable.mountain_phnom_kulen_2, "Kulen mountain plateau"),
    )
    6L -> listOf(
        PlaceGalleryPhoto(R.drawable.food_pub_street_market, "Colorful flags & tuk-tuks"),
        PlaceGalleryPhoto(R.drawable.food_pub_street_market_2, "Pub Street entrance sign"),
        PlaceGalleryPhoto(R.drawable.food_pub_street_market_3, "Neon nightlife & dining"),
    )
    7L -> listOf(
        PlaceGalleryPhoto(R.drawable.culture_royal_palace, "Throne Hall & gardens"),
        PlaceGalleryPhoto(R.drawable.culture_royal_palace_2, "Golden shrine & spires"),
        PlaceGalleryPhoto(R.drawable.culture_royal_palace_3, "Palace courtyard pavilion"),
    )
    8L -> listOf(
        PlaceGalleryPhoto(R.drawable.culture_national_museum, "Khmer terracotta roofs"),
        PlaceGalleryPhoto(R.drawable.culture_national_museum_2, "Aerial view of courtyard"),
        PlaceGalleryPhoto(R.drawable.culture_national_museum_3, "Front roof spire & facade"),
    )
    9L -> listOf(
        PlaceGalleryPhoto(R.drawable.food_central_market_4, "Aerial Art Deco landmark"),
        PlaceGalleryPhoto(R.drawable.food_central_market_5, "Golden Art Deco entrance"),
        PlaceGalleryPhoto(R.drawable.food_central_market_3, "Iconic yellow dome ceiling"),
        PlaceGalleryPhoto(R.drawable.food_central_market_2, "Grand interior shopping wings"),
        PlaceGalleryPhoto(R.drawable.food_central_market, "Fresh tropical fruit stalls"),
    )
    10L -> listOf(
        PlaceGalleryPhoto(R.drawable.culture_tuol_sleng_museum, "Historic building courtyard"),
        PlaceGalleryPhoto(R.drawable.culture_tuol_sleng_museum_2, "Preserved upper corridor"),
        PlaceGalleryPhoto(R.drawable.culture_tuol_sleng_museum_3, "Memorial exhibition room"),
    )
    11L -> listOf(
        PlaceGalleryPhoto(R.drawable.beach_koh_rong, "White sand & clear bay"),
        PlaceGalleryPhoto(R.drawable.beach_koh_rong_2, "Turquoise island shoreline"),
        PlaceGalleryPhoto(R.drawable.beach_koh_rong_3, "Elevated cove overlook"),
    )
    12L -> listOf(
        PlaceGalleryPhoto(R.drawable.beach_koh_rong_samloem, "Sunset crescent bay"),
        PlaceGalleryPhoto(R.drawable.beach_koh_rong_samloem_2, "Calm Saracen waters"),
    )
    13L -> listOf(
        PlaceGalleryPhoto(R.drawable.mountain_bokor_park, "Bokor mountain panorama"),
        PlaceGalleryPhoto(R.drawable.mountain_bokor_park_2, "Lok Yeay Mao monument"),
    )
    14L -> listOf(
        PlaceGalleryPhoto(R.drawable.food_la_plantation_pepper_2, "Hillside pepper vine rows"),
        PlaceGalleryPhoto(R.drawable.food_la_plantation_pepper_3, "Green peppercorns on the vine"),
        PlaceGalleryPhoto(R.drawable.food_la_plantation_pepper, "Fresh Kampot peppercorns"),
    )
    15L -> listOf(
        PlaceGalleryPhoto(R.drawable.food_kep_crab_market_landmark, "Iconic Kep Crab statue at sunset"),
        PlaceGalleryPhoto(R.drawable.food_kep_crab_market, "Seaside seafood stalls"),
        PlaceGalleryPhoto(R.drawable.food_kep_crab_market_3, "Grilled squid & local grill"),
        PlaceGalleryPhoto(R.drawable.food_kep_crab_market_2, "Kampot durian & fruit stand"),
    )
    16L -> listOf(
        PlaceGalleryPhoto(R.drawable.beach_kep, "Sunny Kep Bay sweep"),
        PlaceGalleryPhoto(R.drawable.beach_kep_2, "Shaded palms & seaside"),
    )
    17L -> listOf(
        PlaceGalleryPhoto(R.drawable.culture_bamboo_train, "Bamboo platform on tracks"),
        PlaceGalleryPhoto(R.drawable.culture_bamboo_train_2, "Countryside Norry station"),
    )
    18L -> listOf(
        PlaceGalleryPhoto(R.drawable.waterfall_bou_sra, "Multi-tier Bou Sra cascade"),
        PlaceGalleryPhoto(R.drawable.waterfall_bou_sra_2, "Mondulkiri forest falls"),
    )
    19L -> listOf(
        PlaceGalleryPhoto(R.drawable.nature_kampi_dolphins_3, "Irrawaddy dolphin surfacing"),
        PlaceGalleryPhoto(R.drawable.nature_kampi_dolphins, "Mekong sunset at Kratie"),
        PlaceGalleryPhoto(R.drawable.nature_kampi_dolphins_2, "Traditional Mekong river net"),
    )
    20L -> listOf(
        PlaceGalleryPhoto(R.drawable.lake_yeak_laom, "Volcanic crater lake aerial"),
    )
    21L -> listOf(
        PlaceGalleryPhoto(R.drawable.mountain_khnang_phsa, "Khnang Phsa misty ridge"),
        PlaceGalleryPhoto(R.drawable.mountain_khnang_phsa_2, "Cardamom mountain sunset"),
    )
    22L -> listOf(
        PlaceGalleryPhoto(R.drawable.mountain_aural, "Highland rainforest canopy"),
        PlaceGalleryPhoto(R.drawable.mountain_aural_2, "Approach to Aural range"),
        PlaceGalleryPhoto(R.drawable.mountain_aural_3, "Phnom Aural skyline view"),
    )
    23L -> listOf(
        PlaceGalleryPhoto(R.drawable.mountain_khnang_veal, "Highland pine plateau"),
    )
    24L -> listOf(
        PlaceGalleryPhoto(R.drawable.nature_chi_phat_trail, "Cardamom forest river"),
        PlaceGalleryPhoto(R.drawable.nature_chi_phat_trail_2, "Koh Kong river eco-lodge"),
    )
    25L -> listOf(
        PlaceGalleryPhoto(R.drawable.waterfall_tatai, "Mossy jungle waterfall"),
    )
    26L -> listOf(
        PlaceGalleryPhoto(R.drawable.nature_peam_krasop, "Lush mangrove waterway"),
        PlaceGalleryPhoto(R.drawable.nature_peam_krasop_2, "Mangrove canopy boardwalk"),
    )
    27L -> listOf(
        PlaceGalleryPhoto(R.drawable.beach_nesat_fishing, "Palm-lined Nesat fishing beach"),
        PlaceGalleryPhoto(R.drawable.beach_koh_kong_island, "Golden sunset fishing boat"),
    )
    28L -> listOf(
        PlaceGalleryPhoto(R.drawable.river_sdeng_popol_2, "Misty Cardamom hills & forest valley"),
        PlaceGalleryPhoto(R.drawable.river_sdeng_popol, "Cool highland stream & pine camp"),
    )
    29L -> listOf(
        PlaceGalleryPhoto(R.drawable.nature_srae_ambel, "Srae Ambel coastal river estuary"),
        PlaceGalleryPhoto(R.drawable.nature_srae_ambel_2, "Quiet palm-fringed shoreline"),
    )
    30L -> listOf(
        PlaceGalleryPhoto(R.drawable.beach_koh_kong_island_2, "Untouched Koh Kong Island beach"),
        PlaceGalleryPhoto(R.drawable.beach_koh_kong_island, "Island bay sunset boat"),
    )
    else -> emptyList()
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
                AsyncImage(
                    model = bundledRes,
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
