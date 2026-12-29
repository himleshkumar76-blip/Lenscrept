package com.lenscraft.studio.media

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

enum class AssetCategory(val label: String) {
    ALL("All"),
    EFFECTS("Effects"),
    TRANSITIONS("Transitions"),
    MUSIC("Music & SFX"),
    FONTS("Fonts"),
    BACKGROUNDS("Backgrounds"),
    TEMPLATES("Templates")
}

data class StudioAsset(
    val id: String,
    val title: String,
    val category: AssetCategory,
    val subcategory: String,
    val isBuiltIn: Boolean = true,
    val isNew: Boolean = false,
    val isTrending: Boolean = false,
    val downloadUrl: String = "",
    val sha256: String = "",
    val fileExtension: String = "bin",
    val previewColorHex: Long = 0xFF00E5FF
)

object AssetCatalogManager {
    private const val PREFS = "lenscraft_assets_prefs"
    private const val KEY_FAVS = "favorite_asset_ids"
    private const val KEY_RECENT = "recent_asset_ids"
    private const val KEY_MANIFEST_URL = "remote_manifest_url"
    private const val KEY_CACHED_REMOTE = "cached_remote_assets"

    val builtInAssets: List<StudioAsset> = listOf(
        StudioAsset("tr_fade", "Smooth Fade", AssetCategory.TRANSITIONS, "Basic", isTrending = true, previewColorHex = 0xFF00E5FF),
        StudioAsset("tr_dissolve", "Film Dissolve", AssetCategory.TRANSITIONS, "Cinema", previewColorHex = 0xFF7C4DFF),
        StudioAsset("tr_zoom_in", "3D Zoom Punch", AssetCategory.TRANSITIONS, "Motion", isTrending = true, isNew = true, previewColorHex = 0xFFFF4081),
        StudioAsset("tr_slide_left", "Whip Pan Slide", AssetCategory.TRANSITIONS, "Motion", previewColorHex = 0xFF00E676),
        StudioAsset("tr_flash", "Camera Flash", AssetCategory.TRANSITIONS, "Light", isTrending = true, previewColorHex = 0xFFFFC107),
        StudioAsset("tr_glitch", "RGB Glitch Cut", AssetCategory.TRANSITIONS, "Glitch", isNew = true, previewColorHex = 0xFFE040FB),
        StudioAsset("tr_blur", "Gaussian Blur", AssetCategory.TRANSITIONS, "Blur", previewColorHex = 0xFF40C4FF),
        StudioAsset("tr_spin", "3D Spin", AssetCategory.TRANSITIONS, "3D", previewColorHex = 0xFF536DFE),

        StudioAsset("bg_studio_dark", "Obsidian Studio", AssetCategory.BACKGROUNDS, "Studio", isTrending = true, previewColorHex = 0xFF131722),
        StudioAsset("bg_neon_cyber", "Neon Gradient", AssetCategory.BACKGROUNDS, "Abstract", isNew = true, previewColorHex = 0xFF00E5FF),
        StudioAsset("bg_sunset_sky", "Golden Sunset Sky", AssetCategory.BACKGROUNDS, "Sky", previewColorHex = 0xFFFF7043),
        StudioAsset("bg_green_screen", "Chroma Green", AssetCategory.BACKGROUNDS, "Green Screen", previewColorHex = 0xFF00E676),
        StudioAsset("bg_clean_white", "Pure White Cyclorama", AssetCategory.BACKGROUNDS, "Studio", previewColorHex = 0xFFF1F5F9),

        StudioAsset("fnt_sans_bold", "Modern Sans Bold (EN/HI)", AssetCategory.FONTS, "English & Hindi", isTrending = true, previewColorHex = 0xFF00E5FF),
        StudioAsset("fnt_serif_cine", "Cinema Serif", AssetCategory.FONTS, "Editorial", previewColorHex = 0xFFFFC107),
        StudioAsset("fnt_mono_tech", "Tech Monospace", AssetCategory.FONTS, "Modern", previewColorHex = 0xFF00E676),
        StudioAsset("fnt_hindi_dev", "Devanagari Clean (हिन्दी)", AssetCategory.FONTS, "Hindi", isTrending = true, previewColorHex = 0xFFFF4081),

        StudioAsset("fx_3d_zoom", "3D Camera Zoom", AssetCategory.EFFECTS, "3D", isTrending = true, previewColorHex = 0xFF7C4DFF),
        StudioAsset("fx_neon", "Neon Edge Boost", AssetCategory.EFFECTS, "Neon", isNew = true, previewColorHex = 0xFFE040FB),
        StudioAsset("fx_film", "35mm Film Grain", AssetCategory.EFFECTS, "Film", previewColorHex = 0xFFD4A373),
        StudioAsset("tpl_cinema", "Slow-Mo Cinema Template", AssetCategory.TEMPLATES, "Cinematic", isTrending = true, previewColorHex = 0xFF00BFA5)
    )

    fun getAllAssets(context: Context): List<StudioAsset> {
        val remote = loadCachedRemote(context)
        return builtInAssets + remote
    }

