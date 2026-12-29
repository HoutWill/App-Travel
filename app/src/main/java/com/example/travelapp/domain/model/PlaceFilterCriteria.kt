package com.example.travelapp.domain.model

enum class PriceFilter(val label: String) {
    ALL("Any"),
    FREE_ONLY("Free"),
    UNDER_10("Under $10"),
    UNDER_25("Under $25"),
}

enum class PlaceSortOption(val label: String) {
    BEST_MATCH("Best match"),
    RATING_HIGH("Top rated"),
    PRICE_LOW("Lowest price"),
    PRICE_HIGH("Highest price"),
    NAME_AZ("Name A-Z"),
    NEWEST("Newest"),
}

data class PlaceFilterCriteria(
    val query: String = "",
    val category: PlaceCategory? = null,
    val provinceId: Long? = null,
    val priceFilter: PriceFilter = PriceFilter.ALL,
    val minRating: Double? = null,
    val favoritesOnly: Boolean = false,
    val sortBy: PlaceSortOption = PlaceSortOption.BEST_MATCH,
) {
    val sheetFilterCount: Int
        get() = listOf(
            provinceId != null,
            priceFilter != PriceFilter.ALL,
            minRating != null,
            sortBy != PlaceSortOption.BEST_MATCH,
        ).count { it }

    val hasAnyFilter: Boolean
        get() = query.isNotBlank() ||
            category != null ||
            provinceId != null ||
            priceFilter != PriceFilter.ALL ||
            minRating != null ||
            favoritesOnly ||
            sortBy != PlaceSortOption.BEST_MATCH
}
