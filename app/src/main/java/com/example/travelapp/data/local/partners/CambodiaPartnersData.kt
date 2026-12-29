package com.example.travelapp.data.local.partners

import androidx.annotation.DrawableRes
import com.example.travelapp.R

/**
 * Official Cambodian travel, transport, and booking platforms.
 * Swap URLs with partner/affiliate tracking links once approved (e.g. BookMeBus / Agoda API).
 */
enum class PartnerType(val label: String) {
    TOURS("Tours & trails"),
    TRANSPORT("Bus & boat"),
    STAYS("Hotels"),
    RIDE("Tuk-tuk & car"),
}

data class LocalPartner(
    val id: String,
    val name: String,
    val type: PartnerType,
    val shortNote: String,
    val url: String,
    @param:DrawableRes val logoRes: Int,
)

object CambodiaPartnersData {
    val all = listOf(
        LocalPartner(
            id = "sololandscapes",
            name = "Solo Landscapes",
            type = PartnerType.TOURS,
            shortNote = "Local eco-tours, trekking & camping",
            url = "https://sololandscapes.co/",
            logoRes = R.drawable.logo_sololandscapes,
        ),
        LocalPartner(
            id = "bookmebus",
            name = "BookMeBus",
            type = PartnerType.TRANSPORT,
            shortNote = "Buses, vans, ferries & private taxis",
            url = "https://bookmebus.com/",
            logoRes = R.drawable.logo_bookmebus,
        ),
        LocalPartner(
            id = "camboticket",
            name = "CamboTicket",
            type = PartnerType.TRANSPORT,
            shortNote = "Intercity tickets & island boats",
            url = "https://www.camboticket.com/",
            logoRes = R.drawable.logo_camboticket,
        ),
        LocalPartner(
            id = "agoda",
            name = "Agoda",
            type = PartnerType.STAYS,
            shortNote = "Hotels & guesthouses across Cambodia",
            url = "https://www.agoda.com/",
            logoRes = R.drawable.logo_agoda,
        ),
        LocalPartner(
            id = "passapp",
            name = "PassApp",
            type = PartnerType.RIDE,
            shortNote = "Local tuk-tuks & meter taxis",
            url = "https://www.passapptaxis.com/",
            logoRes = R.drawable.logo_passapp,
        ),
        LocalPartner(
            id = "grab",
            name = "Grab",
            type = PartnerType.RIDE,
            shortNote = "Cars, tuk-tuks & food delivery",
            url = "https://www.grab.com/kh/",
            logoRes = R.drawable.logo_grab,
        ),
    )

    val transportPartners: List<LocalPartner>
        get() = all.filter { it.type == PartnerType.TRANSPORT }

    val soloLandscapes: LocalPartner
        get() = all.first { it.id == "sololandscapes" }
}
