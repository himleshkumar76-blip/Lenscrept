package com.lenscraft.studio.media

/** Structured command produced from user voice or text in Hindi, Hinglish, or English. */
sealed class AssistantAction(val reply: String) {
    // Global App Navigation
    class NavigateTab(val tabKey: String, reply: String) : AssistantAction(reply)
    class OpenAiClean(reply: String) : AssistantAction(reply)
    class OpenTemplates(reply: String) : AssistantAction(reply)
    class OpenAssets(reply: String) : AssistantAction(reply)
    class OpenProfile(reply: String) : AssistantAction(reply)
    class OpenSettings(reply: String) : AssistantAction(reply)
    class PickVideo(reply: String) : AssistantAction(reply)
    class PickPhoto(reply: String) : AssistantAction(reply)

    // Video Editor Controls
    class AdjustParam(val param: String, val delta: Float, reply: String) : AssistantAction(reply)
    class ResetAdjustments(reply: String) : AssistantAction(reply)
    class ApplyFilter(val query: String, reply: String) : AssistantAction(reply)
    class SetSpeed(val speed: Float, reply: String) : AssistantAction(reply)
    class SetAspect(val label: String, reply: String) : AssistantAction(reply)
    class SetOverlayText(val text: String, reply: String) : AssistantAction(reply)
    class ClearOverlayText(reply: String) : AssistantAction(reply)
    class ToggleMute(val muted: Boolean, reply: String) : AssistantAction(reply)
    class TogglePlay(val play: Boolean, reply: String) : AssistantAction(reply)
    class ToggleBeforeAfter(reply: String) : AssistantAction(reply)
    class SetExportResolution(val height: Int, reply: String) : AssistantAction(reply)
    class TriggerExport(reply: String) : AssistantAction(reply)
    class SavePreset(val name: String, reply: String) : AssistantAction(reply)
    class RestoreDraft(reply: String) : AssistantAction(reply)
    class AnalyzeCurrentFrame(reply: String) : AssistantAction(reply)
    class Undo(reply: String) : AssistantAction(reply)
    class Redo(reply: String) : AssistantAction(reply)
    class OpenAiDirector(reply: String) : AssistantAction(reply)
    class GoBack(reply: String) : AssistantAction(reply)
    class Unknown(reply: String) : AssistantAction(reply)
}

/**
 * Rule-based natural-language Hindi/Hinglish/English command engine.
 * Runs 100% on-device with zero latency and zero paid API calls.
 */
object LensCraftAssistantEngine {

    private val numberRegex = Regex("""([+-]?\d+(?:\.\d+)?)""")

