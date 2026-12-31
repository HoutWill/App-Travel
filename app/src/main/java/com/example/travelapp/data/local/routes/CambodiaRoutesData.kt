package com.example.travelapp.data.local.routes

import com.example.travelapp.core.common.DistanceFormatter
import com.example.travelapp.domain.model.CityRoute
import com.example.travelapp.domain.model.TransportMode
import com.example.travelapp.domain.model.TransportOption
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlin.math.roundToInt

data class CityMeta(
    val name: String,
    val provinceId: Long,
    val tagline: String,
    val latitude: Double,
    val longitude: Double,
)

/**
 * Curated offline Cambodia intercity route guide with real transport distinctions:
 * Normal Bus (daytime AC coach), Sleeper Bus (overnight bed), Express Van, Motorbike,
 * Speed Boat, Private Taxi, and Flight — plus automatic 2-leg transfers via Phnom Penh.
 */
object CambodiaRoutesData {
    val cityMetaList: List<CityMeta> = listOf(
        CityMeta("Phnom Penh", 2L, "Capital & transit hub", 11.5564, 104.9282),
        CityMeta("Siem Reap", 1L, "Angkor temples & night market", 13.3633, 103.8564),
        CityMeta("Kampong Speu", 11L, "Khnang Phsa & Aural peaks", 11.4533, 104.5209),
        CityMeta("Kampot", 4L, "Bokor, river & pepper farms", 10.6104, 104.1815),
        CityMeta("Kep", 5L, "Crab market & calm coast", 10.4829, 104.3167),
        CityMeta("Sihanoukville", 3L, "Expressway & ferry piers", 10.6275, 103.5221),
        CityMeta("Koh Rong", 3L, "White sand islands & reefs", 10.7136, 103.2414),
        CityMeta("Koh Kong", 12L, "Cardamom jungle & waterfalls", 11.6153, 102.9838),
        CityMeta("Battambang", 6L, "Bamboo train & heritage town", 13.0957, 103.2022),
        CityMeta("Kratie", 8L, "Mekong sunset & dolphins", 12.4881, 106.0188),
        CityMeta("Mondulkiri", 7L, "Cool hills & Bou Sra falls", 12.4558, 107.1881),
        CityMeta("Ratanakiri", 9L, "Yeak Laom crater lake", 13.7394, 106.9873),
    )

    val cities: List<String> = cityMetaList.map { it.name }

    fun metaFor(city: String): CityMeta =
        cityMetaList.firstOrNull { it.name.equals(city, ignoreCase = true) } ?: cityMetaList.first()

