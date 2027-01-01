package com.example.travelapp.feature.featuredmap

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

@Serializable
data class MapPackCatalogEntry(
    val id: String,
    val name: String,
    val nameKm: String = "",
    val nameZh: String = "",
    val sizeMb: Double = 0.0,
    val version: Int = 1,
    val sha256: String = "",
    val downloadUrl: String = "",
    val builtIn: Boolean = false,
)

@Serializable
data class MapPackCatalog(
    val version: Int = 1,
    val packs: List<MapPackCatalogEntry> = emptyList(),
)

sealed interface PackInstallState {
    data object BuiltIn : PackInstallState
    data object Available : PackInstallState
    data object ComingSoon : PackInstallState
    data class Downloading(val progress: Float) : PackInstallState
    data class Installed(val sizeBytes: Long) : PackInstallState
    data class Error(val message: String) : PackInstallState
}

/**
 * Manages built-in & downloadable offline 3D city packs stored in filesDir/maps/{areaId}/.
 * Downloads free ZIP packs from GitHub Releases with SHA-256 verification and free-space guard.
 */
internal object MapPackManager {
    const val CATALOG_URL =
        "https://github.com/HoutWill/App-Travel/releases/latest/download/pack_catalog.json"

    private val lenientJson = Json { ignoreUnknownKeys = true; isLenient = true }

