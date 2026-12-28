package com.lenscraft.studio.media

import androidx.compose.ui.graphics.Color

enum class AnimationCategory(val label: String) {
    IN("In"),
    OUT("Out"),
    COMBO("Combo")
}

enum class ClipAnimationType(val label: String, val category: AnimationCategory) {
    NONE("None", AnimationCategory.IN),
    FADE_IN("Fade In", AnimationCategory.IN),
    ZOOM_IN("Zoom In", AnimationCategory.IN),
    FLASH_SHAKE("Flash Shake", AnimationCategory.IN),
    SLIDE_LEFT("Slide Left", AnimationCategory.IN),
    SLIDE_RIGHT("Slide Right", AnimationCategory.IN),
    SWING_BOTTOM("Swing Bottom", AnimationCategory.IN),
    BLUR_IN("Blur In", AnimationCategory.IN),
    ZOOM_OUT("Zoom Out", AnimationCategory.OUT),
    FADE_OUT("Fade Out", AnimationCategory.OUT),
    SHRINK_OUT("Shrink Out", AnimationCategory.OUT),
    SLIDE_DOWN_OUT("Slide Down", AnimationCategory.OUT),
    PULSE("Pulse", AnimationCategory.COMBO),
    SPIN_ZOOM("Spin Zoom", AnimationCategory.COMBO),
    BOUNCE("Bounce", AnimationCategory.COMBO),
    PAN_LR("Pan L→R", AnimationCategory.COMBO)
}

enum class AudioEffectPreset(val label: String) {
    NONE("Original"),
    ENHANCE("Enhance"),
    REDUCE_NOISE("Denoise"),
    ISOLATE_VOICE("Isolate"),
    DEEP("Deep"),
    CHIPMUNK("Chipmunk"),
    ROBOT("Robot"),
    ECHO("Echo")
}

enum class MaskShape(val label: String) {
    NONE("None"),
    SPLIT("Split"),
    CIRCLE("Circle"),
    RECTANGLE("Rectangle"),
    FILMSTRIP("Filmstrip"),
    HEART("Heart")
}

enum class CanvasBackground(val label: String, val color: Color) {
    BLACK("Black", Color(0xFF000000)),
    WHITE("White", Color(0xFFFFFFFF)),
    BLUR("Blur", Color(0xFF1E293B)),
    CYAN_GLOW("Cyan", Color(0xFF083344)),
    PURPLE_GLOW("Purple", Color(0xFF2E1065))
}

data class TextStyleConfig(
    val fontStyle: String = "bold",    // bold, serif, mono, italic
    val colorHex: String = "#FFFFFF",
    val sizeScale: Float = 1.15f,
    val hasBackgroundPill: Boolean = false
)

object CapCutStickers {
    val all = listOf(
        "", "🔥", "😂", "❤️", "✨", "⚡", "🎬", "💯",
        "🎵", "😱", "👑", "🚀", "🎯", "💥", "🌟", "😎"
    )
}
