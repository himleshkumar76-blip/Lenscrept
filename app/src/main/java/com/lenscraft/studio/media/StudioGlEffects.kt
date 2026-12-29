package com.lenscraft.studio.media

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram

/**
 * 100% Free On-Device OpenGL ES 2.0 Shader Pipeline for Media3:
 * - Real-time & Export Pro Color Grading: Shadows, Highlights, Sharpen/Clarity, Vignette
 * - Real-time & Export CapCut-style FX: RGB Glitch, Camera Shake, Motion Blur, VHS/Film Grain,
 *   Light Leak, Neon Edge Glow, 3D Beat Zoom, Sparkle Particles
 * - Real-time & Export Clip Transitions: Fade, Flash, Zoom, Blur, Glitch
 */
@OptIn(UnstableApi::class)
class StudioGlEffect(
    private val vignette: Float = 0f,
    private val shadows: Float = 0f,
    private val highlights: Float = 0f,
    private val sharpen: Float = 0f,
    private val effectType: VideoEffectType = VideoEffectType.NONE,
    private val effectIntensity: Float = 0.7f,
    private val transitionIn: ClipTransition = ClipTransition.NONE
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return StudioGlShaderProgram(
            useHdr = useHdr,
            vignette = vignette,
            shadows = shadows,
            highlights = highlights,
            sharpen = sharpen,
            effectType = effectType,
            effectIntensity = effectIntensity,
            transitionIn = transitionIn
        )
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return vignette <= 0.01f &&
            kotlin.math.abs(shadows) <= 0.01f &&
            kotlin.math.abs(highlights) <= 0.01f &&
            sharpen <= 0.01f &&
            effectType == VideoEffectType.NONE &&
            transitionIn == ClipTransition.NONE
    }
}

