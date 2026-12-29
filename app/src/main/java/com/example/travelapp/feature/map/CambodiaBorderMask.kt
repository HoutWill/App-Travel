package com.example.travelapp.feature.map

import android.content.Context
import android.graphics.Paint
import com.example.travelapp.R
import org.json.JSONObject
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

data class ProvinceBoundary(
    val name: String,
    val bounds: BoundingBox,
    val rings: List<List<GeoPoint>>,
)

/**
 * Loads official simplified Cambodia ADM0 national border (res/raw/cambodia_border.json)
 * and official ADM1 province boundaries (res/raw/cambodia_provinces.json) from geoBoundaries
 * to render clean masking and crisp single-province spotlight highlights.
 */
object CambodiaBorderMask {
    val SCROLL_BOUNDS = BoundingBox(14.90, 107.80, 9.85, 102.15)
    val DEFAULT_CENTER = GeoPoint(12.50, 104.98)
    const val DEFAULT_ZOOM = 7.0
    const val MIN_ZOOM = 6.8

    private val outerWorldBox = listOf(
        GeoPoint(24.0, 90.0),
        GeoPoint(24.0, 120.0),
        GeoPoint(0.0, 120.0),
        GeoPoint(0.0, 90.0),
    )

    fun loadRings(context: Context): List<List<GeoPoint>> {
        val rawJson = context.resources.openRawResource(R.raw.cambodia_border)
            .bufferedReader()
            .use { it.readText() }
        val ringsArray = JSONObject(rawJson).getJSONArray("rings")
        val rings = ArrayList<List<GeoPoint>>(ringsArray.length())

        for (i in 0 until ringsArray.length()) {
            val ringArray = ringsArray.getJSONArray(i)
            val points = ArrayList<GeoPoint>(ringArray.length())
            for (j in 0 until ringArray.length()) {
                val coord = ringArray.getJSONArray(j)
                points.add(GeoPoint(coord.getDouble(0), coord.getDouble(1)))
            }
            if (points.size >= 3) {
                rings.add(points)
            }
        }
        return rings
    }

    fun loadProvinces(context: Context): Map<String, ProvinceBoundary> {
        val rawJson = context.resources.openRawResource(R.raw.cambodia_provinces)
            .bufferedReader()
            .use { it.readText() }
        val provincesObj = JSONObject(rawJson).getJSONObject("provinces")
        val result = LinkedHashMap<String, ProvinceBoundary>(provincesObj.length())

        val keys = provincesObj.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            val obj = provincesObj.getJSONObject(name)
            val b = obj.getJSONArray("bounds")
            val bounds = BoundingBox(
                b.getDouble(0),
                b.getDouble(1),
                b.getDouble(2),
                b.getDouble(3),
            )
            val ringsArr = obj.getJSONArray("rings")
            val rings = ArrayList<List<GeoPoint>>(ringsArr.length())
            for (i in 0 until ringsArr.length()) {
                val ringArr = ringsArr.getJSONArray(i)
                val pts = ArrayList<GeoPoint>(ringArr.length())
                for (j in 0 until ringArr.length()) {
                    val c = ringArr.getJSONArray(j)
                    pts.add(GeoPoint(c.getDouble(0), c.getDouble(1)))
                }
                if (pts.size >= 3) {
                    rings.add(pts)
                }
            }
            if (rings.isNotEmpty()) {
                result[name] = ProvinceBoundary(name = name, bounds = bounds, rings = rings)
            }
        }
        return result
    }

    fun createOverlays(
        context: Context,
        rings: List<List<GeoPoint>>,
        maskFillColor: Int,
        borderStrokeColor: Int,
    ): List<Overlay> {
        val overlays = ArrayList<Overlay>(rings.size + 1)

        // Outer fade mask with mainland Cambodia + main islands cut out as holes.
        val mask = Polygon().apply {
            points = outerWorldBox
            holes = rings
            fillPaint.color = maskFillColor
            outlinePaint.color = android.graphics.Color.TRANSPARENT
            outlinePaint.strokeWidth = 0f
            setOnClickListener { _, _, _ -> false }
        }
        overlays.add(mask)

        // Crisp border lines tracing each ring with rounded joins.
        val density = context.resources.displayMetrics.density
        val strokePx = 1.6f * density
        rings.forEach { ring ->
            val line = Polyline().apply {
                setPoints(ring)
                outlinePaint.color = borderStrokeColor
                outlinePaint.strokeWidth = strokePx
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.strokeCap = Paint.Cap.ROUND
                setOnClickListener { _, _, _ -> false }
            }
            overlays.add(line)
        }
        return overlays
    }

    /**
     * Highlights strictly one province with:
     * 1. Soft dim mask everywhere outside the selected province.
     * 2. Faint national border hairline so Cambodia context remains readable.
     * 3. Subtle interior tint + luminous outer halo + fine crisp primary border.
     */
    fun createProvinceSpotlightOverlays(
        context: Context,
        nationalRings: List<List<GeoPoint>>,
        province: ProvinceBoundary,
        dimOutsideColor: Int,
        nationalHairlineColor: Int,
        provinceFillTintColor: Int,
        provinceHaloColor: Int,
        provinceStrokeColor: Int,
    ): List<Overlay> {
        val density = context.resources.displayMetrics.density
        val overlays = ArrayList<Overlay>(nationalRings.size + province.rings.size * 3 + 1)

        // 1. Dim everything outside the selected province so only this province shines.
        val spotlightMask = Polygon().apply {
            points = outerWorldBox
            holes = province.rings
            fillPaint.color = dimOutsideColor
            outlinePaint.color = android.graphics.Color.TRANSPARENT
            outlinePaint.strokeWidth = 0f
            setOnClickListener { _, _, _ -> false }
        }
        overlays.add(spotlightMask)

        // 2. Subtle national border hairline for orientation.
        nationalRings.forEach { ring ->
            val line = Polyline().apply {
                setPoints(ring)
                outlinePaint.color = nationalHairlineColor
                outlinePaint.strokeWidth = 1.0f * density
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.strokeCap = Paint.Cap.ROUND
                setOnClickListener { _, _, _ -> false }
            }
            overlays.add(line)
        }

        // 3. Soft tint fill inside the selected province + fine double-stroke outline.
        province.rings.forEach { ring ->
            val fill = Polygon().apply {
                points = ring
                fillPaint.color = provinceFillTintColor
                outlinePaint.color = android.graphics.Color.TRANSPARENT
                outlinePaint.strokeWidth = 0f
                setOnClickListener { _, _, _ -> false }
            }
            overlays.add(fill)

            val halo = Polyline().apply {
                setPoints(ring)
                outlinePaint.color = provinceHaloColor
                outlinePaint.strokeWidth = 7.0f * density
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.strokeCap = Paint.Cap.ROUND
                setOnClickListener { _, _, _ -> false }
            }
            overlays.add(halo)

            val crispBorder = Polyline().apply {
                setPoints(ring)
                outlinePaint.color = provinceStrokeColor
                outlinePaint.strokeWidth = 2.4f * density
                outlinePaint.isAntiAlias = true
                outlinePaint.strokeJoin = Paint.Join.ROUND
                outlinePaint.strokeCap = Paint.Cap.ROUND
                setOnClickListener { _, _, _ -> false }
            }
            overlays.add(crispBorder)
        }

        return overlays
    }
}
