package com.example.travelapp.feature.featuredmap

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.ui.graphics.Color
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
    val accentColor: Color,
    val icon: ImageVector,
) {
    MOTOR(
        id = "motor",
        labelEn = "Motor",
        labelKm = "ម៉ូតូ",
        labelZh = "摩托",
        speedMetersPerMin = 433.0,
        accentHex = "#F97316",
        accentColor = Color(0xFFF97316),
        icon = Icons.Rounded.TwoWheeler,
    ),
    CAR(
        id = "car",
        labelEn = "Car",
        labelKm = "ឡាន",
        labelZh = "汽车",
        speedMetersPerMin = 333.0,
        accentHex = "#0E7490",
        accentColor = Color(0xFF0E7490),
        icon = Icons.Rounded.DirectionsCar,
    ),
    BIKE(
        id = "bike",
        labelEn = "Bike",
        labelKm = "កង់",
        labelZh = "单车",
        speedMetersPerMin = 217.0,
        accentHex = "#059669",
        accentColor = Color(0xFF059669),
        icon = Icons.AutoMirrored.Rounded.DirectionsBike,
    ),
    HUMAN(
        id = "human",
        labelEn = "Walk",
        labelKm = "ដើរ",
        labelZh = "步行",
        speedMetersPerMin = 80.0,
        accentHex = "#0284C7",
        accentColor = Color(0xFF0284C7),
        icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
    );
}

