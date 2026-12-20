package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Top-level categories for the Memoriesss v3.0 Aestheticplay Effects Engine.
 */
enum class EffectCategory(val id: String, val label: String, val shortLabel: String) {
    DREAMY("dreamy", "Dreamy Effects", "Dreamy"),
    OPTICAL("optical", "Optical Effects", "Optical"),
    MOTION_BLUR("motion_blur", "Motion & Blur", "Motion"),
    LIGHT("light", "Light Effects", "Light"),
    FILM_VINTAGE("film_vintage", "Film & Vintage", "Film"),
    CREATIVE_GLITCH("creative_glitch", "Creative & Glitch", "Glitch"),
    COLOR_MOOD("color_mood", "Color & Mood", "Mood")
}

/**
 * Compositing blend modes available across light, glow, overlay, and double-exposure effects.
 */
enum class EffectBlendMode(val id: String, val label: String) {
    NORMAL("normal", "Normal"),
    SCREEN("screen", "Screen"),
    MULTIPLY("multiply", "Multiply"),
    OVERLAY("overlay", "Overlay"),
    LIGHTEN("lighten", "Lighten"),
    SOFT_LIGHT("soft_light", "Soft Light"),
    ADD("add", "Add");

    companion object {
        fun fromId(id: String?): EffectBlendMode =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class EffectParamKind {
    SLIDER,
    CHOICE,
    TOGGLE,
    COLOR_PRIMARY,
    COLOR_SECONDARY
}

/**
 * Describes one dynamic control rendered inside the Studio Effect Control Panel
 * so every effect displays only the parameters that genuinely drive its renderer.
 */
data class EffectParamSpec(
    val key: String,
    val label: String,
    val kind: EffectParamKind = EffectParamKind.SLIDER,
    val defaultValue: Float = 0.5f,
    val min: Float = 0f,
    val max: Float = 1f,
    val choices: List<String> = emptyList(),
    val unit: String = "%"
)

/**
 * Normalized stroke path for selective masking (Background Blur subject/background isolation
 * and Double Exposure brush/erase masking). Coordinates are 0..1 relative to image dimensions.
 */
data class MaskStroke(
    val points: List<Pair<Float, Float>> = emptyList(),
    val radius: Float = 0.08f,
    val isErase: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("radius", radius.toDouble())
        put("isErase", isErase)
        val pts = JSONArray()
        points.forEach { (x, y) ->
            pts.put(JSONArray().apply {
                put(x.toDouble())
                put(y.toDouble())
            })
        }
        put("points", pts)
    }

    companion object {
        fun fromJson(obj: JSONObject): MaskStroke {
            val pts = mutableListOf<Pair<Float, Float>>()
            val arr = obj.optJSONArray("points")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONArray(i) ?: continue
                    if (p.length() >= 2) {
                        pts.add(
                            p.optDouble(0, 0.5).toFloat().coerceIn(0f, 1f) to
                                p.optDouble(1, 0.5).toFloat().coerceIn(0f, 1f)
                        )
                    }
                }
            }
            return MaskStroke(
                points = pts,
                radius = obj.optDouble("radius", 0.08).toFloat().coerceIn(0.015f, 0.25f),
                isErase = obj.optBoolean("isErase", false)
            )
        }
    }
}

private fun slider(
    key: String,
    label: String,
    default: Float,
    min: Float = 0f,
    max: Float = 1f,
    unit: String = "%"
) = EffectParamSpec(key, label, EffectParamKind.SLIDER, default, min, max, emptyList(), unit)

private fun choice(
    key: String,
    label: String,
    choices: List<String>,
    defaultIndex: Int = 0
) = EffectParamSpec(
    key = key,
    label = label,
    kind = EffectParamKind.CHOICE,
    defaultValue = defaultIndex.toFloat(),
    min = 0f,
    max = (choices.size - 1).coerceAtLeast(0).toFloat(),
    choices = choices,
    unit = ""
)

private fun toggle(key: String, label: String, default: Boolean = false) =
    EffectParamSpec(key, label, EffectParamKind.TOGGLE, if (default) 1f else 0f, 0f, 1f, emptyList(), "")

private fun colorPrimary(label: String = "Color") =
    EffectParamSpec("color", label, EffectParamKind.COLOR_PRIMARY, 0f, 0f, 1f)

private fun colorSecondary(label: String = "Shadow / Accent Color") =
    EffectParamSpec("color2", label, EffectParamKind.COLOR_SECONDARY, 0f, 0f, 1f)

/**
 * All 74 genuine image-processing effects across the 7 Memoriesss v3.0 Aestheticplay categories.
 */
