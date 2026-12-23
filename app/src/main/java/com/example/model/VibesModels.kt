package com.example.model

import androidx.compose.runtime.Immutable

enum class VibesDestination(val route: String) {
    EXPLORE("explore"),
    BUILDER("builder"),
    PRESETS("presets"),
    SAVED("saved"),
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light"),
}

enum class PresetCategory(val label: String) {
    ALL("All"),
    CINEMATIC("Cinematic"),
    SURREAL("Surreal"),
    CHARACTER("Character"),
    MUSIC_SYNC("Music & Lip Sync"),
    LOOP("Visual Loops"),
}

enum class VibeStyle(val label: String, val descriptor: String) {
    CINEMATIC("Cinematic", "35mm anamorphic film look, dramatic rim lighting, shallow depth of field"),
    ANIME("Anime", "vibrant cel-shaded studio anime aesthetic, expressive motion lines"),
    CLAYMATION("Claymation", "handcrafted stop-motion clay texture, miniature studio lighting"),
    NEON_CYBER("Neon Cyber", "electric violet and cyan reflections, rainy cyberpunk atmosphere"),
    VHS_RETRO("VHS Retro", "90s analog camcorder grain, warm halation, nostalgic color cast"),
    DREAMCORE("Dreamcore", "ethereal soft-focus glow, pastel haze, surreal floating light"),
}

enum class CameraMotion(val label: String, val descriptor: String) {
    SLOW_DOLLY("Slow Dolly In", "smooth slow forward dolly tracking shot"),
    ORBIT("360° Orbit", "cinematic orbital camera rotation around the subject"),
    HANDHELD("Handheld", "natural energetic handheld camera micro-movement"),
    FPV_DRONE("FPV Swoop", "dynamic sweeping FPV aerial dive"),
    LOCKED_TRIPOD("Locked Frame", "steady tripod shot letting scene motion shine"),
}

enum class VibeAspectRatio(val label: String, val descriptor: String) {
    VERTICAL("9:16 Vertical", "vertical 9:16 framing for Reels & Shorts"),
    SQUARE("1:1 Square", "balanced 1:1 square composition"),
    WIDE("16:9 Widescreen", "cinematic 16:9 widescreen framing"),
}

@Immutable
data class VibePreset(
    val id: String,
    val title: String,
    val summary: String,
    val subject: String,
    val style: VibeStyle,
    val camera: CameraMotion,
    val aspectRatio: VibeAspectRatio,
    val ingredientsHint: String,
    val category: PresetCategory,
)

@Immutable
data class SavedBookmark(
    val url: String,
    val title: String,
    val savedAtMillis: Long,
)

@Immutable
data class SavedPrompt(
    val id: String,
    val title: String,
    val promptText: String,
    val styleLabel: String,
    val savedAtMillis: Long,
)

object VibesCatalog {
    const val HOME_URL = "https://www.vibes.ai/"

    val presets = listOf(
        VibePreset(
            id = "neon_rain_runner",
            title = "Midnight Neon Drift",
            summary = "Rain-slick Tokyo alley with luminous cyan reflections and crisp slow-motion droplets.",
            subject = "A futuristic skater gliding through a neon-lit rain alley with glowing puddles",
            style = VibeStyle.NEON_CYBER,
            camera = CameraMotion.SLOW_DOLLY,
            aspectRatio = VibeAspectRatio.VERTICAL,
            ingredientsHint = "Neon jacket + glossy wet asphalt",
            category = PresetCategory.CINEMATIC,
        ),
        VibePreset(
            id = "clay_cafe_pet",
            title = "Stop-Motion Espresso Pet",
            summary = "Cozy miniature cafe where a tiny clay shiba pours latte art.",
            subject = "A tiny handcrafted shiba inu barista steaming milk in a sunlit miniature espresso bar",
            style = VibeStyle.CLAYMATION,
            camera = CameraMotion.ORBIT,
            aspectRatio = VibeAspectRatio.SQUARE,
            ingredientsHint = "Pet likeness + warm ceramic mug",
            category = PresetCategory.CHARACTER,
        ),
        VibePreset(
            id = "cloud_cathedral",
            title = "Floating Glass Waves",
            summary = "Iridescent liquid glass ribbons morphing seamlessly in mid-air.",
            subject = "Translucent iridescent glass ribbons undulating gently through sunlit alpine clouds",
            style = VibeStyle.DREAMCORE,
            camera = CameraMotion.FPV_DRONE,
            aspectRatio = VibeAspectRatio.WIDE,
            ingredientsHint = "Prism refraction + soft sky gradient",
            category = PresetCategory.SURREAL,
        ),
        VibePreset(
            id = "synth_lip_sync",
            title = "Retro Vinyl Lip Sync",
            summary = "90s camcorder portrait delivering an upbeat chorus under warm tungsten light.",
            subject = "A charismatic singer in retro headphones singing passionately into a vintage chrome mic",
            style = VibeStyle.VHS_RETRO,
            camera = CameraMotion.HANDHELD,
            aspectRatio = VibeAspectRatio.VERTICAL,
            ingredientsHint = "Selfie likeness + custom audio track",
            category = PresetCategory.MUSIC_SYNC,
        ),
        VibePreset(
            id = "anime_rooftop",
            title = "Golden Hour Rooftop",
            summary = "Wind-swept anime rooftop scene with drifting petals and warm sunset glare.",
            subject = "Two friends standing on a breezy school rooftop watching a glowing twilight skyline",
            style = VibeStyle.ANIME,
            camera = CameraMotion.SLOW_DOLLY,
            aspectRatio = VibeAspectRatio.WIDE,
            ingredientsHint = "Character cast + cherry blossom breeze",
            category = PresetCategory.CINEMATIC,
        ),
        VibePreset(
            id = "botanical_loop",
            title = "Infinite Crystal Bloom",
            summary = "Hypnotic macro bloom loop of bioluminescent petals unfolding continuously.",
            subject = "A luminous crystal lotus blooming continuously in zero gravity against deep indigo velvet",
            style = VibeStyle.CINEMATIC,
            camera = CameraMotion.LOCKED_TRIPOD,
            aspectRatio = VibeAspectRatio.SQUARE,
            ingredientsHint = "Bioluminescent petals + seamless loop",
            category = PresetCategory.LOOP,
        ),
    )
}
