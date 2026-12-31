package com.example.travelapp.feature.routes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AirportShuttle
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.DirectionsBoat
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.DistanceFormatter
import com.example.travelapp.core.designsystem.component.AppButton
import com.example.travelapp.core.designsystem.component.AppSearchBar
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedLabel
import com.example.travelapp.core.i18n.localizedProvince
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.core.util.ExternalLinkHelper
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.data.local.partners.CambodiaPartnersData
import com.example.travelapp.data.local.partners.LocalPartner
import com.example.travelapp.data.local.routes.CambodiaRoutesData
import com.example.travelapp.data.local.routes.CityMeta
import com.example.travelapp.domain.model.TransportMode
import com.example.travelapp.domain.model.TransportOption
import com.example.travelapp.feature.home.provinceCoverImage

private enum class RouteStep(
    val num: Int,
    val shortLabel: String,
    val headline: String,
    val subtitle: String,
) {
    WHERE(1, "Where", "Where are you going?", "Choose your starting city and destination"),
    TRANSPORT(2, "By what", "Choose your transport", "Normal bus, sleeper bus, van, bike, or taxi"),
    BOOKING(3, "Book", "Where to book & go", "Intercity tickets and station rides are separated"),
}

private enum class CityPickerTarget {
    FROM,
    TO,
}

