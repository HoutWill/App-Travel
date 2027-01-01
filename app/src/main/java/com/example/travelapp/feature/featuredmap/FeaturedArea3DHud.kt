package com.example.travelapp.feature.featuredmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.ForkLeft
import androidx.compose.material.icons.rounded.ForkRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.RoundaboutLeft
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TempleBuddhist
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSharpLeft
import androidx.compose.material.icons.rounded.TurnSharpRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.core.common.DistanceFormatter
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.i18n.localizedTitle
import com.example.travelapp.core.i18n.tr
import com.example.travelapp.domain.model.Place
import java.util.Locale
import kotlin.math.roundToInt

internal data class ProjectedSpotLabel(
    val placeId: Long,
    val title: String,
    val xPx: Float,
    val yPx: Float,
    val isSelected: Boolean,
)

internal data class ProjectedRoadSignLabel(
    val name: String,
    val tier: Int,
    val xPx: Float,
    val yPx: Float,
)

internal data class ProjectedDrivingSign(
    val kind: DrivingSignKind,
    val xPx: Float,
    val yPx: Float,
    val value: Int = 0,
)

@Composable
internal fun SkyHorizonOverlay(
    tilt: Float,
    palette: FeaturedMapPalette,
    modifier: Modifier = Modifier,
) {
    val alpha = ((tilt - 24f) / 34f).coerceIn(0f, 1f) * 0.92f
    if (alpha <= 0.01f) return
    // Smooth atmospheric perspective sky + horizon mist dissolving distant city blocks into depth fog
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(290.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(palette.skyTopHex).copy(alpha = 0.62f),
                        0.24f to Color(palette.skyHorizonHex).copy(alpha = 0.54f),
                        0.52f to Color(palette.fogMistHex).copy(alpha = 0.48f),
                        0.76f to Color(palette.fogMistHex).copy(alpha = 0.22f),
                        1.0f to Color.Transparent,
                    ),
                ),
            ),
    )
}

internal fun DrivingSignKind.isTurnSign(): Boolean = when (this) {
    DrivingSignKind.NO_LEFT_TURN,
    DrivingSignKind.NO_RIGHT_TURN,
    DrivingSignKind.NO_U_TURN,
    DrivingSignKind.NO_STRAIGHT,
    DrivingSignKind.ONLY_STRAIGHT,
    DrivingSignKind.ONLY_RIGHT,
    DrivingSignKind.ONLY_LEFT -> true
    else -> false
}

