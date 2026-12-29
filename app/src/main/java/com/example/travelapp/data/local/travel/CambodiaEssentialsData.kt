package com.example.travelapp.data.local.travel

data class EmergencyContact(
    val id: String,
    val title: String,
    val number: String,
    val note: String,
    val isUrgent: Boolean = false,
    val province: String = "National",
    val category: String = "Emergency", // Emergency | Police | Hospital
)

enum class PhraseCategory(val label: String) {
    ALL("All"),
    EMERGENCY("Emergency"),
    MOTORBIKE("Motorbike"),
    DIRECTIONS("Directions"),
    DAILY("Daily"),
}

data class EmergencyKhmerPhrase(
    val id: String,
    val english: String,
    val khmer: String,
    val phonetic: String,
    val category: PhraseCategory = PhraseCategory.EMERGENCY,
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

data class MotorbikeRentalShop(
    val id: String,
    val province: String,
    val name: String,
    val address: String,
    val phone: String?,
    val bikes: String,
    val dailyPrice: String,
    val note: String,
    val latitude: Double,
    val longitude: Double,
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

    /**
     * Real, verified Cambodia emergency lines, Tourism Police, and major provincial hospitals.
     */
    val emergencyContacts: List<EmergencyContact> = listOf(
        // Urgent National Hotlines
        EmergencyContact(
            id = "police",
            title = "Police",
            number = "117",
            note = "National emergency police",
            isUrgent = true,
            province = "National",
            category = "Emergency",
        ),
        EmergencyContact(
            id = "ambulance",
            title = "Ambulance",
            number = "119",
            note = "National SAMU ambulance",
            isUrgent = true,
            province = "National",
            category = "Emergency",
        ),
        EmergencyContact(
            id = "fire",
            title = "Fire & Rescue",
            number = "118",
            note = "Fire, smoke, or rescue help",
            isUrgent = true,
            province = "National",
            category = "Emergency",
        ),

        // National Support & Tourism Police
        EmergencyContact(
            id = "tourist_hotline",
            title = "Tourism Police Hotline",
            number = "016 654 736",
            note = "National 24/7 visitor support",
            province = "National",
            category = "Police",
        ),
        EmergencyContact(
            id = "rapid_response",
            title = "Foreigner Rapid Response",
            number = "031 201 2345",
            note = "Official 24/7 rapid response team",
            province = "National",
            category = "Police",
        ),
        EmergencyContact(
            id = "immigration",
            title = "Dept. of Immigration",
            number = "068 386 699",
            note = "Lost passport & visa inquiries",
            province = "National",
            category = "Police",
        ),

        // Phnom Penh
        EmergencyContact(
            id = "pp_tourist",
            title = "Phnom Penh Tourist Police",
            number = "012 942 484",
            note = "Street 598, Phnom Penh",
            province = "Phnom Penh",
            category = "Police",
        ),
        EmergencyContact(
            id = "pp_royal",
            title = "Royal Phnom Penh Hospital",
            number = "023 991 000",
            note = "24/7 private emergency & ambulance",
            province = "Phnom Penh",
            category = "Hospital",
        ),
        EmergencyContact(
            id = "pp_calmette",
            title = "Calmette Hospital",
            number = "023 724 891",
            note = "Public hospital / SAMU ambulance",
            province = "Phnom Penh",
            category = "Hospital",
        ),
        EmergencyContact(
            id = "pp_isos",
            title = "International SOS Clinic",
            number = "023 216 911",
            note = "International medical clinic",
            province = "Phnom Penh",
            category = "Hospital",
        ),
        EmergencyContact(
            id = "pp_raffles",
            title = "Raffles Medical Center",
            number = "023 218 393",
            note = "English-speaking urgent care",
            province = "Phnom Penh",
            category = "Hospital",
        ),

        // Siem Reap
        EmergencyContact(
            id = "sr_tourist",
            title = "Siem Reap Tourist Police",
            number = "012 402 424",
            note = "Near Angkor ticket booking center",
            province = "Siem Reap",
            category = "Police",
        ),
        EmergencyContact(
            id = "sr_royal_angkor",
            title = "Royal Angkor Int'l Hospital",
            number = "063 761 888",
            note = "24-hour emergency & trauma care",
            province = "Siem Reap",
            category = "Hospital",
        ),
        EmergencyContact(
            id = "sr_ahc",
            title = "Angkor Hospital for Children",
            number = "063 963 409",
            note = "Pediatric care in Siem Reap",
            province = "Siem Reap",
            category = "Hospital",
        ),
        EmergencyContact(
            id = "sr_provincial",
            title = "Siem Reap Provincial Hospital",
            number = "063 963 035",
            note = "Provincial public referral hospital",
            province = "Siem Reap",
            category = "Hospital",
        ),

        // Sihanoukville
        EmergencyContact(
            id = "shv_iuh",
            title = "Int'l University Hospital",
            number = "034 934 911",
            note = "Sihanoukville mainland hospital",
            province = "Sihanoukville",
            category = "Hospital",
        ),
        EmergencyContact(
            id = "shv_bih",
            title = "BIH Sihanoukville Hospital",
            number = "034 933 111",
            note = "Emergency & urgent medical care",
            province = "Sihanoukville",
            category = "Hospital",
        ),

        // Kampot
        EmergencyContact(
            id = "kp_hospital",
            title = "Kampot Referral Hospital",
            number = "033 932 333",
            note = "Provincial public referral hospital",
            province = "Kampot",
            category = "Hospital",
        ),

        // Battambang
        EmergencyContact(
            id = "btb_tourist",
            title = "Battambang Tourist Police",
            number = "097 778 0014",
            note = "Provincial traveler assistance",
            province = "Battambang",
            category = "Police",
        ),
        EmergencyContact(
            id = "btb_world_mate",
            title = "World Mate Emergency Hospital",
            number = "053 952 822",
            note = "Trauma & emergency care (Handa)",
            province = "Battambang",
            category = "Hospital",
        ),

        // Koh Kong
        EmergencyContact(
            id = "kk_tourist",
            title = "Koh Kong Tourist Police",
            number = "097 778 0009",
            note = "Provincial traveler assistance",
            province = "Koh Kong",
            category = "Police",
        ),
        EmergencyContact(
            id = "kk_hospital",
            title = "Koh Kong Referral Hospital",
            number = "016 300 119",
            note = "Smach Mean Chey, Khemarak Phoumin",
            province = "Koh Kong",
            category = "Hospital",
        ),

        // Mondulkiri
        EmergencyContact(
            id = "mdk_tourist",
            title = "Mondulkiri Tourist Police",
            number = "097 778 0022",
            note = "Sen Monorom traveler assistance",
            province = "Mondulkiri",
            category = "Police",
        ),
    )

    val emergencyPhrases: List<EmergencyKhmerPhrase> = listOf(
        // Emergency
        EmergencyKhmerPhrase(
            id = "help",
            english = "Please help me",
            khmer = "សូមជួយខ្ញុំផង",
            phonetic = "Som chuoy khnhom phong",
            category = PhraseCategory.EMERGENCY,
        ),
        EmergencyKhmerPhrase(
            id = "ambulance",
            english = "Please call an ambulance",
            khmer = "សូមហៅឡានពេទ្យ",
            phonetic = "Som hau lan pet",
            category = PhraseCategory.EMERGENCY,
        ),
        EmergencyKhmerPhrase(
            id = "hospital",
            english = "Take me to the nearest hospital",
            khmer = "សូមជូនខ្ញុំទៅមន្ទីរពេទ្យជិតបំផុត",
            phonetic = "Som choun khnhom tov monti pet chet bamphot",
            category = PhraseCategory.EMERGENCY,
        ),
        EmergencyKhmerPhrase(
            id = "police",
            english = "Please call the police",
            khmer = "សូមហៅប៉ូលិស",
            phonetic = "Som hau polis",
            category = PhraseCategory.EMERGENCY,
        ),
        EmergencyKhmerPhrase(
            id = "accident",
            english = "I had an accident",
            khmer = "ខ្ញុំមានគ្រោះថ្នាក់ចរាចរណ៍",
            phonetic = "Khnhom mean kruos thnak chorachor",
            category = PhraseCategory.EMERGENCY,
        ),
        EmergencyKhmerPhrase(
            id = "passport",
            english = "I lost my passport",
            khmer = "ខ្ញុំបាត់លិខិតឆ្លងដែនហើយ",
            phonetic = "Khnhom bat likhet chhlong daen haey",
            category = PhraseCategory.EMERGENCY,
        ),
        EmergencyKhmerPhrase(
            id = "pharmacy",
            english = "Where is the nearest pharmacy?",
            khmer = "តើឱសថស្ថាននៅឯណា?",
            phonetic = "Tae osoth sthan nov ae na?",
            category = PhraseCategory.EMERGENCY,
        ),

        // Motorbike
        EmergencyKhmerPhrase(
            id = "flat_tire",
            english = "I have a flat tire, please fix it",
            khmer = "កង់ម៉ូតូខ្ញុំធ្លាយហើយ សូមជួយប៉ះផង",
            phonetic = "Kong moto khnhom thleay haey, som chuoy pah phong",
            category = PhraseCategory.MOTORBIKE,
        ),
        EmergencyKhmerPhrase(
            id = "fuel",
            english = "Please fill up the petrol tank",
            khmer = "សូមចាក់សាំងពេញ",
            phonetic = "Som chak sang penh",
            category = PhraseCategory.MOTORBIKE,
        ),
        EmergencyKhmerPhrase(
            id = "rent_price",
            english = "How much to rent per day?",
            khmer = "ជួលមួយថ្ងៃប៉ុន្មាន?",
            phonetic = "Chuol muoy thngai ponman?",
            category = PhraseCategory.MOTORBIKE,
        ),
        EmergencyKhmerPhrase(
            id = "cash_deposit",
            english = "Can I leave a cash deposit instead?",
            khmer = "ខ្ញុំអាចដាក់ប្រាក់កក់ជំនួសបានទេ?",
            phonetic = "Khnhom ach dak prak kok chomnuos ban te?",
            category = PhraseCategory.MOTORBIKE,
        ),
        EmergencyKhmerPhrase(
            id = "helmet",
            english = "Please give me a helmet",
            khmer = "សូមឲ្យខ្ញុំមួកសុវត្ថិភាពមួយ",
            phonetic = "Som aoy khnhom muok sovattheapheap muoy",
            category = PhraseCategory.MOTORBIKE,
        ),
        EmergencyKhmerPhrase(
            id = "bike_broken",
            english = "My motorbike broke down",
            khmer = "ម៉ូតូខ្ញុំខូចហើយ",
            phonetic = "Moto khnhom khoch haey",
            category = PhraseCategory.MOTORBIKE,
        ),

        // Directions
        EmergencyKhmerPhrase(
            id = "lost",
            english = "I am lost, please help",
            khmer = "ខ្ញុំវង្វេងផ្លូវហើយ សូមជួយផង",
            phonetic = "Khnhom vongveng phlov haey, som chuoy phong",
            category = PhraseCategory.DIRECTIONS,
        ),
        EmergencyKhmerPhrase(
            id = "go_here",
            english = "Please take me to this address",
            khmer = "សូមជូនខ្ញុំទៅអាសយដ្ឋាននេះ",
            phonetic = "Som choun khnhom tov asayathan nih",
            category = PhraseCategory.DIRECTIONS,
        ),
        EmergencyKhmerPhrase(
            id = "toilet",
            english = "Where is the restroom?",
            khmer = "តើបន្ទប់ទឹកនៅឯណា?",
            phonetic = "Tae bontub teuk nov ae na?",
            category = PhraseCategory.DIRECTIONS,
        ),
        EmergencyKhmerPhrase(
            id = "stop_here",
            english = "Please stop here",
            khmer = "សូមឈប់នៅទីនេះ",
            phonetic = "Som chhob nov ti nih",
            category = PhraseCategory.DIRECTIONS,
        ),

        // Daily
        EmergencyKhmerPhrase(
            id = "how_much",
            english = "How much is this?",
            khmer = "នេះតម្លៃប៉ុន្មាន?",
            phonetic = "Nih tomlai ponman?",
            category = PhraseCategory.DAILY,
        ),
        EmergencyKhmerPhrase(
            id = "thank_you",
            english = "Thank you very much",
            khmer = "អរគុណច្រើន",
            phonetic = "Orkun chraen",
            category = PhraseCategory.DAILY,
        ),
        EmergencyKhmerPhrase(
            id = "excuse_me",
            english = "Sorry / Excuse me",
            khmer = "សុំទោស",
            phonetic = "Som tos",
            category = PhraseCategory.DAILY,
        ),
        EmergencyKhmerPhrase(
            id = "english",
            english = "Do you speak English?",
            khmer = "តើអ្នកចេះនិយាយភាសាអង់គ្លេសទេ?",
            phonetic = "Tae neak cheh niyeay pheasa ongle te?",
            category = PhraseCategory.DAILY,
        ),
        EmergencyKhmerPhrase(
            id = "write_price",
            english = "Please write the price down",
            khmer = "សូមសរសេរតម្លៃឲ្យខ្ញុំមើល",
            phonetic = "Som sose tomlai aoy khnhom meul",
            category = PhraseCategory.DAILY,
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

    /**
     * Real, verified motorbike rental shops by province.
     */
    val rentalShops: List<MotorbikeRentalShop> = listOf(
        // Phnom Penh
        MotorbikeRentalShop(
            id = "pp_victory",
            province = "Phnom Penh",
            name = "Victory Motorbike",
            address = "#76, Street 172, Sangkat Phsar Thmei 3, Daun Penh",
            phone = "+855 12 800 649",
            bikes = "Scooters, semi-auto, touring & long-trip prep",
            dailyPrice = "From $8 / day",
            note = "Long-standing shop; WhatsApp also on +855 16 904 400.",
            latitude = 11.5649,
            longitude = 104.9228,
        ),

        // Siem Reap
        MotorbikeRentalShop(
            id = "sr_khmer_kruisers",
            province = "Siem Reap",
            name = "Khmer Kruisers",
            address = "Funky Lane St, Steong Thmey, Svay Dangkum",
            phone = "+855 69 996 988",
            bikes = "Honda Airblade, Click, Vario (automatic)",
            dailyPrice = "From $8 / day",
            note = "English-speaking staff, well-maintained scooters.",
            latitude = 13.3563,
            longitude = 103.8515,
        ),
        MotorbikeRentalShop(
            id = "sr_two_wheels",
            province = "Siem Reap",
            name = "Two Wheels Cambodia",
            address = "Siem Reap (appointment recommended)",
            phone = "+855 70 800 810",
            bikes = "Dirt bikes, off-road gear & trail tours",
            dailyPrice = "Ask for quote",
            note = "WhatsApp / Telegram: +855 12 729 215.",
            latitude = 13.3633,
            longitude = 103.8564,
        ),
        MotorbikeRentalShop(
            id = "sr_cma",
            province = "Siem Reap",
            name = "Cambodia Motorbike Adventures",
            address = "Siem Reap City",
            phone = "+855 12 402 204",
            bikes = "Adventure & dirt bikes for multi-day routes",
            dailyPrice = "Ask for quote",
            note = "Guided & self-ride options across northern Cambodia.",
            latitude = 13.3671,
            longitude = 103.8620,
        ),

        // Kampot
        MotorbikeRentalShop(
            id = "kp_trakana",
            province = "Kampot",
            name = "Trakana Motor Rental",
            address = "Trakana Guesthouse, near Old Town, Kampot",
            phone = "+855 11 774 168",
            bikes = "Automatic scooters for town & Bokor Mountain",
            dailyPrice = "From $6 / day",
            note = "Alt line: +855 69 400 928. Transparent policies.",
            latitude = 10.6085,
            longitude = 104.1818,
        ),
        MotorbikeRentalShop(
            id = "kp_monika",
            province = "Kampot",
            name = "Monika Motor Rental",
            address = "10 Street 714, Kampot",
            phone = "+855 15 252 191",
            bikes = "Standard automatic & semi-auto scooters",
            dailyPrice = "From $5 / day",
            note = "Convenient central location with daily hours.",
            latitude = 10.6098,
            longitude = 104.1830,
        ),

        // Sihanoukville
        MotorbikeRentalShop(
            id = "shv_any",
            province = "Sihanoukville",
            name = "Any Motorbike Rental",
            address = "Ochheuteal Street, Sangkat 4, Sihanoukville",
            phone = "+855 97 323 2323",
            bikes = "Scooters & city motorbikes",
            dailyPrice = "From $7 / day",
            note = "Alt line: +855 97 944 6446.",
            latitude = 10.6108,
            longitude = 103.5262,
        ),

        // Battambang
        MotorbikeRentalShop(
            id = "btb_adventure",
            province = "Battambang",
            name = "The Adventure Bike",
            address = "Battambang Town",
            phone = "+855 89 747 717",
            bikes = "Motorbikes, mountain bikes & countryside rides",
            dailyPrice = "From $7 / day",
            note = "Locally owned; guided tours available.",
            latitude = 13.0957,
            longitude = 103.2022,
        ),
        MotorbikeRentalShop(
            id = "btb_soksabike",
            province = "Battambang",
            name = "Soksabike Rentals",
            address = "Street 1.5 (inside Kinyei Coffeehouse), Battambang",
            phone = "+855 17 860 003",
            bikes = "Bicycles & mountain bikes (check scooter options)",
            dailyPrice = "Ask for quote",
            note = "Well-known social enterprise bike shop.",
            latitude = 13.0992,
            longitude = 103.1995,
        ),

        // Kep
        MotorbikeRentalShop(
            id = "kep_rith",
            province = "Kep",
            name = "Rith Travel & Tours",
            address = "Crab Market area, Kep",
            phone = null,
            bikes = "Scooter hire & local transport",
            dailyPrice = "From $6 / day",
            note = "Walk-in desk near Kep Crab Market.",
            latitude = 10.4832,
            longitude = 104.2947,
        ),

        // Mondulkiri
        MotorbikeRentalShop(
            id = "mdk_kiri",
            province = "Mondulkiri",
            name = "Kiri Adventures",
            address = "Sen Monorom, Mondulkiri",
            phone = null,
            bikes = "Dirt bikes, semi-auto & scooters",
            dailyPrice = "From $8 / day",
            note = "Book in person or via kiriadventures.com.",
            latitude = 12.4558,
            longitude = 107.1881,
        ),
        MotorbikeRentalShop(
            id = "mdk_greenhouse",
            province = "Mondulkiri",
            name = "The Green House Bar & Retreat",
            address = "Sen Monorom, Mondulkiri",
            phone = null,
            bikes = "Small scooters (~$7/day) & Baja 250cc (~$30/day)",
            dailyPrice = "$7 to $30 / day",
            note = "Popular stop for red-dirt highland trails.",
            latitude = 12.4590,
            longitude = 107.1845,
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
