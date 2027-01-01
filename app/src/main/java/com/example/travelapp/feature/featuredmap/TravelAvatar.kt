package com.example.travelapp.feature.featuredmap

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.cos
import kotlin.math.sin

enum class TravelAvatar(
    val id: String,
    val labelEn: String,
    val labelKm: String,
    val labelZh: String,
    val speedMetersPerMin: Double,
    val accentHex: String,
    val icon: ImageVector,
) {
    MOTOR(
        id = "motor",
        labelEn = "Motor",
        labelKm = "ម៉ូតូ",
        labelZh = "摩托",
        speedMetersPerMin = 433.0,
        accentHex = "#F97316",
        icon = Icons.Rounded.TwoWheeler,
    ),
    CAR(
        id = "car",
        labelEn = "Car",
        labelKm = "ឡាន",
        labelZh = "汽车",
        speedMetersPerMin = 333.0,
        accentHex = "#0E7490",
        icon = Icons.Rounded.DirectionsCar,
    ),
    BIKE(
        id = "bike",
        labelEn = "Bike",
        labelKm = "កង់",
        labelZh = "单车",
        speedMetersPerMin = 217.0,
        accentHex = "#059669",
        icon = Icons.AutoMirrored.Rounded.DirectionsBike,
    ),
    HUMAN(
        id = "human",
        labelEn = "Walk",
        labelKm = "ដើរ",
        labelZh = "步行",
        speedMetersPerMin = 80.0,
        accentHex = "#0284C7",
        icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
    );
}

/**
 * Generates REAL multi-part 3D extruded vehicle models directly in MapLibre `FillExtrusionLayer`.
 * All parts rotate smoothly with live GPS/route heading and receive golden-hour directional light!
 */
internal fun createVehicle3DGeoJson(
    lat: Double,
    lng: Double,
    bearingDeg: Float,
    avatar: TravelAvatar,
    scale: Double = 1.25,
): String {
    val rad = Math.toRadians(bearingDeg.toDouble())
    val sinB = sin(rad)
    val cosB = cos(rad)
    val metersPerDegLat = 111_320.0
    val metersPerDegLng = metersPerDegLat * cos(Math.toRadians(lat)).coerceAtLeast(0.1)

    // Convert local vehicle coords (x=right m, y=forward m) -> rotated (lng, lat)
    fun toLngLat(localX: Double, localY: Double): Pair<Double, Double> {
        val sx = localX * scale
        val sy = localY * scale
        val east = sx * cosB + sy * sinB
        val north = -sx * sinB + sy * cosB
        return (lng + east / metersPerDegLng) to (lat + north / metersPerDegLat)
    }

    val sb = StringBuilder(2048)
    sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
    var first = true

    fun box(cx: Double, cy: Double, halfW: Double, halfL: Double, mh: Double, h: Double, color: String) {
        if (!first) sb.append(',')
        first = false
        val p1 = toLngLat(cx - halfW, cy - halfL)
        val p2 = toLngLat(cx + halfW, cy - halfL)
        val p3 = toLngLat(cx + halfW, cy + halfL)
        val p4 = toLngLat(cx - halfW, cy + halfL)
        sb.append("{\"type\":\"Feature\",\"properties\":{\"c\":\"")
            .append(color)
            .append("\",\"mh\":").append(mh * scale)
            .append(",\"h\":").append(h * scale)
            .append("},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
            .append('[').append(p1.first).append(',').append(p1.second).append("],")
            .append('[').append(p2.first).append(',').append(p2.second).append("],")
            .append('[').append(p3.first).append(',').append(p3.second).append("],")
            .append('[').append(p4.first).append(',').append(p4.second).append("],")
            .append('[').append(p1.first).append(',').append(p1.second).append("]]]}}")
    }

    when (avatar) {
        TravelAvatar.MOTOR -> {
            // Front & rear tires
            box(0.0, 1.45, 0.28, 0.55, 0.0, 0.95, "#1E293B")
            box(0.0, -1.40, 0.30, 0.58, 0.0, 0.95, "#1E293B")
            // Coral sculpted scooter chassis & fairings
            box(0.0, -0.05, 0.62, 1.65, 0.45, 1.55, "#F97316")
            // Front nose shield + bright glowing headlight
            box(0.0, 1.40, 0.54, 0.38, 1.15, 2.05, "#FB923C")
            box(0.0, 1.78, 0.32, 0.14, 1.45, 1.95, "#FEF08A")
            // Wide handlebars
            box(0.0, 1.15, 1.05, 0.14, 1.92, 2.18, "#E2E8F0")
            // Rider seat
            box(0.0, -0.55, 0.48, 0.85, 1.45, 1.82, "#0F172A")
            // Rider jacket + crisp white helmet
            box(0.0, -0.15, 0.48, 0.42, 1.75, 2.78, "#0E7490")
            box(0.0, -0.05, 0.34, 0.34, 2.75, 3.45, "#FFFFFF")
        }
        TravelAvatar.CAR -> {
            // 4 wheels
            box(-1.15, 1.6, 0.22, 0.55, 0.0, 0.85, "#0F172A")
            box(1.15, 1.6, 0.22, 0.55, 0.0, 0.85, "#0F172A")
            box(-1.15, -1.6, 0.22, 0.55, 0.0, 0.85, "#0F172A")
            box(1.15, -1.6, 0.22, 0.55, 0.0, 0.85, "#0F172A")
            // Ocean Teal lower chassis
            box(0.0, 0.0, 1.18, 2.55, 0.35, 1.48, "#0E7490")
            // Glass cabin & roof
            box(0.0, -0.20, 0.96, 1.38, 1.48, 2.32, "#1E293B")
            box(0.0, -0.25, 0.92, 1.15, 2.28, 2.52, "#38BDF8")
            // Dual headlights + taillights
            box(-0.72, 2.56, 0.28, 0.12, 0.85, 1.25, "#FEF08A")
            box(0.72, 2.56, 0.28, 0.12, 0.85, 1.25, "#FEF08A")
            box(-0.72, -2.56, 0.28, 0.10, 0.90, 1.25, "#EF4444")
            box(0.72, -2.56, 0.28, 0.10, 0.90, 1.25, "#EF4444")
        }
        TravelAvatar.BIKE -> {
            // Wheels
            box(0.0, 1.25, 0.14, 0.52, 0.0, 0.92, "#1E293B")
            box(0.0, -1.25, 0.14, 0.52, 0.0, 0.92, "#1E293B")
            // Emerald slim frame & handlebars
            box(0.0, 0.0, 0.18, 1.35, 0.55, 1.35, "#059669")
            box(0.0, 0.95, 0.82, 0.12, 1.50, 1.75, "#E2E8F0")
            // Cyclist torso + helmet
            box(0.0, -0.10, 0.42, 0.45, 1.40, 2.45, "#059669")
            box(0.0, 0.05, 0.30, 0.30, 2.45, 3.05, "#FFFFFF")
        }
        TravelAvatar.HUMAN -> {
            // Legs
            box(-0.28, 0.0, 0.20, 0.22, 0.0, 1.35, "#1E293B")
            box(0.28, 0.0, 0.20, 0.22, 0.0, 1.35, "#1E293B")
            // Torso + traveler backpack
            box(0.0, 0.0, 0.52, 0.34, 1.35, 2.52, "#0284C7")
            box(0.0, -0.45, 0.38, 0.24, 1.45, 2.38, "#F97316")
            // Head
            box(0.0, 0.0, 0.30, 0.30, 2.55, 3.22, "#FDE68A")
        }
    }

    sb.append("]}")
    return sb.toString()
}