@OptIn(UnstableApi::class)
private class StudioGlShaderProgram(
    useHdr: Boolean,
    private val vignette: Float,
    private val shadows: Float,
    private val highlights: Float,
    private val sharpen: Float,
    private val effectType: VideoEffectType,
    private val effectIntensity: Float,
    private val transitionIn: ClipTransition
) : BaseGlShaderProgram(useHdr, 1) {

    private var glProgram: GlProgram? = null
    private var texWidth = 1080
    private var texHeight = 1920

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        texWidth = inputWidth.coerceAtLeast(1)
        texHeight = inputHeight.coerceAtLeast(1)
        if (glProgram == null) {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER).apply {
                setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
                )
            }
        }
        return Size(texWidth, texHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        val program = glProgram ?: return
        val timeSec = (presentationTimeUs / 1_000_000f).coerceAtLeast(0f)

        program.use()
        program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
        program.setFloatUniform("uTime", timeSec)
        program.setFloatsUniform("uTexelSize", floatArrayOf(1f / texWidth.toFloat(), 1f / texHeight.toFloat()))
        program.setFloatUniform("uVignette", vignette.coerceIn(0f, 1f))
        program.setFloatUniform("uShadows", shadows.coerceIn(-0.5f, 0.5f))
        program.setFloatUniform("uHighlights", highlights.coerceIn(-0.5f, 0.5f))
        program.setFloatUniform("uSharpen", sharpen.coerceIn(0f, 1f))
        program.setFloatUniform("uEffectMode", effectModeId(effectType).toFloat())
        program.setFloatUniform("uEffectPower", effectIntensity.coerceIn(0f, 1f))
        program.setFloatUniform("uTransMode", transitionModeId(transitionIn).toFloat())
        program.bindAttributesAndUniforms()

        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GlUtil.checkGlError()
    }

    override fun release() {
        super.release()
        runCatching { glProgram?.delete() }
        glProgram = null
    }

    private fun effectModeId(type: VideoEffectType): Int = when (type) {
        VideoEffectType.NONE -> 0
        VideoEffectType.GLITCH -> 1
        VideoEffectType.SHAKE -> 2
        VideoEffectType.FLASH -> 3
        VideoEffectType.MOTION_BLUR -> 4
        VideoEffectType.NEON -> 5
        VideoEffectType.LIGHT_LEAK -> 6
        VideoEffectType.FILM -> 7
        VideoEffectType.RETRO -> 8
        VideoEffectType.ZOOM_3D -> 9
        VideoEffectType.PARTICLE -> 10
    }

    private fun transitionModeId(trans: ClipTransition): Int = when (trans) {
        ClipTransition.NONE -> 0
        ClipTransition.FADE -> 1
        ClipTransition.FLASH -> 2
        ClipTransition.ZOOM -> 3
        ClipTransition.BLUR -> 4
        ClipTransition.GLITCH -> 5
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = aFramePosition.xy * 0.5 + 0.5;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            varying vec2 vTexSamplingCoord;

            uniform float uTime;
            uniform vec2 uTexelSize;
            uniform float uVignette;
            uniform float uShadows;
            uniform float uHighlights;
            uniform float uSharpen;
            uniform float uEffectMode;
            uniform float uEffectPower;
            uniform float uTransMode;

            float rand(vec2 co) {
                return fract(sin(dot(co.xy, vec2(12.9898, 78.233))) * 43758.5453);
            }

            void main() {
                vec2 uv = vTexSamplingCoord;
                int mode = int(uEffectMode + 0.5);
                int tMode = int(uTransMode + 0.5);
                float p = uEffectPower;

                // --- Clip-in Transitions (first 0.45s of clip) ---
                float tProg = clamp(uTime / 0.45, 0.0, 1.0);
                if (tMode == 3 && tProg < 1.0) {
                    // Zoom-in settle
                    float z = mix(1.32, 1.0, tProg);
                    uv = (uv - 0.5) / z + 0.5;
                } else if (tMode == 5 && tProg < 1.0) {
                    // Glitch-in settle
                    float gOff = (1.0 - tProg) * 0.035 * sin(uv.y * 55.0 + uTime * 40.0);
                    uv.x = clamp(uv.x + gOff, 0.0, 1.0);
                }

                // --- Animated UV Effects ---
                if (mode == 2) {
                    // Handheld Camera Shake
                    float sx = sin(uTime * 28.0) * 0.015 * p;
                    float sy = cos(uTime * 34.0) * 0.012 * p;
                    uv = clamp((uv - 0.5) * (1.0 - 0.04 * p) + 0.5 + vec2(sx, sy), 0.0, 1.0);
                } else if (mode == 9) {
                    // 3D Beat Zoom Pulse
                    float pulse = 1.0 + (0.08 + 0.06 * sin(uTime * 6.2831)) * p;
                    uv = (uv - 0.5) / pulse + 0.5;
                } else if (mode == 1) {
                    // Glitch scanline jitter
                    float band = step(0.86, sin(uv.y * 30.0 + uTime * 22.0));
                    uv.x = clamp(uv.x + band * 0.028 * p * sin(uTime * 50.0), 0.0, 1.0);
                }

                vec4 baseCol = texture2D(uTexSampler, uv);
                vec3 col = baseCol.rgb;

                // --- RGB Split for Glitch (1) or VHS (8) ---
                if (mode == 1 || mode == 8) {
                    float split = 0.005 * p;
                    if (mode == 1) { split = 0.014 * p; }
                    float r = texture2D(uTexSampler, clamp(uv + vec2(split, 0.0), 0.0, 1.0)).r;
                    float b = texture2D(uTexSampler, clamp(uv - vec2(split, 0.0), 0.0, 1.0)).b;
                    col = vec3(r, col.g, b);
                    if (mode == 8) {
                        float scan = 0.92 + 0.08 * sin(uv.y * 420.0 + uTime * 15.0);
                        col *= scan;
                    }
                }

                // --- Radial Motion Blur (4) or Blur Transition (4) ---
                if (mode == 4 || (tMode == 4 && tProg < 1.0)) {
                    float blurAmt = 0.025 * (1.0 - tProg);
                    if (mode == 4) { blurAmt = 0.018 * p; }
                    vec2 dir = uv - 0.5;
                    vec3 acc = col;
                    acc += texture2D(uTexSampler, clamp(uv - dir * blurAmt, 0.0, 1.0)).rgb;
                    acc += texture2D(uTexSampler, clamp(uv - dir * blurAmt * 2.0, 0.0, 1.0)).rgb;
                    acc += texture2D(uTexSampler, clamp(uv + dir * blurAmt, 0.0, 1.0)).rgb;
                    acc += texture2D(uTexSampler, clamp(uv + dir * blurAmt * 2.0, 0.0, 1.0)).rgb;
                    col = acc / 5.0;
                }

                // --- Unsharp-Mask Sharpen / Clarity ---
                if (uSharpen > 0.01) {
                    vec3 n = texture2D(uTexSampler, clamp(uv + vec2(0.0, uTexelSize.y), 0.0, 1.0)).rgb;
                    vec3 s = texture2D(uTexSampler, clamp(uv - vec2(0.0, uTexelSize.y), 0.0, 1.0)).rgb;
                    vec3 e = texture2D(uTexSampler, clamp(uv + vec2(uTexelSize.x, 0.0), 0.0, 1.0)).rgb;
                    vec3 w = texture2D(uTexSampler, clamp(uv - vec2(uTexelSize.x, 0.0), 0.0, 1.0)).rgb;
                    vec3 blur = (n + s + e + w) * 0.25;
                    col = clamp(col + (col - blur) * (uSharpen * 1.4), 0.0, 1.0);
                }

                // --- Neon Edge Glow (5) ---
                if (mode == 5) {
                    vec3 dx = texture2D(uTexSampler, clamp(uv + vec2(uTexelSize.x * 2.0, 0.0), 0.0, 1.0)).rgb - col;
                    vec3 dy = texture2D(uTexSampler, clamp(uv + vec2(0.0, uTexelSize.y * 2.0), 0.0, 1.0)).rgb - col;
                    float edge = length(dx) + length(dy);
                    col = clamp(col + vec3(0.0, 0.85, 1.0) * edge * 1.3 * p, 0.0, 1.0);
                }

                // --- Light Leak (6) ---
                if (mode == 6) {
                    float sweep = 0.5 + 0.5 * sin(uTime * 1.8);
                    float d = distance(uv, vec2(0.15 + 0.7 * sweep, 0.2));
                    float glow = smoothstep(0.75, 0.0, d) * 0.55 * p;
                    col = clamp(col + vec3(1.0, 0.45, 0.15) * glow, 0.0, 1.0);
                }

                // --- Film Grain (7) ---
                if (mode == 7) {
                    float g = (rand(uv * 100.0 + uTime) - 0.5) * 0.14 * p;
                    col = clamp(col + g, 0.0, 1.0);
                }

                // --- Beat Flash (3) ---
                if (mode == 3) {
                    float fl = pow(max(0.0, sin(uTime * 6.2831)), 6.0) * 0.45 * p;
                    col = clamp(col + fl, 0.0, 1.0);
                }

                // --- Sparkle Particles (10) ---
                if (mode == 10) {
                    vec2 grid = floor(uv * 18.0);
                    vec2 cell = fract(uv * 18.0) - 0.5;
                    float h = rand(grid);
                    if (h > 0.86) {
                        float tw = 0.5 + 0.5 * sin(uTime * 5.0 + h * 40.0);
                        float sp = smoothstep(0.28, 0.0, length(cell)) * tw * p;
                        col = clamp(col + vec3(1.0, 0.92, 0.7) * sp, 0.0, 1.0);
                    }
                }

                // --- Pro Color Grading: Shadows & Highlights ---
                float luma = dot(col, vec3(0.299, 0.587, 0.114));
                float shadowMask = 1.0 - smoothstep(0.0, 0.55, luma);
                float highMask = smoothstep(0.45, 1.0, luma);
                col = clamp(col + shadowMask * uShadows * 0.45 + highMask * uHighlights * 0.45, 0.0, 1.0);

                // --- Cinematic Vignette ---
                if (uVignette > 0.01) {
                    float dist = distance(uv, vec2(0.5, 0.5));
                    float vig = smoothstep(0.85, 0.25, dist * (0.8 + uVignette * 0.6));
                    col *= mix(1.0, vig, uVignette * 0.85);
                }

                // --- Fade / Flash Clip-in Transitions ---
                if (tMode == 1 && tProg < 1.0) {
                    col *= tProg;
                } else if (tMode == 2 && tProg < 1.0) {
                    col = mix(vec3(1.0), col, tProg);
                }

                gl_FragColor = vec4(col, baseCol.a);
            }
        """
    }
}
