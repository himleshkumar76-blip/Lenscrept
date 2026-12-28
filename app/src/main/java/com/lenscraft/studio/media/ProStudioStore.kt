package com.lenscraft.studio.media

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CustomColorPreset(
    val id: String,
    val name: String,
    val filterId: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val sharpen: Float,
    val exposure: Float
)

data class EditorDraftSnapshot(
    val filterId: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val sharpen: Float,
    val exposure: Float,
    val overlayText: String,
    val animationName: String
)

/** Persistent Auto-Save Drafts + Custom User Color Presets ("My Presets"). */
object ProStudioStore {
    private const val PREFS = "lenscraft_pro_store"
    private const val KEY_PRESETS = "custom_presets_json"
    private const val KEY_DRAFT = "autosave_draft_json"

    fun saveDraft(context: Context, snap: EditorDraftSnapshot) {
        val o = JSONObject().apply {
            put("filterId", snap.filterId)
            put("brightness", snap.brightness.toDouble())
            put("contrast", snap.contrast.toDouble())
            put("saturation", snap.saturation.toDouble())
            put("warmth", snap.warmth.toDouble())
            put("sharpen", snap.sharpen.toDouble())
            put("exposure", snap.exposure.toDouble())
            put("overlayText", snap.overlayText)
            put("animationName", snap.animationName)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_DRAFT, o.toString()).apply()
    }

    fun loadDraft(context: Context): EditorDraftSnapshot? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_DRAFT, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            EditorDraftSnapshot(
                filterId = o.optString("filterId", "original"),
                brightness = o.optDouble("brightness", 0.0).toFloat(),
                contrast = o.optDouble("contrast", 1.0).toFloat(),
                saturation = o.optDouble("saturation", 1.0).toFloat(),
                warmth = o.optDouble("warmth", 0.0).toFloat(),
                sharpen = o.optDouble("sharpen", 0.0).toFloat(),
                exposure = o.optDouble("exposure", 0.0).toFloat(),
                overlayText = o.optString("overlayText", ""),
                animationName = o.optString("animationName", "NONE")
            )
        }.getOrNull()
    }

    fun loadPresets(context: Context): List<CustomColorPreset> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PRESETS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CustomColorPreset(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            filterId = o.optString("filterId", "original"),
                            brightness = o.optDouble("brightness", 0.0).toFloat(),
                            contrast = o.optDouble("contrast", 1.0).toFloat(),
                            saturation = o.optDouble("saturation", 1.0).toFloat(),
                            warmth = o.optDouble("warmth", 0.0).toFloat(),
                            sharpen = o.optDouble("sharpen", 0.0).toFloat(),
                            exposure = o.optDouble("exposure", 0.0).toFloat()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePreset(context: Context, preset: CustomColorPreset) {
        val updated = (listOf(preset) + loadPresets(context).filterNot { it.id == preset.id }).take(20)
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("filterId", p.filterId)
                put("brightness", p.brightness.toDouble())
                put("contrast", p.contrast.toDouble())
                put("saturation", p.saturation.toDouble())
                put("warmth", p.warmth.toDouble())
                put("sharpen", p.sharpen.toDouble())
                put("exposure", p.exposure.toDouble())
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PRESETS, arr.toString()).apply()
    }

    fun deletePreset(context: Context, id: String) {
        val updated = loadPresets(context).filterNot { it.id == id }
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("filterId", p.filterId)
                put("brightness", p.brightness.toDouble())
                put("contrast", p.contrast.toDouble())
                put("saturation", p.saturation.toDouble())
                put("warmth", p.warmth.toDouble())
                put("sharpen", p.sharpen.toDouble())
                put("exposure", p.exposure.toDouble())
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_PRESETS, arr.toString()).apply()
    }
}
