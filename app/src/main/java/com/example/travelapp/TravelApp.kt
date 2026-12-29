package com.example.travelapp

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.allowRgb565
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import java.io.File

@HiltAndroidApp
class TravelApp : Application(), SingletonImageLoader.Factory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Set user-agent immediately (zero I/O), then offload SharedPreferences & mkdirs to IO
        val osmConfig = Configuration.getInstance()
        osmConfig.userAgentValue = "TovNa/1.0 (android; $packageName)"
        appScope.launch {
            osmConfig.load(this@TravelApp, getSharedPreferences("osmdroid_prefs", MODE_PRIVATE))
            val baseDir = File(cacheDir, "osmdroid").apply { mkdirs() }
            val tileDir = File(baseDir, "tiles").apply { mkdirs() }
            osmConfig.osmdroidBasePath = baseDir
            osmConfig.osmdroidTileCache = tileDir
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, if (isLowRam) 0.12 else 0.18)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }
}