@Composable
internal fun ProjectedMapSignsOverlay(
    roadSigns: List<ProjectedRoadSignLabel>,
    drivingSigns: List<ProjectedDrivingSign>,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val turnSigns = drivingSigns.filter { it.kind.isTurnSign() }
    val otherDrivingSigns = drivingSigns.filterNot { it.kind.isTurnSign() }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val topSafe = with(density) { 120.dp.toPx() }
        val bottomSafe = maxH - with(density) { 150.dp.toPx() }
        val padX = 28f * density.density

        // Unified collision rects so signs stay legible without swallowing turn signs!
        val occupied = ArrayList<android.graphics.RectF>(roadSigns.size + drivingSigns.size)
        fun tryReserve(cx: Float, cy: Float, halfW: Float, halfH: Float): Boolean {
            if (cx !in padX..(maxW - padX) || cy !in topSafe..bottomSafe) return false
            val r = android.graphics.RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
            if (occupied.any { android.graphics.RectF.intersects(it, r) }) return false
            occupied.add(r)
            return true
        }

        // Priority 1: yellow-framed median turn-restriction & mandatory signs (always visible!)
        turnSigns.forEach { sign ->
            if (!tryReserve(sign.xPx, sign.yPx, 17f * density.density, 21f * density.density)) return@forEach
            YellowMedianTurnSign(
                kind = sign.kind,
                modifier = Modifier.offset {
                    IntOffset(
                        x = (sign.xPx - 15f * density.density).roundToInt(),
                        y = (sign.yPx - 36f * density.density).roundToInt(),
                    )
                },
            )
        }

        // Priority 2: crisp Khmer/English street-name signs
        roadSigns.forEach { sign ->
            if (!tryReserve(sign.xPx, sign.yPx, 64f * density.density, 16f * density.density)) return@forEach
            val bg = when (sign.tier) {
                1 -> Color(0xFF0F766E)
                2 -> Color(0xFF0E7490)
                else -> Color(0xFF334155)
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = bg.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (sign.xPx - 52f * density.density).roundToInt(),
                            y = (sign.yPx - 12f * density.density).roundToInt(),
                        )
                    }
                    .shadow(3.dp, RoundedCornerShape(6.dp)),
            ) {
                Text(
                    text = sign.name,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }

        // Priority 3: real OSM driving signs (speed, signal, stop, crosswalk, police)
        otherDrivingSigns.forEach { sign ->
            if (!tryReserve(sign.xPx, sign.yPx, 17f * density.density, 16f * density.density)) return@forEach
            val mod = Modifier
                .offset {
                    IntOffset(
                        x = (sign.xPx - 13f * density.density).roundToInt(),
                        y = (sign.yPx - 13f * density.density).roundToInt(),
                    )
                }
                .shadow(3.dp, CircleShape)

            when (sign.kind) {
                DrivingSignKind.SPEED_60, DrivingSignKind.SPEED_40, DrivingSignKind.SPEED -> {
                    val label = when (sign.kind) {
                        DrivingSignKind.SPEED_60 -> "60"
                        DrivingSignKind.SPEED_40 -> "40"
                        else -> if (sign.value > 0) sign.value.toString() else "40"
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.5.dp, Color(0xFFDC2626)),
                        modifier = mod.size(26.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                            )
                        }
                    }
                }
                DrivingSignKind.SIGNAL -> {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.2.dp, Color.White),
                        modifier = mod.size(width = 14.dp, height = 26.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.size(5.dp).background(Color(0xFFEF4444), CircleShape))
                            Box(Modifier.size(5.dp).background(Color(0xFFF59E0B), CircleShape))
                            Box(Modifier.size(5.dp).background(Color(0xFF22C55E), CircleShape))
                        }
                    }
                }
                DrivingSignKind.STOP -> {
                    Surface(
                        shape = androidx.compose.foundation.shape.CutCornerShape(30),
                        color = Color(0xFFDC2626),
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = mod.heightIn(min = 24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                            Text(text = "STOP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1)
                        }
                    }
                }
                DrivingSignKind.CROSSWALK -> {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color(0xFF2563EB),
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = mod.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                DrivingSignKind.POLICE -> {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E3A8A),
                        border = BorderStroke(1.5.dp, Color(0xFFFACC15)),
                        modifier = mod.size(24.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "P", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFACC15), maxLines = 1)
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun YellowMedianTurnSign(
    kind: DrivingSignKind,
    modifier: Modifier = Modifier,
) {
    val isMandatory = kind == DrivingSignKind.ONLY_STRAIGHT || kind == DrivingSignKind.ONLY_RIGHT || kind == DrivingSignKind.ONLY_LEFT
    val signIcon = when (kind) {
        DrivingSignKind.NO_LEFT_TURN, DrivingSignKind.ONLY_LEFT -> Icons.Rounded.TurnLeft
        DrivingSignKind.NO_RIGHT_TURN, DrivingSignKind.ONLY_RIGHT -> Icons.Rounded.TurnRight
        DrivingSignKind.NO_U_TURN -> Icons.Rounded.UTurnLeft
        else -> Icons.Rounded.ArrowUpward
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Cambodian-style yellow hazard backing plate with dark frame & mounted traffic sign
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color(0xFFFACC15),
            border = BorderStroke(1.5.dp, Color(0xFF0F172A)),
            shadowElevation = 4.dp,
            modifier = Modifier.size(30.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().drawWithContent {
                    // Subtle reflective yellow top sheen
                    drawRect(
                        color = Color(0xFFFEF08A),
                        size = size.copy(height = size.height * 0.22f),
                    )
                    drawContent()
                },
            ) {
                if (isMandatory) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF2563EB),
                        border = BorderStroke(1.4.dp, Color.White),
                        modifier = Modifier.size(21.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(signIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        border = BorderStroke(2.2.dp, Color(0xFFDC2626)),
                        modifier = Modifier.size(22.dp).drawWithContent {
                            drawContent()
                            drawLine(
                                color = Color(0xFFDC2626),
                                start = Offset(size.width * 0.22f, size.height * 0.22f),
                                end = Offset(size.width * 0.78f, size.height * 0.78f),
                                strokeWidth = 2.3.dp.toPx(),
                            )
                        },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(signIcon, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
        // Mounting post stem + amber collar anchoring the sign onto the yellow median
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 6.dp)
                .background(Color(0xFF0F172A)),
        )
        Box(
            modifier = Modifier
                .size(width = 8.dp, height = 2.5.dp)
                .background(Color(0xFFFACC15), RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
internal fun ProjectedLabelsOverlay(
    labels: List<ProjectedSpotLabel>,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val topSafe = with(density) { 128.dp.toPx() }
        val bottomSafe = maxH - with(density) { 185.dp.toPx() }

        labels.forEach { label ->
            if (label.xPx in 36f..(maxW - 36f) && label.yPx in topSafe..bottomSafe) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (label.isSelected) {
                        secondaryColor
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                    },
                    border = BorderStroke(
                        width = if (label.isSelected) 1.5.dp else 1.dp,
                        color = if (label.isSelected) secondaryColor else colors.border,
                    ),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (label.xPx - 58f * density.density).roundToInt(),
                                y = (label.yPx - 44f * density.density).roundToInt(),
                            )
                        }
                        .shadow(if (label.isSelected) 6.dp else 2.dp, RoundedCornerShape(50))
                        .clickable { onSelect(label.placeId) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    color = if (label.isSelected) {
                                        MaterialTheme.colorScheme.onSecondary
                                    } else {
                                        primaryColor
                                    },
                                    shape = CircleShape,
                                ),
                        )
                        Text(
                            text = label.title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (label.isSelected) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompassControlButton(
    bearing: Float,
    onResetNorth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        onClick = onResetNorth,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .size(42.dp)
            .shadow(4.dp, CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Navigation,
                contentDescription = tr("Reset north", "ទិសខាងជើង", "重置正北"),
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = -bearing },
            )
        }
    }
}

@Composable
internal fun FirstPersonWalkPad(
    onStepForward: () -> Unit,
    onStepBackward: () -> Unit,
    onTurnLeft: () -> Unit,
    onTurnRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            PadButton(onClick = onStepForward) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = tr("Move forward", "ទៅមុខ", "前进"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PadButton(onClick = onTurnLeft) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                        contentDescription = tr("Turn left", "បត់ឆ្វេង", "左转"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
                PadButton(onClick = onTurnRight) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                        contentDescription = tr("Turn right", "បត់ស្តាំ", "右转"),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            PadButton(onClick = onStepBackward) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = tr("Move back", "ថយក្រោយ", "后退"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun PadButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
internal fun BuildingInspectCard(
    info: SelectedBuildingInfo,
    onNavigateHere: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val typeLabel = when (info.archetype) {
        "hotel" -> tr("Hotel", "សណ្ឋាគារ", "酒店")
        "apartment" -> tr("Apartment / Office", "អាផាតមិន", "公寓/办公")
        "shophouse" -> tr("Shophouse", "ផ្ទះអាជីវកម្ម", "商铺骑楼")
        "commercial" -> tr("Commercial", "ពាណិជ្ជកម្ម", "商业建筑")
        "civic" -> tr("Public / School", "អគារសាធារណៈ", "公共建筑")
        "temple" -> tr("Temple", "ប្រាសាទ", "寺庙")
        else -> tr("House", "ផ្ទះ", "住宅")
    }
    val typeIcon = when (info.archetype) {
        "hotel" -> Icons.Rounded.Hotel
        "apartment" -> Icons.Rounded.Apartment
        "shophouse", "commercial" -> Icons.Rounded.Storefront
        "civic" -> Icons.Rounded.LocationCity
        "temple" -> Icons.Rounded.TempleBuddhist
        else -> Icons.Rounded.Home
    }
    val heightText = String.format(Locale.US, "%.1f m", info.heightMeters)
    val floorsText = tr("${info.floors}F", "${info.floors} ជាន់", "${info.floors} 层")
    val satUrl = FeaturedRoadRouter.satelliteTileUrl(info.lat, info.lng, zoom = 18)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Real Esri satellite aerial photo thumbnail of this exact building!
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.localBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = typeIcon,
                        contentDescription = null,
                        tint = colors.localText,
                        modifier = Modifier.size(26.dp),
                    )
                    AsyncImage(
                        model = satUrl,
                        contentDescription = info.name.ifBlank { typeLabel },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = info.name.ifBlank { typeLabel },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (info.isMeasuredHeight) {
                            "$typeLabel  $heightText  $floorsText  OSM"
                        } else {
                            "$typeLabel  $heightText  $floorsText"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = String.format(Locale.US, "%.4f, %.4f", info.lat, info.lng),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onNavigateHere,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 42.dp),
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(17.dp))
                    Text(
                        text = tr("Navigate", "នាំផ្លូវ", "导航"),
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onOpenExternalMaps,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(17.dp))
                    Text(
                        text = tr("Maps", "ផែនទី", "地图"),
                        modifier = Modifier.padding(start = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AvatarSelectorRow(
    selected: TravelAvatar,
    onSelect: (TravelAvatar) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TravelAvatar.entries.forEach { avatar ->
            val isActive = avatar == selected
            val accent = Color(android.graphics.Color.parseColor(avatar.accentHex))
            Surface(
                onClick = { onSelect(avatar) },
                shape = RoundedCornerShape(12.dp),
                color = if (isActive) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (isActive) accent else colors.border),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = avatar.icon,
                        contentDescription = null,
                        tint = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = tr(avatar.labelEn, avatar.labelKm, avatar.labelZh),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}

internal fun maneuverIcon(type: ManeuverType): androidx.compose.ui.graphics.vector.ImageVector = when (type) {
    ManeuverType.STRAIGHT -> Icons.Rounded.Straight
    ManeuverType.SLIGHT_LEFT -> Icons.Rounded.TurnSlightLeft
    ManeuverType.LEFT -> Icons.Rounded.TurnLeft
    ManeuverType.SHARP_LEFT -> Icons.Rounded.TurnSharpLeft
    ManeuverType.SLIGHT_RIGHT -> Icons.Rounded.TurnSlightRight
    ManeuverType.RIGHT -> Icons.Rounded.TurnRight
    ManeuverType.SHARP_RIGHT -> Icons.Rounded.TurnSharpRight
    ManeuverType.U_TURN -> Icons.Rounded.UTurnLeft
    ManeuverType.KEEP_LEFT -> Icons.Rounded.ForkLeft
    ManeuverType.KEEP_RIGHT -> Icons.Rounded.ForkRight
    ManeuverType.ROUNDABOUT -> Icons.Rounded.RoundaboutLeft
    ManeuverType.LANE_SWITCH -> Icons.Rounded.ArrowUpward
    ManeuverType.ARRIVE -> Icons.Rounded.Place
}

@Composable
internal fun localizedManeuverLabel(hint: RouteTurnHint): String = when (hint.maneuver) {
    ManeuverType.LEFT -> tr(hint.instruction, "បត់ឆ្វេង", "左转")
    ManeuverType.SLIGHT_LEFT -> tr(hint.instruction, "បត់ឆ្វេងបន្តិច", "向左前方")
    ManeuverType.SHARP_LEFT -> tr(hint.instruction, "បត់ឆ្វេងកោងខ្លាំង", "急左转")
    ManeuverType.RIGHT -> tr(hint.instruction, "បត់ស្តាំ", "右转")
    ManeuverType.SLIGHT_RIGHT -> tr(hint.instruction, "បត់ស្តាំបន្តិច", "向右前方")
    ManeuverType.SHARP_RIGHT -> tr(hint.instruction, "បត់ស្តាំកោងខ្លាំង", "急右转")
    ManeuverType.U_TURN -> tr(hint.instruction, "បត់ត្រឡប់ក្រោយ", "掉头")
    ManeuverType.KEEP_LEFT -> tr(hint.instruction, "រក្សាគន្លងឆ្វេង", "靠左行驶")
    ManeuverType.KEEP_RIGHT -> tr(hint.instruction, "រក្សាគន្លងស្តាំ", "靠右行驶")
    ManeuverType.ROUNDABOUT -> tr(hint.instruction, "ចេញច្រកទី ${hint.roundaboutExit.coerceAtLeast(1)} នៅរង្វង់មូល", "环岛第 ${hint.roundaboutExit.coerceAtLeast(1)} 出口")
    ManeuverType.ARRIVE -> tr(hint.instruction, "ដល់គោលដៅ", "已到达目的地")
    else -> tr(hint.instruction, "បន្តទៅមុខ", "继续直行")
}

private fun laneKindIcon(kind: String): androidx.compose.ui.graphics.vector.ImageVector = when (kind) {
    "l" -> Icons.Rounded.TurnLeft
    "r" -> Icons.Rounded.TurnRight
    "sl" -> Icons.Rounded.ForkLeft
    "sr" -> Icons.Rounded.ForkRight
    "lr" -> Icons.Rounded.UTurnLeft
    else -> Icons.Rounded.ArrowUpward
}

@Composable
internal fun UpcomingRoadAlertChip(
    alert: UpcomingRoadAlert,
    modifier: Modifier = Modifier,
) {
    val bg = when (alert.kind) {
        DrivingSignKind.SPEED -> Color(0xFFDC2626)
        DrivingSignKind.POLICE -> Color(0xFF1E3A8A)
        DrivingSignKind.SIGNAL -> Color(0xFF0F172A)
        DrivingSignKind.STOP -> Color(0xFFB91C1C)
        else -> Color(0xFF0E7490)
    }
    val text = when (alert.kind) {
        DrivingSignKind.SPEED -> tr("Speed limit ${alert.speedKmh} km/h", "ល្បឿនកំណត់ ${alert.speedKmh} km/h", "限速 ${alert.speedKmh} km/h")
        DrivingSignKind.POLICE -> tr("Police ahead ${alert.distanceMeters} m", "ប៉ូលិសខាងមុខ ${alert.distanceMeters} m", "前方警务 ${alert.distanceMeters} 米")
        DrivingSignKind.SIGNAL -> tr("Traffic light ${alert.distanceMeters} m", "ភ្លើងស្តុបខាងមុខ ${alert.distanceMeters} m", "前方红绿灯 ${alert.distanceMeters} 米")
        DrivingSignKind.STOP -> tr("Stop sign ${alert.distanceMeters} m", "សញ្ញាឈប់ ${alert.distanceMeters} m", "前方停车 ${alert.distanceMeters} 米")
        DrivingSignKind.CROSSWALK -> tr("Crosswalk ${alert.distanceMeters} m", "ផ្លូវថ្មើរជើង ${alert.distanceMeters} m", "前方人行道 ${alert.distanceMeters} 米")
        else -> ""
    }
    if (text.isBlank()) return
    Surface(
        shape = RoundedCornerShape(50),
        color = bg.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = modifier.padding(horizontal = 14.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (alert.kind == DrivingSignKind.SIGNAL) {
                Box(Modifier.size(7.dp).background(Color(0xFFEF4444), CircleShape))
                Box(Modifier.size(7.dp).background(Color(0xFFF59E0B), CircleShape))
                Box(Modifier.size(7.dp).background(Color(0xFF22C55E), CircleShape))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun TurnHintBanner(
    hint: RouteTurnHint,
    accentColor: Color,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val distLabel = if (hint.distanceMeters >= 1000) {
        DistanceFormatter.formatKm(hint.distanceMeters / 1000.0)
    } else {
        "${hint.distanceMeters.roundToInt()} m"
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = accentColor,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = maneuverIcon(hint.maneuver),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = distLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = localizedManeuverLabel(hint),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Google Maps-style Lane Guidance Strip showing exact target lane(s)!
                    if (hint.lanes.size >= 2) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.24f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                hint.lanes.forEach { lane ->
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (lane.isRecommended) Color.White.copy(alpha = 0.28f) else Color.Transparent,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = laneKindIcon(lane.kind),
                                            contentDescription = null,
                                            tint = if (lane.isRecommended) Color.White else Color.White.copy(alpha = 0.36f),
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
        // Secondary "Then..." preview chip when another maneuver follows within 150 m
        hint.thenHint?.let { then ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.88f),
                shadowElevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = tr("Then", "បន្ទាប់", "然后"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Icon(
                        imageVector = maneuverIcon(then.maneuver),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    if (then.streetName.isNotBlank()) {
                        Text(
                            text = then.streetName,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RouteStepsSheet(
    route: ActiveRoadRoute,
    accentColor: Color,
    onDismiss: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = tr("Route Steps", "ជំហាននាំផ្លូវ", "路线详情"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (route.signalCount > 0) {
                    Surface(shape = RoundedCornerShape(50), color = colors.localBg) {
                        Text(
                            text = tr("${route.signalCount} signals", "ភ្លើងស្តុប ${route.signalCount}", "${route.signalCount} 个红绿灯"),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(items = route.steps.indices.toList(), key = { it }, contentType = { "step" }) { idx ->
                    val step = route.steps[idx]
                    val distLabel = if (step.distanceMeters >= 1000) {
                        DistanceFormatter.formatKm(step.distanceMeters / 1000.0)
                    } else {
                        "${step.distanceMeters.roundToInt()} m"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = maneuverIcon(step.maneuver),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.instruction,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (step.lanes.size >= 2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        step.lanes.forEach { l ->
                                            Icon(
                                                imageVector = laneKindIcon(l.kind),
                                                contentDescription = null,
                                                tint = if (l.isRecommended) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = distLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DroppedPinCard(
    pin: DroppedPinInfo,
    onNavigateHere: () -> Unit,
    onSetAsHome: () -> Unit,
    onSetAsStart: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val satUrl = FeaturedRoadRouter.satelliteTileUrl(pin.lat, pin.lng, zoom = 18)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.coralBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(26.dp))
                    AsyncImage(
                        model = satUrl,
                        contentDescription = pin.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pin.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (pin.isOutsideCity) {
                            tr("Outside offline city  Open Google Maps", "ក្រៅផែនទី  បើក Google Maps", "离线范围外  可使用 Google Maps")
                        } else {
                            String.format(Locale.US, "Dropped pin  %.5f, %.5f", pin.lat, pin.lng)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = if (pin.isOutsideCity) onOpenExternalMaps else onNavigateHere,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f).heightIn(min = 42.dp),
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(17.dp))
                    Text(
                        text = if (pin.isOutsideCity) "Google Maps" else tr("Navigate", "នាំផ្លូវ", "导航"),
                        modifier = Modifier.padding(start = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onSetAsHome,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = tr("Home", "ផ្ទះ", "设为家"),
                        modifier = Modifier.padding(start = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!pin.isOutsideCity) {
                    OutlinedButton(
                        onClick = onSetAsStart,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.9f).heightIn(min = 42.dp),
                    ) {
                        Text(text = tr("Start", "ចាប់ផ្តើម", "起点"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActiveNavigationCard(
    route: ActiveRoadRoute,
    selectedAvatar: TravelAvatar,
    remainingMeters: Double,
    liveSpeedKmh: Double,
    speedLimitKmh: Int?,
    isSimulating: Boolean,
    voiceEnabled: Boolean,
    onToggleSimulate: () -> Unit,
    onToggleVoice: () -> Unit,
    onSelectAlternate: () -> Unit = {},
    onOpenExternalMaps: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val accent = Color(android.graphics.Color.parseColor(selectedAvatar.accentHex))
    val distText = DistanceFormatter.formatKm(remainingMeters / 1000.0)
    val baseEtaMin = route.etaMinutes(selectedAvatar)
    val fracRem = if (route.distanceMeters > 1.0) (remainingMeters / route.distanceMeters).coerceIn(0.0, 1.0) else 1.0
    val liveMpm = liveSpeedKmh * 1000.0 / 60.0
    val etaMin = if (liveSpeedKmh >= 6.0 && route.etaSeconds > 1.0) {
        val avgMpm = (route.distanceMeters / (route.etaSeconds / 60.0)).coerceAtLeast(60.0)
        val effMpm = 0.55 * liveMpm + 0.45 * avgMpm
        (remainingMeters / effMpm).roundToInt().coerceAtLeast(1)
    } else {
        (baseEtaMin * fracRem).roundToInt().coerceAtLeast(1)
    }
    val arrivalTime = java.text.SimpleDateFormat("HH:mm", Locale.US).format(
        java.util.Date(System.currentTimeMillis() + etaMin * 60_000L),
    )
    val overLimit = speedLimitKmh != null && liveSpeedKmh > speedLimitKmh + 2.0
    val altRoute = route.alternateRoute

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, if (overLimit) Color(0xFFDC2626) else accent.copy(alpha = 0.65f)),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (overLimit) Color(0xFFDC2626) else accent,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${liveSpeedKmh.roundToInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                        Text(
                            text = if (speedLimitKmh != null) "/$speedLimitKmh km/h" else "km/h",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = route.destinationName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sigText = if (route.signalCount > 0) "  ${route.signalCount} sig" else ""
                    Text(
                        text = tr(
                            "$distText  Arrive $arrivalTime$sigText",
                            "$distText  ដល់ $arrivalTime",
                            "$distText  $arrivalTime 到达",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = colors.localBg) {
                    Text(
                        text = "${etaMin}m",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
            if (altRoute != null) {
                val deltaMin = (altRoute.etaMinutes(selectedAvatar) - baseEtaMin)
                val deltaStr = if (deltaMin > 0) "+${deltaMin} min" else if (deltaMin < 0) "${deltaMin} min" else tr("Same time", "ពេលស្មើ", "耗时相同")
                Surface(
                    onClick = onSelectAlternate,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Route, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = tr(
                                "Alternate route  $deltaStr  ${DistanceFormatter.formatKm(altRoute.distanceMeters / 1000.0)}",
                                "ផ្លូវជំនួស  $deltaStr",
                                "备选路线  $deltaStr",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onToggleSimulate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                ) {
                    Text(
                        text = if (isSimulating) tr("Pause", "ផ្អាក", "暂停") else tr("Simulate", "សាកល្បង", "模拟"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onToggleVoice,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.9f).heightIn(min = 40.dp),
                ) {
                    Text(
                        text = if (voiceEnabled) tr("Voice On", "សំឡេង", "语音") else tr("Muted", "បិទសំឡេង", "静音"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onStop,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f).heightIn(min = 40.dp),
                ) {
                    Text(text = tr("Stop", "ឈប់", "结束"), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapSettingsSheet(
    cameraMode: FeaturedCameraMode,
    mapStyleMode: FeaturedMapStyleMode,
    selectedAvatar: TravelAvatar,
    showStreetSigns: Boolean,
    showDrivingSigns: Boolean,
    voiceEnabled: Boolean,
    avoidDirtRoads: Boolean,
    homePlace: SavedHomePlace?,
    graphicsQuality: MapGraphicsQuality,
    slopedBridges3d: Boolean,
    bridgeHeight: MapBridgeHeight,
    showParkTrees: Boolean,
    showShadows: Boolean,
    showAtmosphere: Boolean,
    timeOfDay: MapTimeOfDay,
    showCityLights: Boolean,
    showClouds: Boolean,
    showSandAndDetails: Boolean,
    deviceProfile: DevicePerformanceProfile?,
    onSelectCameraMode: (FeaturedCameraMode) -> Unit,
    onSelectMapStyleMode: (FeaturedMapStyleMode) -> Unit,
    onSelectAvatar: (TravelAvatar) -> Unit,
    onToggleStreetSigns: (Boolean) -> Unit,
    onToggleDrivingSigns: (Boolean) -> Unit,
    onToggleVoice: (Boolean) -> Unit,
    onToggleAvoidDirtRoads: (Boolean) -> Unit,
    onPickHomeOnMap: () -> Unit,
    onSetHomeToGps: () -> Unit,
    onClearHome: () -> Unit,
    onSelectGraphicsQuality: (MapGraphicsQuality) -> Unit,
    onToggleSlopedBridges3d: (Boolean) -> Unit,
    onSelectBridgeHeight: (MapBridgeHeight) -> Unit,
    onToggleParkTrees: (Boolean) -> Unit,
    onToggleShadows: (Boolean) -> Unit,
    onToggleAtmosphere: (Boolean) -> Unit,
    onSelectTimeOfDay: (MapTimeOfDay) -> Unit,
    onToggleCityLights: (Boolean) -> Unit,
    onToggleClouds: (Boolean) -> Unit,
    onToggleSandAndDetails: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = tr("Map Settings", "ការកំណត់ផែនទី", "地图设置"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = tr("Map Style", "រចនាប័ទ្មផែនទី", "地图样式"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    FeaturedMapStyleMode.VECTOR to tr("Vector 3D", "វ៉ិចទ័រ 3D", "矢量 3D"),
                    FeaturedMapStyleMode.SATELLITE_3D to tr("Sat 3D", "ផ្កាយរណប 3D", "卫星 3D"),
                    FeaturedMapStyleMode.SATELLITE to tr("Satellite", "ផ្កាយរណប", "卫星图"),
                ).forEach { (mode, label) ->
                    val active = mapStyleMode == mode
                    Surface(
                        onClick = { onSelectMapStyleMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (active) primaryColor else colors.border),
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Text(
                text = tr("View Mode", "របៀបមើល", "视角模式"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    FeaturedCameraMode.VIEW_3D to "3D",
                    FeaturedCameraMode.FIRST_PERSON to tr("Street", "ផ្លូវ", "街景"),
                    FeaturedCameraMode.VIEW_2D to "2D",
                ).forEach { (mode, label) ->
                    val active = cameraMode == mode
                    Surface(
                        onClick = { onSelectCameraMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (active) primaryColor else colors.border),
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = tr("Graphics", "ក្រាហ្វិក", "画质"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val badgeText = when {
                    graphicsQuality == MapGraphicsQuality.CUSTOM -> tr("Custom", "ផ្ទាល់ខ្លួន", "自定义")
                    deviceProfile != null && graphicsQuality == deviceProfile.recommendedQuality ->
                        tr("Recommended", "ណែនាំ", "推荐")
                    else -> null
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = primaryColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (deviceProfile != null) {
                val recLabel = when (deviceProfile.recommendedQuality) {
                    MapGraphicsQuality.LOW -> tr("Low", "ទាប", "低")
                    MapGraphicsQuality.BALANCED -> tr("Balanced", "មធ្យម", "均衡")
                    else -> tr("High", "ខ្ពស់", "高")
                }
                val ramTxt = String.format(Locale.US, "%.1f GB", deviceProfile.totalRamGb)
                Text(
                    text = tr(
                        "Best for this phone: $recLabel ($ramTxt RAM, ${deviceProfile.cpuCores} cores)",
                        "សមស្របសម្រាប់ទូរសព្ទនេះ៖ $recLabel ($ramTxt RAM)",
                        "本机推荐：$recLabel（$ramTxt 内存）",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MapGraphicsQuality.LOW to tr("Low", "ទាប", "低"),
                    MapGraphicsQuality.BALANCED to tr("Balanced", "មធ្យម", "均衡"),
                    MapGraphicsQuality.HIGH to tr("High", "ខ្ពស់", "高"),
                ).forEach { (q, label) ->
                    val active = graphicsQuality == q
                    Surface(
                        onClick = { onSelectGraphicsQuality(q) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (active) primaryColor else colors.border),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            SettingsToggleRow(
                label = tr("3D Raised Bridges (Beta)", "ស្ពាន 3D ខ្ពស់ (សាកល្បង)", "立体抬高桥梁（测试）"),
                checked = slopedBridges3d,
                onCheckedChange = onToggleSlopedBridges3d,
            )
            if (slopedBridges3d) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = tr("Bridge Height", "កម្ពស់ស្ពាន", "桥高"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                    MapBridgeHeight.entries.forEach { bh ->
                        val active = bridgeHeight == bh
                        Surface(
                            onClick = { onSelectBridgeHeight(bh) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (active) primaryColor else colors.border),
                            modifier = Modifier.weight(1f).heightIn(min = 32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = bh.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            SettingsToggleRow(
                label = tr("3D Park Trees", "ដើមឈើ 3D សួន", "3D 公园树木"),
                checked = showParkTrees,
                onCheckedChange = onToggleParkTrees,
            )
            SettingsToggleRow(
                label = tr("Cast Shadows", "ស្រមោល", "投射阴影"),
                checked = showShadows,
                onCheckedChange = onToggleShadows,
            )
            SettingsToggleRow(
                label = tr("Sky Fog & Depth", "អ័ព្ទមេឃ", "雾效与景深"),
                checked = showAtmosphere,
                onCheckedChange = onToggleAtmosphere,
            )

            Text(
                text = tr("Time of Day", "ពេលវេលា", "时间光线"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapTimeOfDay.entries.forEach { mode ->
                    val active = timeOfDay == mode
                    Surface(
                        onClick = { onSelectTimeOfDay(mode) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) primaryColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (active) primaryColor else colors.border),
                        modifier = Modifier.weight(1f).heightIn(min = 36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = tr(mode.labelEn, mode.labelKm, mode.labelZh),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            SettingsToggleRow(
                label = tr("Night City Lights", "ភ្លើងទីក្រុងពេលយប់", "夜间城市灯光"),
                checked = showCityLights,
                onCheckedChange = onToggleCityLights,
            )
            SettingsToggleRow(
                label = tr("Clouds & Night Stars", "ពពក និងផ្កាយ", "云层与星空"),
                checked = showClouds,
                onCheckedChange = onToggleClouds,
            )
            SettingsToggleRow(
                label = tr("Sand, Parks & Ground Color", "ខ្សាច់ សួន និងពណ៌ដី", "沙滩、公园与地面色"),
                checked = showSandAndDetails,
                onCheckedChange = onToggleSandAndDetails,
            )

            Text(
                text = tr("Vehicle Avatar", "យានជំនិះ", "出行图标"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AvatarSelectorRow(selected = selectedAvatar, onSelect = onSelectAvatar)

            SettingsToggleRow(
                label = tr("Street Name Signs", "ផ្លាកឈ្មោះផ្លូវ", "道路名称标牌"),
                checked = showStreetSigns,
                onCheckedChange = onToggleStreetSigns,
            )
            SettingsToggleRow(
                label = tr("Real OSM Traffic & Speed Signs", "ផ្លាកចរាចរណ៍ & ល្បឿន", "交通灯与限速标志"),
                checked = showDrivingSigns,
                onCheckedChange = onToggleDrivingSigns,
            )
            SettingsToggleRow(
                label = tr("Voice Navigation", "សំឡេងនាំផ្លូវ", "语音导航"),
                checked = voiceEnabled,
                onCheckedChange = onToggleVoice,
            )
            SettingsToggleRow(
                label = tr("Avoid Dirt Roads", "ជៀសវាងផ្លូវដី", "避开土路"),
                checked = avoidDirtRoads,
                onCheckedChange = onToggleAvoidDirtRoads,
            )

            Text(
                text = tr("My Home Place", "ទីតាំងផ្ទះខ្ញុំ", "我的家"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onPickHomeOnMap(); onDismiss() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                ) {
                    Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(text = tr("Pick on Map", "ជ្រើសលើផែនទី", "地图选点"), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                }
                OutlinedButton(
                    onClick = { onSetHomeToGps(); onDismiss() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 38.dp),
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(text = tr("Use GPS", "ប្រើ GPS", "用当前位置"), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                }
            }
            if (homePlace != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${homePlace.label}  ${String.format(Locale.US, "%.4f, %.4f", homePlace.lat, homePlace.lng)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onClearHome,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = tr("Clear", "លុប", "清除"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Text(
                text = tr("Long-press anywhere on map to drop a pin & navigate", "ចុចសង្កត់លើផែនទីដើម្បីដាក់ម្ជុល និងនាំផ្លូវ", "长按地图任意位置即可放置图钉并导航"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeaturedSearchSheet(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<MapSearchResult>,
    routeOriginOverride: RouteOriginOverride?,
    homePlace: SavedHomePlace?,
    onSetOriginOverride: (RouteOriginOverride?) -> Unit,
    onSearchExternalMaps: (String) -> Unit,
    onSelect: (MapSearchResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = TravelAppTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Origin selector pill (From My Location / My House / Pinned spot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = tr("From", "ចេញពី", "起点"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    onClick = { onSetOriginOverride(null) },
                    shape = RoundedCornerShape(50),
                    color = if (routeOriginOverride == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = tr("My Location", "ទីតាំងខ្ញុំ", "我的位置"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (routeOriginOverride == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1,
                    )
                }
                homePlace?.let { h ->
                    val isHomeStart = routeOriginOverride?.label == h.label
                    Surface(
                        onClick = { onSetOriginOverride(RouteOriginOverride(h.label, RoutePoint(h.lat, h.lng))) },
                        shape = RoundedCornerShape(50),
                        color = if (isHomeStart) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = h.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isHomeStart) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                        )
                    }
                }
                if (routeOriginOverride != null && routeOriginOverride.label != homePlace?.label) {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondary) {
                        Text(
                            text = routeOriginOverride.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = tr("Search place, street, Home, or lat, lng", "ស្វែងរកទីតាំង ផ្លូវ ផ្ទះ ឬកូអរដោនេ", "搜索地点、街道、家或坐标"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        Surface(
                            onClick = { onQueryChange("") },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(26.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (results.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
                        Text(
                            text = tr("No matches yet (pan closer to load buildings)", "រកមិនឃើញ (ពង្រីកជិតតំបន់ដើម្បីផ្ទុកអគារ)", "暂无匹配（缩放至区域以加载建筑）"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    items(items = results, key = { it.id }, contentType = { it.kind }) { item ->
                        Surface(
                            onClick = { onSelect(item) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = when (item.kind) {
                                        "home" -> Icons.Rounded.Home
                                        "building" -> Icons.Rounded.Apartment
                                        "spot" -> Icons.Rounded.LocationCity
                                        "street" -> Icons.Rounded.Route
                                        "pin" -> Icons.Rounded.Place
                                        else -> Icons.Rounded.LocationOn
                                    },
                                    contentDescription = null,
                                    tint = if (item.kind == "home" || item.kind == "pin") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                if (query.trim().length >= 2) {
                    item(key = "external_maps", contentType = "external") {
                        Surface(
                            onClick = { onSearchExternalMaps(query.trim()) },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.localBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = tr("Search \"${query.trim()}\" in Google Maps", "ស្វែងរកក្នុង Google Maps", "在 Google Maps 中搜索"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
internal fun FeaturedPlacePreviewCard(
    place: Place,
    showKhrPrimary: Boolean,
    onDetails: () -> Unit,
    onNavigateHere: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = TravelAppTheme.colors
    val price = CurrencyFormatter.formatPrimary(
        usd = place.visitorPriceUsd,
        showKhrPrimary = showKhrPrimary,
    )
    val satUrl = FeaturedRoadRouter.satelliteTileUrl(place.latitude, place.longitude, zoom = 18)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.localBg),
                ) {
                    AsyncImage(
                        model = satUrl,
                        contentDescription = place.localizedTitle(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.localizedTitle(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = place.openingHours.ifBlank { place.address },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.coralBg,
                ) {
                    Text(
                        text = price,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.visitorText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1,
                    )
                }
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onNavigateHere,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 42.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = tr("Navigate", "នាំផ្លូវ", "导航"),
                        modifier = Modifier.padding(start = 6.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onDetails,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                ) {
                    Text(
                        text = tr("Details", "ព័ត៌មានលម្អិត", "详情"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