    private val oneWayRoutes = listOf(
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kampong Speu",
            distanceKm = 85,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "2 hr", "$5 to $8", 5.0, "Leaves from Phsar Depo toward Oral District.", operators = "Local Express Vans", maxPriceUsd = 8.0, durationMinutes = 120),
                TransportOption(TransportMode.MOTORBIKE, "2.5 hr", "$8 to $15", 8.0, "Bike + fuel. Popular ride to Khnang Phsa and Aural trailheads.", operators = "Self-ride", maxPriceUsd = 15.0, durationMinutes = 150, isPerVehicle = true),
                TransportOption(TransportMode.TAXI, "1.8 hr", "$35 to $50", 35.0, "Easy for groups carrying camping tents.", operators = "Private car / SUV", maxPriceUsd = 50.0, durationMinutes = 108, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Siem Reap",
            distanceKm = 320,
            options = listOf(
                TransportOption(TransportMode.BUS, "6 hr", "$11 to $16", 11.0, "Daytime AC coach with big luggage bay and rest stops.", operators = "Giant Ibis, Mekong Express", maxPriceUsd = 16.0, durationMinutes = 360),
                TransportOption(TransportMode.SLEEPER_BUS, "6 to 7 hr", "$15 to $20", 15.0, "Overnight lie-flat bed (10pm-11pm departure). Saves a hotel night.", operators = "Giant Ibis Night, Larryta, VET", maxPriceUsd = 20.0, durationMinutes = 390),
                TransportOption(TransportMode.MINIVAN, "5.5 hr", "$12 to $16", 12.0, "Faster 11-15 seat van with frequent hourly departures.", operators = "Larryta Express, Seila Angkor", maxPriceUsd = 16.0, durationMinutes = 330),
                TransportOption(TransportMode.TAXI, "5 hr", "$75 to $95", 75.0, "Private AC car for up to 4 people, stop anywhere.", operators = "Private driver", maxPriceUsd = 95.0, durationMinutes = 300, isPerVehicle = true),
                TransportOption(TransportMode.FLIGHT, "45 min", "$55 to $110", 55.0, "Fastest hop straight into SAI airport.", operators = "Cambodia Angkor Air", maxPriceUsd = 110.0, durationMinutes = 45),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kampot",
            distanceKm = 150,
            options = listOf(
                TransportOption(TransportMode.BUS, "3.5 hr", "$7 to $10", 7.0, "Comfortable daytime AC bus with luggage storage.", operators = "Giant Ibis, Sorya", maxPriceUsd = 10.0, durationMinutes = 210),
                TransportOption(TransportMode.MINIVAN, "3 hr", "$8 to $12", 8.0, "Frequent morning departures along smooth National Road 3.", operators = "Larryta, VET Express", maxPriceUsd = 12.0, durationMinutes = 180),
                TransportOption(TransportMode.MOTORBIKE, "3.5 hr", "$10 to $16", 10.0, "Bike + fuel. Smooth straight highway to Kampot river.", operators = "Self-ride", maxPriceUsd = 16.0, durationMinutes = 210, isPerVehicle = true),
                TransportOption(TransportMode.TAXI, "2.5 hr", "$45 to $60", 45.0, "Easy door-to-door trip for couples or families.", operators = "Private driver", maxPriceUsd = 60.0, durationMinutes = 150, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kep",
            distanceKm = 165,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "3.5 hr", "$9 to $13", 9.0, "Direct vans stop near Kep Crab Market.", operators = "VET, Kampot Express", maxPriceUsd = 13.0, durationMinutes = 210),
                TransportOption(TransportMode.TAXI, "3 hr", "$50 to $65", 50.0, "Great for families or small groups.", operators = "Private driver", maxPriceUsd = 65.0, durationMinutes = 180, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Kampot",
            toCity = "Kep",
            distanceKm = 25,
            options = listOf(
                TransportOption(TransportMode.MOTORBIKE, "35 min", "$5 to $10", 5.0, "Day rental. Best coastal ride past salt fields.", operators = "Self-ride", maxPriceUsd = 10.0, durationMinutes = 35, isPerVehicle = true),
                TransportOption(TransportMode.MINIVAN, "40 min", "$3 to $5", 3.0, "Runs several times daily between both towns.", operators = "Local vans", maxPriceUsd = 5.0, durationMinutes = 40),
                TransportOption(TransportMode.TAXI, "35 min", "$10 to $15", 10.0, "Tuk-tuk or car along coastal Road 33.", operators = "PassApp / Private", maxPriceUsd = 15.0, durationMinutes = 35, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Sihanoukville",
            distanceKm = 210,
            options = listOf(
                TransportOption(TransportMode.BUS, "3 hr", "$10 to $15", 10.0, "Uses the expressway — fast and smooth for big bags.", operators = "VET, Larryta, Giant Ibis", maxPriceUsd = 15.0, durationMinutes = 180),
                TransportOption(TransportMode.MINIVAN, "2.5 hr", "$12 to $16", 12.0, "Drops close to Serendipity ferry pier.", operators = "Seila, Larryta Express", maxPriceUsd = 16.0, durationMinutes = 150),
                TransportOption(TransportMode.TAXI, "2.5 hr", "$55 to $75", 55.0, "Expressway toll may be extra (~$12).", operators = "Private driver", maxPriceUsd = 75.0, durationMinutes = 150, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Sihanoukville",
            toCity = "Koh Rong",
            distanceKm = 26,
            options = listOf(
                TransportOption(TransportMode.FERRY, "45 min", "$12.50 to $14", 12.5, "Speed ferries leave from Serendipity Pier (~$25 to $28 open return).", operators = "Buva Sea, Speed Ferry Cambodia", maxPriceUsd = 14.0, durationMinutes = 45),
            ),
        ),
        CityRoute(
            fromCity = "Kampot",
            toCity = "Sihanoukville",
            distanceKm = 100,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "2 hr", "$8 to $11", 8.0, "Direct morning vans connect to island boats.", operators = "VET, Ekareach", maxPriceUsd = 11.0, durationMinutes = 120),
                TransportOption(TransportMode.MOTORBIKE, "2.2 hr", "$8 to $14", 8.0, "Bike + fuel. Scenic road past Bokor foothills.", operators = "Self-ride", maxPriceUsd = 14.0, durationMinutes = 132, isPerVehicle = true),
                TransportOption(TransportMode.TAXI, "1.8 hr", "$35 to $45", 35.0, "Flexible pickup time straight to the pier.", operators = "Private driver", maxPriceUsd = 45.0, durationMinutes = 108, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Kampot",
            toCity = "Koh Rong",
            distanceKm = 126,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "3.2 hr", "$28 to $36", 28.0, "Combo van to pier plus speed ferry ticket.", operators = "BookMeBus / CamboTicket combo", maxPriceUsd = 36.0, durationMinutes = 192),
                TransportOption(TransportMode.TAXI, "2.8 hr", "$60 to $75", 60.0, "Private car to pier + boat tickets separate.", operators = "Private driver", maxPriceUsd = 75.0, durationMinutes = 168, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Sihanoukville",
            toCity = "Kep",
            distanceKm = 120,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "2.5 hr", "$9 to $13", 9.0, "Direct coastal van via Kampot town.", operators = "VET, Kampot Express", maxPriceUsd = 13.0, durationMinutes = 150),
                TransportOption(TransportMode.TAXI, "2.2 hr", "$40 to $55", 40.0, "Smooth private drive along the coast.", operators = "Private driver", maxPriceUsd = 55.0, durationMinutes = 132, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Siem Reap",
            toCity = "Battambang",
            distanceKm = 175,
            options = listOf(
                TransportOption(TransportMode.BUS, "3.5 hr", "$7 to $12", 7.0, "Easy daytime road across flat rice fields.", operators = "Mekong Express, Sorya", maxPriceUsd = 12.0, durationMinutes = 210),
                TransportOption(TransportMode.MINIVAN, "3 hr", "$9 to $13", 9.0, "Leaves every 1 to 2 hours from town.", operators = "VET, Larryta", maxPriceUsd = 13.0, durationMinutes = 180),
                TransportOption(TransportMode.MOTORBIKE, "3.5 hr", "$10 to $16", 10.0, "Bike + fuel. Flat rural highway with stops.", operators = "Self-ride", maxPriceUsd = 16.0, durationMinutes = 210, isPerVehicle = true),
                TransportOption(TransportMode.TAXI, "2.8 hr", "$45 to $60", 45.0, "Comfortable ride with photo stops.", operators = "Private driver", maxPriceUsd = 60.0, durationMinutes = 168, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Battambang",
            distanceKm = 290,
            options = listOf(
                TransportOption(TransportMode.BUS, "5.5 hr", "$9 to $14", 9.0, "Morning coaches beat afternoon traffic.", operators = "Mekong Express, Virak Buntham", maxPriceUsd = 14.0, durationMinutes = 330),
                TransportOption(TransportMode.SLEEPER_BUS, "6 hr", "$13 to $17", 13.0, "Overnight bed option arriving early morning.", operators = "Virak Buntham Night", maxPriceUsd = 17.0, durationMinutes = 360),
                TransportOption(TransportMode.MINIVAN, "5 hr", "$11 to $15", 11.0, "Drops in central Battambang town.", operators = "Larryta, Seila Angkor", maxPriceUsd = 15.0, durationMinutes = 300),
                TransportOption(TransportMode.TAXI, "4.5 hr", "$70 to $90", 70.0, "Private ride for groups and comfort.", operators = "Private driver", maxPriceUsd = 90.0, durationMinutes = 270, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kratie",
            distanceKm = 250,
            options = listOf(
                TransportOption(TransportMode.BUS, "6 hr", "$9 to $12", 9.0, "Budget-friendly daily morning seats.", operators = "Sorya, VET", maxPriceUsd = 12.0, durationMinutes = 360),
                TransportOption(TransportMode.MINIVAN, "5 hr", "$10 to $14", 10.0, "Riverfront drop-off near cafes.", operators = "Larryta, Vireak Buntham", maxPriceUsd = 14.0, durationMinutes = 300),
                TransportOption(TransportMode.TAXI, "4.5 hr", "$65 to $85", 65.0, "Private AC car along the Mekong.", operators = "Private driver", maxPriceUsd = 85.0, durationMinutes = 270, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Mondulkiri",
            distanceKm = 370,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "6.5 hr", "$13 to $17", 13.0, "Bring a light jacket for the cool hills.", operators = "VET, Kim Seng Express", maxPriceUsd = 17.0, durationMinutes = 390),
                TransportOption(TransportMode.SLEEPER_BUS, "7.5 hr", "$15 to $19", 15.0, "Night sleeper arrives cool early morning.", operators = "Virak Buntham Night", maxPriceUsd = 19.0, durationMinutes = 450),
                TransportOption(TransportMode.TAXI, "6 hr", "$90 to $120", 90.0, "Smooth scenic drive up the plateau.", operators = "Private driver", maxPriceUsd = 120.0, durationMinutes = 360, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Kratie",
            toCity = "Ratanakiri",
            distanceKm = 225,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "4.5 hr", "$10 to $14", 10.0, "Stops in Stung Treng along the way.", operators = "Local Express Vans", maxPriceUsd = 14.0, durationMinutes = 270),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Ratanakiri",
            distanceKm = 520,
            options = listOf(
                TransportOption(TransportMode.SLEEPER_BUS, "9.5 hr", "$16 to $22", 16.0, "Most popular way — saves a full day and hotel night.", operators = "Virak Buntham Night, Sorya", maxPriceUsd = 22.0, durationMinutes = 570),
                TransportOption(TransportMode.BUS, "9.5 hr", "$15 to $20", 15.0, "Daytime coach option along northeastern highway.", operators = "VET Express", maxPriceUsd = 20.0, durationMinutes = 570),
                TransportOption(TransportMode.MINIVAN, "8.5 hr", "$18 to $24", 18.0, "Early morning departure recommended.", operators = "Kim Seng Express", maxPriceUsd = 24.0, durationMinutes = 510),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Koh Kong",
            distanceKm = 270,
            options = listOf(
                TransportOption(TransportMode.BUS, "6 hr", "$10 to $14", 10.0, "Daily morning departures via NR48.", operators = "VET, Sorya", maxPriceUsd = 14.0, durationMinutes = 360),
                TransportOption(TransportMode.SLEEPER_BUS, "6.5 hr", "$14 to $18", 14.0, "Overnight bus for early Tatai waterfall trips.", operators = "Virak Buntham Night", maxPriceUsd = 18.0, durationMinutes = 390),
                TransportOption(TransportMode.MINIVAN, "5.5 hr", "$11 to $15", 11.0, "Easy access to Tatai & Cardamom trails.", operators = "Rith Mony, VET", maxPriceUsd = 15.0, durationMinutes = 330),
                TransportOption(TransportMode.MOTORBIKE, "6 hr", "$12 to $20", 12.0, "Bike + fuel. Winding Cardamom pass.", operators = "Self-ride", maxPriceUsd = 20.0, durationMinutes = 360, isPerVehicle = true),
                TransportOption(TransportMode.TAXI, "4.5 hr", "$65 to $85", 65.0, "Good for groups with camping gear.", operators = "Private driver", maxPriceUsd = 85.0, durationMinutes = 270, isPerVehicle = true),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Koh Rong",
            distanceKm = 236,
            options = listOf(
                TransportOption(TransportMode.BUS, "4.5 hr", "$32 to $40", 32.0, "Combo bus + speed ferry ticket to the island.", operators = "BookMeBus / CamboTicket", maxPriceUsd = 40.0, durationMinutes = 270),
                TransportOption(TransportMode.SLEEPER_BUS, "5.5 hr", "$34 to $42", 34.0, "Night bus to pier + morning speed ferry.", operators = "Virak Buntham + Buva Sea", maxPriceUsd = 42.0, durationMinutes = 330),
                TransportOption(TransportMode.TAXI, "4 hr", "$80 to $105", 80.0, "Private car to pier plus ferry ticket.", operators = "Private driver + boat", maxPriceUsd = 105.0, durationMinutes = 240, isPerVehicle = true),
            ),
        ),
    )

    fun cityForProvince(provinceName: String): String? =
        cities.firstOrNull { it.equals(provinceName, ignoreCase = true) }

    fun findRoute(fromCity: String, toCity: String): CityRoute? {
        if (fromCity.equals(toCity, ignoreCase = true)) return null
        val direct = findDirectRoute(fromCity, toCity)
        if (direct != null) return direct

        // Automatic 2-leg transfer via Phnom Penh so travelers never hit a dead end.
        if (!fromCity.equals("Phnom Penh", ignoreCase = true) &&
            !toCity.equals("Phnom Penh", ignoreCase = true)
        ) {
            val leg1 = findDirectRoute(fromCity, "Phnom Penh")
            val leg2 = findDirectRoute("Phnom Penh", toCity)
            if (leg1 != null && leg2 != null) {
                return buildTransferRoute(leg1, leg2, "Phnom Penh")
            }
        }
        return null
    }

    private fun findDirectRoute(fromCity: String, toCity: String): CityRoute? {
        val direct = oneWayRoutes.firstOrNull {
            it.fromCity.equals(fromCity, ignoreCase = true) &&
                it.toCity.equals(toCity, ignoreCase = true)
        }
        if (direct != null) return direct

        val reverse = oneWayRoutes.firstOrNull {
            it.fromCity.equals(toCity, ignoreCase = true) &&
                it.toCity.equals(fromCity, ignoreCase = true)
        }
        return reverse?.copy(fromCity = fromCity, toCity = toCity)
    }

    private val transferLegsByOption =
        ConcurrentHashMap<TransportOption, Pair<TransportOption, TransportOption>>()

    private fun buildTransferRoute(
        leg1: CityRoute,
        leg2: CityRoute,
        hub: String,
    ): CityRoute {
        val totalKm = leg1.distanceKm + leg2.distanceKm
        val combinedOptions = mutableListOf<TransportOption>()
        val seenLegPairs = mutableSetOf<Pair<TransportMode, TransportMode>>()

        fun fallbackOption(route: CityRoute, preferredMode: TransportMode): TransportOption? {
            val nonMotorbike = route.options.filter { it.mode != TransportMode.MOTORBIKE }
            return if (preferredMode == TransportMode.TAXI) {
                nonMotorbike.minByOrNull { it.minPriceUsd } ?: route.options.minByOrNull { it.minPriceUsd }
            } else {
                route.options.filter { !it.isPerVehicle }.minByOrNull { it.minPriceUsd }
                    ?: nonMotorbike.minByOrNull { it.minPriceUsd }
                    ?: route.options.minByOrNull { it.minPriceUsd }
            }
        }

        fun addCombinedOption(
            displayMode: TransportMode,
            o1: TransportOption,
            o2: TransportOption,
        ) {
            val pairKey = o1.mode to o2.mode
            if (!seenLegPairs.add(pairKey)) return
            val minP = o1.minPriceUsd + o2.minPriceUsd
            val maxP = o1.maxPriceUsd + o2.maxPriceUsd
            val mins = o1.durationMinutes + o2.durationMinutes + 45
            val hr = (mins / 60.0 * 10).roundToInt() / 10.0
            val isVeh = o1.isPerVehicle && o2.isPerVehicle
            val combined = TransportOption(
                mode = displayMode,
                duration = "$hr hr",
                priceUsdRange = "$${minP.toInt()} to $${maxP.toInt()}",
                minPriceUsd = minP,
                maxPriceUsd = maxP,
                durationMinutes = mins,
                isPerVehicle = isVeh,
                operators = "2-ticket transfer via $hub",
                tip = "Leg 1: ${o1.mode.label} (${o1.duration})  Leg 2: ${o2.mode.label} (${o2.duration}). Allow ~45 min transfer.",
            )
            transferLegsByOption[combined] = o1 to o2
            combinedOptions.add(combined)
        }

        listOf(TransportMode.BUS, TransportMode.SLEEPER_BUS, TransportMode.MINIVAN, TransportMode.TAXI).forEach { preferredMode ->
            val leg1Exact = leg1.options.firstOrNull { it.mode == preferredMode }
            val leg2Exact = leg2.options.firstOrNull { it.mode == preferredMode }
            // Only emit preferredMode when offered on at least one leg to avoid duplicate labels.
            if (leg1Exact == null && leg2Exact == null) return@forEach

            val o1 = leg1Exact ?: fallbackOption(leg1, preferredMode)
            val o2 = leg2Exact ?: fallbackOption(leg2, preferredMode)
            if (o1 != null && o2 != null) {
                addCombinedOption(preferredMode, o1, o2)
            }
        }

        if (combinedOptions.isEmpty()) {
            val o1 = leg1.options.minByOrNull { it.minPriceUsd }
            val o2 = leg2.options.minByOrNull { it.minPriceUsd }
            if (o1 != null && o2 != null) {
                addCombinedOption(o1.mode, o1, o2)
            }
        }

        return CityRoute(
            fromCity = leg1.fromCity,
            toCity = leg2.toCity,
            distanceKm = totalKm,
            options = combinedOptions.distinctBy { it.mode },
            viaCity = hub,
            legSummaries = listOf(
                "${leg1.fromCity} to $hub (${DistanceFormatter.formatKm(leg1.distanceKm)})",
                "$hub to ${leg2.toCity} (${DistanceFormatter.formatKm(leg2.distanceKm)})",
            ),
        )
    }

    /** Calculates total trip transport cost based on budget tier (0 = Low, 1 = Normal, 2 = High). */
    fun estimateTotalCostUsd(
        option: TransportOption,
        people: Int,
        roundTrip: Boolean,
        budgetTierIndex: Int,
    ): Double {
        transferLegsByOption[option]?.let { (leg1Option, leg2Option) ->
            return estimateTotalCostUsd(leg1Option, people, roundTrip, budgetTierIndex) +
                estimateTotalCostUsd(leg2Option, people, roundTrip, budgetTierIndex)
        }
        val safePeople = people.coerceAtLeast(1)
        val unitUsd = when (budgetTierIndex) {
            0 -> option.minPriceUsd
            2 -> option.maxPriceUsd
            else -> option.estimatedAvgUsd
        }
        val multiplier = when {
            !option.isPerVehicle -> safePeople
            option.mode == TransportMode.TAXI -> ceil(safePeople / 4.0).toInt()
            option.mode == TransportMode.MOTORBIKE -> ceil(safePeople / 2.0).toInt()
            else -> 1
        }
        val tripFactor = if (roundTrip) 2 else 1
        return unitUsd * multiplier * tripFactor
    }

    fun popularRoutes(): List<CityRoute> = oneWayRoutes.take(6)
}