/**
 * Generates sculpted multi-part 3D extruded user models directly in MapLibre `FillExtrusionLayer`.
 * Local coordinates: x = right (m), y = forward (m), z = up (m). Rotates smoothly with heading.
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

    fun toLngLat(localX: Double, localY: Double): Pair<Double, Double> {
        val sx = localX * scale
        val sy = localY * scale
        val east = sx * cosB + sy * sinB
        val north = -sx * sinB + sy * cosB
        return (lng + east / metersPerDegLng) to (lat + north / metersPerDegLat)
    }

    val sb = StringBuilder(6144)
    sb.append("{\"type\":\"FeatureCollection\",\"features\":[")
    var first = true

    fun poly(pts: List<Pair<Double, Double>>, mh: Double, h: Double, color: String) {
        if (pts.size < 3) return
        if (!first) sb.append(',')
        first = false
        sb.append("{\"type\":\"Feature\",\"properties\":{\"c\":\"")
            .append(color)
            .append("\",\"mh\":").append(mh * scale)
            .append(",\"h\":").append(h * scale)
            .append("},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[[")
        for (pt in pts) {
            val ll = toLngLat(pt.first, pt.second)
            sb.append('[').append(ll.first).append(',').append(ll.second).append("],")
        }
        val firstLl = toLngLat(pts[0].first, pts[0].second)
        sb.append('[').append(firstLl.first).append(',').append(firstLl.second).append("]]]}}")
    }

    fun box(cx: Double, cy: Double, halfW: Double, halfL: Double, mh: Double, h: Double, color: String) {
        poly(
            listOf(
                (cx - halfW) to (cy - halfL),
                (cx + halfW) to (cy - halfL),
                (cx + halfW) to (cy + halfL),
                (cx - halfW) to (cy + halfL),
            ),
            mh, h, color,
        )
    }

    fun octagon(cx: Double, cy: Double, halfW: Double, halfL: Double, mh: Double, h: Double, color: String, chamfer: Double = 0.28) {
        val cw = halfW * chamfer
        val cl = halfL * chamfer
        poly(
            listOf(
                (cx - halfW + cw) to (cy - halfL),
                (cx + halfW - cw) to (cy - halfL),
                (cx + halfW) to (cy - halfL + cl),
                (cx + halfW) to (cy + halfL - cl),
                (cx + halfW - cw) to (cy + halfL),
                (cx - halfW + cw) to (cy + halfL),
                (cx - halfW) to (cy + halfL - cl),
                (cx - halfW) to (cy - halfL + cl),
            ),
            mh, h, color,
        )
    }

    when (avatar) {
        TravelAvatar.MOTOR -> {
            // Soft ground shadow skirt
            octagon(0.0, 0.0, 0.92, 1.98, 0.0, 0.06, "#0F172A", 0.38)
            // Front & rear tires + silver wheel hubs
            octagon(0.0, 1.48, 0.26, 0.56, 0.04, 0.96, "#0F172A", 0.35)
            box(0.0, 1.48, 0.30, 0.24, 0.28, 0.72, "#CBD5E1")
            octagon(0.0, -1.42, 0.30, 0.58, 0.04, 0.98, "#0F172A", 0.35)
            box(0.0, -1.42, 0.34, 0.24, 0.28, 0.74, "#CBD5E1")
            // Front fender & fork tubes
            octagon(0.0, 1.48, 0.34, 0.60, 0.88, 1.16, "#EA580C", 0.35)
            box(-0.24, 1.32, 0.08, 0.10, 0.55, 1.72, "#94A3B8")
            box(0.24, 1.32, 0.08, 0.10, 0.55, 1.72, "#94A3B8")
            // Stepped scooter deck, coral swept body & rear tail cowl
            octagon(0.0, -0.05, 0.64, 1.38, 0.42, 0.90, "#1E293B", 0.30)
            octagon(0.0, -0.68, 0.68, 1.15, 0.78, 1.54, "#F97316", 0.34)
            box(0.0, -1.80, 0.42, 0.14, 1.18, 1.48, "#EF4444") // taillight strip
            box(0.0, -1.82, 0.28, 0.10, 0.86, 1.10, "#F8FAFC") // rear plate
            // Sculpted front leg shield + bright LED headlight cowl
            octagon(0.0, 1.20, 0.62, 0.52, 0.90, 2.02, "#FB923C", 0.32)
            box(0.0, 1.66, 0.36, 0.12, 1.50, 1.92, "#FEF08A")
            box(0.0, 1.26, 0.42, 0.16, 1.98, 2.24, "#0F172A") // meter visor
            // Wide handlebars, dark grips & twin mirrors
            box(0.0, 1.04, 1.08, 0.12, 1.94, 2.14, "#CBD5E1")
            box(-0.98, 1.04, 0.18, 0.14, 1.92, 2.16, "#1E293B")
            box(0.98, 1.04, 0.18, 0.14, 1.92, 2.16, "#1E293B")
            box(-0.88, 1.18, 0.16, 0.08, 2.22, 2.48, "#E2E8F0")
            box(0.88, 1.18, 0.16, 0.08, 2.22, 2.48, "#E2E8F0")
            // Contoured black seat + grab rail
            octagon(0.0, -0.58, 0.48, 0.90, 1.44, 1.78, "#0F172A", 0.32)
            box(0.0, -1.52, 0.52, 0.14, 1.56, 1.72, "#94A3B8")
            // Rider legs/boots, teal touring jacket, arms & visor helmet
            box(-0.42, 0.24, 0.18, 0.42, 0.86, 1.58, "#1E293B")
            box(0.42, 0.24, 0.18, 0.42, 0.86, 1.58, "#1E293B")
            octagon(0.0, -0.18, 0.50, 0.42, 1.70, 2.74, "#0E7490", 0.34)
            box(-0.56, 0.42, 0.14, 0.54, 2.02, 2.34, "#0284C7")
            box(0.56, 0.42, 0.14, 0.54, 2.02, 2.34, "#0284C7")
            octagon(0.0, -0.08, 0.36, 0.38, 2.72, 3.44, "#FFFFFF", 0.36)
            box(0.0, 0.28, 0.26, 0.10, 2.94, 3.22, "#0F172A") // dark helmet visor facing forward
        }
        TravelAvatar.CAR -> {
            // Ground contact shadow
            octagon(0.0, 0.0, 1.42, 2.86, 0.0, 0.06, "#0F172A", 0.24)
            // 4 wide wheels + silver alloy hubs
            for (sx in listOf(-1.20, 1.20)) {
                for (sy in listOf(1.62, -1.62)) {
                    octagon(sx, sy, 0.24, 0.56, 0.04, 0.90, "#0F172A", 0.34)
                    box(sx + (if (sx > 0) 0.08 else -0.08), sy, 0.18, 0.28, 0.24, 0.70, "#CBD5E1")
                }
            }
            // Lower rocker skirt & bumper trim
            octagon(0.0, 0.0, 1.28, 2.66, 0.30, 0.72, "#0F172A", 0.22)
            // Tapered sculpted Ocean Teal body shell
            octagon(0.0, 0.0, 1.26, 2.64, 0.68, 1.46, "#0E7490", 0.24)
            // Hood accent ridge + trunk lip
            octagon(0.0, 1.64, 1.06, 0.82, 1.38, 1.56, "#0891B2", 0.28)
            octagon(0.0, -2.14, 1.04, 0.38, 1.38, 1.54, "#0891B2", 0.26)
            // Dual wing mirrors
            box(-1.38, 0.78, 0.22, 0.14, 1.34, 1.60, "#0E7490")
            box(1.38, 0.78, 0.22, 0.14, 1.34, 1.60, "#0E7490")
            // Tinted panoramic glass cabin wrap + sloped bright sky-reflective roof crown
            octagon(0.0, -0.22, 1.04, 1.52, 1.44, 2.26, "#0F172A", 0.26)
            octagon(0.0, 0.98, 0.94, 0.34, 1.56, 2.18, "#38BDF8", 0.22) // front windshield glint
            octagon(0.0, -0.26, 0.96, 1.18, 2.22, 2.50, "#E0F2FE", 0.28) // crisp bright roof
            // Roof rails & shark-fin antenna
            box(-0.78, -0.32, 0.08, 0.96, 2.48, 2.62, "#475569")
            box(0.78, -0.32, 0.08, 0.96, 2.48, 2.62, "#475569")
            box(0.0, -1.16, 0.08, 0.22, 2.48, 2.80, "#0F172A")
            // Front LED headlights + grille + wide rear taillight bar
            box(-0.76, 2.64, 0.34, 0.10, 0.88, 1.24, "#FEF08A")
            box(0.76, 2.64, 0.34, 0.10, 0.88, 1.24, "#FEF08A")
            box(0.0, 2.64, 0.42, 0.08, 0.64, 1.08, "#1E293B")
            box(0.0, -2.64, 1.04, 0.10, 0.98, 1.26, "#EF4444")
            box(-0.78, -2.65, 0.26, 0.10, 0.96, 1.28, "#FCA5A5")
            box(0.78, -2.65, 0.26, 0.10, 0.96, 1.28, "#FCA5A5")
        }
        TravelAvatar.BIKE -> {
            // Soft ground shadow
            octagon(0.0, 0.0, 0.68, 1.72, 0.0, 0.05, "#0F172A", 0.36)
            // Tall slim tires + silver hubs
            octagon(0.0, 1.28, 0.12, 0.56, 0.04, 1.00, "#0F172A", 0.38)
            box(0.0, 1.28, 0.16, 0.16, 0.42, 0.66, "#CBD5E1")
            octagon(0.0, -1.28, 0.12, 0.56, 0.04, 1.00, "#0F172A", 0.38)
            box(0.0, -1.28, 0.16, 0.16, 0.42, 0.66, "#CBD5E1")
            // Emerald slim diamond frame + rear rack + red blinker
            box(0.0, 0.0, 0.12, 1.30, 0.56, 1.28, "#059669")
            box(0.0, -1.16, 0.26, 0.44, 1.10, 1.24, "#334155")
            box(0.0, -1.62, 0.14, 0.08, 1.06, 1.24, "#EF4444")
            // Saddle, wide handlebars, grips & white LED headlight
            octagon(0.0, -0.44, 0.22, 0.34, 1.36, 1.54, "#0F172A", 0.36)
            box(0.0, 0.96, 0.86, 0.10, 1.48, 1.66, "#E2E8F0")
            box(-0.78, 0.96, 0.14, 0.12, 1.46, 1.68, "#1E293B")
            box(0.78, 0.96, 0.14, 0.12, 1.46, 1.68, "#1E293B")
            box(0.0, 1.10, 0.14, 0.10, 1.50, 1.72, "#FEF08A")
            // Cyclist legs, jersey, arms reaching bars & white aero helmet + visor
            box(-0.26, -0.06, 0.14, 0.28, 0.72, 1.54, "#1E293B")
            box(0.26, 0.10, 0.14, 0.28, 0.84, 1.58, "#1E293B")
            octagon(0.0, -0.08, 0.44, 0.46, 1.52, 2.50, "#10B981", 0.34)
            box(-0.48, 0.44, 0.12, 0.48, 1.72, 2.02, "#059669")
            box(0.48, 0.44, 0.12, 0.48, 1.72, 2.02, "#059669")
            octagon(0.0, 0.16, 0.32, 0.40, 2.48, 3.12, "#FFFFFF", 0.36)
            box(0.0, 0.50, 0.22, 0.12, 2.66, 2.86, "#0F172A")
        }
        TravelAvatar.HUMAN -> {
            // Ground contact shadow circle
            octagon(0.0, 0.0, 0.68, 0.68, 0.0, 0.05, "#0F172A", 0.38)
            // Mid-stride legs & shoes (left foot forward, right back so direction is unmistakable!)
            box(-0.26, 0.22, 0.18, 0.26, 0.02, 0.28, "#334155")
            box(-0.26, 0.14, 0.16, 0.18, 0.26, 1.38, "#1E293B")
            box(0.26, -0.22, 0.18, 0.26, 0.02, 0.28, "#334155")
            box(0.26, -0.14, 0.16, 0.18, 0.26, 1.38, "#1E293B")
            // Ocean blue jacket torso + swinging arms + hands
            octagon(0.0, 0.0, 0.50, 0.34, 1.36, 2.46, "#0284C7", 0.32)
            box(-0.62, -0.16, 0.14, 0.20, 1.48, 2.34, "#0369A1")
            box(-0.62, -0.20, 0.12, 0.12, 1.32, 1.52, "#FDE68A")
            box(0.62, 0.18, 0.14, 0.20, 1.52, 2.34, "#0369A1")
            box(0.62, 0.22, 0.12, 0.12, 1.36, 1.56, "#FDE68A")
            // Coral traveler backpack with top flap
            octagon(0.0, -0.44, 0.40, 0.24, 1.46, 2.38, "#F97316", 0.28)
            box(0.0, -0.46, 0.42, 0.26, 2.20, 2.42, "#EA580C")
            // Neck, rounded head, dark hair & forward-facing traveler cap visor
            octagon(0.0, 0.0, 0.18, 0.18, 2.44, 2.62, "#FCD34D", 0.36)
            octagon(0.0, 0.02, 0.32, 0.32, 2.60, 3.22, "#FDE68A", 0.38)
            octagon(0.0, -0.02, 0.35, 0.34, 2.98, 3.30, "#0F172A", 0.36)
            box(0.0, 0.36, 0.26, 0.16, 2.98, 3.10, "#F97316") // bright cap brim facing forward (+y)
        }
    }

    sb.append("]}")
    return sb.toString()
}
