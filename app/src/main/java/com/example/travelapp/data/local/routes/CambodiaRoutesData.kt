package com.example.travelapp.data.local.routes

import com.example.travelapp.domain.model.CityRoute
import com.example.travelapp.domain.model.TransportMode
import com.example.travelapp.domain.model.TransportOption

/**
 * Curated offline intercity travel guide covering buses, minivans,
 * motorbike self-rides, ferries, private taxis, and flights.
 */
object CambodiaRoutesData {
    val cities = listOf(
        "Phnom Penh",
        "Kampong Speu",
        "Siem Reap",
        "Sihanoukville",
        "Koh Rong",
        "Kampot",
        "Kep",
        "Koh Kong",
        "Battambang",
        "Kratie",
        "Mondulkiri",
        "Ratanakiri",
    )

    private val oneWayRoutes = listOf(
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kampong Speu",
            distanceKm = 85,
            options = listOf(
                TransportOption(TransportMode.MOTORBIKE, "2.5 hr", "$8 to $15", 8.0, "Bike + fuel. Popular ride to Khnang Phsa and Aural trailheads."),
                TransportOption(TransportMode.MINIVAN, "2 hr", "$5 to $8", 5.0, "Leaves from Phsar Depo toward Oral District."),
                TransportOption(TransportMode.TAXI, "1.8 hr", "$35 to $50", 35.0, "Easy for groups carrying camping tents."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Siem Reap",
            distanceKm = 320,
            options = listOf(
                TransportOption(TransportMode.BUS, "6 hr", "$11 to $18", 11.0, "Giant Ibis and Larryta are popular."),
                TransportOption(TransportMode.MINIVAN, "5.5 hr", "$12 to $16", 12.0, "Book a day ahead on weekends."),
                TransportOption(TransportMode.TAXI, "5 hr", "$75 to $95", 75.0, "Private car for up to 4 people."),
                TransportOption(TransportMode.FLIGHT, "45 min", "$55 to $110", 55.0, "Fastest option into SAI airport."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kampot",
            distanceKm = 150,
            options = listOf(
                TransportOption(TransportMode.BUS, "3.5 hr", "$7 to $10", 7.0, "Comfortable for luggage."),
                TransportOption(TransportMode.MINIVAN, "3 hr", "$8 to $12", 8.0, "Frequent departures all morning."),
                TransportOption(TransportMode.MOTORBIKE, "3.5 hr", "$10 to $16", 10.0, "Bike + fuel. Smooth National Road 3 straight to the river."),
                TransportOption(TransportMode.TAXI, "2.5 hr", "$45 to $60", 45.0, "Easy door-to-door trip."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kep",
            distanceKm = 165,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "3.5 hr", "$9 to $13", 9.0, "Often stops near Kep Crab Market."),
                TransportOption(TransportMode.TAXI, "3 hr", "$50 to $65", 50.0, "Great for families or groups."),
            ),
        ),
        CityRoute(
            fromCity = "Kampot",
            toCity = "Kep",
            distanceKm = 25,
            options = listOf(
                TransportOption(TransportMode.MOTORBIKE, "35 min", "$5 to $10", 5.0, "Day rental. Best coastal ride past salt fields and pepper farms."),
                TransportOption(TransportMode.MINIVAN, "40 min", "$3 to $5", 3.0, "Runs several times daily."),
                TransportOption(TransportMode.TAXI, "35 min", "$10 to $15", 10.0, "Tuk-tuk or car along Road 33."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Sihanoukville",
            distanceKm = 210,
            options = listOf(
                TransportOption(TransportMode.BUS, "3 hr", "$10 to $15", 10.0, "Expressway cuts travel time in half."),
                TransportOption(TransportMode.MINIVAN, "2.5 hr", "$12 to $16", 12.0, "Drops close to ferry pier."),
                TransportOption(TransportMode.TAXI, "2.5 hr", "$55 to $75", 55.0, "Toll fee may be extra."),
            ),
        ),
        CityRoute(
            fromCity = "Sihanoukville",
            toCity = "Koh Rong",
            distanceKm = 26,
            options = listOf(
                TransportOption(TransportMode.FERRY, "45 min", "$25 round trip", 25.0, "Speed ferries leave from Serendipity Pier."),
            ),
        ),
        CityRoute(
            fromCity = "Kampot",
            toCity = "Sihanoukville",
            distanceKm = 100,
            options = listOf(
                TransportOption(TransportMode.MOTORBIKE, "2.2 hr", "$8 to $14", 8.0, "Bike + fuel. Scenic coastal road past Bokor foothills."),
                TransportOption(TransportMode.MINIVAN, "2 hr", "$8 to $11", 8.0, "Direct morning vans connect to island boats."),
                TransportOption(TransportMode.TAXI, "1.8 hr", "$35 to $45", 35.0, "Flexible pickup time."),
            ),
        ),
        CityRoute(
            fromCity = "Siem Reap",
            toCity = "Battambang",
            distanceKm = 175,
            options = listOf(
                TransportOption(TransportMode.BUS, "3.5 hr", "$7 to $12", 7.0, "Easy road across rice fields."),
                TransportOption(TransportMode.MINIVAN, "3 hr", "$9 to $13", 9.0, "Leaves every 1 to 2 hours."),
                TransportOption(TransportMode.MOTORBIKE, "3.5 hr", "$10 to $16", 10.0, "Bike + fuel. Flat rural highway with roadside stops."),
                TransportOption(TransportMode.TAXI, "2.8 hr", "$45 to $60", 45.0, "Nice option with photo stops."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Battambang",
            distanceKm = 290,
            options = listOf(
                TransportOption(TransportMode.BUS, "5.5 hr", "$9 to $15", 9.0, "Morning buses beat afternoon traffic."),
                TransportOption(TransportMode.MINIVAN, "5 hr", "$11 to $15", 11.0, "Drops in central town."),
                TransportOption(TransportMode.TAXI, "4.5 hr", "$70 to $90", 70.0, "Private ride for comfort."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Kratie",
            distanceKm = 250,
            options = listOf(
                TransportOption(TransportMode.BUS, "6 hr", "$9 to $12", 9.0, "Budget-friendly daily seats."),
                TransportOption(TransportMode.MINIVAN, "5 hr", "$10 to $14", 10.0, "Riverfront drop-off near cafes."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Mondulkiri",
            distanceKm = 370,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "6.5 hr", "$13 to $17", 13.0, "Bring a light jacket for the hills."),
                TransportOption(TransportMode.TAXI, "6 hr", "$90 to $120", 90.0, "Smooth scenic drive up the plateau."),
            ),
        ),
        CityRoute(
            fromCity = "Kratie",
            toCity = "Ratanakiri",
            distanceKm = 225,
            options = listOf(
                TransportOption(TransportMode.MINIVAN, "4.5 hr", "$10 to $14", 10.0, "Stops in Stung Treng along the way."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Ratanakiri",
            distanceKm = 520,
            options = listOf(
                TransportOption(TransportMode.BUS, "9 to 10 hr", "$15 to $22", 15.0, "Night sleeper bus saves a hotel night."),
                TransportOption(TransportMode.MINIVAN, "8.5 hr", "$18 to $24", 18.0, "Early morning departure."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Koh Kong",
            distanceKm = 270,
            options = listOf(
                TransportOption(TransportMode.BUS, "6 hr", "$10 to $14", 10.0, "Daily morning departures."),
                TransportOption(TransportMode.MINIVAN, "5.5 hr", "$11 to $15", 11.0, "Easy access to Tatai and Cardamom trails."),
                TransportOption(TransportMode.MOTORBIKE, "6 hr", "$12 to $20", 12.0, "Bike + fuel. Winding mountain pass through Cardamom jungle."),
                TransportOption(TransportMode.TAXI, "4.5 hr", "$65 to $85", 65.0, "Good for groups bringing camping gear."),
            ),
        ),
        CityRoute(
            fromCity = "Phnom Penh",
            toCity = "Koh Rong",
            distanceKm = 236,
            options = listOf(
                TransportOption(TransportMode.BUS, "4.5 hr", "$32 to $40", 32.0, "Combo bus + speed ferry ticket."),
                TransportOption(TransportMode.TAXI, "4 hr", "$80 to $105", 80.0, "Private car to pier plus ferry ticket."),
            ),
        ),
    )

    fun cityForProvince(provinceName: String): String? =
        cities.firstOrNull { it.equals(provinceName, ignoreCase = true) }

    fun findRoute(fromCity: String, toCity: String): CityRoute? {
        if (fromCity == toCity) return null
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

    fun popularRoutes(): List<CityRoute> = oneWayRoutes.take(6)
}