    fun getAssetFile(context: Context, asset: StudioAsset): File {
        val dir = File(context.filesDir, "assets").apply { if (!exists()) mkdirs() }
        return File(dir, "${asset.id}.${asset.fileExtension}")
    }

    fun isAssetAvailableOffline(context: Context, asset: StudioAsset): Boolean {
        if (asset.isBuiltIn && asset.downloadUrl.isBlank()) return true
        val file = getAssetFile(context, asset)
        return file.exists() && file.length() > 0L
    }

    /**
     * Real HTTPS file downloader with progress, pause/resume (Range header), and SHA-256 verification.
     * Never marks an asset downloaded unless the file actually exists on disk and passes verification.
     */
    suspend fun downloadAndVerifyAsset(
        context: Context,
        asset: StudioAsset,
        onProgress: (Int) -> Unit,
        shouldPause: () -> Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(asset.downloadUrl.startsWith("https://")) {
                "Asset download requires a valid HTTPS URL."
            }
            val target = getAssetFile(context, asset)
            val partFile = File(target.parentFile, "${asset.id}.part")
            val existingBytes = if (partFile.exists()) partFile.length() else 0L

            val conn = (URL(asset.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                if (existingBytes > 0L) {
                    setRequestProperty("Range", "bytes=$existingBytes-")
                }
            }
            val code = conn.responseCode
            require(code in 200..299 || code == 206) { "Download failed: HTTP $code" }

            val append = (code == 206)
            val totalBytes = if (append) existingBytes + conn.contentLengthLong.coerceAtLeast(0L)
            else conn.contentLengthLong.coerceAtLeast(0L)

            var downloaded = if (append) existingBytes else 0L
            conn.inputStream.use { input ->
                FileOutputStream(partFile, append).use { out ->
                    val buf = ByteArray(8192)
                    while (true) {
                        if (shouldPause()) {
                            conn.disconnect()
                            error("Paused by user")
                        }
                        val read = input.read(buf)
                        if (read == -1) break
                        out.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress(((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99))
                        }
                    }
                }
            }
            conn.disconnect()

            require(partFile.exists() && partFile.length() > 0L) { "Downloaded file is empty." }

            if (asset.sha256.isNotBlank()) {
                val actualHash = sha256Hex(partFile)
                require(actualHash.equals(asset.sha256, ignoreCase = true)) {
                    partFile.delete()
                    "SHA-256 verification failed"
                }
            }

            if (target.exists()) target.delete()
            check(partFile.renameTo(target)) { "Failed to finalize asset file" }
            onProgress(100)
            target
        }
    }

    private fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { ins ->
            val buf = ByteArray(8192)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun getFavorites(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_FAVS, emptySet()) ?: emptySet()

    fun toggleFavorite(context: Context, assetId: String): Set<String> {
        val current = getFavorites(context).toMutableSet()
        if (!current.add(assetId)) current.remove(assetId)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_FAVS, current).apply()
        return current
    }

    fun recordRecent(context: Context, assetId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECENT, "") ?: ""
        val list = raw.split(",").filter { it.isNotBlank() && it != assetId }
        val updated = (listOf(assetId) + list).take(20).joinToString(",")
        prefs.edit().putString(KEY_RECENT, updated).apply()
    }

    fun getManifestUrl(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MANIFEST_URL, "") ?: ""

    fun saveManifestUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MANIFEST_URL, url.trim()).apply()
    }

    suspend fun syncRemoteCatalog(context: Context): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val urlStr = getManifestUrl(context)
            require(urlStr.startsWith("https://")) {
                "Set a valid HTTPS Asset Manifest JSON URL in Studio -> Settings first."
            }
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10000
                readTimeout = 15000
            }
            val code = conn.responseCode
            require(code in 200..299) { "Catalog sync failed: HTTP $code" }
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val parsed = parseAssetsJson(body)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_CACHED_REMOTE, body).apply()
            parsed.size
        }
    }

    private fun loadCachedRemote(context: Context): List<StudioAsset> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CACHED_REMOTE, null) ?: return emptyList()
        return runCatching { parseAssetsJson(raw) }.getOrDefault(emptyList())
    }

    private fun parseAssetsJson(json: String): List<StudioAsset> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val o: JSONObject = arr.getJSONObject(i)
                val catName = o.optString("category", "EFFECTS").uppercase()
                val cat = AssetCategory.entries.find { it.name == catName } ?: AssetCategory.EFFECTS
                add(
                    StudioAsset(
                        id = o.getString("id"),
                        title = o.getString("title"),
                        category = cat,
                        subcategory = o.optString("subcategory", "CDN"),
                        isBuiltIn = false,
                        isNew = o.optBoolean("isNew", true),
                        isTrending = o.optBoolean("isTrending", false),
                        downloadUrl = o.optString("downloadUrl", ""),
                        sha256 = o.optString("sha256", ""),
                        fileExtension = o.optString("ext", "mp3"),
                        previewColorHex = o.optLong("color", 0xFF00E5FF)
                    )
                )
            }
        }
    }
}
