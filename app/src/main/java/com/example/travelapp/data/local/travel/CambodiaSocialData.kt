package com.example.travelapp.data.local.travel

import androidx.annotation.DrawableRes
import com.example.travelapp.R

enum class CreatorTopic(val label: String) {
    ALL("All"),
    MOUNTAINS("Mountains"),
    FOOD("Food"),
    ISLANDS("Islands"),
    TEMPLES("Temples"),
    ROAD_TRIPS("Road trips"),
}

data class TravelCreatorSpotlight(
    val id: String,
    val name: String,
    val handle: String,
    val topic: CreatorTopic,
    val language: String,
    val provinces: String,
    val bio: String,
    val searchQuery: String,
    @param:DrawableRes val coverRes: Int,
    val bestPlatform: String,
)

data class TrendingSpotVideo(
    val id: String,
    val title: String,
    val province: String,
    val query: String,
    @param:DrawableRes val coverRes: Int,
)

object CambodiaSocialData {

    val creators: List<TravelCreatorSpotlight> = listOf(
        TravelCreatorSpotlight(
            id = "solo_landscapes",
            name = "Solo Landscapes",
            handle = "@sololandscapes",
            topic = CreatorTopic.MOUNTAINS,
            language = "Khmer / EN",
            provinces = "Kampong Speu, Koh Kong, Mondulkiri",
            bio = "Highland camping reels, sea-of-clouds treks at Khnang Phsa, and Cardamom eco-trails.",
            searchQuery = "Solo Landscapes Cambodia camping",
            coverRes = R.drawable.mountain_khnang_phsa,
            bestPlatform = "Facebook & TikTok",
        ),
        TravelCreatorSpotlight(
            id = "der_leng",
            name = "Der Leng Explorers",
            handle = "#DerLengCambodia",
            topic = CreatorTopic.MOUNTAINS,
            language = "Khmer / EN",
            provinces = "All 25 provinces",
            bio = "Weekend road-trip vlogs, hidden mountain ridges, eco-tourism camps, and honest trail conditions.",
            searchQuery = "Der Leng Cambodia travel",
            coverRes = R.drawable.mountain_khnang_veal,
            bestPlatform = "TikTok & Facebook",
        ),
        TravelCreatorSpotlight(
            id = "khmer_food_walk",
            name = "Khmer Street Food Walks",
            handle = "#CambodiaFood",
            topic = CreatorTopic.FOOD,
            language = "EN / Khmer",
            provinces = "Phnom Penh, Kep, Kampot, Siem Reap",
            bio = "Fresh Kep crab market tours, Kampot pepper farms, street noodles, and exact local prices.",
            searchQuery = "Cambodia street food vlog Phnom Penh Kep",
            coverRes = R.drawable.food_kep_crab_market,
            bestPlatform = "YouTube & TikTok",
        ),
        TravelCreatorSpotlight(
            id = "island_vibes",
            name = "Koh Rong Island Guides",
            handle = "#KohRongCambodia",
            topic = CreatorTopic.ISLANDS,
            language = "EN / Khmer",
            provinces = "Sihanoukville, Koh Rong, Samloem",
            bio = "Latest speedboat pier updates, best quiet bays, sunset bungalows, and glowing plankton nights.",
            searchQuery = "Koh Rong Samloem Cambodia travel guide",
            coverRes = R.drawable.beach_koh_rong,
            bestPlatform = "TikTok & YouTube",
        ),
        TravelCreatorSpotlight(
            id = "angkor_storytellers",
            name = "Angkor Sunrise & History",
            handle = "#SiemReapGuide",
            topic = CreatorTopic.TEMPLES,
            language = "English",
            provinces = "Siem Reap, Banteay Srei, Kulen",
            bio = "Small vs Grand circuit sunrise tips, crowd-free ruins, and local temple history stories.",
            searchQuery = "Siem Reap Angkor Wat travel guide vlog",
            coverRes = R.drawable.temple_angkor_wat,
            bestPlatform = "YouTube",
        ),
        TravelCreatorSpotlight(
            id = "cambodia_riders",
            name = "Cambodia Motorbike Loops",
            handle = "#RideCambodia",
            topic = CreatorTopic.ROAD_TRIPS,
            language = "EN / Khmer",
            provinces = "Kampot, Bokor, Koh Kong, Mondulkiri",
            bio = "Real motorbike rental reviews, Bokor mountain curves, dirt-bike trails, and fuel stops.",
            searchQuery = "Cambodia motorbike trip Kampot Bokor Mondulkiri",
            coverRes = R.drawable.mountain_bokor_park,
            bestPlatform = "YouTube & TikTok",
        ),
        TravelCreatorSpotlight(
            id = "wild_north_east",
            name = "Wild Northeast Trails",
            handle = "#MondulkiriRatanakiri",
            topic = CreatorTopic.MOUNTAINS,
            language = "Khmer / EN",
            provinces = "Mondulkiri, Ratanakiri, Kratie",
            bio = "Bou Sra waterfall adventures, volcanic Yeak Laom crater lake, and Irrawaddy dolphins.",
            searchQuery = "Mondulkiri Ratanakiri Cambodia travel vlog",
            coverRes = R.drawable.waterfall_bou_sra,
            bestPlatform = "TikTok & YouTube",
        ),
    )

    val trendingSpots: List<TrendingSpotVideo> = listOf(
        TrendingSpotVideo("t1", "Khnang Phsa", "Kampong Speu", "Khnang Phsa Cambodia camping", R.drawable.mountain_khnang_phsa),
        TrendingSpotVideo("t2", "Koh Rong", "Sihanoukville", "Koh Rong island Cambodia", R.drawable.beach_koh_rong),
        TrendingSpotVideo("t3", "Angkor Wat", "Siem Reap", "Angkor Wat sunrise guide", R.drawable.temple_angkor_wat),
        TrendingSpotVideo("t4", "Bokor & Kampot", "Kampot", "Kampot Bokor motorbike trip", R.drawable.mountain_bokor_park),
        TrendingSpotVideo("t5", "Bou Sra Falls", "Mondulkiri", "Bou Sra waterfall Mondulkiri", R.drawable.waterfall_bou_sra),
        TrendingSpotVideo("t6", "Chi Phat Trail", "Koh Kong", "Chi Phat eco tourism Cambodia", R.drawable.nature_chi_phat_trail),
    )
}
