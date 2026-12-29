package com.lenscraft.studio.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.ui.graphics.Color

data class LensFilter(
    val id: String,
    val name: String,
    val category: String,
    val badgeColor: Color,
    val contrast: Float = 1.0f,
    val saturation: Float = 1.0f,
    val brightness: Float = 0f,
    val hueShift: Float = 0f,
    val warmth: Float = 0f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f
) {
    fun toAndroidColorMatrix(
        intensity: Float = 1f,
        extraBrightness: Float = 0f,
        extraContrast: Float = 1f,
        extraSaturation: Float = 1f,
        extraWarmth: Float = 0f
    ): ColorMatrix {
        val tInt = intensity.coerceIn(0f, 1f)
        val effSat = (1f + (saturation - 1f) * tInt) * extraSaturation
        val effContrast = (1f + (contrast - 1f) * tInt) * extraContrast
        val effBright = brightness * tInt + extraBrightness
        val effWarmth = warmth * tInt + extraWarmth
        val effR = 1f + (tintR - 1f) * tInt
        val effG = 1f + (tintG - 1f) * tInt
        val effB = 1f + (tintB - 1f) * tInt

        val cm = ColorMatrix()

        val satMatrix = ColorMatrix()
        satMatrix.setSaturation(effSat.coerceIn(0f, 2.5f))
        cm.postConcat(satMatrix)

        val c = effContrast.coerceIn(0.4f, 2.2f)
        val t = (1f - c) * 128f + effBright * 255f
        val rScale = (effR + effWarmth * 0.14f).coerceIn(0.55f, 1.45f)
        val gScale = (effG + effWarmth * 0.04f).coerceIn(0.55f, 1.45f)
        val bScale = (effB - effWarmth * 0.14f).coerceIn(0.55f, 1.45f)

        val adjustMatrix = ColorMatrix(
            floatArrayOf(
                c * rScale, 0f, 0f, 0f, t,
                0f, c * gScale, 0f, 0f, t,
                0f, 0f, c * bScale, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(adjustMatrix)
        return cm
    }
}

object LensFilters {
    val categories = listOf(
        "All", "Trending", "Beauty", "Cinematic", "Vintage", "B&W", "HDR", "Color Grade", "Neon"
    )

    val all: List<LensFilter> = buildList {
        add(LensFilter("original", "Original", "Trending", Color(0xFF9AA4B8)))

        // Trending (12)
        add(LensFilter("vivid_4k", "Vivid 4K", "Trending", Color(0xFF00E5FF), 1.16f, 1.28f, 0.03f))
        add(LensFilter("insta_glow", "Insta Glow", "Trending", Color(0xFFFF6EC7), 1.08f, 1.18f, 0.05f, warmth = 0.25f))
        add(LensFilter("teal_orange", "Teal & Orange", "Trending", Color(0xFF00BFA5), 1.22f, 1.14f, tintR = 1.07f, tintG = 0.99f, tintB = 1.08f))
        add(LensFilter("golden_hour", "Golden Hour", "Trending", Color(0xFFFFB300), 1.10f, 1.26f, 0.04f, warmth = 0.55f))
        add(LensFilter("paris_chic", "Paris Chic", "Trending", Color(0xFFF48FB1), 1.06f, 1.12f, 0.04f, warmth = 0.15f))
        add(LensFilter("tokyo_night", "Tokyo Night", "Trending", Color(0xFF536DFE), 1.24f, 1.22f, -0.04f, tintB = 1.14f))
        add(LensFilter("bali_sun", "Bali Sun", "Trending", Color(0xFFFF8A65), 1.12f, 1.30f, 0.03f, warmth = 0.45f))
        add(LensFilter("clean_girl", "Clean Aesthetic", "Trending", Color(0xFF80DEEA), 1.04f, 1.06f, 0.06f))
        add(LensFilter("viral_pop", "Viral Pop", "Trending", Color(0xFF00E676), 1.20f, 1.32f, 0.02f))
        add(LensFilter("reel_pro", "Reel Pro", "Trending", Color(0xFF7C4DFF), 1.18f, 1.20f, 0.01f))
        add(LensFilter("sunday_mood", "Sunday Mood", "Trending", Color(0xFFD4A373), 1.05f, 0.94f, 0.04f, warmth = 0.30f))
        add(LensFilter("crystal_hd", "Crystal HD", "Trending", Color(0xFF40C4FF), 1.22f, 1.16f, 0.02f))

        // Beauty (15)
        add(LensFilter("clear_ai", "Clear AI", "Beauty", Color(0xFF40C4FF), 1.05f, 1.10f, 0.06f, warmth = 0.15f))
        add(LensFilter("soft_peach", "Soft Peach", "Beauty", Color(0xFFFFAB91), 0.98f, 1.12f, 0.06f, warmth = 0.30f, tintR = 1.05f))
        add(LensFilter("porcelain", "Porcelain", "Beauty", Color(0xFFF8BBD0), 0.96f, 0.94f, 0.09f))
        add(LensFilter("rose_blush", "Rose Blush", "Beauty", Color(0xFFFF80AB), 1.04f, 1.14f, 0.04f, tintR = 1.07f, tintB = 1.02f))
        add(LensFilter("honey_skin", "Honey Glow", "Beauty", Color(0xFFFFCA28), 1.07f, 1.16f, 0.04f, warmth = 0.42f))
        add(LensFilter("velvet_face", "Velvet Skin", "Beauty", Color(0xFFFF4081), 1.02f, 1.08f, 0.05f, tintR = 1.04f))
        add(LensFilter("dewy_fresh", "Dewy Fresh", "Beauty", Color(0xFF64FFDA), 1.03f, 1.10f, 0.07f))
        add(LensFilter("milk_tea", "Milk Tea", "Beauty", Color(0xFFBCAAA4), 0.97f, 0.88f, 0.06f, warmth = 0.25f))
        add(LensFilter("studio_skin", "Studio Skin", "Beauty", Color(0xFF81D4FA), 1.08f, 1.06f, 0.05f))
        add(LensFilter("sun_kissed", "Sun Kissed", "Beauty", Color(0xFFFFB74D), 1.09f, 1.20f, 0.03f, warmth = 0.48f))
        add(LensFilter("angel_soft", "Angel Soft", "Beauty", Color(0xFFE1BEE7), 0.93f, 1.02f, 0.08f))
        add(LensFilter("pearl_glow", "Pearl Glow", "Beauty", Color(0xFFE0F7FA), 1.02f, 0.96f, 0.08f, warmth = -0.10f))
        add(LensFilter("coral_kiss", "Coral Kiss", "Beauty", Color(0xFFFF7043), 1.06f, 1.18f, 0.03f, tintR = 1.06f))
        add(LensFilter("silk_portrait", "Silk Portrait", "Beauty", Color(0xFFB39DDB), 1.04f, 1.05f, 0.05f))
        add(LensFilter("glamour_pro", "Glamour Pro", "Beauty", Color(0xFFFF5252), 1.14f, 1.15f, 0.03f, warmth = 0.18f))

        // Cinematic (15)
        add(LensFilter("cinema_teal", "Cinema Teal", "Cinematic", Color(0xFF00BFA5), 1.24f, 1.10f, -0.02f, tintR = 1.06f, tintB = 1.10f))
        add(LensFilter("moody_dark", "Moody Dark", "Cinematic", Color(0xFF7C4DFF), 1.30f, 0.82f, -0.06f))
        add(LensFilter("blockbuster", "Blockbuster", "Cinematic", Color(0xFF0091EA), 1.26f, 1.12f, -0.02f, tintR = 1.08f, tintB = 1.12f))
        add(LensFilter("dune_amber", "Dune Amber", "Cinematic", Color(0xFFFFA000), 1.22f, 0.95f, -0.01f, warmth = 0.60f))
        add(LensFilter("blade_2049", "Blade 2049", "Cinematic", Color(0xFFFF6D00), 1.28f, 1.24f, -0.04f, warmth = 0.40f, tintB = 1.08f))
        add(LensFilter("arctic_blue", "Arctic Film", "Cinematic", Color(0xFF4FC3F7), 1.18f, 0.90f, 0.01f, warmth = -0.45f))
        add(LensFilter("forest_drama", "Forest Drama", "Cinematic", Color(0xFF2E7D32), 1.25f, 0.88f, -0.04f, tintG = 1.08f))
        add(LensFilter("noir_cinema", "Noir Cinema", "Cinematic", Color(0xFF546E7A), 1.34f, 0.65f, -0.05f))
        add(LensFilter("anamorphic", "Anamorphic", "Cinematic", Color(0xFF2979FF), 1.20f, 1.08f, tintB = 1.10f))
        add(LensFilter("obsidian", "Obsidian", "Cinematic", Color(0xFF37474F), 1.32f, 0.78f, -0.07f))
        add(LensFilter("crimson_dusk", "Crimson Dusk", "Cinematic", Color(0xFFD32F2F), 1.22f, 1.05f, -0.03f, tintR = 1.10f))
        add(LensFilter("emerald_cine", "Emerald Cine", "Cinematic", Color(0xFF00897B), 1.20f, 0.96f, -0.02f, tintG = 1.08f, tintB = 1.04f))
        add(LensFilter("thriller_cold", "Thriller Cold", "Cinematic", Color(0xFF0288D1), 1.26f, 0.80f, -0.04f, warmth = -0.50f))
        add(LensFilter("oscar_warm", "Oscar Warm", "Cinematic", Color(0xFFFBC02D), 1.18f, 1.08f, 0.01f, warmth = 0.35f))
        add(LensFilter("slate_pro", "Slate Pro", "Cinematic", Color(0xFF78909C), 1.24f, 0.86f, -0.02f))

        // Vintage (15)
        add(LensFilter("vintage_film", "90s Film", "Vintage", Color(0xFFD4A373), 1.06f, 0.82f, 0.02f, warmth = 0.35f))
        add(LensFilter("kodak_gold", "Kodak Gold", "Vintage", Color(0xFFFFD54F), 1.12f, 1.10f, 0.02f, warmth = 0.50f))
        add(LensFilter("fuji_chrome", "Fuji Chrome", "Vintage", Color(0xFF26A69A), 1.14f, 1.14f, tintG = 1.04f, tintB = 1.04f))
        add(LensFilter("polaroid_88", "Polaroid 88", "Vintage", Color(0xFFA1887F), 0.96f, 0.85f, 0.05f, warmth = 0.25f))
        add(LensFilter("sepia_classic", "Sepia", "Vintage", Color(0xFF8D6E63), 1.08f, 0.35f, 0.02f, warmth = 0.65f))
        add(LensFilter("retro_70s", "70s Groove", "Vintage", Color(0xFFFF8F00), 1.10f, 0.92f, 0.03f, warmth = 0.52f))
        add(LensFilter("vhs_tape", "VHS Tape", "Vintage", Color(0xFFBA68C8), 1.04f, 0.88f, 0.02f, tintR = 1.05f, tintB = 1.06f))
        add(LensFilter("faded_memory", "Faded Film", "Vintage", Color(0xFFB0BEC5), 0.88f, 0.78f, 0.07f))
        add(LensFilter("warm_latte", "Warm Latte", "Vintage", Color(0xFFC68B59), 1.04f, 0.90f, 0.03f, warmth = 0.40f))
        add(LensFilter("super_8", "Super 8", "Vintage", Color(0xFFFF7043), 1.15f, 0.86f, 0.01f, warmth = 0.45f))
        add(LensFilter("agfa_vista", "Agfa Vista", "Vintage", Color(0xFFEF5350), 1.12f, 1.06f, 0.02f, tintR = 1.06f))
        add(LensFilter("leica_retro", "Leica Retro", "Vintage", Color(0xFF6D4C41), 1.18f, 0.76f, -0.01f, warmth = 0.25f))
        add(LensFilter("dusty_rose", "Dusty Rose", "Vintage", Color(0xFFE57373), 0.98f, 0.82f, 0.04f, tintR = 1.08f))
        add(LensFilter("antique_paper", "Antique", "Vintage", Color(0xFFDCE775), 1.02f, 0.65f, 0.04f, warmth = 0.48f))
        add(LensFilter("cuba_film", "Havana Film", "Vintage", Color(0xFFFFB300), 1.16f, 1.04f, 0.01f, warmth = 0.42f, tintG = 1.03f))

        // B&W (12)
        add(LensFilter("bw_noir", "B&W Noir", "B&W", Color(0xFFB0BEC5), 1.36f, 0f, -0.02f))
        add(LensFilter("bw_silver", "Silver Halide", "B&W", Color(0xFFCFD8DC), 1.18f, 0f, 0.03f))
        add(LensFilter("bw_street", "Street Mono", "B&W", Color(0xFF90A4AE), 1.28f, 0f, 0f))
        add(LensFilter("bw_soft", "Soft Mono", "B&W", Color(0xFFECEFF1), 0.96f, 0f, 0.06f))
        add(LensFilter("bw_high_key", "High Key", "B&W", Color(0xFFFFFFFF), 1.15f, 0f, 0.10f))
        add(LensFilter("bw_low_key", "Low Key", "B&W", Color(0xFF455A64), 1.42f, 0f, -0.08f))
        add(LensFilter("bw_ink", "Ink Contrast", "B&W", Color(0xFF607D8B), 1.50f, 0f, -0.04f))
        add(LensFilter("bw_charcoal", "Charcoal", "B&W", Color(0xFF78909C), 1.22f, 0f, -0.03f))
        add(LensFilter("bw_portrait", "Portrait B&W", "B&W", Color(0xFFBDBDBD), 1.12f, 0f, 0.04f))
        add(LensFilter("bw_cobalt", "Cobalt Mono", "B&W", Color(0xFF64B5F6), 1.24f, 0.08f, -0.01f, tintB = 1.10f))
        add(LensFilter("bw_warm", "Warm Mono", "B&W", Color(0xFFD7CCC8), 1.16f, 0.10f, 0.02f, warmth = 0.25f))
        add(LensFilter("bw_newspaper", "Newsprint", "B&W", Color(0xFF9E9E9E), 1.32f, 0f, 0.02f))

        // HDR (12)
        add(LensFilter("hdr_boost", "HDR Boost", "HDR", Color(0xFF00E676), 1.30f, 1.26f, 0.01f))
        add(LensFilter("hdr_ultra", "HDR Ultra 4K", "HDR", Color(0xFF00E5FF), 1.35f, 1.32f, 0.02f))
        add(LensFilter("hdr_landscape", "Landscape HDR", "HDR", Color(0xFF66BB6A), 1.24f, 1.36f, 0.02f))
        add(LensFilter("hdr_night", "Night HDR", "HDR", Color(0xFF536DFE), 1.18f, 1.20f, 0.11f))
        add(LensFilter("hdr_architect", "Architecture", "HDR", Color(0xFF29B6F6), 1.32f, 1.12f, 0.01f))
        add(LensFilter("hdr_sunset", "Sunset HDR", "HDR", Color(0xFFFF7043), 1.26f, 1.38f, 0.02f, warmth = 0.40f))
        add(LensFilter("hdr_vivid_pro", "Vivid HDR", "HDR", Color(0xFF1DE9B6), 1.28f, 1.34f, 0.03f))
        add(LensFilter("hdr_clarity", "Clarity Max", "HDR", Color(0xFF4DD0E1), 1.34f, 1.15f, 0.01f))
        add(LensFilter("hdr_sports", "Action HDR", "HDR", Color(0xFFFFCA28), 1.30f, 1.28f, 0f))
        add(LensFilter("hdr_food", "Foodie Pop", "HDR", Color(0xFFFF5252), 1.20f, 1.40f, 0.04f, warmth = 0.25f))
        add(LensFilter("hdr_street", "Street HDR", "HDR", Color(0xFF8D6E63), 1.28f, 1.18f, 0f))
        add(LensFilter("hdr_crisp", "Crisp DSLR", "HDR", Color(0xFF00B0FF), 1.22f, 1.18f, 0.03f))

        // Color Grade (12)
        add(LensFilter("cool_mint", "Cool Mint", "Color Grade", Color(0xFF64FFDA), 1.08f, 1.05f, warmth = -0.35f, tintG = 1.05f))
        add(LensFilter("sunset_pop", "Sunset Pop", "Color Grade", Color(0xFFFF5252), 1.16f, 1.34f, warmth = 0.45f, tintR = 1.08f))
        add(LensFilter("pastel_dream", "Pastel Dream", "Color Grade", Color(0xFFF48FB1), 0.94f, 1.08f, 0.07f))
        add(LensFilter("cobalt_ice", "Cobalt Ice", "Color Grade", Color(0xFF448AFF), 1.14f, 1.04f, warmth = -0.45f, tintB = 1.12f))
        add(LensFilter("matcha_green", "Matcha", "Color Grade", Color(0xFF81C784), 1.06f, 0.96f, 0.03f, tintG = 1.08f))
        add(LensFilter("lavender_haze", "Lavender", "Color Grade", Color(0xFFCE93D8), 1.02f, 1.06f, 0.05f, tintR = 1.05f, tintB = 1.08f))
        add(LensFilter("terracotta", "Terracotta", "Color Grade", Color(0xFFE64A19), 1.14f, 1.10f, 0.01f, warmth = 0.50f, tintR = 1.08f))
        add(LensFilter("ocean_breeze", "Ocean", "Color Grade", Color(0xFF26C6DA), 1.10f, 1.16f, 0.02f, warmth = -0.30f, tintB = 1.07f))
        add(LensFilter("autumn_leaf", "Autumn", "Color Grade", Color(0xFFFF8F00), 1.14f, 1.22f, 0.01f, warmth = 0.55f))
        add(LensFilter("studio_2k", "Studio 2K", "Color Grade", Color(0xFF00B0FF), 1.20f, 1.18f, 0.04f))
        add(LensFilter("nordic_gray", "Nordic", "Color Grade", Color(0xFF90CAF9), 1.08f, 0.78f, 0.02f, warmth = -0.25f))
        add(LensFilter("velvet_plum", "Velvet Plum", "Color Grade", Color(0xFFAB47BC), 1.16f, 1.08f, -0.02f, tintR = 1.06f, tintB = 1.08f))

        // Neon & Cyber (15 -> total 105!)
        add(LensFilter("neon_cyber", "Cyber Neon", "Neon", Color(0xFFE040FB), 1.25f, 1.38f, tintR = 1.05f, tintG = 0.92f, tintB = 1.16f))
        add(LensFilter("synthwave", "Synthwave", "Neon", Color(0xFFFF4081), 1.28f, 1.42f, tintR = 1.12f, tintG = 0.90f, tintB = 1.15f))
        add(LensFilter("matrix_green", "Matrix", "Neon", Color(0xFF00E676), 1.30f, 1.15f, -0.04f, tintR = 0.85f, tintG = 1.18f, tintB = 0.88f))
        add(LensFilter("electric_cyan", "Electric Cyan", "Neon", Color(0xFF00E5FF), 1.22f, 1.30f, tintR = 0.88f, tintG = 1.06f, tintB = 1.16f))
        add(LensFilter("ultraviolet", "Ultra Violet", "Neon", Color(0xFF7C4DFF), 1.24f, 1.32f, -0.02f, tintR = 1.04f, tintG = 0.90f, tintB = 1.18f))
        add(LensFilter("laser_pink", "Laser Pink", "Neon", Color(0xFFFF1744), 1.20f, 1.35f, tintR = 1.16f, tintG = 0.90f, tintB = 1.06f))
        add(LensFilter("club_lights", "Club Lights", "Neon", Color(0xFFD500F9), 1.28f, 1.44f, -0.03f, tintR = 1.08f, tintB = 1.14f))
        add(LensFilter("miami_vice", "Miami Vice", "Neon", Color(0xFF18FFFF), 1.18f, 1.36f, 0.02f, tintR = 1.05f, tintB = 1.12f))
        add(LensFilter("vaporwave", "Vaporwave", "Neon", Color(0xFFEA80FC), 1.12f, 1.28f, 0.04f, tintR = 1.08f, tintB = 1.12f))
        add(LensFilter("cyber_gold", "Cyber Gold", "Neon", Color(0xFFFFD740), 1.26f, 1.34f, warmth = 0.45f, tintR = 1.10f))
        add(LensFilter("arcade_84", "Arcade 84", "Neon", Color(0xFF651FFF), 1.24f, 1.38f, tintR = 1.04f, tintB = 1.15f))
        add(LensFilter("holo_prism", "Holo Prism", "Neon", Color(0xFF69F0AE), 1.16f, 1.30f, 0.03f, tintG = 1.08f, tintB = 1.08f))
        add(LensFilter("hyper_blue", "Hyper Blue", "Neon", Color(0xFF2979FF), 1.22f, 1.28f, -0.01f, tintB = 1.18f))
        add(LensFilter("magma_red", "Magma Red", "Neon", Color(0xFFFF3D00), 1.28f, 1.34f, -0.02f, tintR = 1.18f, tintG = 0.94f))
        add(LensFilter("night_owl", "Night Boost", "Neon", Color(0xFF536DFE), 1.12f, 1.16f, 0.10f, warmth = -0.15f))
    }

    fun applyToBitmap(
        source: Bitmap,
        filter: LensFilter,
        intensity: Float = 1f,
        extraBrightness: Float = 0f,
        extraContrast: Float = 1f,
        extraSaturation: Float = 1f,
        extraWarmth: Float = 0f
    ): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(
                filter.toAndroidColorMatrix(
                    intensity = intensity,
                    extraBrightness = extraBrightness,
                    extraContrast = extraContrast,
                    extraSaturation = extraSaturation,
                    extraWarmth = extraWarmth
                )
            )
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }
}
