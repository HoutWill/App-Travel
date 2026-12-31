package com.example.travelapp.data.local.travel

import androidx.annotation.DrawableRes
import com.example.travelapp.R
import com.example.travelapp.core.util.SocialPlatform

data class PinterestVideoPin(
    val id: String,
    val pinId: String,
    val title: String,
    val province: String,
    val creatorName: String,
    val creatorHandle: String,
    val description: String,
    @param:DrawableRes val coverRes: Int,
    val platform: SocialPlatform = SocialPlatform.PINTEREST,
)

object CambodiaSocialData {

    /**
     * Curated Pinterest travel video pins only (TikTok, YouTube & Facebook removed).
     * Add each newly chosen province's Pinterest video pin here as picks are confirmed.
     */
    val pinterestVideos: List<PinterestVideoPin> = listOf(
        // ==================== SIEM REAP ====================
        PinterestVideoPin(
            id = "pin_sr_rainy_gallery",
            pinId = "1076008535990397488",
            title = "Angkor Wat Rainy Gallery",
            province = "Siem Reap",
            creatorName = "Lina",
            creatorHandle = "@jovialbylani",
            description = "Moody rainy-day gallery atmosphere inside Angkor Wat.",
            coverRes = R.drawable.temple_angkor_wat_2,
        ),
        PinterestVideoPin(
            id = "pin_sr_angkor_wat",
            pinId = "430797520627136483",
            title = "Cambodia — Angkor Wat",
            province = "Siem Reap",
            creatorName = "Nobrain_Stuff",
            creatorHandle = "@nobrain_stuff",
            description = "Scenic clip capturing Angkor Wat temple views in Siem Reap.",
            coverRes = R.drawable.temple_angkor_wat_3,
        ),
        PinterestVideoPin(
            id = "pin_sr_misty_sunrise",
            pinId = "1132092425111257359",
            title = "Misty Sunrise & Causeway",
            province = "Siem Reap",
            creatorName = "Pinterest Video",
            creatorHandle = "pinterest.com",
            description = "Travelers walking the stone causeway through misty morning light toward Angkor Wat.",
            coverRes = R.drawable.temple_angkor_wat,
        ),
        PinterestVideoPin(
            id = "pin_sr_golden_reflection",
            pinId = "722968546474269103",
            title = "Golden-Hour Reflection",
            province = "Siem Reap",
            creatorName = "Green Era Travel",
            creatorHandle = "Green Era Travel",
            description = "Amber-peach sky and palm silhouettes mirrored in Angkor Wat's lotus pond.",
            coverRes = R.drawable.temple_bayon,
        ),

        // ==================== KAMPOT ====================
        PinterestVideoPin(
            id = "pin_kampot_river",
            pinId = "919438080189944703",
            title = "Kampot River & Sunsets",
            province = "Kampot",
            creatorName = "globe.birds",
            creatorHandle = "@globebirds",
            description = "Teuk Chhou river, Kampot pepper farms, colonial streets, and riverside sunsets.",
            coverRes = R.drawable.mountain_bokor_park,
        ),

        // ==================== SIHANOUKVILLE / KOH RONG ====================
        PinterestVideoPin(
            id = "pin_shv_pier_aerial",
            pinId = "893542382322825688",
            title = "Koh Rong Pier Aerial",
            province = "Sihanoukville",
            creatorName = "Jordan & Emily",
            creatorHandle = "@jordanandemilytravel",
            description = "Elevated view over a long wooden pier and boat in turquoise Koh Rong water.",
            coverRes = R.drawable.beach_koh_rong,
        ),
        PinterestVideoPin(
            id = "pin_shv_samloem_harbour",
            pinId = "1010987816324781846",
            title = "Koh Rong Samloem Harbour",
            province = "Sihanoukville",
            creatorName = "Sunset Over Water",
            creatorHandle = "pinterest.com",
            description = "Calm white-sand bay with boats moored in crystal-clear turquoise water.",
            coverRes = R.drawable.beach_koh_rong_samloem,
        ),
        PinterestVideoPin(
            id = "pin_shv_sunset_swing",
            pinId = "792211390749398912",
            title = "Sunset Beach Swing",
            province = "Sihanoukville",
            creatorName = "chella.travels",
            creatorHandle = "@chellatravels",
            description = "Coral-pink sunset viewed from a wooden beach swing on Koh Rong Samloem.",
            coverRes = R.drawable.beach_koh_rong_samloem_2,
        ),
        PinterestVideoPin(
            id = "pin_shv_white_sand",
            pinId = "798403840223362156",
            title = "Koh Rong White Sand Shallows",
            province = "Sihanoukville",
            creatorName = "TravelTrained",
            creatorHandle = "@traveltrained",
            description = "Bright white-sand shoreline and turquoise shallows on Koh Rong Samloem.",
            coverRes = R.drawable.beach_koh_rong_2,
        ),
        PinterestVideoPin(
            id = "pin_shv_plankton",
            pinId = "1083537991615595666",
            title = "Glowing Plankton at Night",
            province = "Sihanoukville",
            creatorName = "Anvui Travel",
            creatorHandle = "@anvuitravel84",
            description = "Swimming with glowing blue bioluminescent plankton at night on Koh Rong.",
            coverRes = R.drawable.beach_koh_rong_3,
        ),

        // ==================== KEP ====================
        PinterestVideoPin(
            id = "pin_kep_koh_tonsay",
            pinId = "1036320564420299574",
            title = "Koh Tonsay (Rabbit Island)",
            province = "Kep",
            creatorName = "Destination Cambodge",
            creatorHandle = "@destinationcambodge",
            description = "Wild beaches, hammocks, and blue crab dining 30 minutes by boat from Kep.",
            coverRes = R.drawable.beach_kep,
        ),
        PinterestVideoPin(
            id = "pin_kep_quiet_coast",
            pinId = "349240146127457561",
            title = "Kep Calm Coast Sunset",
            province = "Kep",
            creatorName = "Family Traveller",
            creatorHandle = "@familytraveller",
            description = "Golden sunset boat silhouette along Kep's calm southern coastline.",
            coverRes = R.drawable.food_kep_crab_market_landmark,
        ),
        PinterestVideoPin(
            id = "pin_kep_beach_sunset",
            pinId = "281615782944239289",
            title = "Golden Beach Sunset",
            province = "Kep",
            creatorName = "FERE",
            creatorHandle = "@fereparis",
            description = "Gentle waves, wet-sand footprints, and orange sunset clouds in Kep.",
            coverRes = R.drawable.beach_kep_2,
        ),
        PinterestVideoPin(
            id = "pin_kep_wooden_boat",
            pinId = "281615782944239284",
            title = "Island Wooden Boat Ride",
            province = "Kep",
            creatorName = "FERE",
            creatorHandle = "@fereparis",
            description = "POV aboard a traditional wooden boat crossing Kep's calm sea to nearby islands.",
            coverRes = R.drawable.food_kep_crab_market,
        ),

        // ==================== MONDULKIRI ====================
        PinterestVideoPin(
            id = "pin_mdk_elephants",
            pinId = "621144973636893477",
            title = "Mondulkiri Elephant Sanctuary",
            province = "Mondulkiri",
            creatorName = "Teaching & Living Abroad",
            creatorHandle = "@becomingmonicia",
            description = "Rescued elephants roaming freely in Mondulkiri's forested hills.",
            coverRes = R.drawable.mondulkiri_misty_hills,
        ),
        PinterestVideoPin(
            id = "pin_mdk_road",
            pinId = "1040894532641951873",
            title = "Mondulkiri Highland Road",
            province = "Mondulkiri",
            creatorName = "OLAR19",
            creatorHandle = "@OLAR19",
            description = "Scenic highland road winding through green Mondulkiri hills.",
            coverRes = R.drawable.mondulkiri_misty_road,
        ),
        PinterestVideoPin(
            id = "pin_mdk_ecotravel",
            pinId = "1083537991626168857",
            title = "Mondulkiri Eco-Travel Aerial",
            province = "Mondulkiri",
            creatorName = "Anvui Travel",
            creatorHandle = "@anvuitravel84",
            description = "Aerial views of Mondulkiri waterfalls, rolling hills, and wildlife.",
            coverRes = R.drawable.waterfall_bou_sra,
        ),
        PinterestVideoPin(
            id = "pin_mdk_bousra",
            pinId = "754493743846442184",
            title = "Bou Sra Waterfall",
            province = "Mondulkiri",
            creatorName = "GreenNatureZone",
            creatorHandle = "@cheasopheakloy",
            description = "Close-up rushing cascade over dark basalt ledges at Bou Sra Waterfall.",
            coverRes = R.drawable.waterfall_bou_sra_2,
        ),

        // ==================== RATANAKIRI ====================
        PinterestVideoPin(
            id = "pin_rtk_yeak_laom",
            pinId = "1099159852846767413",
            title = "Lake Yeak Laom Trail",
            province = "Ratanakiri",
            creatorName = "BestRoadTrip",
            creatorHandle = "Engseang Boun",
            description = "Peaceful forest walking trail and clear volcanic crater water at Yeak Laom Lake.",
            coverRes = R.drawable.lake_yeak_laom,
        ),

        // ==================== KRATIE ====================
        PinterestVideoPin(
            id = "pin_krt_mekong_sunset",
            pinId = "303078249944098753",
            title = "Mekong Golden Sunset",
            province = "Kratie",
            creatorName = "Aqua Expeditions",
            creatorHandle = "@aquaexpeditions",
            description = "Golden sunset light over wooden boats gliding along the Mekong River.",
            coverRes = R.drawable.nature_kampi_dolphins,
        ),
        PinterestVideoPin(
            id = "pin_krt_dolphins",
            pinId = "973622013185500309",
            title = "Mekong Irrawaddy Dolphins",
            province = "Kratie",
            creatorName = "The Rife Guide",
            creatorHandle = "@therifeguide",
            description = "Lush Mekong sunset reel spotlighting Cambodia's rare Irrawaddy river dolphins.",
            coverRes = R.drawable.nature_kampi_dolphins_3,
        ),

        // ==================== KOH KONG ====================
        PinterestVideoPin(
            id = "pin_kk_tatai_river",
            pinId = "959900108142995334",
            title = "Tatai River & Cardamom Aerial",
            province = "Koh Kong",
            creatorName = "VanderlustJourney",
            creatorHandle = "@VanderlustJourney7",
            description = "Aerial drone glide over floating villas along the emerald Tatai River in the Cardamom Mountains.",
            coverRes = R.drawable.nature_chi_phat_trail,
        ),
    )

    val availableProvinces: List<String>
        get() = listOf("All") + pinterestVideos.map { it.province }.distinct()
}
