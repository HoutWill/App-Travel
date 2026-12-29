package com.example.travelapp.data.local.travel

data class EmergencyContact(
    val id: String,
    val title: String,
    val number: String,
    val note: String,
    val isUrgent: Boolean = false,
)

data class EmergencyKhmerPhrase(
    val id: String,
    val english: String,
    val khmer: String,
    val phonetic: String,
)

data class VehicleRentalTier(
    val id: String,
    val name: String,
    val priceRange: String,
    val models: String,
    val bestFor: String,
    val depositNote: String,
)

data class MotorbikeRentalGuide(
    val city: String,
    val priceRange: String,
    val bikes: String,
    val areaTip: String,
    val depositTip: String,
    val searchLat: Double,
    val searchLng: Double,
)

enum class ExpenseTier(val label: String, val subtitle: String) {
    BUDGET("Low", "Budget"),
    NORMAL("Normal", "Standard"),
    PREMIUM("High", "Premium"),
}

data class CategoryPriceGuide(
    val category: String,
    val unitLabel: String,
    val budgetUsd: Int,
    val normalUsd: Int,
    val premiumUsd: Int,
    val budgetNote: String,
    val normalNote: String,
    val premiumNote: String,
) {
    fun amountFor(tier: ExpenseTier): Int = when (tier) {
        ExpenseTier.BUDGET -> budgetUsd
        ExpenseTier.NORMAL -> normalUsd
        ExpenseTier.PREMIUM -> premiumUsd
    }
}

object CambodiaEssentialsData {

    val emergencyContacts: List<EmergencyContact> = listOf(
        EmergencyContact(
            id = "police",
            title = "Police",
            number = "117",
            note = "National emergency police",
            isUrgent = true,
        ),
        EmergencyContact(
            id = "ambulance",
            title = "Ambulance",
            number = "119",
            note = "Medical emergency dispatch",
            isUrgent = true,
        ),
        EmergencyContact(
            id = "fire",
            title = "Fire & Rescue",
            number = "118",
            note = "Fire, smoke, or rescue help",
            isUrgent = true,
        ),
        EmergencyContact(
            id = "tourist_hotline",
            title = "Tourist Police 24/7",
            number = "016 654 736",
            note = "General visitor help line",
        ),
        EmergencyContact(
            id = "rapid_response",
            title = "Foreigner Rapid Help",
            number = "031 201 2345",
            note = "24/7 rapid response team",
        ),
        EmergencyContact(
            id = "pp_tourist",
            title = "Phnom Penh Tourist Police",
            number = "012 942 484",
            note = "Street 598 office",
        ),
        EmergencyContact(
            id = "sr_tourist",
            title = "Siem Reap Tourist Police",
            number = "012 402 424",
            note = "Near Angkor ticket booths",
        ),
    )

    val emergencyPhrases: List<EmergencyKhmerPhrase> = listOf(
        EmergencyKhmerPhrase(
            id = "help",
            english = "Please help me",
            khmer = "សូមជួយខ្ញុំផង",
            phonetic = "Som chuoy khnhom phong",
        ),
        EmergencyKhmerPhrase(
            id = "ambulance",
            english = "Please call an ambulance",
            khmer = "សូមហៅឡានពេទ្យ",
            phonetic = "Som hau lan pet",
        ),
        EmergencyKhmerPhrase(
            id = "hospital",
            english = "Take me to the nearest hospital",
            khmer = "សូមជូនខ្ញុំទៅមន្ទីរពេទ្យជិតបំផុត",
            phonetic = "Som choun khnhom tov monti pet chet bamphot",
        ),
        EmergencyKhmerPhrase(
            id = "police",
            english = "Please call the police",
            khmer = "សូមហៅប៉ូលិស",
            phonetic = "Som hau polis",
        ),
        EmergencyKhmerPhrase(
            id = "lost",
            english = "I am lost, please help",
            khmer = "ខ្ញុំវង្វេងផ្លូវហើយ សូមជួយផង",
            phonetic = "Khnhom vongveng phlov haey, som chuoy phong",
        ),
    )

    val vehicleTiers: List<VehicleRentalTier> = listOf(
        VehicleRentalTier(
            id = "scooter",
            name = "Automatic Scooter",
            priceRange = "$6 to $10 / day",
            models = "Honda Click 125i, Scoopy, Beat",
            bestFor = "Towns, Kampot coast, Siem Reap roads",
            depositNote = "$50 to $100 cash or copy of ID",
        ),
        VehicleRentalTier(
            id = "semiauto",
            name = "Semi-Auto Bike",
            priceRange = "$5 to $7 / day",
            models = "Honda Dream 125, Wave",
            bestFor = "Budget riders, steep hills, easy repair anywhere",
            depositNote = "$50 cash deposit",
        ),
        VehicleRentalTier(
            id = "dirt",
            name = "Adventure / Dirt Bike",
            priceRange = "$18 to $28 / day",
            models = "Honda XR150L, CRF250L",
            bestFor = "Khnang Phsa, Cardamom trails, Mondulkiri",
            depositNote = "$100 to $200 cash + gear check",
        ),
        VehicleRentalTier(
            id = "car_tuktuk",
            name = "Tuk-Tuk or Private Car",
            priceRange = "$20 to $65 / day",
            models = "PassApp Tuk-Tuk, Camry, Alphard Van",
            bestFor = "Groups, family comfort, highway transfers",
            depositNote = "No deposit needed with driver",
        ),
    )

