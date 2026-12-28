package com.lenscraft.studio.media

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class StudioTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val durationLabel: String,
    val aspectLabel: String,
    val aspectRatio: Float?,
    val filterId: String,
    val speed: Float,
    val gradientStart: Color,
    val gradientEnd: Color
)

object StudioTemplates {
    val all = listOf(
        StudioTemplate(
            id = "beat_sync",
            title = "Beat Sync Reels",
            subtitle = "Fast cuts • Vivid 4K pop",
            category = "Reels",
            durationLabel = "0:15",
            aspectLabel = "9:16",
            aspectRatio = 9f / 16f,
            filterId = "vivid_4k",
            speed = 1.25f,
            gradientStart = Color(0xFF00E5FF),
            gradientEnd = Color(0xFF7C4DFF)
        ),
        StudioTemplate(
            id = "slow_mo_cinema",
            title = "Slow-Mo Cinema",
            subtitle = "Teal & Orange • 0.75x smooth",
            category = "Cinematic",
            durationLabel = "0:20",
            aspectLabel = "9:16",
            aspectRatio = 9f / 16f,
            filterId = "cinema_teal",
            speed = 0.75f,
            gradientStart = Color(0xFF00BFA5),
            gradientEnd = Color(0xFF1A237E)
        ),
        StudioTemplate(
            id = "portrait_glow",
            title = "AI Portrait Glow",
            subtitle = "Clear skin • Insta Glow 2K",
            category = "Portrait",
            durationLabel = "0:12",
            aspectLabel = "4:5",
            aspectRatio = 4f / 5f,
            filterId = "insta_glow",
            speed = 1.0f,
            gradientStart = Color(0xFFFF6EC7),
            gradientEnd = Color(0xFF7C4DFF)
        ),
        StudioTemplate(
            id = "vlog_intro",
            title = "Vlog Intro 16:9",
            subtitle = "Crisp DSLR • YouTube ready",
            category = "Cinematic",
            durationLabel = "0:30",
            aspectLabel = "16:9",
            aspectRatio = 16f / 9f,
            filterId = "crisp_portrait",
            speed = 1.0f,
            gradientStart = Color(0xFF1DE9B6),
            gradientEnd = Color(0xFF00B0FF)
        ),
        StudioTemplate(
            id = "retro_90s",
            title = "90s Retro Film",
            subtitle = "Warm grain • Golden nostalgia",
            category = "Retro",
            durationLabel = "0:15",
            aspectLabel = "1:1",
            aspectRatio = 1f,
            filterId = "vintage_film",
            speed = 1.0f,
            gradientStart = Color(0xFFFFB300),
            gradientEnd = Color(0xFFFF5252)
        ),
        StudioTemplate(
            id = "cyber_neon",
            title = "Cyber Neon Edit",
            subtitle = "High contrast • Night vibe",
            category = "Reels",
            durationLabel = "0:10",
            aspectLabel = "9:16",
            aspectRatio = 9f / 16f,
            filterId = "neon_cyber",
            speed = 1.5f,
            gradientStart = Color(0xFFE040FB),
            gradientEnd = Color(0xFF00E5FF)
        )
    )
}

data class SavedProject(
    val id: String,
    val title: String,
    val uriString: String,
    val filterId: String,
    val speed: Float,
    val aspectLabel: String,
    val updatedAt: Long
)

object ProjectStore {
    private const val PREFS = "lenscraft_projects"
    private const val KEY_LIST = "recent_projects"

    fun loadAll(context: Context): List<SavedProject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SavedProject(
                            id = o.optString("id"),
                            title = o.optString("title", "Untitled Edit"),
                            uriString = o.optString("uri"),
                            filterId = o.optString("filterId", "original"),
                            speed = o.optDouble("speed", 1.0).toFloat(),
                            aspectLabel = o.optString("aspect", "9:16"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveProject(context: Context, project: SavedProject) {
        val current = loadAll(context).filterNot { it.uriString == project.uriString }
        val updated = (listOf(project) + current).take(12)
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("uri", p.uriString)
                    put("filterId", p.filterId)
                    put("speed", p.speed.toDouble())
                    put("aspect", p.aspectLabel)
                    put("updatedAt", p.updatedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
