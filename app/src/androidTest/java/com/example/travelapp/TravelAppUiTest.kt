package com.example.travelapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.feature.home.DestinationFinderSheet
import org.junit.Rule
import org.junit.Test

class TravelAppUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun destinationFinder_selectsInterestAndShowsBestMatch() {
        val samplePlaces = listOf(
            Place(
                id = 1L,
                provinceId = 1L,
                provinceName = "Siem Reap",
                name = "Angkor Wat",
                category = PlaceCategory.TEMPLE,
                description = "Ancient temple complex",
                address = "Siem Reap",
                latitude = 13.4125,
                longitude = 103.867,
                visitorPriceUsd = 37.0,
                averageRating = 4.9,
                reviewCount = 12,
            ),
            Place(
                id = 11L,
                provinceId = 3L,
                provinceName = "Sihanoukville",
                name = "Koh Rong",
                category = PlaceCategory.BEACH,
                description = "White sand island",
                address = "Koh Rong",
                latitude = 10.71,
                longitude = 103.24,
                visitorPriceUsd = 0.0,
                averageRating = 4.8,
                reviewCount = 9,
            ),
        )

        composeRule.setContent {
            TravelAppTheme {
                DestinationFinderSheet(
                    allPlaces = samplePlaces,
                    onOpenPlace = {},
                    onPlanTripForProvince = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("What are you into?").assertIsDisplayed()
        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Show my best matches").performClick()
        composeRule.onNodeWithText("#1 BEST MATCH").assertIsDisplayed()
        composeRule.onNodeWithText("Angkor Wat").assertIsDisplayed()
    }
}