    val motorbikeRentals: List<MotorbikeRentalGuide> = listOf(
        MotorbikeRentalGuide(
            city = "Kampot",
            priceRange = "$5 to $12 / day",
            bikes = "Honda Dream, Honda Click 125cc, PCX",
            areaTip = "Best base for riding to Bokor Mountain, Kep Crab Market, and pepper farms.",
            depositTip = "Cash deposit accepted at most riverside rental shops.",
            searchLat = 10.6104,
            searchLng = 104.1815,
        ),
        MotorbikeRentalGuide(
            city = "Siem Reap",
            priceRange = "$7 to $15 / day",
            bikes = "Honda Scoopy, Click, PCX, e-bikes",
            areaTip = "Many shops near Pub Street drop bikes straight at your hotel.",
            depositTip = "Bring hotel booking + cash deposit instead of passport.",
            searchLat = 13.3633,
            searchLng = 103.8564,
        ),
        MotorbikeRentalGuide(
            city = "Phnom Penh",
            priceRange = "$8 to $15 / day",
            bikes = "Honda Click, Vario, PCX 150cc, XR150",
            areaTip = "Trusted expat shops near BKK1 and Riverside offer helmets and phone mounts.",
            depositTip = "Monthly rates drop to $65 to $110 for longer stays.",
            searchLat = 11.5564,
            searchLng = 104.9282,
        ),
        MotorbikeRentalGuide(
            city = "Koh Kong",
            priceRange = "$7 to $12 / day",
            bikes = "Semi-auto scooter (XR 150cc dirt bike $20 to $28)",
            areaTip = "Ask guesthouses near the bridge for Tatai Waterfall and mangrove rides.",
            depositTip = "Fill a full tank in town before heading into the mountains.",
            searchLat = 11.6153,
            searchLng = 102.9838,
        ),
        MotorbikeRentalGuide(
            city = "Mondulkiri",
            priceRange = "$8 to $18 / day",
            bikes = "Honda Wave, XR150L for red dirt trails",
            areaTip = "Sen Monorom shops rent bikes for Bou Sra Waterfall and Pine Forest.",
            depositTip = "Check tire tread carefully during green season (June to Oct).",
            searchLat = 12.4558,
            searchLng = 107.1881,
        ),
        MotorbikeRentalGuide(
            city = "Kep",
            priceRange = "$6 to $10 / day",
            bikes = "Honda Scoopy, Click 125cc",
            areaTip = "Easy flat loops around Kep National Park and coastal sunset roads.",
            depositTip = "Most resorts rent directly to guests with zero paperwork.",
            searchLat = 10.4829,
            searchLng = 104.3167,
        ),
    )

    val ridingTips: List<String> = listOf(
        "Avoid leaving your original passport. Offer a cash deposit + photo copy instead.",
        "Take a 20-second video of scratches, brakes, horn, and lights before riding off.",
        "Wear a helmet at all times and carry small Riel notes (5,000៛ to 20,000៛) for fuel.",
        "Check travel insurance: bikes over 125cc require a valid motorcycle license / IDP.",
    )

    val foodGuide = CategoryPriceGuide(
        category = "Food",
        unitLabel = "per person / day",
        budgetUsd = 8,
        normalUsd = 18,
        premiumUsd = 42,
        budgetNote = "Street stalls, rice dishes, iced coffee ($1.50 to $3 a meal)",
        normalNote = "Local cafes, Khmer restaurants, seafood ($4 to $8 a meal)",
        premiumNote = "Rooftop dining, boutique restaurants, cocktails ($12 to $25+ a meal)",
    )

    val hotelGuide = CategoryPriceGuide(
        category = "Hotel",
        unitLabel = "per room / night",
        budgetUsd = 12,
        normalUsd = 38,
        premiumUsd = 115,
        budgetNote = "Hostels, clean fan guesthouses, basic bungalow",
        normalNote = "AC boutique hotel, pool, breakfast included",
        premiumNote = "4 to 5-star resort, river or island beachfront villa",
    )

    val transportGuide = CategoryPriceGuide(
        category = "Transport",
        unitLabel = "per person / day",
        budgetUsd = 8,
        normalUsd = 18,
        premiumUsd = 55,
        budgetNote = "Shared bus, PassApp tuk-tuk, basic scooter ($5 to $8/day)",
        normalNote = "Minivan, newer scooter ($10 to $15/day), day tuk-tuk",
        premiumNote = "Private AC car/taxi, dirt bike ($25+/day), domestic flight",
    )
}
