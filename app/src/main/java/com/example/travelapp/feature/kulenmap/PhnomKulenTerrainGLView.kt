package com.example.travelapp.feature.kulenmap

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class ProjectedLandmarkPin(
    val landmark: KulenLandmark,
    val xPx: Float,
    val yPx: Float,
    val isVisible: Boolean,
)

enum class KulenTextureMode {
    SATELLITE,
    TOPO_RELIEF,
}

/**
 * Hardware-accelerated OpenGL ES 2.0 real-terrain renderer for Phnom Kulen.
 * Displaces a 128x128 mesh using actual AWS Terrarium DEM elevation meters,
 * drapes real Esri satellite or contour shaded-relief imagery, and draws
 * real OpenStreetMap roads, hiking trails, and streams right on the slopes.
 */
@SuppressLint("ViewConstructor")
class PhnomKulenTerrainGLView(
    context: Context,
    private val bundle: PhnomKulenTerrainBundle,
    private val isDarkTheme: Boolean,
    private val onProjectedPins: (List<ProjectedLandmarkPin>) -> Unit,
) : GLSurfaceView(context) {

    private val renderer: KulenTerrainRenderer

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var lastFocusY = 0f
    private var isScaling = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                isScaling = true
                lastFocusY = detector.focusY
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val factor = detector.scaleFactor
                renderer.zoomBy(factor)
                val dy = detector.focusY - lastFocusY
                lastFocusY = detector.focusY
                renderer.tiltBy(dy * 0.14f)
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                isScaling = false
            }
        },
    )

    init {
        setEGLContextClientVersion(2)
        renderer = KulenTerrainRenderer(bundle, isDarkTheme) { pins ->
            post { onProjectedPins(pins) }
        }
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun setTextureMode(mode: KulenTextureMode) {
        queueEvent { renderer.setTextureMode(mode) }
    }

    fun setShowOsmOverlay(show: Boolean) {
        queueEvent { renderer.setShowOsmOverlay(show) }
    }

    fun setExaggeration(value: Float) {
        queueEvent { renderer.setExaggeration(value) }
    }

    fun focusLandmark(landmark: KulenLandmark) {
        queueEvent { renderer.focusLandmark(landmark) }
    }

    fun resetCamera() {
        queueEvent { renderer.resetCamera() }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
            }

            MotionEvent.ACTION_MOVE -> {
                if (!isScaling && event.pointerCount == 1) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    lastTouchX = event.x
                    lastTouchY = event.y
                    renderer.orbitBy(dx * 0.35f, dy * 0.22f)
                }
            }
        }
        return true
    }

    private class KulenTerrainRenderer(
        private val bundle: PhnomKulenTerrainBundle,
        private val isDarkTheme: Boolean,
        private val onProjectedPins: (List<ProjectedLandmarkPin>) -> Unit,
    ) : Renderer {

        private val meshRes = 128
        private val aspect = (bundle.heightKm / bundle.widthKm).toFloat()

        // Camera state (smoothly interpolated toward target)
        @Volatile private var targetYawDeg = -32f
        @Volatile private var targetPitchDeg = 32f
        @Volatile private var targetDistance = 2.65f
        @Volatile private var targetFocusX = 0f
        @Volatile private var targetFocusY = 0.08f
        @Volatile private var targetFocusZ = 0f

        private var yawDeg = -32f
        private var pitchDeg = 32f
        private var distance = 2.65f
        private var focusX = 0f
        private var focusY = 0.08f
        private var focusZ = 0f

        @Volatile private var exaggeration = 2.6f
        @Volatile private var dirtyGeometry = true
        @Volatile private var textureMode = KulenTextureMode.SATELLITE
        @Volatile private var showOsm = true

        private var viewWidth = 1
        private var viewHeight = 1
        private val projMatrix = FloatArray(16)
        private val viewMatrix = FloatArray(16)
        private val vpMatrix = FloatArray(16)

        private var terrainProgram = 0
        private var lineProgram = 0
        private var satTexId = 0
        private var topoTexId = 0

        private var posBuf: FloatBuffer? = null
        private var normBuf: FloatBuffer? = null
        private var uvBuf: FloatBuffer? = null
        private var idxBuf: ShortBuffer? = null
        private var idxCount = 0

        private var roadBuf: FloatBuffer? = null
        private var roadVertCount = 0
        private var trailBuf: FloatBuffer? = null
        private var trailVertCount = 0
        private var waterBuf: FloatBuffer? = null
        private var waterVertCount = 0

        private var lastPinDispatchNs = 0L
        private val lastPinVp = FloatArray(16)
        private var lastPinExag = -1f
        private var lastPinW = -1
        private var lastPinH = -1

        fun orbitBy(dYaw: Float, dPitch: Float) {
            targetYawDeg += dYaw
            targetPitchDeg = (targetPitchDeg + dPitch).coerceIn(10f, 82f)
        }

        fun tiltBy(dPitch: Float) {
            targetPitchDeg = (targetPitchDeg + dPitch).coerceIn(10f, 82f)
        }

        fun zoomBy(scaleFactor: Float) {
            targetDistance = (targetDistance / scaleFactor).coerceIn(0.85f, 4.6f)
        }

        fun setTextureMode(mode: KulenTextureMode) {
            textureMode = mode
        }

        fun setShowOsmOverlay(show: Boolean) {
            showOsm = show
        }

        fun setExaggeration(value: Float) {
            val clamped = value.coerceIn(1.0f, 4.5f)
            if (kotlin.math.abs(clamped - exaggeration) > 0.01f) {
                exaggeration = clamped
                dirtyGeometry = true
            }
        }

        fun focusLandmark(landmark: KulenLandmark) {
            val w = bundle.latLngToWorld(landmark.lat, landmark.lng, exaggeration)
            targetFocusX = w[0]
            targetFocusY = w[1]
            targetFocusZ = w[2]
            targetDistance = 1.25f
            targetPitchDeg = 28f
        }

        fun resetCamera() {
            targetYawDeg = -32f
            targetPitchDeg = 32f
            targetDistance = 2.65f
            targetFocusX = 0f
            targetFocusY = 0.08f
            targetFocusZ = 0f
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            if (isDarkTheme) {
                GLES20.glClearColor(0.035f, 0.067f, 0.110f, 1.0f) // Deep Marine Navy
            } else {
                GLES20.glClearColor(0.76f, 0.87f, 0.94f, 1.0f) // Crisp Sky Mist
            }
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

            terrainProgram = buildProgram(TERRAIN_VS, TERRAIN_FS)
            lineProgram = buildProgram(LINE_VS, LINE_FS)

            satTexId = uploadTexture(bundle.satelliteBitmap)
            topoTexId = uploadTexture(bundle.topoBitmap)

            buildIndicesOnce()
            rebuildGeometry()
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            viewWidth = max(1, width)
            viewHeight = max(1, height)
            GLES20.glViewport(0, 0, viewWidth, viewHeight)
            Matrix.perspectiveM(projMatrix, 0, 44f, viewWidth.toFloat() / viewHeight.toFloat(), 0.08f, 20f)
        }

        override fun onDrawFrame(gl: GL10?) {
            if (dirtyGeometry) {
                rebuildGeometry()
            }

            // Smooth camera damping
            val lerp = 0.16f
            yawDeg += (targetYawDeg - yawDeg) * lerp
            pitchDeg += (targetPitchDeg - pitchDeg) * lerp
            distance += (targetDistance - distance) * lerp
            focusX += (targetFocusX - focusX) * lerp
            focusY += (targetFocusY - focusY) * lerp
            focusZ += (targetFocusZ - focusZ) * lerp

            val yawR = yawDeg * PI.toFloat() / 180f
            val pitchR = pitchDeg * PI.toFloat() / 180f
            val horiz = distance * cos(pitchR)
            val camX = focusX + horiz * sin(yawR)
            val camY = focusY + distance * sin(pitchR)
            val camZ = focusZ + horiz * cos(yawR)

            Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, focusX, focusY, focusZ, 0f, 1f, 0f)
            Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

            // 1. Draw real displaced 3D terrain mesh
            GLES20.glUseProgram(terrainProgram)
            val uMvp = GLES20.glGetUniformLocation(terrainProgram, "uMVP")
            val uTex = GLES20.glGetUniformLocation(terrainProgram, "uTex")
            val uFogColor = GLES20.glGetUniformLocation(terrainProgram, "uFogColor")
            val uLightMix = GLES20.glGetUniformLocation(terrainProgram, "uLightMix")

            GLES20.glUniformMatrix4fv(uMvp, 1, false, vpMatrix, 0)
            if (isDarkTheme) {
                GLES20.glUniform3f(uFogColor, 0.035f, 0.067f, 0.110f)
            } else {
                GLES20.glUniform3f(uFogColor, 0.76f, 0.87f, 0.94f)
            }
            // Topo already has baked relief, so blend lighter dynamic shading on top
            GLES20.glUniform1f(uLightMix, if (textureMode == KulenTextureMode.SATELLITE) 0.55f else 0.25f)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (textureMode == KulenTextureMode.SATELLITE) satTexId else topoTexId)
            GLES20.glUniform1i(uTex, 0)

            val aPos = GLES20.glGetAttribLocation(terrainProgram, "aPos")
            val aNorm = GLES20.glGetAttribLocation(terrainProgram, "aNorm")
            val aUv = GLES20.glGetAttribLocation(terrainProgram, "aUV")

            posBuf?.position(0)
            normBuf?.position(0)
            uvBuf?.position(0)
            idxBuf?.position(0)

            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glEnableVertexAttribArray(aNorm)
            GLES20.glEnableVertexAttribArray(aUv)

            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, posBuf)
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, 0, normBuf)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 0, uvBuf)

            GLES20.glDrawElements(GLES20.GL_TRIANGLES, idxCount, GLES20.GL_UNSIGNED_SHORT, idxBuf)

            GLES20.glDisableVertexAttribArray(aPos)
            GLES20.glDisableVertexAttribArray(aNorm)
            GLES20.glDisableVertexAttribArray(aUv)

            // 2. Draw real OpenStreetMap roads, hiking trails & streams draped onto the mountain
            if (showOsm) {
                GLES20.glUseProgram(lineProgram)
                val luMvp = GLES20.glGetUniformLocation(lineProgram, "uMVP")
                val luCol = GLES20.glGetUniformLocation(lineProgram, "uColor")
                val laPos = GLES20.glGetAttribLocation(lineProgram, "aPos")
                GLES20.glUniformMatrix4fv(luMvp, 1, false, vpMatrix, 0)
                GLES20.glEnableVertexAttribArray(laPos)

                GLES20.glLineWidth(3.0f)
                drawLines(waterBuf, waterVertCount, laPos, luCol, 0.22f, 0.78f, 0.96f, 0.92f) // Streams/rivers
                GLES20.glLineWidth(2.6f)
                drawLines(trailBuf, trailVertCount, laPos, luCol, 0.98f, 0.56f, 0.24f, 0.92f) // Hiking trails (Coral)
                GLES20.glLineWidth(4.0f)
                drawLines(roadBuf, roadVertCount, laPos, luCol, 0.99f, 0.95f, 0.78f, 0.95f)  // Main roads

                GLES20.glDisableVertexAttribArray(laPos)
            }

            // 3. Dispatch projected screen positions only when camera/relief/viewport changes (~30 Hz cap)
            val now = System.nanoTime()
            if (now - lastPinDispatchNs >= 30_000_000L && hasPinProjectionChanged()) {
                lastPinDispatchNs = now
                System.arraycopy(vpMatrix, 0, lastPinVp, 0, 16)
                lastPinExag = exaggeration
                lastPinW = viewWidth
                lastPinH = viewHeight
                val outPins = ArrayList<ProjectedLandmarkPin>(bundle.landmarks.size)
                val vec = FloatArray(4)
                val clip = FloatArray(4)
                for (lm in bundle.landmarks) {
                    val wp = bundle.latLngToWorld(lm.lat, lm.lng, exaggeration)
                    vec[0] = wp[0]
                    vec[1] = wp[1] + 0.03f
                    vec[2] = wp[2]
                    vec[3] = 1f
                    Matrix.multiplyMV(clip, 0, vpMatrix, 0, vec, 0)
                    val w = clip[3]
                    if (w > 0.01f) {
                        val ndcX = clip[0] / w
                        val ndcY = clip[1] / w
                        val visible = ndcX in -1.05f..1.05f && ndcY in -1.05f..1.05f
                        val sx = (ndcX * 0.5f + 0.5f) * viewWidth
                        val sy = (0.5f - ndcY * 0.5f) * viewHeight
                        outPins.add(ProjectedLandmarkPin(lm, sx, sy, visible))
                    } else {
                        outPins.add(ProjectedLandmarkPin(lm, -1000f, -1000f, false))
                    }
                }
                onProjectedPins(outPins)
            }
        }

        private fun drawLines(
            buf: FloatBuffer?,
            vertCount: Int,
            aPos: Int,
            uColor: Int,
            r: Float,
            g: Float,
            b: Float,
            a: Float,
        ) {
            if (buf == null || vertCount <= 0) return
            buf.position(0)
            GLES20.glUniform4f(uColor, r, g, b, a)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, buf)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, vertCount)
        }

        private fun hasPinProjectionChanged(): Boolean {
            if (lastPinExag != exaggeration || lastPinW != viewWidth || lastPinH != viewHeight) {
                return true
            }
            for (i in 0 until 16) {
                if (kotlin.math.abs(vpMatrix[i] - lastPinVp[i]) > 0.0005f) return true
            }
            return false
        }

        private fun buildIndicesOnce() {
            val gw = meshRes
            val gh = meshRes
            val triCount = (gw - 1) * (gh - 1) * 2
            val indices = ShortArray(triCount * 3)
            var ptr = 0
            for (y in 0 until gh - 1) {
                for (x in 0 until gw - 1) {
                    val i0 = (y * gw + x).toShort()
                    val i1 = (i0 + 1).toShort()
                    val i2 = (i0 + gw).toShort()
                    val i3 = (i2 + 1).toShort()
                    indices[ptr++] = i0
                    indices[ptr++] = i2
                    indices[ptr++] = i1
                    indices[ptr++] = i1
                    indices[ptr++] = i2
                    indices[ptr++] = i3
                }
            }
            idxBuf = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(indices)
                position(0)
            }
            idxCount = indices.size
        }

        private fun rebuildGeometry() {
            dirtyGeometry = false
            val gw = meshRes
            val gh = meshRes
            val vCount = gw * gh
            val pos = FloatArray(vCount * 3)
            val norm = FloatArray(vCount * 3)
            val uv = FloatArray(vCount * 2)
            val heights = FloatArray(vCount)

            val metersPerUnit = (bundle.widthKm * 1000.0 / 2.0).toFloat()

            for (y in 0 until gh) {
                val v = y.toFloat() / (gh - 1)
                val lat = bundle.north - v * (bundle.north - bundle.south)
                val wz = (v * 2f - 1f) * aspect
                for (x in 0 until gw) {
                    val u = x.toFloat() / (gw - 1)
                    val lng = bundle.west + u * (bundle.east - bundle.west)
                    val wx = u * 2f - 1f
                    val elev = bundle.sampleElevationMeters(lat, lng)
                    val wy = max(0f, (elev - bundle.minElevationM) / metersPerUnit) * exaggeration
                    val i = y * gw + x
                    heights[i] = wy
                    pos[i * 3] = wx
                    pos[i * 3 + 1] = wy
                    pos[i * 3 + 2] = wz
                    uv[i * 2] = u
                    uv[i * 2 + 1] = v
                }
            }

            // Smooth vertex normals from height differences
            val stepX = 2f / (gw - 1)
            val stepZ = (2f * aspect) / (gh - 1)
            for (y in 0 until gh) {
                val ym = max(0, y - 1)
                val yp = min(gh - 1, y + 1)
                for (x in 0 until gw) {
                    val xm = max(0, x - 1)
                    val xp = min(gw - 1, x + 1)
                    val dhdx = (heights[y * gw + xp] - heights[y * gw + xm]) / (2f * stepX)
                    val dhdz = (heights[yp * gw + x] - heights[ym * gw + x]) / (2f * stepZ)
                    val nx = -dhdx
                    val ny = 1f
                    val nz = -dhdz
                    val len = max(1e-5f, sqrt(nx * nx + ny * ny + nz * nz))
                    val i = (y * gw + x) * 3
                    norm[i] = nx / len
                    norm[i + 1] = ny / len
                    norm[i + 2] = nz / len
                }
            }

            posBuf = toFloatBuffer(pos)
            normBuf = toFloatBuffer(norm)
            uvBuf = toFloatBuffer(uv)

            // Build draped real OSM polylines (lifted +0.008 units above terrain so zero Z-fighting)
            val roadPts = ArrayList<Float>()
            val trailPts = ArrayList<Float>()
            val waterPts = ArrayList<Float>()
            val lift = 0.008f
            for (line in bundle.osmPolylines) {
                val target = when (line.kind) {
                    "road" -> roadPts
                    "trail" -> trailPts
                    else -> waterPts
                }
                for (j in 0 until line.coords.size - 1) {
                    val (lat0, lng0) = line.coords[j]
                    val (lat1, lng1) = line.coords[j + 1]
                    val a = bundle.latLngToWorld(lat0, lng0, exaggeration)
                    val b = bundle.latLngToWorld(lat1, lng1, exaggeration)
                    target.add(a[0]); target.add(a[1] + lift); target.add(a[2])
                    target.add(b[0]); target.add(b[1] + lift); target.add(b[2])
                }
            }
            roadBuf = toFloatBuffer(roadPts.toFloatArray()); roadVertCount = roadPts.size / 3
            trailBuf = toFloatBuffer(trailPts.toFloatArray()); trailVertCount = trailPts.size / 3
            waterBuf = toFloatBuffer(waterPts.toFloatArray()); waterVertCount = waterPts.size / 3
        }

        private fun toFloatBuffer(arr: FloatArray): FloatBuffer =
            ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(arr)
                position(0)
            }

        private fun uploadTexture(bmp: Bitmap): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            return id
        }

        private fun buildProgram(vsSrc: String, fsSrc: String): Int {
            val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
            val prog = GLES20.glCreateProgram()
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
            return prog
        }

        private fun compileShader(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            return s
        }
    }

    companion object {
        private const val TERRAIN_VS = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec2 aUV;
            varying vec3 vNorm;
            varying vec2 vUV;
            varying float vDepth;
            void main() {
                vNorm = aNorm;
                vUV = aUV;
                vec4 clip = uMVP * vec4(aPos, 1.0);
                vDepth = clip.z / clip.w;
                gl_Position = clip;
            }
        """

        private const val TERRAIN_FS = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform vec3 uFogColor;
            uniform float uLightMix;
            varying vec3 vNorm;
            varying vec2 vUV;
            varying float vDepth;
            void main() {
                vec3 base = texture2D(uTex, vUV).rgb;
                vec3 lightDir = normalize(vec3(-0.62, 0.72, 0.45));
                float ndl = max(dot(normalize(vNorm), lightDir), 0.0);
                float shade = mix(1.0, 0.56 + 0.62 * ndl, uLightMix);
                vec3 lit = base * shade;
                float fog = smoothstep(0.92, 0.995, vDepth) * 0.42;
                gl_FragColor = vec4(mix(lit, uFogColor, fog), 1.0);
            }
        """

        private const val LINE_VS = """
            uniform mat4 uMVP;
            attribute vec3 aPos;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val LINE_FS = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """
    }
}
