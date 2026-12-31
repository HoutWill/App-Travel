package com.example.travelapp.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.io.File
import java.util.Locale

object AppStorageHelper {

    fun calculateCacheBytes(context: Context): Long {
        val cacheRoot = context.cacheDir ?: return 0L
        return directorySizeBytes(File(cacheRoot, "osmdroid")) +
            directorySizeBytes(File(cacheRoot, "image_cache")) +
            directorySizeBytes(File(cacheRoot, "coil3_disk_cache"))
    }

    fun clearAppCache(context: Context): Long {
        val before = calculateCacheBytes(context)
        val cacheRoot = context.cacheDir ?: return 0L
        listOf("osmdroid", "image_cache", "coil3_disk_cache").forEach { name ->
            val dir = File(cacheRoot, name)
            if (dir.exists()) {
                dir.listFiles()?.forEach { child -> child.deleteRecursively() }
            }
        }
        File(cacheRoot, "osmdroid/tiles").mkdirs()
        return (before - calculateCacheBytes(context)).coerceAtLeast(0L)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0.0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 0.1) "< 0.1 MB" else String.format(Locale.US, "%.1f MB", mb)
    }

    fun getAppVersionName(context: Context): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.versionName ?: "1.0 beta"
    }.getOrDefault("1.0 beta")

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(intent) }
    }

    fun shareApp(context: Context) {
        val text = "Explore Cambodia offline with Tov Na — places, routes, budget & expense splitter, motorbike rentals, and local history."
        shareText(context, subject = "Tov Na", body = text)
    }

    fun shareText(context: Context, subject: String, body: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, subject).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(chooser) }
    }

    private fun directorySizeBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { directorySizeBytes(it) } ?: 0L
    }
}