enum class EffectType(
    val id: String,
    val label: String,
    val category: EffectCategory,
    val description: String,
    val defaultBlend: EffectBlendMode = EffectBlendMode.NORMAL,
    val defaultIntensity: Float = 0.72f,
    val defaultColorHex: Long = 0xFFFFD89BL,
    val defaultSecondaryColorHex: Long = 0xFF1F2D46L,
    val supportsBlendMode: Boolean = false,
    val needsSecondImage: Boolean = false,
    val supportsMask: Boolean = false,
    val paramSpecs: List<EffectParamSpec> = emptyList()
) {
    // ───────────────────────────────────────────────────────────────────────────
    // 1. DREAMY, GLOW & DIFFUSION EFFECTS (9)
    // ───────────────────────────────────────────────────────────────────────────
    SOFT_GLOW(
        id = "soft_glow",
        label = "Soft Glow",
        category = EffectCategory.DREAMY,
        description = "Extracts bright highlights, blurs softly, and blends back for luminous diffusion.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("radius", "Glow Radius", 0.45f),
            slider("threshold", "Highlight Threshold", 0.52f),
            slider("brightness", "Brightness", 0.52f),
            slider("softness", "Softness", 0.60f)
        )
    ),
    DREAMY_BLOOM(
        id = "dreamy_bloom",
        label = "Dreamy Bloom",
        category = EffectCategory.DREAMY,
        description = "Atmospheric bloom halo around bright lights with detail-safe highlight roll-off.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFFE5B8L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("radius", "Bloom Radius", 0.58f),
            slider("threshold", "Highlight Threshold", 0.58f),
            slider("softness", "Bloom Softness", 0.65f),
            slider("temperature", "Color Temp", 0.58f)
        )
    ),
    FILM_HALATION(
        id = "film_halation",
        label = "Film Halation",
        category = EffectCategory.DREAMY,
        description = "Reddish-orange analog light bleed wrapping around high-contrast bright edges.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFF4D26L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("radius", "Spread Radius", 0.50f),
            slider("red", "Red Intensity", 0.78f),
            slider("threshold", "Highlight Threshold", 0.62f)
        )
    ),
    HAZY_DREAM(
        id = "hazy_dream",
        label = "Hazy Dream",
        category = EffectCategory.DREAMY,
        description = "Soft atmospheric haze with lifted blacks, lowered contrast, and airy glow.",
        defaultColorHex = 0xFFF4EFE6L,
        paramSpecs = listOf(
            slider("fade", "Fade Amount", 0.46f),
            slider("contrast", "Contrast", 0.36f),
            slider("temperature", "Temperature", 0.56f),
            slider("softness", "Highlight Softness", 0.60f)
        )
    ),
    ANGEL_GLOW(
        id = "angel_glow",
        label = "Angel Glow",
        category = EffectCategory.DREAMY,
        description = "Ethereal luminous skin-friendly diffusion with golden highlight warmth.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFFF0D4L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("warmth", "Warmth", 0.58f),
            slider("brightness", "Highlight Brightness", 0.55f),
            slider("diffusion", "Diffusion", 0.62f),
            slider("softness", "Softness", 0.70f)
        )
    ),
    SOFT_FOCUS(
        id = "soft_focus",
        label = "Soft Focus",
        category = EffectCategory.DREAMY,
        description = "Optical soft-focus lens reducing harsh micro-contrast while keeping subjects clear.",
        paramSpecs = listOf(
            slider("softness", "Focus Softness", 0.50f),
            slider("radius", "Diffusion Radius", 0.42f),
            slider("detail", "Detail Preservation", 0.58f),
            slider("glow", "Glow Amount", 0.35f)
        )
    ),
    FAIRY_DUST(
        id = "fairy_dust",
        label = "Fairy Dust",
        category = EffectCategory.DREAMY,
        description = "Balanced sparkling bokeh particles and delicate starlight dust specks.",
        defaultColorHex = 0xFFFFEAB5L,
        defaultSecondaryColorHex = 0xFFFFC2E2L,
        paramSpecs = listOf(
            choice("style", "Particle Style", listOf("Sparkles", "Starbursts", "Soft Bokeh", "Prism Dust")),
            slider("density", "Density", 0.55f),
            slider("size", "Particle Size", 0.48f),
            slider("opacity", "Opacity", 0.80f),
            slider("rotation", "Rotation", 0.25f),
            slider("spread", "Distribution", 0.72f),
            colorPrimary("Sparkle Color")
        )
    ),
    MIST(
        id = "mist",
        label = "Mist",
        category = EffectCategory.DREAMY,
        description = "Realistic atmospheric fog gradient with customizable color, position, and softness.",
        defaultColorHex = 0xFFEAEFF5L,
        paramSpecs = listOf(
            slider("density", "Mist Density", 0.58f),
            slider("opacity", "Fog Opacity", 0.62f),
            slider("position", "Fog Position", 0.72f),
            choice("direction", "Gradient Direction", listOf("Bottom Up", "Top Down", "Left Edge", "Right Edge", "Center Haze")),
            slider("softness", "Blur Softness", 0.70f),
            colorPrimary("Fog Color")
        )
    ),
    DREAM_BLUR(
        id = "dream_blur",
        label = "Dream Blur",
        category = EffectCategory.DREAMY,
        description = "Velvety diffusion blur blending soft atmosphere with preserved subject readability.",
        paramSpecs = listOf(
            slider("radius", "Blur Radius", 0.52f),
            slider("clarity", "Subject Readability", 0.56f),
            slider("glow", "Dream Diffusion", 0.48f)
        )
    ),

    // ───────────────────────────────────────────────────────────────────────────
    // 2. OPTICAL EFFECTS (9)
    // ───────────────────────────────────────────────────────────────────────────
    FISHEYE(
        id = "fisheye",
        label = "Fisheye",
        category = EffectCategory.OPTICAL,
        description = "True barrel radial fisheye projection in circular or full-frame lens modes.",
        paramSpecs = listOf(
            choice("mode", "Lens Style", listOf("Full Frame", "Circular")),
            slider("strength", "Distortion Strength", 0.68f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f),
            slider("radius", "Lens Radius", 0.88f),
            slider("stretch", "Edge Stretch", 0.42f),
            toggle("border", "Circular Border", false)
        )
    ),
    BARREL_DISTORTION(
        id = "barrel_distortion",
        label = "Barrel Distortion",
        category = EffectCategory.OPTICAL,
        description = "Classic convex barrel or concave pincushion optical lens curvature.",
        paramSpecs = listOf(
            choice("direction", "Direction", listOf("Barrel (Out)", "Pincushion (In)")),
            slider("amount", "Distortion Amount", 0.55f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f),
            slider("edge", "Edge Intensity", 0.60f)
        )
    ),
    CHROMATIC_ABERRATION(
        id = "chromatic_aberration",
        label = "Chromatic Aberration",
        category = EffectCategory.OPTICAL,
        description = "Color fringing separating red and blue optical wavelengths near edges or linearly.",
        paramSpecs = listOf(
            slider("red", "Red Displacement", 0.58f),
            slider("blue", "Blue Displacement", 0.62f),
            slider("distance", "Separation Distance", 0.45f),
            choice("direction", "Direction", listOf("Radial Edge", "Horizontal", "Vertical", "Diagonal"))
        )
    ),
    PRISM(
        id = "prism",
        label = "Prism",
        category = EffectCategory.OPTICAL,
        description = "Glass prism ghost reflections and spectral rainbow refractions.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        paramSpecs = listOf(
            choice("style", "Prism Style", listOf("Triangle Edge", "Twin Ghost", "Spectral Sweep", "Crystal Crown")),
            slider("separation", "Color Separation", 0.60f),
            slider("position", "Light Position", 0.35f),
            slider("transparency", "Transparency", 0.55f),
            slider("angle", "Angle", 0.28f)
        )
    ),
    KALEIDOSCOPE(
        id = "kaleidoscope",
        label = "Kaleidoscope",
        category = EffectCategory.OPTICAL,
        description = "Radial mirrored symmetry slices multiplying the scene into geometric art.",
        paramSpecs = listOf(
            slider("segments", "Segments", 0.42f, 0f, 1f, ""),
            slider("rotation", "Rotation", 0.20f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f),
            choice("symmetry", "Symmetry Mode", listOf("Mirror", "Repeat", "Flip Alt")),
            slider("zoom", "Zoom", 0.45f)
        )
    ),
    DOUBLE_EXPOSURE(
        id = "double_exposure",
        label = "Double Exposure",
        category = EffectCategory.OPTICAL,
        description = "Blend a second photograph with custom position, scale, rotation, blend, and erase mask.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        needsSecondImage = true,
        supportsMask = true,
        paramSpecs = listOf(
            slider("scale", "Image Scale", 0.50f, 0.2f, 1.0f),
            slider("offsetX", "Position X", 0.50f),
            slider("offsetY", "Position Y", 0.50f),
            slider("rotation", "Rotation", 0.50f, 0f, 1f, "°")
        )
    ),
    TILT_SHIFT(
        id = "tilt_shift",
        label = "Tilt Shift",
        category = EffectCategory.OPTICAL,
        description = "Miniature optical focus band with adjustable angle, width, and blur falloff.",
        paramSpecs = listOf(
            choice("mode", "Focus Shape", listOf("Linear Band", "Radial Circle")),
            slider("position", "Focus Position", 0.50f),
            slider("width", "Focus Width", 0.28f),
            slider("blur", "Blur Strength", 0.65f),
            slider("softness", "Transition Softness", 0.55f),
            slider("angle", "Band Angle", 0.50f, 0f, 1f, "°")
        )
    ),
    LENS_DISTORTION(
        id = "lens_distortion",
        label = "Lens Distortion",
        category = EffectCategory.OPTICAL,
        description = "Creative optical lens warping with wave, swirl, pinch, and anamorphic styles.",
        paramSpecs = listOf(
            choice("style", "Warp Style", listOf("Anamorphic", "Swirl", "Pinch", "Wave", "Bulge")),
            slider("strength", "Warp Strength", 0.55f),
            slider("scale", "Scale", 0.52f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f)
        )
    ),
    RGB_SPLIT(
        id = "rgb_split",
        label = "RGB Split",
        category = EffectCategory.OPTICAL,
        description = "Independent X and Y channel displacement for Red, Green, and Blue plates.",
        paramSpecs = listOf(
            slider("rX", "Red X", 0.72f),
            slider("rY", "Red Y", 0.50f),
            slider("gX", "Green X", 0.50f),
            slider("gY", "Green Y", 0.50f),
            slider("bX", "Blue X", 0.28f),
            slider("bY", "Blue Y", 0.50f)
        )
    ),

    // ───────────────────────────────────────────────────────────────────────────
    // 3. MOTION & BLUR EFFECTS (9)
    // ───────────────────────────────────────────────────────────────────────────
    MOTION_BLUR(
        id = "motion_blur",
        label = "Motion Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Directional camera-panning streak blur with adjustable angle and center anchor.",
        paramSpecs = listOf(
            slider("angle", "Angle", 0.12f, 0f, 1f, "°"),
            slider("distance", "Blur Distance", 0.52f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f)
        )
    ),
    RADIAL_BLUR(
        id = "radial_blur",
        label = "Radial Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Rotational spin blur swirling smoothly around a chosen focal point.",
        paramSpecs = listOf(
            slider("spin", "Spin Angle", 0.45f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f)
        )
    ),
    ZOOM_BLUR(
        id = "zoom_blur",
        label = "Zoom Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Dynamic inward or outward lens-zoom streaks radiating from the focal center.",
        paramSpecs = listOf(
            choice("direction", "Zoom Direction", listOf("Outward", "Inward")),
            slider("strength", "Zoom Strength", 0.50f),
            slider("centerX", "Center X", 0.50f),
            slider("centerY", "Center Y", 0.50f)
        )
    ),
    GAUSSIAN_BLUR(
        id = "gaussian_blur",
        label = "Gaussian Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Smooth multi-pass separable Gaussian blur for even atmospheric softening.",
        paramSpecs = listOf(
            slider("radius", "Blur Radius", 0.45f)
        )
    ),
    LENS_BLUR(
        id = "lens_blur",
        label = "Lens Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Optical aperture defocus boosting specular highlights into creamy bokeh.",
        paramSpecs = listOf(
            slider("radius", "Defocus Radius", 0.48f),
            slider("bokeh", "Highlight Bokeh", 0.62f),
            slider("threshold", "Highlight Threshold", 0.68f)
        )
    ),
    TILT_SHIFT_BLUR(
        id = "tilt_shift_blur",
        label = "Tilt-Shift Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Selective focus blur band isolating a sharp plane with smooth falloff.",
        paramSpecs = listOf(
            choice("mode", "Band Mode", listOf("Horizontal", "Vertical", "Circular")),
            slider("position", "Focus Position", 0.50f),
            slider("width", "Sharp Width", 0.30f),
            slider("blur", "Blur Amount", 0.62f),
            slider("softness", "Falloff Softness", 0.58f)
        )
    ),
    BACKGROUND_BLUR(
        id = "background_blur",
        label = "Background Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Isolate subject via auto focus oval or manual brush/eraser mask with edge feather.",
        supportsMask = true,
        paramSpecs = listOf(
            choice("mode", "Subject Mode", listOf("Auto Center", "Manual Mask", "Edge Soft")),
            slider("blur", "Blur Intensity", 0.65f),
            slider("subjectSize", "Subject Radius", 0.46f),
            slider("edge", "Edge Refinement", 0.55f),
            slider("centerX", "Focus X", 0.50f),
            slider("centerY", "Focus Y", 0.45f)
        )
    ),
    GHOST_TRAIL(
        id = "ghost_trail",
        label = "Ghost Trail",
        category = EffectCategory.MOTION_BLUR,
        description = "Long-exposure trailing echoes layered behind moving highlights.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("copies", "Echo Copies", 0.50f, 0f, 1f, ""),
            slider("distance", "Trail Distance", 0.48f),
            slider("angle", "Trail Angle", 0.08f, 0f, 1f, "°"),
            slider("decay", "Fade Decay", 0.58f)
        )
    ),
    DIRECTIONAL_BLUR(
        id = "directional_blur",
        label = "Directional Blur",
        category = EffectCategory.MOTION_BLUR,
        description = "Linear directional smear blur across horizontal, vertical, or angled axes.",
        paramSpecs = listOf(
            choice("axis", "Direction", listOf("Horizontal", "Vertical", "Diagonal /", "Diagonal \\")),
            slider("distance", "Blur Distance", 0.50f)
        )
    ),

    // ───────────────────────────────────────────────────────────────────────────
    // 4. LIGHT EFFECTS (10)
    // ───────────────────────────────────────────────────────────────────────────
    LENS_FLARE(
        id = "lens_flare",
        label = "Lens Flare",
        category = EffectCategory.LIGHT,
        description = "Multi-element optical aperture rings and bright specular flare core.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFFE0A3L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Position X", 0.72f),
            slider("posY", "Position Y", 0.24f),
            slider("size", "Size", 0.55f),
            slider("rotation", "Rotation", 0.30f, 0f, 1f, "°"),
            slider("opacity", "Opacity", 0.85f),
            colorPrimary("Flare Tint")
        )
    ),
    SUN_FLARE(
        id = "sun_flare",
        label = "Sun Flare",
        category = EffectCategory.LIGHT,
        description = "Warm radiating sunset starburst washing gently across highlights.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFFB74DL,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Sun X", 0.80f),
            slider("posY", "Sun Y", 0.18f),
            slider("size", "Size", 0.65f),
            slider("rays", "Ray Crispness", 0.55f),
            slider("opacity", "Opacity", 0.82f),
            colorPrimary("Sun Color")
        )
    ),
    LIGHT_LEAKS(
        id = "light_leaks",
        label = "Light Leaks",
        category = EffectCategory.LIGHT,
        description = "Analog camera seal light leaks in 6 classic chemical tint hues.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFF7A2FL,
        supportsBlendMode = true,
        paramSpecs = listOf(
            choice("tint", "Leak Color", listOf("Orange", "Red", "Pink", "Yellow", "Purple", "Blue")),
            slider("posX", "Position X", 0.12f),
            slider("posY", "Position Y", 0.45f),
            slider("size", "Spread Size", 0.68f),
            slider("rotation", "Rotation", 0.20f, 0f, 1f, "°"),
            slider("opacity", "Opacity", 0.80f)
        )
    ),
    PRISM_LIGHT(
        id = "prism_light",
        label = "Prism Light",
        category = EffectCategory.LIGHT,
        description = "Refracted spectral light ribbons sweeping softly across the composition.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Position X", 0.30f),
            slider("posY", "Position Y", 0.35f),
            slider("size", "Band Size", 0.58f),
            slider("rotation", "Rotation", 0.38f, 0f, 1f, "°"),
            slider("opacity", "Opacity", 0.72f)
        )
    ),
    FLASH_BLOOM(
        id = "flash_bloom",
        label = "Flash Bloom",
        category = EffectCategory.LIGHT,
        description = "Direct camera flash sheen brightening center subjects with soft highlight falloff.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFFF6E5L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Flash X", 0.50f),
            slider("posY", "Flash Y", 0.42f),
            slider("size", "Spread", 0.72f),
            slider("falloff", "Edge Falloff", 0.55f),
            slider("opacity", "Opacity", 0.75f),
            colorPrimary("Flash Tint")
        )
    ),
    GLOW_TRAILS(
        id = "glow_trails",
        label = "Glow Trails",
        category = EffectCategory.LIGHT,
        description = "Luminous highlight ribbons drifting diagonally off bright lamps and reflections.",
        defaultBlend = EffectBlendMode.ADD,
        defaultColorHex = 0xFFFFD180L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("angle", "Trail Angle", 0.16f, 0f, 1f, "°"),
            slider("length", "Trail Length", 0.58f),
            slider("threshold", "Highlight Threshold", 0.68f),
            slider("opacity", "Opacity", 0.72f),
            colorPrimary("Trail Color")
        )
    ),
    SUN_RAYS(
        id = "sun_rays",
        label = "Sun Rays",
        category = EffectCategory.LIGHT,
        description = "Volumetric god-ray shafts radiating down from an adjustable sky origin.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFFE6A8L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Origin X", 0.76f),
            slider("posY", "Origin Y", 0.08f),
            slider("count", "Ray Density", 0.55f),
            slider("size", "Spread", 0.72f),
            slider("opacity", "Opacity", 0.68f),
            colorPrimary("Ray Color")
        )
    ),
    RAINBOW_GLARE(
        id = "rainbow_glare",
        label = "Rainbow Glare",
        category = EffectCategory.LIGHT,
        description = "Subtle iridescent chromatic sheen arc like sunlight hitting a coated lens.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Center X", 0.28f),
            slider("posY", "Center Y", 0.28f),
            slider("size", "Arc Size", 0.65f),
            slider("rotation", "Rotation", 0.25f, 0f, 1f, "°"),
            slider("opacity", "Opacity", 0.62f)
        )
    ),
    GOLDEN_HOUR(
        id = "golden_hour",
        label = "Golden Hour",
        category = EffectCategory.LIGHT,
        description = "Directional warm amber sunlight wash paired with lush golden highlight lift.",
        defaultBlend = EffectBlendMode.SOFT_LIGHT,
        defaultColorHex = 0xFFFF9E44L,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("posX", "Sun Edge X", 0.85f),
            slider("posY", "Sun Edge Y", 0.22f),
            slider("warmth", "Warmth", 0.68f),
            slider("size", "Wash Size", 0.78f),
            colorPrimary("Sunlight Color")
        )
    ),
    LIGHT_STREAKS(
        id = "light_streaks",
        label = "Light Streaks",
        category = EffectCategory.LIGHT,
        description = "Anamorphic horizontal, vertical, or diagonal highlight flare streaks.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFF9AD9FFL,
        supportsBlendMode = true,
        paramSpecs = listOf(
            choice("direction", "Streak Axis", listOf("Horizontal", "Vertical", "Diagonal /", "Diagonal \\")),
            slider("length", "Streak Length", 0.64f),
            slider("threshold", "Highlight Threshold", 0.72f),
            slider("opacity", "Opacity", 0.76f),
            colorPrimary("Streak Color")
        )
    ),

    // ───────────────────────────────────────────────────────────────────────────
    // 5. FILM & VINTAGE EFFECTS (12)
    // ───────────────────────────────────────────────────────────────────────────
    FILM_GRAIN_35MM(
        id = "film_grain_35mm",
        label = "35mm Grain",
        category = EffectCategory.FILM_VINTAGE,
        description = "Organic luminance-weighted silver halide 35mm film grain texture.",
        paramSpecs = listOf(
            slider("size", "Grain Size", 0.42f),
            slider("roughness", "Roughness", 0.55f),
            toggle("colorNoise", "Color Specks", false)
        )
    ),
    KODAK_FILM(
        id = "kodak_film",
        label = "Kodak-Inspired",
        category = EffectCategory.FILM_VINTAGE,
        description = "Warm golden emulsion with creamy skin midtones and crisp lifted shadows.",
        paramSpecs = listOf(
            slider("warmth", "Warmth", 0.62f),
            slider("grain", "Film Grain", 0.34f),
            slider("fade", "Shadow Fade", 0.24f)
        )
    ),
    FUJI_FILM(
        id = "fuji_film",
        label = "Fuji-Inspired",
        category = EffectCategory.FILM_VINTAGE,
        description = "Cool emerald-cyan greens, airy pastel highlights, and clean magenta roll-off.",
        paramSpecs = listOf(
            slider("greens", "Cool Greens", 0.60f),
            slider("grain", "Film Grain", 0.28f),
            slider("fade", "Highlight Air", 0.30f)
        )
    ),
    DISPOSABLE_CAMERA(
        id = "disposable_camera",
        label = "Disposable Cam",
        category = EffectCategory.FILM_VINTAGE,
        description = "Direct flash pop, green-warm plastic lens cast, grain, vignette, and date stamp.",
        paramSpecs = listOf(
            slider("flash", "Flash Pop", 0.62f),
            slider("cast", "Color Shift", 0.54f),
            slider("grain", "Grain", 0.58f),
            slider("vignette", "Vignette", 0.56f),
            toggle("dateStamp", "Date Stamp", true)
        )
    ),
    VHS_CAMCORDER(
        id = "vhs_camcorder",
        label = "VHS Camcorder",
        category = EffectCategory.FILM_VINTAGE,
        description = "Authentic CRT scanlines, color bleed, tracking jitter, analog noise, and timestamp.",
        paramSpecs = listOf(
            slider("scanlines", "Scanlines", 0.55f),
            slider("bleed", "Color Bleed", 0.62f),
            slider("tracking", "Tracking Glitch", 0.36f),
            slider("noise", "Analog Noise", 0.48f),
            toggle("timestamp", "VHS Timestamp", true)
        )
    ),
    FILM_BURN(
        id = "film_burn",
        label = "Film Burn",
        category = EffectCategory.FILM_VINTAGE,
        description = "Exposed fiery orange-amber roll-end burn sweeping from the frame edge.",
        defaultBlend = EffectBlendMode.SCREEN,
        defaultColorHex = 0xFFFF5E1AL,
        supportsBlendMode = true,
        paramSpecs = listOf(
            choice("edge", "Burn Edge", listOf("Left Edge", "Right Edge", "Top Edge", "Bottom Edge", "Corner")),
            slider("spread", "Burn Spread", 0.58f),
            slider("heat", "Amber Heat", 0.72f),
            colorPrimary("Burn Color")
        )
    ),
    FILM_DUST(
        id = "film_dust",
        label = "Film Dust",
        category = EffectCategory.FILM_VINTAGE,
        description = "Organic lint fibers, emulsion specks, and subtle negative dust particles.",
        paramSpecs = listOf(
            slider("density", "Dust Density", 0.52f),
            slider("size", "Speck Size", 0.44f),
            toggle("whiteDust", "Light Specks", true)
        )
    ),
    FILM_SCRATCHES(
        id = "film_scratches",
        label = "Film Scratches",
        category = EffectCategory.FILM_VINTAGE,
        description = "Fine vertical projector gate scratches and worn emulsion hairlines.",
        paramSpecs = listOf(
            slider("count", "Scratch Density", 0.48f),
            slider("opacity", "Visibility", 0.62f),
            toggle("darkLines", "Dark Scratches", false)
        )
    ),
    VINTAGE_DATE_STAMP(
        id = "vintage_date_stamp",
        label = "Vintage Date",
        category = EffectCategory.FILM_VINTAGE,
        description = "Glowing quartz analog LED date stamp burned cleanly into the photo corner.",
        defaultColorHex = 0xFFFF7A29L,
        paramSpecs = listOf(
            choice("corner", "Position", listOf("Bottom Right", "Bottom Left", "Top Right", "Top Left")),
            slider("size", "Text Size", 0.48f),
            slider("glow", "LED Glow", 0.65f),
            colorPrimary("Stamp Color")
        )
    ),
    ANALOG_COLOR_FADE(
        id = "analog_color_fade",
        label = "Analog Fade",
        category = EffectCategory.FILM_VINTAGE,
        description = "Matte lifted blacks, rolled whites, and sun-aged sepia-cyan dye drift.",
        paramSpecs = listOf(
            slider("blacks", "Shadow Lift", 0.55f),
            slider("whites", "Highlight Roll", 0.42f),
            slider("age", "Dye Drift", 0.48f)
        )
    ),
    RETRO_FLASH(
        id = "retro_flash",
        label = "Retro Flash",
        category = EffectCategory.FILM_VINTAGE,
        description = "Hard 90s point-and-shoot on-camera flash contrast with warm falloff.",
        paramSpecs = listOf(
            slider("punch", "Flash Punch", 0.62f),
            slider("falloff", "Edge Darkening", 0.58f),
            slider("warmth", "Flash Warmth", 0.44f)
        )
    ),
    OLD_CAMERA_VIGNETTE(
        id = "old_camera_vignette",
        label = "Old Vignette",
        category = EffectCategory.FILM_VINTAGE,
        description = "Heavy vintage toy-camera optical corner falloff with soft edge warmth.",
        defaultColorHex = 0xFF1A1410L,
        paramSpecs = listOf(
            slider("radius", "Inner Clear Area", 0.48f),
            slider("softness", "Feather Softness", 0.60f),
            slider("roundness", "Roundness", 0.65f),
            colorPrimary("Vignette Color")
        )
    ),

    // ───────────────────────────────────────────────────────────────────────────
    // 6. CREATIVE & GLITCH EFFECTS (13)
    // ───────────────────────────────────────────────────────────────────────────
    DIGITAL_GLITCH(
        id = "digital_glitch",
        label = "Digital Glitch",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Sliced horizontal block tearing and bit-offset digital corruption bursts.",
        paramSpecs = listOf(
            slider("slices", "Slice Density", 0.54f),
            slider("shift", "Block Shift", 0.50f),
            slider("seed", "Pattern Seed", 0.32f, 0f, 1f, "")
        )
    ),
    RGB_GLITCH(
        id = "rgb_glitch",
        label = "RGB Glitch",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Chaotic per-band RGB channel tearing with sharp neon edge fringing.",
        paramSpecs = listOf(
            slider("split", "Channel Split", 0.58f),
            slider("bands", "Tear Bands", 0.46f),
            slider("seed", "Pattern Seed", 0.25f, 0f, 1f, "")
        )
    ),
    PIXEL_SORTING(
        id = "pixel_sorting",
        label = "Pixel Sorting",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Sorts bright or hue-matched pixel runs into sweeping algorithmic ribbons.",
        paramSpecs = listOf(
            choice("mode", "Sort By", listOf("Brightness", "Hue", "Saturation")),
            choice("axis", "Direction", listOf("Horizontal", "Vertical")),
            slider("threshold", "Threshold", 0.48f),
            slider("length", "Max Run Length", 0.62f)
        )
    ),
    VHS_DISTORTION(
        id = "vhs_distortion",
        label = "VHS Distortion",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Wavy magnetic tape sync warp and horizontal tracking noise bands.",
        paramSpecs = listOf(
            slider("wave", "Tape Warp", 0.52f),
            slider("tracking", "Tracking Bar", 0.58f),
            slider("position", "Bar Position", 0.72f)
        )
    ),
    SCANLINES(
        id = "scanlines",
        label = "Scanlines",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Crisp phosphor CRT horizontal scanlines with adjustable pitch and darkness.",
        paramSpecs = listOf(
            slider("spacing", "Line Spacing", 0.38f),
            slider("darkness", "Line Darkness", 0.56f),
            toggle("horizontal", "Horizontal Lines", true)
        )
    ),
    DIGITAL_NOISE(
        id = "digital_noise",
        label = "Digital Noise",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "High-ISO sensor chroma and luminance speckle noise texture.",
        paramSpecs = listOf(
            slider("chroma", "Color Noise", 0.55f),
            slider("size", "Pixel Scale", 0.25f)
        )
    ),
    DOUBLE_VISION(
        id = "double_vision",
        label = "Double Vision",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Dreamy or disorienting offset duplicate frame blended over the original.",
        defaultBlend = EffectBlendMode.SCREEN,
        supportsBlendMode = true,
        paramSpecs = listOf(
            slider("offsetX", "Offset X", 0.68f),
            slider("offsetY", "Offset Y", 0.52f),
            slider("opacity", "Ghost Opacity", 0.60f)
        )
    ),
    COLOR_SEPARATION(
        id = "color_separation",
        label = "Color Separation",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Print-style CMY/RGB ink plate offset creating bold graphic misregistration.",
        paramSpecs = listOf(
            slider("offset", "Plate Offset", 0.52f),
            slider("angle", "Offset Angle", 0.18f, 0f, 1f, "°"),
            slider("contrast", "Ink Punch", 0.45f)
        )
    ),
    MIRROR_REFLECTION(
        id = "mirror_reflection",
        label = "Mirror Reflect",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Symmetric horizontal, vertical, or four-way liquid mirror reflection.",
        paramSpecs = listOf(
            choice("mode", "Mirror Mode", listOf("Horizontal", "Vertical", "Quad Mirror", "Water Below")),
            slider("split", "Axis Position", 0.50f)
        )
    ),
    POSTERIZATION(
        id = "posterization",
        label = "Posterization",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Quantizes tonal gradients into bold flat graphic color bands.",
        paramSpecs = listOf(
            slider("levels", "Color Levels", 0.32f, 0f, 1f, ""),
            slider("saturation", "Vibrancy", 0.58f)
        )
    ),
    DUOTONE_CREATIVE(
        id = "duotone_creative",
        label = "Graphic Duotone",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "High-impact two-color editorial screen-print mapping shadows to highlights.",
        defaultColorHex = 0xFFFF5E8EL,
        defaultSecondaryColorHex = 0xFF191F45L,
        paramSpecs = listOf(
            slider("contrast", "Contrast", 0.58f),
            slider("midpoint", "Color Balance", 0.50f),
            colorPrimary("Highlight Color"),
            colorSecondary("Shadow Color")
        )
    ),
    NEGATIVE_INVERSION(
        id = "negative_inversion",
        label = "Negative Invert",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Film negative color inversion with solarize and channel-selective modes.",
        paramSpecs = listOf(
            choice("mode", "Invert Mode", listOf("Full Negative", "Luminance", "Solarize", "Red/Blue Swap")),
            slider("threshold", "Solarize Threshold", 0.50f)
        )
    ),
    LIQUID_DISTORTION(
        id = "liquid_distortion",
        label = "Liquid Ripple",
        category = EffectCategory.CREATIVE_GLITCH,
        description = "Fluid sinusoidal ripple warping melting straight lines into glossy waves.",
        paramSpecs = listOf(
            choice("style", "Liquid Style", listOf("Horizontal Wave", "Ripple Rings", "Turbulence")),
            slider("amplitude", "Wave Strength", 0.50f),
            slider("frequency", "Wave Frequency", 0.48f),
            slider("phase", "Phase Offset", 0.25f)
        )
    ),

    // ───────────────────────────────────────────────────────────────────────────
    // 7. COLOR & MOOD EFFECTS (12)
    // ───────────────────────────────────────────────────────────────────────────
    PASTEL_FADE(
        id = "pastel_fade",
        label = "Pastel Fade",
        category = EffectCategory.COLOR_MOOD,
        description = "Soft pastel saturation, lifted matte shadows, and airy cream highlights.",
        paramSpecs = listOf(
            slider("fade", "Fade", 0.52f),
            slider("warmth", "Temperature", 0.56f),
            slider("saturation", "Soft Sat", 0.40f)
        )
    ),
    CINEMATIC_TEAL_ORANGE(
        id = "cinematic_teal_orange",
        label = "Teal & Orange",
        category = EffectCategory.COLOR_MOOD,
        description = "Skin-tone safe theatrical grade separating cool teal shadows and warm amber highlights.",
        paramSpecs = listOf(
            slider("teal", "Shadow Teal", 0.62f),
            slider("orange", "Highlight Orange", 0.64f),
            slider("contrast", "Contrast", 0.56f)
        )
    ),
    WARM_VINTAGE(
        id = "warm_vintage",
        label = "Warm Vintage",
        category = EffectCategory.COLOR_MOOD,
        description = "Nostalgic sunlit amber cast with softly lowered contrast and gentle shadow fade.",
        paramSpecs = listOf(
            slider("temperature", "Warmth", 0.68f),
            slider("tint", "Tint", 0.54f),
            slider("fade", "Fade", 0.34f)
        )
    ),
    COOL_BLUE(
        id = "cool_blue",
        label = "Cool Blue",
        category = EffectCategory.COLOR_MOOD,
        description = "Crisp editorial ice-blue grading balancing cool shadows with clean whites.",
        paramSpecs = listOf(
            slider("coolness", "Blue Shift", 0.62f),
            slider("contrast", "Contrast", 0.54f),
            slider("shadows", "Shadow Lift", 0.44f)
        )
    ),
    ROSE_PINK(
        id = "rose_pink",
        label = "Rose Pink",
        category = EffectCategory.COLOR_MOOD,
        description = "Delicate blush-rose highlight wash flattering portraits and golden skies.",
        paramSpecs = listOf(
            slider("blush", "Rose Tint", 0.60f),
            slider("brightness", "Luminance", 0.56f),
            slider("fade", "Soft Fade", 0.28f)
        )
    ),
    MOODY_DARK(
        id = "moody_dark",
        label = "Moody Dark",
        category = EffectCategory.COLOR_MOOD,
        description = "Deep atmospheric exposure pull, rich contrast, and desaturated editorial blacks.",
        paramSpecs = listOf(
            slider("exposure", "Darkness", 0.56f),
            slider("contrast", "Contrast", 0.64f),
            slider("saturation", "Color Richness", 0.38f)
        )
    ),
    GOLDEN_FILM(
        id = "golden_film",
        label = "Golden Film",
        category = EffectCategory.COLOR_MOOD,
        description = "Honeyed midtones, radiant yellow-gold highlights, and organic dynamic curves.",
        paramSpecs = listOf(
            slider("gold", "Gold Richness", 0.66f),
            slider("highlights", "Highlight Glow", 0.58f),
            slider("vibrance", "Vibrance", 0.58f)
        )
    ),
    FADED_MEMORIES(
        id = "faded_memories",
        label = "Faded Memories",
        category = EffectCategory.COLOR_MOOD,
        description = "Sun-bleached photo album softness with milky shadows and nostalgic warmth.",
        paramSpecs = listOf(
            slider("fade", "Album Fade", 0.62f),
            slider("warmth", "Paper Warmth", 0.58f),
            slider("saturation", "Muted Color", 0.35f)
        )
    ),
    DREAMY_LAVENDER(
        id = "dreamy_lavender",
        label = "Dreamy Lavender",
        category = EffectCategory.COLOR_MOOD,
        description = "Twilight violet-lilac shadows blended with soft luminous pastel highlights.",
        paramSpecs = listOf(
            slider("lavender", "Violet Wash", 0.60f),
            slider("brightness", "Highlight Air", 0.56f),
            slider("fade", "Softness", 0.34f)
        )
    ),
    MUTED_GREEN(
        id = "muted_green",
        label = "Muted Green",
        category = EffectCategory.COLOR_MOOD,
        description = "Subdued forest-sage foliage grade with earthy shadows and calm contrast.",
        paramSpecs = listOf(
            slider("sage", "Sage Shift", 0.62f),
            slider("contrast", "Contrast", 0.52f),
            slider("fade", "Matte Lift", 0.30f)
        )
    ),
    MONOCHROME_MOOD(
        id = "monochrome_mood",
        label = "Monochrome",
        category = EffectCategory.COLOR_MOOD,
        description = "Refined black-and-white toning with contrast, grain tint, and shadow control.",
        paramSpecs = listOf(
            choice("tone", "BW Tone", listOf("Pure Neutral", "Warm Silver", "Cool Selenium", "Sepia")),
            slider("contrast", "Contrast", 0.58f),
            slider("highlights", "Highlights", 0.52f),
            slider("shadows", "Shadows", 0.48f)
        )
    ),
    DUOTONE_MOOD(
        id = "duotone_mood",
        label = "Mood Duotone",
        category = EffectCategory.COLOR_MOOD,
        description = "Subtle photographic two-tone shadow/highlight color grading preserving depth.",
        defaultColorHex = 0xFFFFD6A5L,
        defaultSecondaryColorHex = 0xFF283C59L,
        paramSpecs = listOf(
            slider("balance", "Shadow / Light Balance", 0.50f),
            slider("saturation", "Tint Strength", 0.64f),
            colorPrimary("Highlight Tint"),
            colorSecondary("Shadow Tint")
        )
    );

    companion object {
        fun byId(id: String?): EffectType? = entries.firstOrNull { it.id == id }
        fun byCategory(category: EffectCategory): List<EffectType> =
            entries.filter { it.category == category }
    }
}