@Composable
fun RoutesScreen(
    onBack: () -> Unit,
    onOpenMotorbikeRentals: () -> Unit,
    onPlanTripToProvince: ((Long) -> Unit)? = null,
    initialToCity: String? = null,
    defaultFromCity: String = "Phnom Penh",
) {
    val context = LocalContext.current
    val colors = TravelAppTheme.colors

    val validDefaultFrom = defaultFromCity.takeIf { c ->
        CambodiaRoutesData.cities.any { it.equals(c, ignoreCase = true) }
    } ?: "Phnom Penh"
    val startTo = initialToCity?.takeIf { c -> CambodiaRoutesData.cities.any { it.equals(c, ignoreCase = true) } }
        ?: if (validDefaultFrom.equals("Siem Reap", ignoreCase = true)) "Phnom Penh" else "Siem Reap"
    val startFrom = if (startTo.equals(validDefaultFrom, ignoreCase = true)) {
        if (startTo.equals("Phnom Penh", ignoreCase = true)) "Siem Reap" else "Phnom Penh"
    } else {
        validDefaultFrom
    }

    var currentStep by rememberSaveable(initialToCity) {
        mutableStateOf(if (initialToCity != null) RouteStep.TRANSPORT else RouteStep.WHERE)
    }
    var fromCity by rememberSaveable(initialToCity, validDefaultFrom) { mutableStateOf(startFrom) }
    var toCity by rememberSaveable(initialToCity, validDefaultFrom) { mutableStateOf(startTo) }
    var pickerTarget by remember { mutableStateOf<CityPickerTarget?>(null) }

    val selectedRoute = remember(fromCity, toCity) {
        CambodiaRoutesData.findRoute(fromCity, toCity)
    }
    var selectedModeName by rememberSaveable(fromCity, toCity) {
        mutableStateOf(selectedRoute?.options?.firstOrNull()?.mode?.name ?: TransportMode.BUS.name)
    }
    val selectedOption: TransportOption? = remember(selectedRoute, selectedModeName) {
        selectedRoute?.options?.firstOrNull { it.mode.name == selectedModeName }
            ?: selectedRoute?.options?.firstOrNull()
    }

    val progressFraction by animateFloatAsState(
        targetValue = currentStep.num / 3f,
        animationSpec = tween(250),
        label = "route_step_bar",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tr("Routes", "ផ្លូវធ្វើដំណើរ", "交通路线"),
                onBack = {
                    when (currentStep) {
                        RouteStep.WHERE -> onBack()
                        RouteStep.TRANSPORT -> currentStep = RouteStep.WHERE
                        RouteStep.BOOKING -> currentStep = RouteStep.TRANSPORT
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = colors.border)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val fromLabel = localizedProvince(fromCity)
                        val toLabel = localizedProvince(toCity)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$fromLabel → $toLabel",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            selectedOption?.let { opt ->
                                Text(
                                    text = "${opt.mode.localizedLabel()}  ${opt.priceUsdRange}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (currentStep != RouteStep.WHERE) {
                                Surface(
                                    onClick = {
                                        currentStep = when (currentStep) {
                                            RouteStep.TRANSPORT -> RouteStep.WHERE
                                            RouteStep.BOOKING -> RouteStep.TRANSPORT
                                            RouteStep.WHERE -> RouteStep.WHERE
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = colors.mutedSurface,
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .widthIn(min = 88.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = tr("Back", "ត្រឡប់", "返回"),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            AppButton(
                                text = when (currentStep) {
                                    RouteStep.WHERE -> tr("Choose transport", "ជ្រើសមធ្យោបាយ", "选择交通方式")
                                    RouteStep.TRANSPORT -> tr("Where to book", "កន្លែងកក់សំបុត្រ", "查看购票平台")
                                    RouteStep.BOOKING -> if (onPlanTripToProvince != null) {
                                        tr("Add to trip plan", "បន្ថែមក្នុងផែនការដំណើរ", "加入行程规划")
                                    } else {
                                        tr("Open Maps", "បើកផែនទី", "打开地图")
                                    }
                                },
                                enabled = selectedRoute != null,
                                onClick = {
                                    when (currentStep) {
                                        RouteStep.WHERE -> currentStep = RouteStep.TRANSPORT
                                        RouteStep.TRANSPORT -> currentStep = RouteStep.BOOKING
                                        RouteStep.BOOKING -> {
                                            val dest = CambodiaRoutesData.metaFor(toCity)
                                            if (onPlanTripToProvince != null) {
                                                onPlanTripToProvince(dest.provinceId)
                                            } else {
                                                MapIntentHelper.openDirections(
                                                    context = context,
                                                    latitude = dest.latitude,
                                                    longitude = dest.longitude,
                                                    label = dest.name,
                                                )
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            // Clean 3-Step Progress Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RouteStep.entries.forEach { step ->
                        val active = step == currentStep
                        val done = step.num < currentStep.num
                        Surface(
                            onClick = { currentStep = step },
                            shape = RoundedCornerShape(50),
                            color = when {
                                active -> MaterialTheme.colorScheme.primary
                                done -> colors.localBg
                                else -> colors.mutedSurface
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            val stepShort = when (step) {
                                RouteStep.WHERE -> tr("Where", "ទៅណា", "路线")
                                RouteStep.TRANSPORT -> tr("By what", "មធ្យោបាយ", "交通")
                                RouteStep.BOOKING -> tr("Book", "កក់", "预订")
                            }
                            Text(
                                text = "${step.num}. $stepShort",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = when {
                                    active -> MaterialTheme.colorScheme.onPrimary
                                    done -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.mutedSurface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }

            val routeOptions = selectedRoute?.options.orEmpty()
            val cheapestMode = remember(routeOptions) {
                routeOptions.minByOrNull { it.minPriceUsd }?.mode
            }
            val fastestMode = remember(routeOptions) {
                routeOptions.minByOrNull { it.durationMinutes.takeIf { m -> m > 0 } ?: 9999 }?.mode
            }
            val localRidePartners = remember {
                CambodiaPartnersData.all.filter {
                    it.id == "passapp" || it.id == "grab"
                }
            }

            AnimatedContent(
                targetState = currentStep,
                label = "route_step_anim",
                modifier = Modifier.weight(1f),
            ) { step ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 10.dp,
                        bottom = innerPadding.calculateBottomPadding() + 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    item(key = "headline", contentType = "headline") {
                        val headline = when (step) {
                            RouteStep.WHERE -> tr("Where are you going?", "តើអ្នកទៅណា?", "你要去哪里？")
                            RouteStep.TRANSPORT -> tr("Choose your transport", "ជ្រើសមធ្យោបាយធ្វើដំណើរ", "选择交通方式")
                            RouteStep.BOOKING -> tr("Where to book & go", "កន្លែងកក់សំបុត្រ និងការធ្វើដំណើរ", "购票与出行平台")
                        }
                        val subtitle = when (step) {
                            RouteStep.WHERE -> tr(
                                "Choose your starting city and destination",
                                "ជ្រើសរើសទីក្រុងចេញដំណើរ និងគោលដៅ",
                                "选择出发城市和目的地",
                            )
                            RouteStep.TRANSPORT -> tr(
                                "Normal bus, sleeper bus, van, bike, or taxi",
                                "ឡានក្រុងធម្មតា ឡានគេង ឡានវ៉ែន ម៉ូតូ ឬតាក់ស៊ី",
                                "普通大巴、卧铺巴士、商务车、摩托或包车",
                            )
                            RouteStep.BOOKING -> tr(
                                "Intercity tickets and station rides are separated",
                                "បំបែករវាងសំបុត្រឆ្លងខេត្ត និងរថយន្តក្នុងក្រុង",
                                "跨省车票平台与市内接驳分开展示",
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr(
                                    "STEP ${step.num} OF 3",
                                    "ជំហានទី ${step.num} ក្នុងចំណោម 3",
                                    "第 ${step.num} 步 / 共 3 步",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = colors.coral,
                            )
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    when (step) {
                        // STEP 1: Best-practice stacked From -> To Route Card + Popular Routes
                        RouteStep.WHERE -> {
                            item(key = "from_to_card", contentType = "from_to_card") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, colors.border),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        // Connected vertical line visual (Start circle -> Line -> Pin)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.width(24.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MyLocation,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(34.dp)
                                                    .background(colors.border),
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = colors.coral,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }

                                        // Tappable From / To Rows
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            RouteInputRow(
                                                label = tr("FROM", "ចេញពី", "出发地"),
                                                value = localizedProvince(fromCity),
                                                sub = CambodiaRoutesData.metaFor(fromCity).tagline,
                                                onClick = { pickerTarget = CityPickerTarget.FROM },
                                            )
                                            HorizontalDivider(color = colors.border)
                                            RouteInputRow(
                                                label = tr("TO", "ទៅកាន់", "目的地"),
                                                value = localizedProvince(toCity),
                                                sub = CambodiaRoutesData.metaFor(toCity).tagline,
                                                onClick = { pickerTarget = CityPickerTarget.TO },
                                            )
                                        }

                                        // Floating Circular Swap Button
                                        IconButton(
                                            onClick = {
                                                val old = fromCity
                                                fromCity = toCity
                                                toCity = old
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(colors.localBg),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapVert,
                                                contentDescription = tr("Swap start and destination", "ប្តូរទីតាំងចេញ និងគោលដៅ", "切换出发地和目的地"),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }

                            // Selected Destination Visual Preview Card
                            item(key = "dest_preview", contentType = "dest_preview") {
                                val dest = CambodiaRoutesData.metaFor(toCity)
                                val fromLabel = localizedProvince(fromCity)
                                val toLabel = localizedProvince(toCity)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable { currentStep = RouteStep.TRANSPORT },
                                ) {
                                    AsyncImage(
                                        model = provinceCoverImage(dest.provinceId),
                                        contentDescription = toLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0f to colors.heroScrim.copy(alpha = 0.22f),
                                                    1f to colors.heroScrim.copy(alpha = 0.90f),
                                                ),
                                            ),
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(14.dp),
                                        shape = RoundedCornerShape(50),
                                        color = colors.photoTagBg,
                                    ) {
                                        val distLabel = DistanceFormatter.formatKm(selectedRoute?.distanceKm ?: 0)
                                        Text(
                                            text = if (selectedRoute?.isTransfer == true) {
                                                val viaLabel = localizedProvince(selectedRoute.viaCity ?: "")
                                                tr("$distLabel via $viaLabel", "$distLabel កាត់តាម $viaLabel", "$distLabel 经停$viaLabel")
                                            } else {
                                                tr("$distLabel direct", "$distLabel ត្រង់", "$distLabel 直达")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.photoGold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = tr("$fromLabel to $toLabel", "$fromLabel ទៅ $toLabel", "$fromLabel 至 $toLabel"),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colors.onPhoto,
                                        )
                                        val cheapest = selectedRoute?.options?.minByOrNull { it.minPriceUsd }
                                        Text(
                                            text = if (cheapest != null) {
                                                val count = selectedRoute.options.size
                                                val lowUsd = cheapest.minPriceUsd.toInt()
                                                tr(
                                                    "From $$lowUsd   $count transport options",
                                                    "ចាប់ពី $$lowUsd   $count ជម្រើសដឹកជញ្ជូន",
                                                    "$$lowUsd 起   共 $count 种交通方式",
                                                )
                                            } else {
                                                dest.tagline
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onPhoto.copy(alpha = 0.88f),
                                        )
                                    }
                                }
                            }

                            // Popular Cambodia Routes (1-tap quick fill)
                            item(key = "popular_routes", contentType = "popular_routes") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = tr("Popular routes", "ផ្លូវពេញនិយម", "热门路线"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    val popular = remember { CambodiaRoutesData.popularRoutes() }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(
                                            items = popular,
                                            key = { "pop_${it.fromCity}_${it.toCity}" },
                                            contentType = { "popular_route_card" },
                                        ) { route ->
                                            val dest = CambodiaRoutesData.metaFor(route.toCity)
                                            val low = route.options.minOfOrNull { it.minPriceUsd }?.toInt() ?: 0
                                            val popFrom = localizedProvince(route.fromCity)
                                            val popTo = localizedProvince(route.toCity)
                                            Box(
                                                modifier = Modifier
                                                    .width(196.dp)
                                                    .height(126.dp)
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .clickable {
                                                        fromCity = route.fromCity
                                                        toCity = route.toCity
                                                        selectedModeName = route.options.firstOrNull()?.mode?.name
                                                            ?: TransportMode.BUS.name
                                                    },
                                            ) {
                                                AsyncImage(
                                                    model = provinceCoverImage(dest.provinceId),
                                                    contentDescription = popTo,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                0f to colors.heroScrim.copy(alpha = 0.16f),
                                                                1f to colors.heroScrim.copy(alpha = 0.88f),
                                                            ),
                                                        ),
                                                )
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(12.dp),
                                                ) {
                                                    Text(
                                                        text = tr("$popFrom to $popTo", "$popFrom ទៅ $popTo", "$popFrom 至 $popTo"),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = colors.onPhoto,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    val popDist = DistanceFormatter.formatKm(route.distanceKm)
                                                    Text(
                                                        text = tr(
                                                            "$popDist   From $$low",
                                                            "$popDist   ចាប់ពី $$low",
                                                            "$popDist   $$low 起",
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.photoGold,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 2: By what (Normal Bus vs Sleeper Bus vs Express Van vs Bike/Taxi/Flight)
                        RouteStep.TRANSPORT -> {
                            item(key = "summary_strip", contentType = "summary_strip") {
                                val fromLabel = localizedProvince(fromCity)
                                val toLabel = localizedProvince(toCity)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.localBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = tr("$fromLabel to $toLabel", "$fromLabel ទៅ $toLabel", "$fromLabel 至 $toLabel"),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        val distLabel = DistanceFormatter.formatKm(selectedRoute?.distanceKm ?: 0)
                                        Text(
                                            text = if (selectedRoute?.isTransfer == true) {
                                                val viaLabel = localizedProvince(selectedRoute.viaCity ?: "")
                                                tr("$distLabel via $viaLabel", "$distLabel កាត់តាម $viaLabel", "$distLabel 经停$viaLabel")
                                            } else {
                                                distLabel
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            if (selectedRoute != null && selectedRoute.legSummaries.isNotEmpty()) {
                                item(key = "transfer_note", contentType = "transfer_note") {
                                    val viaLabel = localizedProvince(selectedRoute.viaCity ?: "")
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = colors.coralBg,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                text = tr(
                                                    "2-leg transfer via $viaLabel",
                                                    "ប្តូរឡាន 2 ដំណាក់កាត់តាម $viaLabel",
                                                    "经停$viaLabel 的两程中转",
                                                ),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.visitorText,
                                            )
                                            selectedRoute.legSummaries.forEachIndexed { idx, leg ->
                                                Text(
                                                    text = tr("Leg ${idx + 1}: $leg", "ដំណាក់ទី ${idx + 1}៖ $leg", "第${idx + 1}程：$leg"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            items(
                                items = routeOptions,
                                key = { "opt_${it.mode.name}" },
                                contentType = { "transport_option" },
                            ) { option ->
                                val badge = when {
                                    option.mode == TransportMode.SLEEPER_BUS -> tr("Overnight", "ពេលយប់", "过夜")
                                    option.mode == cheapestMode -> tr("Cheapest", "ថោកបំផុត", "最省钱")
                                    option.mode == fastestMode -> tr("Fastest", "លឿនបំផុត", "最快")
                                    else -> null
                                }
                                SelectableTransportCard(
                                    option = option,
                                    badge = badge,
                                    selected = selectedOption?.mode == option.mode,
                                    onClick = { selectedModeName = option.mode.name },
                                )
                            }
                        }

                        // STEP 3: Strictly separated Booking Platforms (Intercity Express vs Local City Pickup!)
                        RouteStep.BOOKING -> {
                            val mode = selectedOption?.mode ?: TransportMode.BUS
                            val expressPartners = CambodiaPartnersData.transportPartners

                            item(key = "chosen_mode_card", contentType = "chosen_mode") {
                                val fromLabel = localizedProvince(fromCity)
                                val toLabel = localizedProvince(toCity)
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = transportIcon(mode),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            val routeText = tr(
                                                "$fromLabel to $toLabel",
                                                "$fromLabel ទៅ $toLabel",
                                                "$fromLabel 至 $toLabel",
                                            )
                                            Text(
                                                text = "${mode.localizedLabel()}   $routeText",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                            )
                                            selectedOption?.let { opt ->
                                                Text(
                                                    text = "${opt.duration}   ${opt.priceUsdRange} (${CurrencyFormatter.formatKhr(opt.minPriceUsd)}+)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                                )
                                                if (opt.operators.isNotBlank()) {
                                                    Text(
                                                        text = tr(
                                                            "Operators: ${opt.operators}",
                                                            "ក្រុមហ៊ុន៖ ${opt.operators}",
                                                            "运营商：${opt.operators}",
                                                        ),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Section A: REAL Intercity Ticket Booking (OR Verified Bike Rental Shops for Motorbike)
                            if (mode == TransportMode.MOTORBIKE) {
                                item(key = "rent_header", contentType = "section_header") {
                                    SectionHeading(
                                        title = tr("Motorbike rental shops", "ហាងជួលម៉ូតូ", "摩托车租赁店"),
                                        subtitle = tr("Browse shops inside the app", "រកមើលហាងនៅក្នុងកម្មវិធី", "在应用内浏览租车店"),
                                    )
                                }
                                item(key = "rent_card", contentType = "rent_card") {
                                    Surface(
                                        onClick = onOpenMotorbikeRentals,
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.coralBg),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.TwoWheeler,
                                                    contentDescription = null,
                                                    tint = colors.visitorText,
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tr("Open Rent Motor shops", "បើកហាងជួលម៉ូតូ", "查看租摩托门店"),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = tr(
                                                        "12 shops, phone numbers, $5–$15/day",
                                                        "12 ហាង លេខទូរសព្ទ $5–$15/ថ្ងៃ",
                                                        "12 家门店、联系电话，$5–$15/天",
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = "express_header", contentType = "section_header") {
                                    SectionHeading(
                                        title = tr("Intercity ticket booking", "កក់សំបុត្រឆ្លងខេត្ត", "跨省车票预订"),
                                        subtitle = tr("Official buses, vans, and boats", "ឡានក្រុង ឡានវ៉ែន និងទូកផ្លូវការ", "官方大巴、商务车与快艇"),
                                    )
                                }
                                items(
                                    items = expressPartners,
                                    key = { "express_${it.id}" },
                                    contentType = { "booking_partner" },
                                ) { partner ->
                                    BookingPlatformCard(
                                        partner = partner,
                                        tag = tr("Express tickets", "សំបុត្រឆ្លងខេត្ត", "跨省票务"),
                                        onClick = { ExternalLinkHelper.openUrl(context, partner.url) },
                                    )
                                }
                            }

                            // Section B: SEPARATED Station Pickup & City Rides (Last-mile only!)
                            item(key = "local_pickup_header", contentType = "section_header") {
                                SectionHeading(
                                    title = tr("Station pickup & city rides", "រថយន្តដឹកជញ្ជូនក្នុងក្រុង", "车站接驳与市内打车"),
                                    subtitle = tr("Tuk-tuk & car rides to the station", "តុកតុក និងរថយន្តទៅចំណត", "前往车站的突突车与网约车"),
                                )
                            }
                            items(
                                items = localRidePartners,
                                key = { "ride_${it.id}" },
                                contentType = { "booking_partner" },
                            ) { partner ->
                                BookingPlatformCard(
                                    partner = partner,
                                    tag = tr("City rides only", "ក្នុងក្រុងប៉ុណ្ណោះ", "仅限市内"),
                                    onClick = { ExternalLinkHelper.openUrl(context, partner.url) },
                                )
                            }
                            item(key = "tada_note", contentType = "info_note") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.mutedSurface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = tr(
                                            "Tada, PassApp & Grab are for local city rides only.",
                                            "Tada, PassApp និង Grab សម្រាប់តែការធ្វើដំណើរក្នុងក្រុងប៉ុណ្ណោះ។",
                                            "Tada、PassApp 和 Grab 仅适用于市内短途接驳。",
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }

                            // 1-Tap Google Maps Directions
                            item(key = "maps_btn", contentType = "maps_btn") {
                                val dest = CambodiaRoutesData.metaFor(toCity)
                                Surface(
                                    onClick = {
                                        MapIntentHelper.openDirections(
                                            context = context,
                                            latitude = dest.latitude,
                                            longitude = dest.longitude,
                                            label = dest.name,
                                        )
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.localBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Directions,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = tr("Open route in Google Maps", "បើកផ្លូវក្នុង Google Maps", "在 Google 地图中打开"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = tr(
                                                    "Live road traffic and travel time to $toCity",
                                                    "ចរាចរណ៍ផ្ទាល់ និងរយៈពេលទៅ ${localizedProvince(toCity)}",
                                                    "前往${localizedProvince(toCity)}的实时路况与耗时",
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeTarget = pickerTarget
    if (activeTarget != null) {
        CityPickerSheet(
            title = if (activeTarget == CityPickerTarget.FROM) {
                tr("Starting from", "ចេញដំណើរពី", "出发城市")
            } else {
                tr("Going to", "ទៅកាន់", "目的地")
            },
            selectedCity = if (activeTarget == CityPickerTarget.FROM) fromCity else toCity,
            excludedCity = null,
            onPick = { picked ->
                if (activeTarget == CityPickerTarget.FROM) {
                    if (picked == toCity) toCity = fromCity
                    fromCity = picked
                } else {
                    if (picked == fromCity) fromCity = toCity
                    toCity = picked
                }
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null },
        )
    }
}

@Composable
private fun RouteInputRow(
    label: String,
    value: String,
    sub: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CityPickerSheet(
    title: String,
    selectedCity: String,
    excludedCity: String?,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, excludedCity) {
        val q = query.trim().lowercase()
        CambodiaRoutesData.cityMetaList.filter { meta ->
            meta.name != excludedCity &&
                (q.isEmpty() || meta.name.lowercase().contains(q) || meta.tagline.lowercase().contains(q))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            AppSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = tr("Search province or city", "ស្វែងរកខេត្ត ឬក្រុង", "搜索省份或城市"),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = filtered,
                    key = { "pick_${it.name}" },
                    contentType = { "city_picker_row" },
                ) { meta ->
                    val isSelected = meta.name == selectedCity
                    Surface(
                        onClick = { onPick(meta.name) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) TravelAppTheme.colors.localBg else MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                model = provinceCoverImage(meta.provinceId),
                                contentDescription = localizedProvince(meta.name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = localizedProvince(meta.name),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = meta.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = tr("Selected", "បានជ្រើស", "已选择"),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SelectableTransportCard(
    option: TransportOption,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) colors.localBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else colors.border,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else colors.mutedSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = transportIcon(option.mode),
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${option.mode.localizedLabel()}  ${option.duration}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.coralBg,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.visitorText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = option.tip,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (option.operators.isNotBlank()) {
                    Text(
                        text = option.operators,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = option.priceUsdRange,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val khr = CurrencyFormatter.formatKhr(option.minPriceUsd)
                    Text(
                        text = if (option.isPerVehicle) {
                            tr("from $khr per vehicle", "ចាប់ពី $khr ក្នុងមួយឡាន", "$khr 起 / 每车")
                        } else {
                            tr("from $khr per person", "ចាប់ពី $khr ក្នុងម្នាក់", "$khr 起 / 每人")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = tr("Selected", "បានជ្រើស", "已选择"),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BookingPlatformCard(
    partner: LocalPartner,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = partner.logoRes),
                    contentDescription = partner.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = partner.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.localBg,
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = partner.shortNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open ${partner.name}",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun transportIcon(mode: TransportMode): ImageVector = when (mode) {
    TransportMode.BUS -> Icons.Rounded.DirectionsBus
    TransportMode.SLEEPER_BUS -> Icons.Rounded.Bedtime
    TransportMode.MINIVAN -> Icons.Rounded.AirportShuttle
    TransportMode.MOTORBIKE -> Icons.Rounded.TwoWheeler
    TransportMode.TAXI -> Icons.Rounded.LocalTaxi
    TransportMode.FERRY -> Icons.Rounded.DirectionsBoat
    TransportMode.FLIGHT -> Icons.Rounded.Flight
}
