package com.example.travelapp.data.local.travel

import androidx.annotation.DrawableRes
import com.example.travelapp.R

data class TimelinePlaceRec(
    val placeId: Long,
    val name: String,
    val provinceName: String,
    val reason: String,
    @param:DrawableRes val imageRes: Int,
)

data class HistoryEra(
    val id: String,
    val period: String,
    val title: String,
    val summary: String,
    @param:DrawableRes val imageRes: Int,
    val recommendations: List<TimelinePlaceRec> = emptyList(),
)

data class LocalHistoryStory(
    val id: String,
    val provinceId: Long,
    val provinceName: String,
    val title: String,
    val era: String,
    val shortStory: String,
    val keyFact: String,
    @param:DrawableRes val imageRes: Int,
)

/**
 * Brief starter history guide for Cambodia's eras, provinces, and famous places.
 * Built to expand with audio notes, Khmer legends, and deeper stories in future updates.
 */
object CambodiaHistoryData {

    val eras: List<HistoryEra> = listOf(
        HistoryEra(
            id = "funan_chenla",
            period = "1st to 8th Century",
            title = "Funan & Chenla",
            summary = "Early Mekong river kingdoms traded silk, spice, and pottery with India and China, laying the roots of Khmer culture.",
            imageRes = R.drawable.nature_kampi_dolphins,
            recommendations = listOf(
                TimelinePlaceRec(8L, "National Museum", "Phnom Penh", "Pre-Angkorian Funan & Chenla bronze art", R.drawable.culture_national_museum),
                TimelinePlaceRec(19L, "Kampi Dolphins", "Kratie", "Along the historic Mekong trade corridor", R.drawable.nature_kampi_dolphins),
                TimelinePlaceRec(20L, "Yeak Laom Lake", "Ratanakiri", "Ancient volcanic home of highland people", R.drawable.lake_yeak_laom),
            ),
        ),
        HistoryEra(
            id = "angkor",
            period = "802 to 1431",
            title = "Angkor Empire",
            summary = "Cambodia's golden age. Master builders created Angkor Wat, Bayon, and giant water reservoirs across Siem Reap.",
            imageRes = R.drawable.temple_angkor_wat,
            recommendations = listOf(
                TimelinePlaceRec(1L, "Angkor Wat", "Siem Reap", "Iconic early 12th-century temple", R.drawable.temple_angkor_wat),
                TimelinePlaceRec(5L, "Phnom Kulen", "Siem Reap", "Birthplace of the Angkor Empire in 802", R.drawable.mountain_phnom_kulen),
                TimelinePlaceRec(2L, "Bayon Temple", "Siem Reap", "State temple of Angkor Thom", R.drawable.temple_bayon),
                TimelinePlaceRec(3L, "Ta Prohm", "Siem Reap", "12th-century jungle monastery", R.drawable.temple_ta_prohm),
                TimelinePlaceRec(4L, "Banteay Srei", "Siem Reap", "10th-century pink sandstone gem", R.drawable.temple_banteay_srei),
            ),
        ),
        HistoryEra(
            id = "post_angkor",
            period = "1431 to 1953",
            title = "River Capitals & Heritage",
            summary = "Royal power moved south to Phnom Penh along the four rivers. Landmarks like Central Market and the Royal Palace rose.",
            imageRes = R.drawable.culture_royal_palace,
            recommendations = listOf(
                TimelinePlaceRec(7L, "Royal Palace", "Phnom Penh", "Seat of monarchy by the four rivers", R.drawable.culture_royal_palace),
                TimelinePlaceRec(9L, "Central Market", "Phnom Penh", "Art Deco yellow dome opened in 1937", R.drawable.food_central_market_4),
                TimelinePlaceRec(13L, "Bokor Park", "Kampot", "1920s misty hill station retreat", R.drawable.mountain_bokor_park),
                TimelinePlaceRec(16L, "Kep Beach", "Kep", "Classic seaside escape since 1908", R.drawable.beach_kep),
                TimelinePlaceRec(17L, "Bamboo Train", "Battambang", "Heritage rail turned local Norry", R.drawable.culture_bamboo_train),
            ),
        ),
        HistoryEra(
            id = "modern",
            period = "1953 to Present",
            title = "Living Cambodia",
            summary = "After independence in 1953, Cambodia rebuilt its arts, music, and local community eco-tourism across all 25 provinces.",
            imageRes = R.drawable.mountain_khnang_phsa,
            recommendations = listOf(
                TimelinePlaceRec(21L, "Khnang Phsa", "Kampong Speu", "Community-guided highland trek", R.drawable.mountain_khnang_phsa),
                TimelinePlaceRec(24L, "Chi Phat Trail", "Koh Kong", "Cardamom eco-tourism village", R.drawable.nature_chi_phat_trail),
                TimelinePlaceRec(26L, "Peam Krasop", "Koh Kong", "Protected mangrove sanctuary", R.drawable.nature_peam_krasop),
                TimelinePlaceRec(14L, "La Plantation Pepper", "Kampot", "Protected organic pepper heritage", R.drawable.food_la_plantation_pepper),
                TimelinePlaceRec(11L, "Koh Rong", "Sihanoukville", "Island beauty & marine conservation", R.drawable.beach_koh_rong),
            ),
        ),
    )

