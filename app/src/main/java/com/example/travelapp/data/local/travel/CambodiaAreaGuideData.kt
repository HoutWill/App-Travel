package com.example.travelapp.data.local.travel

import android.net.Uri

data class AreaStayOption(
    val name: String,
    val tier: ExpenseTier,
    val priceRangeUsd: String,
    val note: String,
)

data class ProvinceAreaGuide(
    val provinceId: Long,
    val provinceName: String,
    val tagline: String,
    val stays: List<AreaStayOption>,
    val localFoodHighlights: List<String>,
    val motorbikeRateNote: String,
)

/**
 * Offline Booking.com-style curated stays, local food, and transport snapshots
 * per Cambodia province so travelers see rich area info even with no signal.
 */
object CambodiaAreaGuideData {

    private val guides: Map<Long, ProvinceAreaGuide> = listOf(
        ProvinceAreaGuide(
            provinceId = 1L,
            provinceName = "Siem Reap",
            tagline = "Ancient temples, lively night markets, and pool boutiques",
            stays = listOf(
                AreaStayOption("Town Hostel / Guesthouse", ExpenseTier.BUDGET, "$8 to $16 / night", "Near Pub Street with bike parking and AC."),
                AreaStayOption("Wat Bo Boutique Hotel", ExpenseTier.NORMAL, "$28 to $55 / night", "Quiet leafy street, saltwater pool, breakfast."),
                AreaStayOption("Angkor Resort & Villa", ExpenseTier.PREMIUM, "$95 to $220 / night", "Spa, private garden villa, temple shuttle."),
            ),
            localFoodHighlights = listOf("Num Banh Chok noodles ($1.50)", "Fish Amok in clay pot ($5)", "Pub Street grilled skewers ($2)"),
            motorbikeRateNote = "Scooter rental $7 to $15 / day near Pub Street.",
        ),
        ProvinceAreaGuide(
            provinceId = 2L,
            provinceName = "Phnom Penh",
            tagline = "Riverside sunsets, golden palaces, and rooftop dining",
            stays = listOf(
                AreaStayOption("Riverside Guesthouse", ExpenseTier.BUDGET, "$10 to $18 / night", "Easy walk to Royal Palace and markets."),
                AreaStayOption("BKK1 Boutique Hotel", ExpenseTier.NORMAL, "$32 to $60 / night", "Cafes, rooftop pool, fast Wi-Fi."),
                AreaStayOption("Mekong Luxury Hotel", ExpenseTier.PREMIUM, "$110 to $260 / night", "River view suites and fine dining."),
            ),
            localFoodHighlights = listOf("Central Market rice & soup ($2.50)", "Bai Sach Chrouk morning pork rice ($2)", "Bassac Lane Khmer tapas ($7)"),
            motorbikeRateNote = "Scooter rental $8 to $15 / day in BKK1 & Riverside.",
        ),
        ProvinceAreaGuide(
            provinceId = 3L,
            provinceName = "Sihanoukville",
            tagline = "Gateway piers to Koh Rong and Koh Rong Samloem islands",
            stays = listOf(
                AreaStayOption("Island Beach Bungalow", ExpenseTier.BUDGET, "$14 to $25 / night", "Fan wooden hut steps from white sand."),
                AreaStayOption("Saracen Bay Resort", ExpenseTier.NORMAL, "$45 to $85 / night", "AC sea-view room right on calm turquoise water."),
                AreaStayOption("Private Island Villa", ExpenseTier.PREMIUM, "$140 to $320 / night", "Sunset deck, private pier, snorkeling gear."),
            ),
            localFoodHighlights = listOf("Beachfront BBQ fish ($6)", "Fresh coconut & fruit shake ($1.50)", "Pier-side noodle soup ($3)"),
            motorbikeRateNote = "Walk or ferry on islands; mainland scooters $8 to $12 / day.",
        ),
        ProvinceAreaGuide(
            provinceId = 4L,
            provinceName = "Kampot",
            tagline = "Misty Bokor mountain roads, calm river, and famous pepper",
            stays = listOf(
                AreaStayOption("Riverside Wooden Hut", ExpenseTier.BUDGET, "$10 to $18 / night", "Hammocks over the river and kayak access."),
                AreaStayOption("Kampot Colonial Boutique", ExpenseTier.NORMAL, "$30 to $55 / night", "Pool, bicycle hire, quiet town center."),
                AreaStayOption("Riverfront Eco-Resort", ExpenseTier.PREMIUM, "$85 to $170 / night", "Private river dock and sunset restaurant."),
            ),
            localFoodHighlights = listOf("Kampot pepper beef ($6)", "Durian roundabout night stalls ($3)", "Riverside iced coffee ($1.50)"),
            motorbikeRateNote = "Scooter rental $5 to $12 / day — ideal for Bokor & pepper farms.",
        ),
        ProvinceAreaGuide(
            provinceId = 5L,
            provinceName = "Kep",
            tagline = "Fresh pepper crab decks, sea breeze, and coastal jungle walk",
            stays = listOf(
                AreaStayOption("Hillside Bungalow", ExpenseTier.BUDGET, "$12 to $20 / night", "Quiet garden rooms near Kep National Park."),
                AreaStayOption("Sea-View Boutique Hotel", ExpenseTier.NORMAL, "$35 to $65 / night", "Infinity pool overlooking Rabbit Island."),
                AreaStayOption("Coastal Sanctuary Resort", ExpenseTier.PREMIUM, "$110 to $230 / night", "Private seaside villas and spa."),
            ),
            localFoodHighlights = listOf("Green pepper blue crab ($8 to $12)", "Grilled squid skewers ($3)", "Fresh mango & sticky rice ($2)"),
            motorbikeRateNote = "Easy scooter day ride from Kampot ($5 to $10 / day).",
        ),
        ProvinceAreaGuide(
            provinceId = 6L,
            provinceName = "Battambang",
            tagline = "French heritage streets, bamboo train, and countryside sunsets",
            stays = listOf(
                AreaStayOption("Heritage Town Guesthouse", ExpenseTier.BUDGET, "$8 to $15 / night", "Friendly family stay near the river."),
                AreaStayOption("Boutique Garden Hotel", ExpenseTier.NORMAL, "$26 to $48 / night", "Quiet pool courtyard and bike loans."),
                AreaStayOption("Countryside Villa Resort", ExpenseTier.PREMIUM, "$75 to $140 / night", "Surrounded by green rice paddies."),
            ),
            localFoodHighlights = listOf("Kralan sticky bamboo rice ($1)", "Battambang night market noodles ($2.50)", "Local roasted coffee ($1.50)"),
            motorbikeRateNote = "Scooter rental $6 to $10 / day for countryside loop.",
        ),
        ProvinceAreaGuide(
            provinceId = 7L,
            provinceName = "Mondulkiri",
            tagline = "Cool rolling hills, waterfalls, and forest elephant sanctuaries",
            stays = listOf(
                AreaStayOption("Sen Monorom Guesthouse", ExpenseTier.BUDGET, "$10 to $18 / night", "Warm blankets for cool highland nights."),
                AreaStayOption("Hilltop Bungalow Lodge", ExpenseTier.NORMAL, "$30 to $58 / night", "Valley sunrise deck and local coffee."),
                AreaStayOption("Pine Forest Eco-Resort", ExpenseTier.PREMIUM, "$80 to $150 / night", "Private hillside cabins with misty views."),
            ),
            localFoodHighlights = listOf("Mondulkiri highland coffee ($2)", "Grilled mountain chicken ($6)", "Wild forest herb soup ($4)"),
            motorbikeRateNote = "Rent a 125cc scooter in Sen Monorom ($7 to $12 / day).",
        ),
        ProvinceAreaGuide(
            provinceId = 8L,
            provinceName = "Kratie",
            tagline = "Calm Mekong sunsets and rare Irrawaddy river dolphins",
            stays = listOf(
                AreaStayOption("Mekong River Hostel", ExpenseTier.BUDGET, "$8 to $14 / night", "Balcony seats facing Mekong sunset."),
                AreaStayOption("Koh Trong Island Homestay", ExpenseTier.NORMAL, "$22 to $40 / night", "Peaceful cycling island across the ferry."),
                AreaStayOption("Riverside Boutique Resort", ExpenseTier.PREMIUM, "$65 to $120 / night", "Pool terrace and dolphin boat booking."),
            ),
            localFoodHighlights = listOf("Kralan bamboo rice ($1)", "Fresh Mekong grilled fish ($5)", "Riverfront sunset smoothie ($1.50)"),
            motorbikeRateNote = "Bicycle ($2/day) or scooter ($7/day) for Kampi road.",
        ),
        ProvinceAreaGuide(
            provinceId = 9L,
            provinceName = "Ratanakiri",
            tagline = "Volcanic crater lakes, red-earth hills, and jungle waterfalls",
            stays = listOf(
                AreaStayOption("Banlung Town Guesthouse", ExpenseTier.BUDGET, "$9 to $16 / night", "Simple clean base near Banlung market."),
                AreaStayOption("Lakeside Eco-Lodge", ExpenseTier.NORMAL, "$28 to $55 / night", "Wooden chalets surrounded by forest."),
                AreaStayOption("Highland Nature Resort", ExpenseTier.PREMIUM, "$75 to $130 / night", "Pool overlook and guided trek packages."),
            ),
            localFoodHighlights = listOf("Bamboo-tube soup ($4)", "Local Banlung market grill ($3)", "Fresh cashew snacks ($2)"),
            motorbikeRateNote = "Semi-auto bike recommended ($8 to $12 / day) for red-earth trails.",
        ),
        ProvinceAreaGuide(
            provinceId = 11L,
            provinceName = "Kampong Speu",
            tagline = "Khnang Phsa sea of clouds, Phnom Aural summit, and highland camps",
            stays = listOf(
                AreaStayOption("Ridge Tent Camp (Khnang Phsa)", ExpenseTier.BUDGET, "$10 to $20 / night", "Community tent + sleeping mat under the stars."),
                AreaStayOption("Oral Village Homestay", ExpenseTier.NORMAL, "$18 to $35 / night", "Local family meals + trail guide pickup."),
                AreaStayOption("Kirirom Pine Glamping Lodge", ExpenseTier.PREMIUM, "$65 to $130 / night", "Cool pine-forest cabins with breakfast."),
            ),
            localFoodHighlights = listOf("Campfire grilled chicken & rice ($4)", "Palm sugar iced drink ($1)", "Village home-cooked Khmer soup ($3.50)"),
            motorbikeRateNote = "Rent in Phnom Penh ($8–$15/day) or take local koyun tractor from village.",
        ),
        ProvinceAreaGuide(
            provinceId = 12L,
            provinceName = "Koh Kong",
            tagline = "Nesat Fishing Beach, Srae Ambel, Stung Popok river camps, Tatai Falls & Koh Kong Island",
            stays = listOf(
                AreaStayOption("Chi Phat Community Homestay", ExpenseTier.BUDGET, "$10 to $18 / night", "Supports local eco-guides and forest rangers."),
                AreaStayOption("Tatai Riverside Bungalow", ExpenseTier.NORMAL, "$35 to $70 / night", "Kayak straight to Tatai waterfall."),
                AreaStayOption("Floating Jungle Eco-Lodge", ExpenseTier.PREMIUM, "$120 to $240 / night", "Luxury floating tents on calm emerald water."),
            ),
            localFoodHighlights = listOf("Chi Phat community set meal ($4)", "Fresh river fish amok ($6)", "Coastal grilled prawns ($7)"),
            motorbikeRateNote = "Scooter $7 to $12 / day in town (dirt bike XR 150cc $20 to $30+).",
        ),
    ).associateBy { it.provinceId }