/**
 * One non-destructive entry inside [PhotoAdjustments.effectStack].
 * Supports reordering, enabling/disabling, duplicating, deleting, and saving inside Custom Presets.
 */
data class EffectStackItem(
    val uid: String = "fx_${UUID.randomUUID().toString().take(8)}",
    val typeId: String,
    val enabled: Boolean = true,
    val intensity: Float = 0.72f,
    val blendMode: EffectBlendMode = EffectBlendMode.NORMAL,
    val params: Map<String, Float> = emptyMap(),
    val colorHex: Long = 0xFFFFD89BL,
    val secondaryColorHex: Long = 0xFF1F2D46L,
    val secondaryImagePath: String = "",
    val maskStrokes: List<MaskStroke> = emptyList()
) {
    val type: EffectType?
        get() = EffectType.byId(typeId)

    fun param(key: String): Float {
        params[key]?.let { return it }
        return type?.paramSpecs?.firstOrNull { it.key == key }?.defaultValue ?: 0.5f
    }

    fun intParam(key: String): Int = param(key).toInt()

    fun boolParam(key: String): Boolean = param(key) >= 0.5f

    fun withParam(key: String, value: Float): EffectStackItem =
        copy(params = params + (key to value))

    fun duplicate(): EffectStackItem = copy(
        uid = "fx_${UUID.randomUUID().toString().take(8)}"
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("uid", uid)
        put("typeId", typeId)
        put("enabled", enabled)
        put("intensity", intensity.toDouble())
        put("blendMode", blendMode.id)
        val pObj = JSONObject()
        params.forEach { (k, v) -> pObj.put(k, v.toDouble()) }
        put("params", pObj)
        put("colorHex", colorHex)
        put("secondaryColorHex", secondaryColorHex)
        if (secondaryImagePath.isNotBlank()) put("secondaryImagePath", secondaryImagePath)
        if (maskStrokes.isNotEmpty()) {
            val sArr = JSONArray()
            maskStrokes.forEach { sArr.put(it.toJson()) }
            put("maskStrokes", sArr)
        }
    }

    companion object {
        fun fromType(type: EffectType): EffectStackItem = EffectStackItem(
            typeId = type.id,
            enabled = true,
            intensity = type.defaultIntensity,
            blendMode = type.defaultBlend,
            params = type.paramSpecs
                .filter { it.kind != EffectParamKind.COLOR_PRIMARY && it.kind != EffectParamKind.COLOR_SECONDARY }
                .associate { it.key to it.defaultValue },
            colorHex = type.defaultColorHex,
            secondaryColorHex = type.defaultSecondaryColorHex
        )

        fun fromJson(obj: JSONObject): EffectStackItem? {
            val typeId = obj.optString("typeId", "")
            if (typeId.isBlank()) return null
            val paramsMap = mutableMapOf<String, Float>()
            val pObj = obj.optJSONObject("params")
            if (pObj != null) {
                val keys = pObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    paramsMap[k] = pObj.optDouble(k, 0.5).toFloat()
                }
            }
            val strokes = mutableListOf<MaskStroke>()
            val sArr = obj.optJSONArray("maskStrokes")
            if (sArr != null) {
                for (i in 0 until sArr.length()) {
                    sArr.optJSONObject(i)?.let { strokes.add(MaskStroke.fromJson(it)) }
                }
            }
            return EffectStackItem(
                uid = obj.optString("uid", "fx_${UUID.randomUUID().toString().take(8)}"),
                typeId = typeId,
                enabled = obj.optBoolean("enabled", true),
                intensity = obj.optDouble("intensity", 0.72).toFloat().coerceIn(0f, 1f),
                blendMode = EffectBlendMode.fromId(obj.optString("blendMode", "normal")),
                params = paramsMap,
                colorHex = obj.optLong("colorHex", 0xFFFFD89BL),
                secondaryColorHex = obj.optLong("secondaryColorHex", 0xFF1F2D46L),
                secondaryImagePath = obj.optString("secondaryImagePath", ""),
                maskStrokes = strokes
            )
        }

        fun listToJsonArray(items: List<EffectStackItem>): JSONArray {
            val arr = JSONArray()
            items.forEach { arr.put(it.toJson()) }
            return arr
        }

        fun listFromJsonArray(arr: JSONArray?): List<EffectStackItem> {
            if (arr == null) return emptyList()
            val out = mutableListOf<EffectStackItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                fromJson(obj)?.let { out.add(it) }
            }
            return out
        }
    }
}
