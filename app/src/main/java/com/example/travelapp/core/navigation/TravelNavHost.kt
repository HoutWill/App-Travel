package com.example.travelapp.core.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.feature.addplace.AddPlaceScreen
import com.example.travelapp.feature.auth.ProfileScreen
import com.example.travelapp.feature.calendar.CalendarScreen
import com.example.travelapp.feature.editplace.EditPlaceScreen
import com.example.travelapp.feature.expense.ExpenseHubScreen
import com.example.travelapp.feature.explore.ExploreScreen
import com.example.travelapp.feature.home.HomeScreen
import com.example.travelapp.feature.map.MapScreen
import com.example.travelapp.feature.placedetail.PlaceDetailScreen
import com.example.travelapp.feature.rent.RentScreen
import com.example.travelapp.feature.routes.RoutesScreen
import com.example.travelapp.feature.saved.SavedScreen
import com.example.travelapp.feature.social.SocialScreen
import com.example.travelapp.feature.sos.SosScreen
import com.example.travelapp.feature.tripdetail.TripDetailScreen
import com.example.travelapp.feature.tripmap.TripMapScreen
import com.example.travelapp.feature.trips.PlanTripWizardScreen
import com.example.travelapp.feature.trips.TripsScreen

@Composable
fun TravelNavHost(
    onReplayIntro: () -> Unit,
    openAddExpenseRequested: Boolean = false,
    onConsumeShortcut: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    var quickAddExpenseNonce by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(openAddExpenseRequested) {
        if (openAddExpenseRequested) {
            onConsumeShortcut()
            quickAddExpenseNonce += 1
            navController.navigate(ExpenseRoute(openAddExpense = true)) {
                launchSingleTop = true
            }
        }
    }

    val showBottomBar = currentDestination?.let { dest ->
        dest.hasRoute<HomeRoute>() ||
            dest.hasRoute<ExploreRoute>() ||
            dest.hasRoute<MapRoute>() ||
            dest.hasRoute<SavedRoute>()
    } ?: true

    fun navigateToTopLevel(item: BottomNavItem) {
        if (item == BottomNavItem.HOME) {
            navController.navigate(HomeRoute) {
                popUpTo<HomeRoute> { inclusive = false }
                launchSingleTop = true
            }
        } else {
            navController.navigate(item.route) {
                popUpTo<HomeRoute> { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun navigateToSearch(category: String? = null, provinceId: Long? = null) {
        navController.navigate(
            ExploreRoute(
                initialCategory = category,
                initialProvinceId = provinceId,
            ),
        ) {
            popUpTo<HomeRoute> { saveState = false }
            launchSingleTop = true
            restoreState = false
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                TravelBottomBar(
                    isSelected = { item ->
                        currentDestination?.hasRoute(item.route::class) == true
                    },
                    onSelect = ::navigateToTopLevel,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
        ) {
            composable<HomeRoute> {
                HomeScreen(
                    contentPadding = innerPadding,
                    onOpenSearch = { navigateToSearch() },
                    onOpenTrips = { navController.navigate(TripsRoute) },
                    onOpenRoutes = { navController.navigate(RoutesRoute()) },
                    onOpenExpense = { navController.navigate(ExpenseRoute()) },
                    onOpenRent = { navController.navigate(RentRoute) },
                    onOpenSos = { navController.navigate(SosRoute) },
                    onOpenCalendar = { navController.navigate(CalendarRoute) },
                    onOpenSocial = { navController.navigate(SocialRoute) },
                    onOpenCategory = { category -> navigateToSearch(category = category.name) },
                    onOpenProvince = { provinceId -> navigateToSearch(provinceId = provinceId) },
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                    onOpenProfile = { navController.navigate(ProfileRoute) },
                )
            }
            composable<ExploreRoute> {
                ExploreScreen(
                    contentPadding = innerPadding,
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                    onAddPlace = { navController.navigate(AddPlaceRoute()) },
                    onOpenProfile = { navController.navigate(ProfileRoute) },
                )
            }
            composable<MapRoute> {
                MapScreen(
                    contentPadding = innerPadding,
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                    onAddPlaceAt = { lat, lng -> navController.navigate(AddPlaceRoute(lat, lng)) },
                )
            }
            composable<SavedRoute> {
                SavedScreen(
                    contentPadding = innerPadding,
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                    onEditPlace = { placeId -> navController.navigate(EditPlaceRoute(placeId)) },
                    onAddPlace = { navController.navigate(AddPlaceRoute()) },
                    onReplayIntro = onReplayIntro,
                    onOpenProfile = { navController.navigate(ProfileRoute) },
                )
            }
            composable<ProfileRoute> {
                ProfileScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTrips = { navController.navigate(TripsRoute) },
                    onOpenRoutes = { navController.navigate(RoutesRoute()) },
                    onOpenSaved = { navigateToTopLevel(BottomNavItem.SAVED) },
                )
            }
            composable<ExpenseRoute> { backStack ->
                val args = runCatching { backStack.toRoute<ExpenseRoute>() }.getOrNull()
                ExpenseHubScreen(
                    openAddExpense = args?.openAddExpense == true,
                    quickAddExpenseNonce = quickAddExpenseNonce,
                    onQuickAddExpenseHandled = { quickAddExpenseNonce = 0 },
                    onBack = { navController.popBackStack() },
                    onPlanTripWithBudget = { budgetUsd ->
                        navController.navigate(PlanTripRoute(initialBudgetUsd = budgetUsd))
                    },
                    onOpenTrip = { tripId -> navController.navigate(TripDetailRoute(tripId)) },
                )
            }
            composable<RentRoute> {
                RentScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable<SosRoute> {
                SosScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable<CalendarRoute> {
                CalendarScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTrip = { tripId -> navController.navigate(TripDetailRoute(tripId)) },
                    onPlanTripForDate = { epochDay ->
                        navController.navigate(PlanTripRoute(initialStartDateEpochDay = epochDay))
                    },
                )
            }
            composable<SocialRoute> {
                SocialScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable<PlaceDetailRoute> {
                PlaceDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEditPlace = { placeId -> navController.navigate(EditPlaceRoute(placeId)) },
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                )
            }
            composable<AddPlaceRoute> {
                AddPlaceScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { newPlaceId ->
                        navController.navigate(PlaceDetailRoute(newPlaceId)) {
                            popUpTo<AddPlaceRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<EditPlaceRoute> {
                EditPlaceScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable<RoutesRoute> { backStack ->
                val routeArgs = runCatching { backStack.toRoute<RoutesRoute>() }.getOrNull()
                RoutesScreen(
                    initialToCity = routeArgs?.initialToCity,
                    onBack = { navController.popBackStack() },
                    onOpenMotorbikeRentals = { navController.navigate(RentRoute) },
                )
            }
            composable<TripsRoute> {
                TripsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTrip = { tripId -> navController.navigate(TripDetailRoute(tripId)) },
                    onPlanNewTrip = { navController.navigate(PlanTripRoute()) },
                )
            }
            composable<PlanTripRoute> { backStack ->
                val args = runCatching { backStack.toRoute<PlanTripRoute>() }.getOrNull()
                PlanTripWizardScreen(
                    initialBudgetUsd = args?.initialBudgetUsd,
                    initialStartDateEpochDay = args?.initialStartDateEpochDay,
                    initialProvinceId = args?.initialProvinceId,
                    onBack = { navController.popBackStack() },
                    onTripCreated = { newTripId ->
                        navController.navigate(TripDetailRoute(newTripId)) {
                            popUpTo<PlanTripRoute> { inclusive = true }
                        }
                    },
                )
            }
            composable<TripDetailRoute> {
                TripDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                    onOpenTripMap = { tripId, day ->
                        navController.navigate(TripMapRoute(tripId = tripId, dayNumber = day))
                    },
                    onOpenRoutesToCity = { city ->
                        navController.navigate(RoutesRoute(initialToCity = city))
                    },
                    onOpenEssentials = { navController.navigate(RentRoute) },
                )
            }
            composable<TripMapRoute> {
                TripMapScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPlace = { placeId -> navController.navigate(PlaceDetailRoute(placeId)) },
                )
            }
        }
    }
}

@Composable
private fun TravelBottomBar(
    isSelected: (BottomNavItem) -> Boolean,
    onSelect: (BottomNavItem) -> Unit,
) {
    Column {
        HorizontalDivider(thickness = 1.dp, color = TravelAppTheme.colors.border)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
            BottomNavItem.entries.forEach { item ->
                val selected = isSelected(item)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(item) },
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.labelRes),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(item.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}
