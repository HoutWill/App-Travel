package com.example.travelapp.feature.rent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.travelapp.core.designsystem.component.AppTopBar
import com.example.travelapp.core.designsystem.component.SelectableChip
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.util.MapIntentHelper
import com.example.travelapp.data.local.travel.CambodiaEssentialsData
import com.example.travelapp.data.local.travel.MotorbikeRentalShop
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun RentScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    val provinces = remember {
        listOf("All") + CambodiaEssentialsData.rentalShops.map { it.province }.distinct()
    }
    var selectedProvince by rememberSaveable { mutableStateOf("All") }
    var selectedShopId by rememberSaveable { mutableStateOf<String?>(null) }

    val filteredShops = remember(selectedProvince) {
        if (selectedProvince == "All") {
            CambodiaEssentialsData.rentalShops
        } else {
            CambodiaEssentialsData.rentalShops.filter { it.province == selectedProvince }
        }
    }

    val selectedShop = remember(filteredShops, selectedShopId) {
        filteredShops.firstOrNull { it.id == selectedShopId }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(title = "Rent Motor", onBack = onBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Full Interactive Real Shop Map
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                RentalShopsMap(
                    shops = filteredShops,
                    onSelectShop = { shop -> selectedShopId = shop.id },
                )
            }

            // Province Filter Chips below the map
            LazyRow(
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = provinces,
                    key = { "rent_prov_$it" },
                    contentType = { "province_chip" },
                ) { province ->
                    SelectableChip(
                        label = province,
                        selected = selectedProvince == province,
                        onClick = {
                            selectedProvince = province
                            selectedShopId = null
                        },
                    )
                }
            }

            Text(
                text = "Tap any shop pin on the map to view details (${filteredShops.size} shops)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }

    selectedShop?.let { shop ->
        ShopDetailsDialog(
            shop = shop,
            onDirections = {
                MapIntentHelper.openDirections(
                    context = context,
                    latitude = shop.latitude,
                    longitude = shop.longitude,
                    label = "${shop.name}, ${shop.province}",
                )
            },
            onDismiss = { selectedShopId = null },
        )
    }
}

@Composable
private fun RentalShopsMap(
    shops: List<MotorbikeRentalShop>,
    onSelectShop: (MotorbikeRentalShop) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = TravelAppTheme.colors

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(7.2)
            controller.setCenter(GeoPoint(12.2, 104.8))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, colors.border),
        color = colors.mutedSurface,
    ) {
        AndroidView(
            factory = { mapView },
            update = { mv ->
                mv.overlays.clear()
                shops.forEach { shop ->
                    val marker = Marker(mv).apply {
                        position = GeoPoint(shop.latitude, shop.longitude)
                        title = shop.name
                        snippet = "${shop.dailyPrice} • ${shop.province}"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            onSelectShop(shop)
                            true
                        }
                    }
                    mv.overlays.add(marker)
                }

                when {
                    shops.size == 1 -> {
                        val only = shops.first()
                        mv.controller.setZoom(14.5)
                        mv.controller.animateTo(GeoPoint(only.latitude, only.longitude))
                    }
                    shops.isNotEmpty() -> {
                        val avgLat = shops.map { it.latitude }.average()
                        val avgLng = shops.map { it.longitude }.average()
                        val spread = maxOf(
                            shops.maxOf { it.latitude } - shops.minOf { it.latitude },
                            shops.maxOf { it.longitude } - shops.minOf { it.longitude },
                        )
                        val zoom = when {
                            spread < 0.05 -> 14.0
                            spread < 0.2 -> 12.0
                            spread < 1.0 -> 9.5
                            else -> 7.0
                        }
                        mv.controller.setZoom(zoom)
                        mv.controller.animateTo(GeoPoint(avgLat, avgLng))
                    }
                }
                mv.invalidate()
            },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp)),
        )
    }
}

@Composable
private fun ShopDetailsDialog(
    shop: MotorbikeRentalShop,
    onDirections: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.localBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TwoWheeler,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${shop.province} • ${shop.dailyPrice}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                    )
                    Text(
                        text = shop.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (shop.phone != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = shop.phone,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Text(
                    text = shop.bikes,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = shop.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    onClick = onDirections,
                    shape = RoundedCornerShape(14.dp),
                    color = colors.localBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "  Open in Google Maps",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
