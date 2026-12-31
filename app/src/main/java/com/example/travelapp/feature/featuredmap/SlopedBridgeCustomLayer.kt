package com.example.travelapp.feature.featuredmap

import org.maplibre.android.style.layers.CustomLayer

/**
 * Native C++ OpenGL ES 3.0 MapLibre CustomLayer that renders smooth sloped 3D bridges,
 * concrete parapets, tapered octagonal piers, and sun-aligned cast shadows.
 */
internal class SlopedBridgeLayerController : AutoCloseable {
    private val handlePtr: Long = SlopedBridgeCustomLayer.createHandle()
    private var closed = false

    fun createLayer(layerId: String): CustomLayer =
        SlopedBridgeCustomLayer.createLayer(layerId, handlePtr)

    fun uploadMesh(bytes: ByteArray): Boolean =
        if (!closed && handlePtr != 0L) SlopedBridgeCustomLayer.uploadMesh(handlePtr, bytes) else false

    fun updateParams(
        visible: Boolean,
        heightScale: Float,
        showShadows: Boolean,
        showAtmosphere: Boolean,
        darkMode: Boolean,
    ) {
        if (!closed && handlePtr != 0L) {
            SlopedBridgeCustomLayer.setParams(
                handlePtr = handlePtr,
                visible = visible,
                heightScale = heightScale,
                showShadows = showShadows,
                showAtmosphere = showAtmosphere,
                darkMode = darkMode,
            )
        }
    }

    override fun close() {
        if (!closed && handlePtr != 0L) {
            closed = true
            SlopedBridgeCustomLayer.destroyHandle(handlePtr)
        }
    }
}

internal object SlopedBridgeCustomLayer {
    private val loaded: Boolean = runCatching {
        System.loadLibrary("tovna_bridges")
        true
    }.getOrDefault(false)

    val isAvailable: Boolean get() = loaded

    fun createHandle(): Long = if (loaded) nativeCreateHandle() else 0L

    fun createLayer(layerId: String, handlePtr: Long): CustomLayer {
        require(loaded && handlePtr != 0L) { "Native sloped bridge library unavailable" }
        return CustomLayer(layerId, nativeCreateHost(handlePtr))
    }

    fun uploadMesh(handlePtr: Long, bytes: ByteArray): Boolean =
        loaded && handlePtr != 0L && nativeUploadMesh(handlePtr, bytes)

    fun setParams(
        handlePtr: Long,
        visible: Boolean,
        heightScale: Float,
        showShadows: Boolean,
        showAtmosphere: Boolean,
        darkMode: Boolean,
    ) {
        if (loaded && handlePtr != 0L) {
            nativeSetParams(handlePtr, visible, heightScale, showShadows, showAtmosphere, darkMode)
        }
    }

    fun destroyHandle(handlePtr: Long) {
        if (loaded && handlePtr != 0L) nativeDestroyHandle(handlePtr)
    }

    @JvmStatic
    private external fun nativeCreateHandle(): Long

    @JvmStatic
    private external fun nativeCreateHost(handlePtr: Long): Long

    @JvmStatic
    private external fun nativeDestroyHandle(handlePtr: Long)

    @JvmStatic
    private external fun nativeUploadMesh(handlePtr: Long, bytes: ByteArray): Boolean

    @JvmStatic
    private external fun nativeSetParams(
        handlePtr: Long,
        visible: Boolean,
        heightScale: Float,
        showShadows: Boolean,
        showAtmosphere: Boolean,
        darkMode: Boolean,
    )
}