    fun forProvince(provinceId: Long?, provinceName: String = "Cambodia"): ProvinceAreaGuide {
        if (provinceId != null && guides.containsKey(provinceId)) {
            return guides.getValue(provinceId)
        }
        return ProvinceAreaGuide(
            provinceId = provinceId ?: 0L,
            provinceName = provinceName,
            tagline = "Local stays, Khmer food, and scenic roads",
            stays = listOf(
                AreaStayOption("Local Guesthouse", ExpenseTier.BUDGET, "$10 to $18 / night", "Clean AC room near town center."),
                AreaStayOption("Boutique Hotel", ExpenseTier.NORMAL, "$30 to $55 / night", "Comfortable stay with breakfast."),
                AreaStayOption("Resort & Villa", ExpenseTier.PREMIUM, "$85 to $180 / night", "Full amenities and pool."),
            ),
            localFoodHighlights = listOf("Khmer rice & soup ($2 to $4)", "Local night market grill ($3 to $6)", "Fresh fruit shake ($1.50)"),
            motorbikeRateNote = "Typical scooter rental is $6 to $14 / day.",
        )
    }

    fun agodaSearchUrl(provinceName: String): String {
        val q = Uri.encode("$provinceName Cambodia")
        return "https://www.agoda.com/search?text=$q"
    }
}