    val defaultCatalog: List<MapPackCatalogEntry> = listOf(
        MapPackCatalogEntry(
            id = "phnom_penh",
            name = "Phnom Penh",
            nameKm = "ភ្នំពេញ",
            nameZh = "金边",
            sizeMb = 19.8,
            builtIn = true,
        ),
        MapPackCatalogEntry(
            id = "siem_reap",
            name = "Siem Reap",
            nameKm = "សៀមរាប",
            nameZh = "暹粒",
            sizeMb = 4.4,
            builtIn = true,
        ),
        MapPackCatalogEntry(
            id = "sihanoukville",
            name = "Sihanoukville",
            nameKm = "ព្រះសីហនុ",
            nameZh = "西哈努克",
            sizeMb = 3.1,
            builtIn = true,
        ),
        MapPackCatalogEntry(
            id = "battambang",
            name = "Battambang",
            nameKm = "បាត់ដំបង",
            nameZh = "马德望",
            sizeMb = 5.9,
            builtIn = true,
        ),
        MapPackCatalogEntry(
            id = "kampot",
            name = "Kampot",
            nameKm = "កំពត",
            nameZh = "贡布",
            sizeMb = 2.9,
            builtIn = true,
        ),
        MapPackCatalogEntry(
            id = "kep",
            name = "Kep",
            nameKm = "កែប",
            nameZh = "白马",
            sizeMb = 0.6,
            builtIn = true,
        ),
        MapPackCatalogEntry("kampong_speu",     "Kampong Speu",     "កំពង់ស្ពឺ",       "磅士卑",     sizeMb = 0.8, builtIn = true),
        MapPackCatalogEntry("koh_kong",         "Koh Kong",         "កោះកុង",         "国公",       sizeMb = 1.2, builtIn = true),
        MapPackCatalogEntry("kampong_cham",     "Kampong Cham",     "កំពង់ចាម",       "磅湛",       sizeMb = 1.9, builtIn = true),
        MapPackCatalogEntry("tboung_khmum",     "Tboung Khmum",     "ត្បូងឃ្មុំ",      "特本克蒙",   sizeMb = 0.8, builtIn = true),
        MapPackCatalogEntry("kampong_chhnang",  "Kampong Chhnang",  "កំពង់ឆ្នាំង",     "磅清扬",     sizeMb = 1.7, builtIn = true),
        MapPackCatalogEntry("kampong_thom",     "Kampong Thom",     "កំពង់ធំ",        "磅通",       sizeMb = 1.3, builtIn = true),
        MapPackCatalogEntry("kandal",           "Kandal",           "កណ្តាល",         "干拉",       sizeMb = 3.3, builtIn = true),
        MapPackCatalogEntry("takeo",            "Takeo",            "តាកែវ",          "茶胶",       sizeMb = 1.5, builtIn = true),
        MapPackCatalogEntry("prey_veng",        "Prey Veng",        "ព្រៃវែង",         "波萝勉",     sizeMb = 0.7, builtIn = true),
        MapPackCatalogEntry("svay_rieng",       "Svay Rieng",       "ស្វាយរៀង",        "柴桢",       sizeMb = 1.3, builtIn = true),
        MapPackCatalogEntry("pursat",           "Pursat",           "ពោធិ៍សាត់",       "菩萨",       sizeMb = 1.5, builtIn = true),
        MapPackCatalogEntry("pailin",           "Pailin",           "ប៉ៃលិន",         "拜林",       sizeMb = 1.2, builtIn = true),
        MapPackCatalogEntry("banteay_meanchey", "Banteay Meanchey", "បន្ទាយមានជ័យ",    "班迭棉吉",   sizeMb = 2.1, builtIn = true),
        MapPackCatalogEntry("oddar_meanchey",   "Oddar Meanchey",   "ឧត្តរមានជ័យ",     "奥多棉吉",   sizeMb = 1.0, builtIn = true),
        MapPackCatalogEntry("preah_vihear",     "Preah Vihear",     "ព្រះវិហារ",       "柏威夏",     sizeMb = 1.0, builtIn = true),
        MapPackCatalogEntry("kratie",           "Kratie",           "ក្រចេះ",          "桔井",       sizeMb = 0.9, builtIn = true),
        MapPackCatalogEntry("stung_treng",      "Stung Treng",      "ស្ទឹងត្រែង",      "上丁",       sizeMb = 1.0, builtIn = true),
        MapPackCatalogEntry("ratanakiri",       "Ratanakiri",       "រតនគិរី",         "拉达那基里", sizeMb = 0.9, builtIn = true),
        MapPackCatalogEntry("mondulkiri",       "Mondulkiri",       "មណ្ឌលគិរី",       "蒙多基里",   sizeMb = 0.6, builtIn = true),
        // Coastal Islands
        MapPackCatalogEntry("koh_rong",         "Koh Rong",         "កោះរ៉ុង",         "高龙岛",     sizeMb = 0.5, builtIn = true),
        MapPackCatalogEntry("koh_rong_samloem", "Koh Rong Samloem", "កោះរ៉ុងសន្លឹម",    "高龙撒冷岛", sizeMb = 0.3, builtIn = true),
        MapPackCatalogEntry("koh_sdach",        "Koh Sdach",        "កោះស្ដេច",        "国公王岛",   sizeMb = 0.2, builtIn = true),
        MapPackCatalogEntry("koh_tonsay",       "Koh Tonsay",       "កោះទន្សាយ",       "兔子岛",     sizeMb = 0.1, builtIn = true),
        MapPackCatalogEntry("koh_ta_kiev",      "Koh Ta Kiev",      "កោះតាកៀវ",        "高塔基岛",   sizeMb = 0.2, builtIn = true),
        MapPackCatalogEntry("koh_thmei",        "Koh Thmei",        "កោះថ្មី",         "新岛",       sizeMb = 0.1, builtIn = true),
        MapPackCatalogEntry("koh_kong_island",  "Koh Kong Island",  "កោះកុងក្រៅ",      "外高公岛",   sizeMb = 0.2, builtIn = true),
    )

    fun parseCatalogJson(raw: String): List<MapPackCatalogEntry> {
        if (raw.isBlank()) return defaultCatalog
        return runCatching {
            val parsed = lenientJson.decodeFromString<MapPackCatalog>(raw)
            if (parsed.packs.isNotEmpty()) parsed.packs else defaultCatalog
        }.getOrDefault(defaultCatalog)
    }

    fun packDir(context: Context, areaId: String): File =
        File(File(context.filesDir, "maps"), areaId)

    fun isPackInstalled(context: Context, areaId: String): Boolean {
        val dir = packDir(context, areaId)
        val mbtiles = File(dir, "tiles.mbtiles")
        val manifest = File(dir, "manifest.json")
        return mbtiles.exists() && mbtiles.length() > 10_000L && manifest.exists()
    }