    val stories: List<LocalHistoryStory> = listOf(
        LocalHistoryStory(
            id = "siem_reap",
            provinceId = 1L,
            provinceName = "Siem Reap",
            title = "Heart of the Angkor Empire",
            era = "12th Century",
            shortStory = "Built by King Suryavarman II in the early 1100s, Angkor Wat started as a Hindu temple before becoming a sacred Buddhist site. Nearby Bayon and Ta Prohm showcase the grand city of Angkor Thom.",
            keyFact = "Angkor Wat is the largest religious monument on Earth.",
            imageRes = R.drawable.temple_angkor_wat,
        ),
        LocalHistoryStory(
            id = "phnom_penh",
            provinceId = 2L,
            provinceName = "Phnom Penh",
            title = "The Four-River Capital",
            era = "14th Century & 1937",
            shortStory = "Legend says Lady Penh found four Buddha statues floating on the Mekong and built a hilltop pagoda — giving the city its name. Central Market opened in 1937 under its iconic yellow Art Deco dome.",
            keyFact = "Phsar Thmey means New Market in Khmer.",
            imageRes = R.drawable.food_central_market_4,
        ),
        LocalHistoryStory(
            id = "kampot",
            provinceId = 4L,
            provinceName = "Kampot",
            title = "Pepper & Misty Bokor",
            era = "Early 1900s",
            shortStory = "Kampot's rich soil and sea breeze made its pepper famous in kitchens around the world. Above town sits Bokor Hill Station, built in the 1920s as a cool mountain retreat.",
            keyFact = "Kampot pepper carries Protected Geographical Indication status.",
            imageRes = R.drawable.mountain_bokor_park,
        ),
        LocalHistoryStory(
            id = "kep",
            provinceId = 5L,
            provinceName = "Kep",
            title = "Cambodia's Classic Seaside",
            era = "1908 to 1960s",
            shortStory = "Once Cambodia's favorite coastal getaway, Kep is known for quiet breezes, historic seaside villas, and generations of fishing families who supply the famous Crab Market.",
            keyFact = "Kep is Cambodia's smallest province by area.",
            imageRes = R.drawable.food_kep_crab_market,
        ),
        LocalHistoryStory(
            id = "battambang",
            provinceId = 6L,
            provinceName = "Battambang",
            title = "Arts, Rice & Bamboo Tracks",
            era = "19th to 20th Century",
            shortStory = "Known as Cambodia's rice bowl, Battambang is home to classic riverside shophouses and a rich music scene. After rail service paused, locals invented the Norry — the famous bamboo train.",
            keyFact = "Norry carts lift off the rails in seconds to let oncoming carts pass.",
            imageRes = R.drawable.culture_bamboo_train,
        ),
        LocalHistoryStory(
            id = "kampong_speu",
            provinceId = 11L,
            provinceName = "Kampong Speu",
            title = "Gateway to the Highlands",
            era = "Living Heritage",
            shortStory = "Home to Cambodia's highest peak, Phnom Aural, Kampong Speu blends palm-sugar villages with mountain communities who now guide hikers across Khnang Phsa and Khnang Veal.",
            keyFact = "Local palm sugar from Kampong Speu is prized across Cambodia.",
            imageRes = R.drawable.mountain_khnang_phsa,
        ),
        LocalHistoryStory(
            id = "koh_kong",
            provinceId = 12L,
            provinceName = "Koh Kong",
            title = "Cardamom Forest Guardians",
            era = "Community Eco-Tourism",
            shortStory = "Stretching across the Cardamom Mountains and coastal mangroves, Koh Kong villages like Chi Phat shifted from logging to community-led eco-tourism to protect wildlife and rivers.",
            keyFact = "Peam Krasop protects one of Southeast Asia's richest mangrove forests.",
            imageRes = R.drawable.nature_peam_krasop,
        ),
        LocalHistoryStory(
            id = "mondulkiri",
            provinceId = 7L,
            provinceName = "Mondulkiri",
            title = "Bunong Highland Culture",
            era = "Indigenous Heritage",
            shortStory = "In Cambodia's cool eastern hills, the indigenous Bunong people have lived alongside forests, waterfalls like Bou Sra, and elephants for centuries, passing down songs and bamboo weaving.",
            keyFact = "Bou Sra is one of the largest multi-tier waterfalls in Cambodia.",
            imageRes = R.drawable.waterfall_bou_sra,
        ),
        LocalHistoryStory(
            id = "kratie",
            provinceId = 8L,
            provinceName = "Kratie",
            title = "Mekong Trade & River Dolphins",
            era = "19th Century",
            shortStory = "Kratie's calm riverside town still preserves charming wooden trading homes along the Mekong. Just north at Kampi, fishermen and conservationists protect the rare Irrawaddy dolphins.",
            keyFact = "Irrawaddy dolphins are known locally as the smiling river guardians.",
            imageRes = R.drawable.nature_kampi_dolphins,
        ),
        LocalHistoryStory(
            id = "ratanakiri",
            provinceId = 9L,
            provinceName = "Ratanakiri",
            title = "Gems & Volcanic Crater Lake",
            era = "Ancient & Indigenous",
            shortStory = "Meaning 'Mountain of Gems', Ratanakiri is home to diverse highland communities and Yeak Laom — a crystal-clear lake formed inside an ancient volcanic crater thousands of years ago.",
            keyFact = "Yeak Laom Lake is nearly circular and about 48 meters deep.",
            imageRes = R.drawable.lake_yeak_laom,
        ),
        LocalHistoryStory(
            id = "sihanoukville",
            provinceId = 3L,
            provinceName = "Sihanoukville",
            title = "Deep-Sea Port & Coral Islands",
            era = "1955 – Present",
            shortStory = "Founded in the 1950s as Cambodia's first deep-water port (Kampong Som), Sihanoukville became the maritime gateway to the Gulf of Thailand and the turquoise bays of Koh Rong and Koh Rong Samloem.",
            keyFact = "The Koh Rong archipelago holds over 40 km of white-sand coastline.",
            imageRes = R.drawable.beach_koh_rong,
        ),
    )

    val comingSoonItems: List<String> = listOf(
        "Short Khmer & English audio stories for every temple",
        "More local stories for all 25 provinces & hidden villages",
        "Traditional legends, festivals & cultural etiquette notes",
    )

    fun storyForProvince(provinceId: Long): LocalHistoryStory? =
        stories.firstOrNull { it.provinceId == provinceId }
}