    fun parse(rawInput: String, inEditor: Boolean): AssistantAction {
        val text = rawInput.trim()
        val low = text.lowercase()
        if (low.isBlank()) {
            return AssistantAction.Unknown("Ji sir, boliye ya likhiye — main kya karoon?")
        }

        // 1. Frame check / advice
        if (containsAny(low, "check", "advise", "advice", "salah", "kaisa lag", "kya kami", "analyze", "analyse", "batao kaisa", "lighting check", "frame")) {
            return if (inEditor) {
                AssistantAction.AnalyzeCurrentFrame("Ji sir, abhi is frame ki lighting aur colors check kar raha hoon...")
            } else {
                AssistantAction.Unknown("Sir, pehle koi video ya photo editor mein khol lein — phir main frame dekh kar sahi advice doonga!")
            }
        }

        // 2. Navigation / App-wide commands (always checked)
        if (containsAny(low, "camera kholo", "open camera", "camera chalu", "camera start", "camera on", "cam kholo") || low == "camera") {
            return AssistantAction.NavigateTab("CAMERA", "Ji sir, Pro Camera khol raha hoon.")
        }
        if (containsAny(low, "home jao", "open home", "home kholo", "home screen") || low == "home") {
            return AssistantAction.NavigateTab("HOME", "Ji sir, Home screen par ja raha hoon.")
        }
        if (containsAny(low, "effects kholo", "open effects", "effects tab", "effect studio") || low == "effects") {
            return AssistantAction.NavigateTab("EFFECTS", "Ji sir, Effects Studio khol raha hoon.")
        }
        if (containsAny(low, "templates kholo", "open templates", "template kholo", "template dikhao") || low == "templates") {
            return AssistantAction.OpenTemplates("Ji sir, Templates library khol raha hoon.")
        }
        if (containsAny(low, "assets kholo", "open assets", "fonts kholo", "music library")) {
            return AssistantAction.OpenAssets("Ji sir, Assets Library khol raha hoon.")
        }
        if (containsAny(low, "profile kholo", "open profile", "gallery kholo", "open gallery", "crash log", "projects dekho")) {
            return AssistantAction.OpenProfile("Ji sir, Projects, Gallery aur Crash Log khol raha hoon.")
        }
        if (containsAny(low, "settings kholo", "open settings", "setting kholo", "server url")) {
            return AssistantAction.OpenSettings("Ji sir, Studio Settings khol raha hoon.")
        }
        if (containsAny(low, "ai clean", "bokeh", "portrait blur", "background blur", "upscale")) {
            return AssistantAction.OpenAiClean("Ji sir, 1-Tap AI Portrait Studio khol raha hoon.")
        }
        if (containsAny(low, "video edit", "new video", "video kholo", "video chuno", "video pick")) {
            return AssistantAction.PickVideo("Ji sir, video select karne ke liye gallery khol raha hoon.")
        }
        if (containsAny(low, "photo edit", "new photo", "photo kholo", "photo chuno", "photo pick")) {
            return AssistantAction.PickPhoto("Ji sir, photo select karne ke liye gallery khol raha hoon.")
        }

        // If outside editor and user asks for editing actions, guide them politely
        if (!inEditor) {
            return if (containsAny(low, "edit", "studio")) {
                AssistantAction.NavigateTab("EDIT", "Ji sir, Edit Studio khol raha hoon.")
            } else {
                AssistantAction.Unknown(
                    "Ji sir, main pura app control kar sakta hoon — jaise 'Camera kholo', 'Video edit karo', 'Photo edit karo', 'Templates kholo', 'Gallery kholo' ya 'Settings kholo'."
                )
            }
        }

        // 3. Editor actions
        if (containsAny(low, "back jao", "go back", "piche jao", "editor band", "close editor", "exit editor")) {
            return AssistantAction.GoBack("Ji sir, editor se bahar aa raha hoon.")
        }
        if (containsAny(low, "undo", "wapas lo", "pichla step")) {
            return AssistantAction.Undo("Ji sir, last change undo kar diya.")
        }
        if (containsAny(low, "redo", "dobara karo")) {
            return AssistantAction.Redo("Ji sir, change redo kar diya.")
        }
        if (containsAny(low, "before after", "before/after", "compare", "original dikhao", "pehle wala dikhao")) {
            return AssistantAction.ToggleBeforeAfter("Ji sir, Before/After compare toggle kar diya.")
        }
        if (containsAny(low, "restore draft", "draft wapas", "purana draft")) {
            return AssistantAction.RestoreDraft("Ji sir, auto-saved draft restore kar diya.")
        }
        if (containsAny(low, "save preset", "preset save", "preset banao")) {
            val cleanName = text.replace(Regex("(?i)(save preset|preset save|preset banao|my preset)"), "").trim()
                .ifBlank { "AI Preset" }
            return AssistantAction.SavePreset(cleanName, "Ji sir, '$cleanName' preset save kar diya!")
        }
        if (containsAny(low, "ai director", "caption", "auto caption", "subtitle", "srt")) {
            return AssistantAction.OpenAiDirector("Ji sir, AI Director & Auto-Caption dialog khol raha hoon.")
        }

        // Play / Pause / Mute
        if (containsAny(low, "unmute", "awaaz chalu", "sound on", "audio on")) {
            return AssistantAction.ToggleMute(false, "Ji sir, audio unmute kar diya.")
        }
        if (containsAny(low, "mute", "awaaz band", "sound off", "silent")) {
            return AssistantAction.ToggleMute(true, "Ji sir, audio mute kar diya.")
        }
        if (containsAny(low, "pause", "roko", "video rook", "stop video")) {
            return AssistantAction.TogglePlay(false, "Ji sir, video pause kar diya.")
        }
        if (containsAny(low, "play", "chalao", "video chala", "start video")) {
            return AssistantAction.TogglePlay(true, "Ji sir, video play kar diya.")
        }

        // Export resolution & trigger
        if (containsAny(low, "4k", "2160")) {
            return if (containsAny(low, "export", "save", "download", "render")) {
                AssistantAction.SetExportResolution(2160, "Ji sir, 4K (2160p) resolution set kar diya. Ab export button dabayein ya 'Export start karo' bolein.")
            } else {
                AssistantAction.SetExportResolution(2160, "Ji sir, export quality 4K set kar di.")
            }
        }
        if (containsAny(low, "2k", "1440")) {
            return AssistantAction.SetExportResolution(1440, "Ji sir, export quality 2K (1440p) set kar di.")
        }
        if (containsAny(low, "1080")) {
            return AssistantAction.SetExportResolution(1080, "Ji sir, export quality 1080p Full HD set kar di.")
        }
        if (containsAny(low, "720")) {
            return AssistantAction.SetExportResolution(720, "Ji sir, export quality 720p HD set kar di.")
        }
        if (containsAny(low, "export", "render", "save video", "video save")) {
            return AssistantAction.TriggerExport("Ji sir, MP4 export shuru kar raha hoon!")
        }

        // Reset adjustments
        if (containsAny(low, "reset", "normal karo", "default karo", "sab hatao")) {
            return AssistantAction.ResetAdjustments("Ji sir, saare color adjustments reset kar diye.")
        }

        // Aspect ratio
        when {
            containsAny(low, "9:16", "9 16", "reel", "shorts", "vertical", "tiktok") ->
                return AssistantAction.SetAspect("9:16", "Ji sir, 9:16 Reels/Shorts ratio laga diya.")
            containsAny(low, "16:9", "16 9", "youtube", "landscape", "horizontal") ->
                return AssistantAction.SetAspect("16:9", "Ji sir, 16:9 YouTube ratio laga diya.")
            containsAny(low, "1:1", "1 1", "square") ->
                return AssistantAction.SetAspect("1:1", "Ji sir, 1:1 Square ratio laga diya.")
            containsAny(low, "4:5", "4 5", "instagram post", "portrait post") ->
                return AssistantAction.SetAspect("4:5", "Ji sir, 4:5 Instagram ratio laga diya.")
            containsAny(low, "original ratio") ->
                return AssistantAction.SetAspect("Original", "Ji sir, Original ratio set kar diya.")
        }

        // Overlay text
        if (containsAny(low, "text hatao", "clear text", "remove text", "text delete")) {
            return AssistantAction.ClearOverlayText("Ji sir, overlay text hata diya.")
        }
        if (containsAny(low, "text lagao", "text add", "likho", "write text", "add text")) {
            val extracted = text
                .replace(Regex("(?i)(text lagao|text add karo|text add|likho|write text|add text|video pe|screen pe)"), "")
                .trim(' ', ':', '"', '\'')
            return if (extracted.isNotBlank()) {
                AssistantAction.SetOverlayText(extracted, "Ji sir, screen par '$extracted' text laga diya.")
            } else {
                AssistantAction.Unknown("Sir, kya text lagana hai? Jaise bolein: 'Text lagao Subscribe Now'")
            }
        }

        // Speed
        if (containsAny(low, "speed", "slow mo", "slowmo", "slow", "fast", "tez", "dheeme")) {
            val num = numberRegex.find(low)?.groupValues?.getOrNull(1)?.toFloatOrNull()
            val targetSpeed = when {
                num != null && num in 0.2f..4.0f -> num
                containsAny(low, "slow", "dheeme") -> 0.5f
                containsAny(low, "fast", "tez") -> 1.5f
                else -> 1.0f
            }
            return AssistantAction.SetSpeed(targetSpeed, "Ji sir, playback speed ${targetSpeed}x set kar di.")
        }

        // Color & light adjustments (delta detection)
        val isDecrease = containsAny(low, "kam", "ghata", "low", "decrease", "down", "minus", "gira", "thanda", "cool")
        val parsedVal = numberRegex.find(low)?.groupValues?.getOrNull(1)?.toFloatOrNull()
        val mag = when {
            parsedVal == null -> 0.15f
            parsedVal > 1f -> (parsedVal / 100f).coerceIn(0.05f, 0.50f)
            else -> parsedVal.coerceIn(0.05f, 0.50f)
        }
        val delta = if (isDecrease) -mag else mag

        when {
            containsAny(low, "brightness", "roshni", "light", "bright") ->
                return AssistantAction.AdjustParam("brightness", delta, "Ji sir, brightness ${signedPct(delta)} adjust kar di.")
            containsAny(low, "exposure", "expo") ->
                return AssistantAction.AdjustParam("exposure", delta, "Ji sir, exposure ${signedPct(delta)} adjust kar diya.")
            containsAny(low, "contrast") ->
                return AssistantAction.AdjustParam("contrast", delta, "Ji sir, contrast ${signedPct(delta)} adjust kar diya.")
            containsAny(low, "saturation", "color", "colour", "rang") ->
                return AssistantAction.AdjustParam("saturation", delta, "Ji sir, saturation ${signedPct(delta)} adjust kar diya.")
            containsAny(low, "warmth", "warm", "peela", "golden") ->
                return AssistantAction.AdjustParam("warmth", delta, "Ji sir, warmth ${signedPct(delta)} adjust kar di.")
            containsAny(low, "cool", "blue tone", "neela") ->
                return AssistantAction.AdjustParam("warmth", -mag, "Ji sir, tone thoda cool (${signedPct(-mag)}) kar diya.")
            containsAny(low, "sharpen", "sharp", "clear", "clarity", "hd look") ->
                return AssistantAction.AdjustParam("sharpen", mag, "Ji sir, sharpness +${(mag * 100).toInt()} badha di.")
            containsAny(low, "vignette") ->
                return AssistantAction.AdjustParam("vignette", delta, "Ji sir, vignette ${signedPct(delta)} adjust kar diya.")
        }

        // Filter matching
        if (containsAny(low, "filter", "cinematic", "black and white", "b&w", "bw", "vintage", "moody", "teal", "golden", "vibrant", "neon", "original filter", "filter hatao")) {
            val query = when {
                containsAny(low, "original", "hatao", "remove", "none") -> "original"
                containsAny(low, "cinematic") -> "cinematic"
                containsAny(low, "black and white", "b&w", "bw", "mono") -> "mono"
                containsAny(low, "vintage", "retro") -> "vintage"
                containsAny(low, "moody", "dark") -> "moody"
                containsAny(low, "teal") -> "teal"
                containsAny(low, "golden", "warm") -> "warm"
                containsAny(low, "vibrant", "pop") -> "vibrant"
                containsAny(low, "neon") -> "neon"
                else -> text.replace(Regex("(?i)(filter|lagao|apply)"), "").trim().ifBlank { "cinematic" }
            }
            return AssistantAction.ApplyFilter(query, "Ji sir, '$query' filter apply kar raha hoon.")
        }

        return AssistantAction.Unknown(
            "Sir, mujhe yeh command samajh nahi aayi. Try karein: 'Frame check karo', 'Brightness badhao', 'Cinematic filter lagao', '9:16 karo', 'Speed 1.5', 'Text lagao Hello', ya 'Export 1080p'."
        )
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }

    private fun signedPct(v: Float): String {
        val p = (v * 100).toInt()
        return if (p >= 0) "+$p" else "$p"
    }
}