    fun installedSizeBytes(context: Context, areaId: String): Long {
        val dir = packDir(context, areaId)
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun inspectStates(context: Context, catalog: List<MapPackCatalogEntry>): Map<String, PackInstallState> =
        catalog.associate { entry ->
            val st = when {
                entry.builtIn -> PackInstallState.BuiltIn
                isPackInstalled(context, entry.id) -> PackInstallState.Installed(installedSizeBytes(context, entry.id))
                entry.downloadUrl.isNotBlank() -> PackInstallState.Available
                else -> PackInstallState.ComingSoon
            }
            entry.id to st
        }

    fun deletePack(context: Context, areaId: String): Boolean {
        val dir = packDir(context, areaId)
        return !dir.exists() || dir.deleteRecursively()
    }

    suspend fun fetchRemoteCatalog(): List<MapPackCatalogEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(CATALOG_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "TovNaTravelApp/1.0")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    parseCatalogJson(text)
                } else {
                    defaultCatalog
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(defaultCatalog)
    }

    suspend fun downloadAndInstallPack(
        context: Context,
        entry: MapPackCatalogEntry,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(entry.downloadUrl.isNotBlank()) { "Pack not published yet" }
            val estBytes = (entry.sizeMb * 1024.0 * 1024.0).toLong().coerceAtLeast(1_048_576L)
            val freeBytes = runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrDefault(Long.MAX_VALUE)
            require(freeBytes >= estBytes * 2L) { "Not enough free storage" }

            val mapsRoot = File(context.filesDir, "maps").apply { mkdirs() }
            val zipFile = File(mapsRoot, "${entry.id}.zip.tmp")
            val stageDir = File(mapsRoot, "${entry.id}_tmp").apply {
                if (exists()) deleteRecursively()
                mkdirs()
            }
            val finalDir = packDir(context, entry.id)

            try {
                val conn = (URL(entry.downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "TovNaTravelApp/1.0")
                }
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: estBytes
                var downloaded = 0L
                val digest = MessageDigest.getInstance("SHA-256")
                conn.inputStream.use { input ->
                    FileOutputStream(zipFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            digest.update(buf, 0, n)
                            downloaded += n
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 0.85f))
                        }
                    }
                }
                conn.disconnect()

                if (entry.sha256.isNotBlank()) {
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    require(actual.equals(entry.sha256, ignoreCase = true)) { "Checksum mismatch" }
                }

                // Safe zip extraction (guard against zip-slip path traversal)
                val stageCanonical = stageDir.canonicalPath + File.separator
                ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                    while (true) {
                        val ze = zis.nextEntry ?: break
                        if (ze.isDirectory) continue
                        val target = File(stageDir, ze.name.substringAfterLast('/'))
                        require(target.canonicalPath.startsWith(stageCanonical)) { "Invalid zip entry" }
                        FileOutputStream(target).use { out -> zis.copyTo(out, 16 * 1024) }
                        zis.closeEntry()
                    }
                }
                zipFile.delete()
                require(File(stageDir, "manifest.json").exists() && File(stageDir, "tiles.mbtiles").exists()) {
                    "Incomplete city pack"
                }
                if (finalDir.exists()) finalDir.deleteRecursively()
                if (!stageDir.renameTo(finalDir)) {
                    stageDir.copyRecursively(finalDir, overwrite = true)
                    stageDir.deleteRecursively()
                }
                onProgress(1f)
                finalDir
            } catch (t: Throwable) {
                zipFile.delete()
                stageDir.deleteRecursively()
                throw t
            }
        }
    }

    fun readPackText(context: Context, areaId: String, fileName: String): String? {
        val localFile = File(packDir(context, areaId), fileName)
        if (localFile.exists() && localFile.length() > 0L) {
            return runCatching { localFile.readText() }.getOrNull()
        }
        return runCatching { context.assets.open("maps/$areaId/$fileName").bufferedReader().use { it.readText() } }.getOrNull()
    }

    fun readPackBytes(context: Context, areaId: String, fileName: String): ByteArray? {
        val localFile = File(packDir(context, areaId), fileName)
        if (localFile.exists() && localFile.length() > 0L) {
            return runCatching { localFile.readBytes() }.getOrNull()
        }
        return runCatching { context.assets.open("maps/$areaId/$fileName").use { it.readBytes() } }.getOrNull()
    }

    fun resolveSha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
