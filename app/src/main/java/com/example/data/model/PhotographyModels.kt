package com.example.data.model

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

enum class FilterCategory(val label: String) {
    ALL("All"),
    ELITELISCS_CLASSIC("Eliteliscs Classic"),
    ELITELISCS_STYLES("Eliteliscs Styles"),
    PRO_CAMERA("Pro Cinema"),
    FUJI_Y2K("Fuji & Y2K"),
    VINTAGE("Vintage"),
    FILM("Film"),
    AESTHETIC("Aesthetic"),
    BW("B&W"),
    LIFESTYLE("Lifestyle"),
    PLACES("Places"),
    NATURE("Nature"),
    FAMILY("Family"),
    ANIMALS("Animals"),
    ARCHITECTURE("Buildings"),
    SHOPS("Shops")
}

enum class CameraBodyStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val tagline: String
) {
    KODAK_VINTAGE(
        id = "kodak_vintage",
        title = "Kodak Vintage",
        subtitle = "35mm Rangefinder · Stitched Leather",
        tagline = "Cream metal, caramel leatherette & 35mm canisters"
    ),
    POLAROID_INSTANT(
        id = "polaroid_instant",
        title = "Polaroid Instant",
        subtitle = "Rainbow Instant · Ejection Slot",
        tagline = "Warm ivory molded shell, rainbow shutter & instant prints"
    ),
    FUJIFILM_CLASSIC(
        id = "fujifilm_classic",
        title = "Fujifilm Classic",
        subtitle = "Champagne & Forest Green",
        tagline = "Coffee cream metal, forest-green grip & pro mode dial"
    ),
    DEFAULT_CAMERA(
        id = "default_camera",
        title = "Default Camera",
        subtitle = "Native Android CameraX · Safe Mode",
        tagline = "Clean full-frame viewfinder & reliable hardware fallback"
    );

    companion object {
        fun fromId(id: String?): CameraBodyStyle =
            entries.find { it.id == id } ?: KODAK_VINTAGE
    }
}

data class FilmFilterSpec(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val stockLabel: String,
    val colorMatrix: FloatArray, // 20-element android.graphics.ColorMatrix
    val warmth: Float = 0f,      // -1..1
    val tint: Float = 0f,        // -1..1
    val fade: Float = 0f,        // 0..1
    val vignette: Float = 0f,    // 0..1
    val grain: Float = 0f,       // 0..1
    val softGlow: Float = 0f,    // 0..1
    val lightLeak: Float = 0f,   // 0..1
    val clarityBoost: Float = 0f,      // 0..1 local contrast & grit
    val vibranceBoost: Float = 0f,     // 0..1 selective color punch
    val splitWarmthBoost: Float = 0f,  // 0..1 warm highlight toning
    val splitCoolBoost: Float = 0f,    // 0..1 cool shadow toning
    val crushedBlacks: Float = 0f,     // 0..1 deep shadow roll-off
    val highlightRolloff: Float = 0f,  // 0..1 soft analog highlight shoulder
    val shadowToneLift: Float = 0f,    // 0..1 subtle analog shadow floor lift
    val halation: Float = 0f,          // 0..1 warm film emulsion halation
    val sharpnessBoost: Float = 0f,    // 0..1 crisp optical edge micro-contrast
    val skinSafe: Boolean = false,     // protects skin tones from over-saturation
    val secondaryCategories: Set<FilterCategory> = emptySet(),
    val previewColor: Color = Color(0xFFD8CFC4)
) {
    override fun equals(other: Any?): Boolean =
        this === other || (other is FilmFilterSpec && id == other.id)
    override fun hashCode(): Int = id.hashCode()
}

enum class FrameStyle(
    val id: String,
    val label: String,
    val borderHex: Long,
    val textHex: Long,
    val hasSprockets: Boolean = false,
    val isWide: Boolean = false,
    val isMini: Boolean = false,
    val bottomExtraRatio: Float = 0.20f,
    val sideRatio: Float = 0.055f,
    val topRatio: Float = 0.055f,
    val isBorderless: Boolean = false,
    val hasCheckPattern: Boolean = false
) {
    CLASSIC_POLAROID("classic_polaroid", "Polaroid", 0xFFFFFDF8, 0xFF2F2620, bottomExtraRatio = 0.22f, sideRatio = 0.06f, topRatio = 0.06f),
    INSTAX_MINI("instax_mini", "Mini", 0xFFFFFFFF, 0xFF262629, isMini = true, bottomExtraRatio = 0.25f, sideRatio = 0.075f, topRatio = 0.065f),
    INSTAX_WIDE("instax_wide", "Wide", 0xFFFAF9F6, 0xFF2C2A28, isWide = true, bottomExtraRatio = 0.16f, sideRatio = 0.045f, topRatio = 0.045f),
    CREAM_LINEN("cream_linen", "Cream Linen", 0xFFF4EBDC, 0xFF4A3B2D, bottomExtraRatio = 0.22f, sideRatio = 0.065f, topRatio = 0.065f),
    FILM_STRIP("film_strip", "35mm Film", 0xFF1A1918, 0xFFE6A24C, hasSprockets = true, bottomExtraRatio = 0.12f, sideRatio = 0.09f, topRatio = 0.08f),
    OBSIDIAN_NOIR("obsidian_noir", "Noir", 0xFF18181B, 0xFFECEAE6, bottomExtraRatio = 0.21f, sideRatio = 0.06f, topRatio = 0.06f),
    PASTEL_CHECK("pastel_check", "Pastel Check", 0xFFFAE6EB, 0xFF66454F, hasCheckPattern = true, bottomExtraRatio = 0.22f, sideRatio = 0.065f, topRatio = 0.065f),
    POLAROID_600("polaroid_600", "Polaroid 600", 0xFFF7F2E7, 0xFF2D2520, bottomExtraRatio = 0.24f, sideRatio = 0.07f, topRatio = 0.06f),
    GOLDEN_FOIL("golden_foil", "Gold Foil", 0xFFF3E2B8, 0xFF4A3514, bottomExtraRatio = 0.21f, sideRatio = 0.06f, topRatio = 0.06f),
    POSTAGE_STAMP("postage_stamp", "Stamp", 0xFFFDFBF6, 0xFF3E3830, bottomExtraRatio = 0.16f, sideRatio = 0.075f, topRatio = 0.075f),
    SLIDE_MOUNT("slide_mount", "Slide Mount", 0xFFEDEAE2, 0xFF282623, bottomExtraRatio = 0.14f, sideRatio = 0.08f, topRatio = 0.08f),
    BRUSHED_SILVER("brushed_silver", "Brushed Silver", 0xFFD9DEE4, 0xFF1D2228, bottomExtraRatio = 0.21f, sideRatio = 0.065f, topRatio = 0.065f),
    WALNUT_WOOD("walnut_wood", "Walnut Wood", 0xFF533928, 0xFFF3E6D3, bottomExtraRatio = 0.20f, sideRatio = 0.07f, topRatio = 0.07f),
    CRYSTAL_GLASS("crystal_glass", "Crystal Frost", 0xFFEAF2FA, 0xFF1E2D3D, bottomExtraRatio = 0.21f, sideRatio = 0.065f, topRatio = 0.065f),
    PASTEL_LILAC("pastel_lilac", "Pastel Lilac", 0xFFEDE5F8, 0xFF3E2F54, bottomExtraRatio = 0.22f, sideRatio = 0.065f, topRatio = 0.065f),
    GALLERY_BEVEL("gallery_bevel", "Gallery Matte", 0xFFF7F5F0, 0xFF22201E, bottomExtraRatio = 0.24f, sideRatio = 0.09f, topRatio = 0.085f),
    BORDERLESS("borderless", "Full Frame", 0xFFFFFFFF, 0xFFFFFFFF, isBorderless = true, bottomExtraRatio = 0f, sideRatio = 0f, topRatio = 0f);

    companion object {
        fun fromId(id: String): FrameStyle = entries.find { it.id == id } ?: CLASSIC_POLAROID
    }
}

enum class CameraModeCategory(val label: String) {
    ALL("All"),
    CORE("Core"),
    OPTICAL("Optical"),
    ANALOG("Analog"),
    MOTION("Motion & Night"),
    VISION("Vision FX")
}

/**
 * 36 unique capture modes (8 core + 28 V8.9ULTRAELITE creative modes — zero duplicates).
 * Photo Booth maps to [BOOTH]; Macro World maps to [MICRO].
 */
enum class CameraCaptureMode(
    val label: String,
    val badge: String,
    val category: CameraModeCategory = CameraModeCategory.CORE,
    val glModeId: Int = 0,
    val tagline: String = ""
) {
    // --- Existing 8 core modes (unchanged identities) ---
    INSTANT("Photo", "PHOTO", CameraModeCategory.CORE, 0, "Balanced instant capture"),
    BOOTH("Booth", "STRIP", CameraModeCategory.CORE, 0, "Multi-shot photo booth strip"),
    PRO("Pro", "MANUAL", CameraModeCategory.CORE, 0, "Manual ISO, shutter & Kelvin"),
    MICRO("Micro", "MACRO", CameraModeCategory.OPTICAL, 0, "Close-up macro world focus"),
    PANORAMA("Pano", "SWEEP", CameraModeCategory.OPTICAL, 0, "Multi-frame panorama stitch"),
    MOTIONCORE("Motioncore", "LIVE", CameraModeCategory.MOTION, 0, "Live burst photo + MP4"),
    NIGHT("Night", "LOW LUX", CameraModeCategory.MOTION, 0, "Stacked low-light capture"),
    VIDEO("Video", "CINEMA", CameraModeCategory.CORE, 0, "60fps LUT cinema recorder"),

    // --- 28 New V8.9ULTRAELITE unique modes ---
    DOUBLE_EXPOSURE("Double Exp", "2× EXP", CameraModeCategory.OPTICAL, 1, "Blend two frames into one exposure"),
    LIGHT_PAINTING("Light Paint", "TRAILS", CameraModeCategory.MOTION, 2, "Glowing highlight trail accumulation"),
    SPLIT_SHOT("Split Shot", "SPLIT", CameraModeCategory.OPTICAL, 3, "Dual-tone split-frame lens"),
    MOTION_FREEZE("Motion Freeze", "1/2000s", CameraModeCategory.MOTION, 4, "Ultra-crisp fast shutter action"),
    CCD_DIGITAL("CCD Digital", "CCD 03", CameraModeCategory.ANALOG, 5, "2003 compact digicam sensor look"),
    XPAN_PANORAMA("XPan Pano", "65:24", CameraModeCategory.OPTICAL, 6, "Ultra-wide 2.7:1 film frame"),
    MINIATURE_WORLD("Miniature", "TOY", CameraModeCategory.OPTICAL, 7, "Tilt-shift toy world saturation"),
    FISHEYE_STUDIO("Fisheye", "8MM", CameraModeCategory.OPTICAL, 8, "Wide-angle optical barrel dome"),
    DREAMSCAPE("Dreamscape", "DREAM", CameraModeCategory.VISION, 9, "Pastel halo bloom & soft veil"),
    NOIR("Noir", "NOIR", CameraModeCategory.ANALOG, 10, "Deep silver-gelatin monochrome"),
    GLITCH_VISION("Glitch Vision", "RGB", CameraModeCategory.VISION, 11, "Live RGB shift & scan jitter"),
    MIRROR_WORLD("Mirror World", "MIRROR", CameraModeCategory.VISION, 12, "Symmetrical horizontal reflection"),
    DISPOSABLE("Disposable", "DISP 99", CameraModeCategory.ANALOG, 13, "Fixed-lens 99 flash film look"),
    MOTION_BLUR("Motion Blur", "SWEEP", CameraModeCategory.MOTION, 14, "Directional shutter drag smear"),
    STAR_TRAIL("Star Trail", "ASTRO", CameraModeCategory.MOTION, 15, "Deep sky starlight pinpoint curve"),
    SLOW_SHUTTER("Slow Shutter", "1/4s", CameraModeCategory.MOTION, 16, "Silky luminous long-shutter glow"),
    INFRARED_VISION("Infrared", "IR 720", CameraModeCategory.VISION, 17, "Aerochrome crimson foliage shift"),
    THERMAL_VISION("Thermal", "FLIR", CameraModeCategory.VISION, 18, "Live heat-map spectrum palette"),
    KALEIDOSCOPE("Kaleidoscope", "PRISM", CameraModeCategory.VISION, 19, "Six-mirror radial prism symmetry"),
    ANAMORPHIC("Anamorphic", "2.39×", CameraModeCategory.OPTICAL, 20, "Cinema scope bars & blue streak"),
    TILT_SHIFT("Tilt-Shift", "TILT", CameraModeCategory.OPTICAL, 21, "Selective center focus plane blur"),
    CINEMATIC_PORTRAIT("Cine Portrait", "F/1.4", CameraModeCategory.OPTICAL, 22, "Creamy radial bokeh cinema tone"),
    PANO_360("360° Pano", "360°", CameraModeCategory.OPTICAL, 6, "Wide 360° horizontal sweep stitch"),
    VHS_CAMCORDER("VHS Cam", "VHS 94", CameraModeCategory.ANALOG, 23, "Analog tape lines & chroma bleed"),
    SUPER_8("Super 8", "S8MM", CameraModeCategory.ANALOG, 24, "Warm rounded-gate 8mm film reel"),
    MINI_DV("MiniDV", "DV 01", CameraModeCategory.ANALOG, 25, "Early-2000s interlaced DV tape"),
    POLAROID_INSTANT("Polaroid", "SX-70", CameraModeCategory.ANALOG, 26, "Creamy instant print emulation"),
    NIGHT_VISION("Night Vision", "NVG", CameraModeCategory.VISION, 27, "Phosphor green low-light scope");

    val isPanoramaFamily: Boolean
        get() = this == PANORAMA || this == PANO_360
}

enum class AutoCleanupScope(val id: String, val label: String) {
    PHOTOS_AND_VIDEOS("all", "Photos & Videos"),
    PHOTOS_ONLY("photos", "Photos Only"),
    VIDEOS_ONLY("videos", "Videos Only");

    companion object {
        fun fromId(id: String?): AutoCleanupScope = entries.find { it.id == id } ?: PHOTOS_AND_VIDEOS
    }
}

enum class ShootOrientation(
    val id: String,
    val label: String,
    val shortLabel: String,
    val summary: String
) {
    AUTO("auto", "Auto Sensor", "AUTO", "Follows physical device tilt"),
    VERTICAL("vertical", "Vertical", "VERT", "Portrait vertical framing (9:16 / 3:4)"),
    HORIZONTAL("horizontal", "Horizontal", "HORIZ", "Landscape widescreen framing (16:9 / 4:3)");

    companion object {
        fun fromId(id: String?): ShootOrientation = entries.find { it.id == id } ?: AUTO
    }
}

enum class VideoStabilizationMode(
    val id: String,
    val label: String,
    val shortLabel: String,
    val summary: String
) {
    OFF("off", "Off", "OFF", "Raw sensor optical path"),
    STANDARD_EIS("standard_eis", "Standard EIS", "EIS", "Camera2 electronic stabilization"),
    OPTICAL_OIS("optical_ois", "Optical OIS", "OIS", "Hardware lens optical stabilization"),
    CINEMA_HYBRID("cinema_hybrid", "Hybrid EIS+OIS", "HYBRID", "Combined optical + digital smooth"),
    PREVIEW_STABILIZED("preview_stabilized", "Preview Lock", "LOCK", "API 33+ stabilized viewfinder & stream"),
    ACTION_LOCK("action_lock", "Action Ultra", "ULTRA", "Steady horizon margin + max stabilization");

    companion object {
        fun fromId(id: String?): VideoStabilizationMode =
            entries.find { it.id == id } ?: STANDARD_EIS
    }
}

enum class VignetteStyle(val id: String, val label: String) {
    CLASSIC_DARK("classic_dark", "Classic Dark"),
    WARM_AMBER("warm_amber", "Amber Burn"),
    SOFT_WHITE("soft_white", "Soft White"),
    COOL_EDGE("cool_edge", "Cool Edge"),
    OVAL_CINEMA("oval_cinema", "Anamorphic Oval"),
    RADIAL_HALO("radial_halo", "Golden Halo");

    companion object {
        fun fromId(id: String?): VignetteStyle = entries.find { it.id == id } ?: CLASSIC_DARK
    }
}

enum class DustStyle(val id: String, val label: String) {
    NONE("none", "Clean"),
    FINE_SPECKS("fine_specks", "Fine Specks"),
    VINTAGE_HAIRS("vintage_hairs", "Vintage Hairs"),
    HEAVY_ARCHIVE("heavy_archive", "Heavy Archive"),
    DARKROOM_LINT("darkroom_lint", "Darkroom Lint"),
    LIGHT_DUST("light_dust", "Soft Dust");

    companion object {
        fun fromId(id: String?): DustStyle = entries.find { it.id == id } ?: NONE
    }
}

enum class PrinterEffectStyle(val id: String, val label: String, val accentHex: Long) {
    INSTANT_ROLLER("instant_roller", "Instant Roller", 0xFFE6A24C),
    THERMAL_MATRIX("thermal_matrix", "Thermal Matrix", 0xFF60D394),
    DARKROOM_BATH("darkroom_bath", "Darkroom Bath", 0xFFE63946),
    PRISM_LAB("prism_lab", "Prism Lab", 0xFF7B61FF),
    RETRO_PLOTTER("retro_plotter", "Retro Plotter", 0xFF38BDF8),
    HOLO_FOIL("holo_foil", "Holo Foil", 0xFF2EE6D6),
    CYBER_LASER("cyber_laser", "Cyber Laser", 0xFFFF3D9A),
    VAPOR_GLOW("vapor_glow", "Vapor Glow", 0xFFA78BFA);

    companion object {
        fun fromId(id: String?): PrinterEffectStyle = entries.find { it.id == id } ?: INSTANT_ROLLER
    }
}

enum class AspectRatioOption(val label: String, val ratio: Float) {
    RATIO_1_1("1:1", 1f),
    RATIO_4_5("4:5", 4f / 5f),
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_2_3("2:3", 2f / 3f),
    RATIO_9_16("9:16", 9f / 16f),
    RATIO_4_3("4:3", 4f / 3f),
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_1_85_1("1.85:1", 1.85f),
    RATIO_2_00_1("2.00:1", 2.00f),
    RATIO_21_9("21:9", 21f / 9f),
    RATIO_2_35_1("2.35:1", 2.35f),
    RATIO_2_39_1("2.39:1", 2.39f),
    CUSTOM("Custom", 4f / 5f);

    companion object {
        fun fromLabel(label: String): AspectRatioOption = entries.find { it.label == label } ?: RATIO_3_4

        val cinemaPresets: List<AspectRatioOption> = listOf(
            RATIO_2_39_1,
            RATIO_2_35_1,
            RATIO_21_9,
            RATIO_2_00_1,
            RATIO_1_85_1,
            RATIO_16_9,
            RATIO_4_3,
            RATIO_1_1,
            RATIO_4_5,
            RATIO_9_16,
            CUSTOM
        )
    }
}

fun resolveAspectRatio(option: AspectRatioOption, customW: Int = 4, customH: Int = 5): Float {
    return if (option == AspectRatioOption.CUSTOM) {
        (customW.coerceIn(1, 32).toFloat() / customH.coerceIn(1, 32).toFloat()).coerceIn(0.42f, 2.50f)
    } else {
        option.ratio
    }
}

fun aspectRatioDisplayLabel(option: AspectRatioOption, customW: Int = 4, customH: Int = 5): String {
    return if (option == AspectRatioOption.CUSTOM) "${customW.coerceIn(1, 32)}:${customH.coerceIn(1, 32)}"
    else option.label
}

enum class CameraMegapixelOption(val label: String, val megapixels: Float, val summary: String) {
    AUTO_MAX("Auto Max", 0f, "Full native camera sensor resolution"),
    MP_5("5 MP", 5f, "Compact light storage (~2600px)"),
    MP_8("8 MP", 8f, "Balanced everyday prints (~3300px)"),
    MP_12("12 MP", 12f, "Classic flagship clarity (~4032px)"),
    MP_16("16 MP", 16f, "Detailed travel captures (~4640px)"),
    MP_24("24 MP", 24f, "Studio crisp enlargements (~5664px)"),
    MP_48("48 MP", 48f, "Pro sensor pixel budget (~8000px)"),
    MP_50("50 MP", 50f, "Ultra-fine Skylight master (~8160px)"),
    CUSTOM("Custom MP", 12f, "Choose any target from 2 MP to 64 MP");

    companion object {
        fun fromName(name: String?): CameraMegapixelOption =
            entries.find { it.name == name } ?: AUTO_MAX
    }
}

enum class GrainTextureStyle(val id: String, val label: String, val tagline: String) {
    FINE_SILVER("fine_silver", "Fine Silver", "Crisp 100 ISO monochrome grain"),
    MEDIUM_400("medium_400", "Classic 400", "Balanced analog film emulsion"),
    COARSE_3200("coarse_3200", "ISO 3200", "Bold organic pushed-film clumps"),
    CHROMA_FILM("chroma_film", "Color Grain", "Subtle RGB analog dye grain"),
    SOFT_ORGANIC("soft_organic", "Soft Velour", "Shadow-weighted dreamy grain");

    companion object {
        fun fromId(id: String?): GrainTextureStyle = entries.find { it.id == id } ?: FINE_SILVER
    }
}

enum class FlashModeOption(val label: String) {
    OFF("Off"),
    ON("On"),
    AUTO("Auto")
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    S3(3, "3s"),
    S5(5, "5s"),
    S10(10, "10s")
}

enum class GridMode(val label: String) {
    NONE("Off"),
    THIRDS("3×3"),
    GOLDEN("Golden")
}

enum class ExportQuality(val label: String, val jpegQuality: Int, val maxDimension: Int) {
    STANDARD("Standard (90%)", 90, 1600),
    HIGH("High (95%)", 95, 2400),
    LOSSLESS("Master (100%)", 100, 3840)
}

enum class ExportFormat(val label: String, val ext: String, val mime: String, val forcedQuality: Int? = null) {
    JPEG("JPEG High", "jpg", "image/jpeg"),
    JPEG_MAX("JPEG 100%", "jpg", "image/jpeg", forcedQuality = 100),
    WEBP("WebP High", "webp", "image/webp"),
    WEBP_LOSSLESS("WebP Lossless", "webp", "image/webp", forcedQuality = 100),
    PNG("PNG Lossless", "png", "image/png", forcedQuality = 100)
}

enum class ExportResolutionPreset(val label: String, val maxDim: Int) {
    HD_1080("HD · 1440px", 1440),
    QHD_2K("2K · 2048px", 2048),
    UHD_4K("4K · 3840px", 3840),
    UHD_5K("5K · 5120px", 5120),
    CUSTOM("Custom", 2400)
}

enum class FocusModeOption(val label: String, val shortLabel: String) {
    AUTO("Auto Focus", "AF"),
    MACRO("Macro Focus", "MACRO"),
    MANUAL("Manual Focus", "MF")
}

enum class SocialPlatform(val label: String, val packageName: String?) {
    INSTAGRAM("Instagram", "com.instagram.android"),
    WHATSAPP("WhatsApp", "com.whatsapp"),
    X_TWITTER("X", "com.twitter.android"),
    SNAPCHAT("Snapchat", "com.snapchat.android"),
    SYSTEM("More", null)
}

enum class CaptionFontOption(val id: String, val label: String) {
    HANDWRITTEN("caveat", "Handwritten"),
    SERIF("serif", "Editorial"),
    MONO("mono", "Typewriter"),
    SANS("sans", "Modern"),
    FRAUNCES("fraunces", "Fraunces"),
    PLAYFAIR("playfair", "Playfair"),
    BRICOLAGE("bricolage", "Bricolage"),
    FREDOKA("fredoka", "Fredoka"),
    SYNE("syne", "Syne"),
    OUTFIT("outfit", "Outfit"),
    SPACE_GROTESK("space_grotesk", "Grotesk"),
    UNBOUNDED("unbounded", "Unbounded"),
    OSWALD("oswald", "Oswald"),
    BEBAS_NEUE("bebas_neue", "Bebas"),
    CINZEL("cinzel", "Cinzel"),
    BODONI_MODA("bodoni_moda", "Bodoni"),
    RIGHTEOUS("righteous", "Righteous"),
    PERMANENT_MARKER("permanent_marker", "Marker"),
    VT323("vt323", "VT323"),
    SILKSCREEN("silkscreen", "Pixel");

    companion object {
        fun fromId(id: String): CaptionFontOption = entries.find { it.id == id } ?: HANDWRITTEN
    }
}

enum class LightLeakStyle(val id: String, val label: String, val previewHex: Long) {
    NONE("none", "None", 0xFF9E9E9E),
    WARM_EDGE("warm_edge", "Warm Edge", 0xFFFF7630),
    SUNSET_FLARE("sunset_flare", "Sunset Flare", 0xFFFF5E62),
    PASTEL_MIST("pastel_mist", "Pastel Mist", 0xFFECA8D2),
    RETRO_STREAK("retro_streak", "35mm Leak", 0xFFFF8C38),
    CYAN_EDGE("cyan_edge", "Cyan Edge", 0xFF40D2E8),
    RAINBOW_PRISM("rainbow_prism", "Prism Glow", 0xFFFFCA56),
    AMBER_CORNER("amber_corner", "Amber Burn", 0xFFF2A93B),
    CRIMSON_BURN("crimson_burn", "Red Burn", 0xFFE63946),
    GOLDEN_RAY("golden_ray", "Golden Ray", 0xFFFFD166),
    ROSE_HALATION("rose_halation", "Rose Glow", 0xFFFF75A0),
    DOUBLE_EDGE("double_edge", "Dual Edge", 0xFFFF6B35),
    EMERALD_WASH("emerald_wash", "Emerald Mist", 0xFF4ECDC4),
    VINTAGE_STRIPE("vintage_stripe", "Film Burn", 0xFFD96B27);

    companion object {
        fun fromId(id: String): LightLeakStyle = entries.find { it.id == id } ?: NONE
    }
}

data class OverlaySticker(
    val id: String,
    val content: String, // emoji, tag, or custom label
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val imagePath: String? = null
) {
    val isCustomImage: Boolean get() = !imagePath.isNullOrBlank()
}

data class TextOverlayItem(
    val id: String,
    val text: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.78f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val colorHex: Long = 0xFFFFFFFFL,
    val bgColorHex: Long = 0L,
    val fontId: String = CaptionFontOption.HANDWRITTEN.id,
    val isBold: Boolean = true
)

data class PhotoAdjustments(
    val filterId: String = "original",
    val filterIntensity: Float = 0.85f,
    // Core tonal sliders (-1f..1f except 0..1 ones)
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val exposure: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val sharpness: Float = 0f,        // 0..1
    val fade: Float = 0f,             // 0..1
    val vignette: Float = 0f,         // 0..1
    val vignetteStyleId: String = VignetteStyle.CLASSIC_DARK.id,
    val grain: Float = 0f,            // 0..1
    val grainSize: Float = 1f,        // 0.5..2.2
    val grainStyleId: String = GrainTextureStyle.FINE_SILVER.id,
    val blur: Float = 0f,             // 0..1
    val portraitBlur: Float = 0f,     // 0..1 optical center-sharp bokeh depth falloff
    val clarity: Float = 0f,          // -1..1
    val vibrance: Float = 0f,         // -1..1
    val dehaze: Float = 0f,           // 0..1
    val halation: Float = 0f,         // 0..1 warm analog highlight bloom
    val splitWarmth: Float = 0f,      // 0..1 warm highlights tint
    val splitCool: Float = 0f,        // 0..1 cool shadows tint
    // HSL adjustments (-1..1)
    val hslHueShift: Float = 0f,
    val hslSaturationBoost: Float = 0f,
    val hslWarmSat: Float = 0f,
    val hslCoolSat: Float = 0f,
    val hslLuminance: Float = 0f,
    // Tone curve (5 control points Y in 0..1 at X = 0, 0.25, 0.5, 0.75, 1.0)
    val curveBlacks: Float = 0f,
    val curveShadows: Float = 0.25f,
    val curveMidtones: Float = 0.5f,
    val curveHighlights: Float = 0.75f,
    val curveWhites: Float = 1f,
    // Transform & Manual Crop
    val rotationSteps: Int = 0,       // 0..3 (90 deg each)
    val straightenAngle: Float = 0f,  // -25..25 deg
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val cropZoom: Float = 1f,         // 1..2.5
    val cropAspectRatio: Float = 0f,  // 0f = keep capture ratio, >0f = target ratio crop
    val cropLeft: Float = 0f,         // normalized 0..1 manual freeform crop
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    // Frame & style
    val frameStyleId: String = FrameStyle.CLASSIC_POLAROID.id,
    val cornerRadiusDp: Float = 6f,
    val shadowStrength: Float = 0.45f,
    val borderThickness: Float = 1f,  // 0.4..1.8 scale multiplier
    val photoTiltDeg: Float = 0f,     // -10..10 expressive card tilt
    val showDateStamp: Boolean = true,
    val useAmberFilmDate: Boolean = false,
    val showDustOverlay: Boolean = false,
    val dustStyleId: String = DustStyle.NONE.id,
    val lightLeakStyleId: String = LightLeakStyle.NONE.id,
    val lightLeakIntensity: Float = 0.72f,
    val showWatermark: Boolean = false,
    val watermarkText: String = "MEMORIESSS",
    // Caption & text
    val caption: String = "",
    val captionFontId: String = CaptionFontOption.HANDWRITTEN.id,
    val captionColorHex: Long = 0xFF2F2620,
    val stickers: List<OverlaySticker> = emptyList(),
    // Custom photo overlay text (legacy single field + rich multi-layer text overlays)
    val overlayText: String = "",
    val overlayTextY: Float = 0.82f,
    val overlayTextColorHex: Long = 0xFFFFFFFF,
    val textLayers: List<TextOverlayItem> = emptyList(),
    // Motioncore Live Photo burst frames
    val motionFramePaths: List<String> = emptyList(),
    // v3.0 Aestheticplay non-destructive effect stack
    val effectStack: List<EffectStackItem> = emptyList(),
    // Lossless real-time 3D LUT cube (.mlut3d binary path) applied via GPU sampler3D & CPU trilinear
    val lutFilePath: String = "",
    val lutIntensity: Float = 1f
) {
    val hasManualCrop: Boolean
        get() = cropLeft > 0.005f || cropTop > 0.005f || cropRight < 0.995f || cropBottom < 0.995f

    fun effectiveTextLayers(): List<TextOverlayItem> =
        if (textLayers.isNotEmpty()) {
            textLayers
        } else if (overlayText.isNotBlank()) {
            listOf(
                TextOverlayItem(
                    id = "legacy_text",
                    text = overlayText,
                    xFraction = 0.5f,
                    yFraction = overlayTextY.coerceIn(0.06f, 0.94f),
                    scale = 1f,
                    rotationDeg = 0f,
                    colorHex = overlayTextColorHex,
                    bgColorHex = 0x73000000L,
                    fontId = captionFontId,
                    isBold = true
                )
            )
        } else {
            emptyList()
        }

    fun toJson(): String {
        val obj = JSONObject().apply {
            put("filterId", filterId)
            put("filterIntensity", filterIntensity.toDouble())
            put("brightness", brightness.toDouble())
            put("contrast", contrast.toDouble())
            put("saturation", saturation.toDouble())
            put("temperature", temperature.toDouble())
            put("tint", tint.toDouble())
            put("exposure", exposure.toDouble())
            put("highlights", highlights.toDouble())
            put("shadows", shadows.toDouble())
            put("sharpness", sharpness.toDouble())
            put("fade", fade.toDouble())
            put("vignette", vignette.toDouble())
            put("vignetteStyleId", vignetteStyleId)
            put("grain", grain.toDouble())
            put("grainSize", grainSize.toDouble())
            put("grainStyleId", grainStyleId)
            put("blur", blur.toDouble())
            if (portraitBlur > 0.001f) put("portraitBlur", portraitBlur.toDouble())
            put("clarity", clarity.toDouble())
            put("vibrance", vibrance.toDouble())
            put("dehaze", dehaze.toDouble())
            put("halation", halation.toDouble())
            put("splitWarmth", splitWarmth.toDouble())
            put("splitCool", splitCool.toDouble())
            put("hslHueShift", hslHueShift.toDouble())
            put("hslSaturationBoost", hslSaturationBoost.toDouble())
            put("hslWarmSat", hslWarmSat.toDouble())
            put("hslCoolSat", hslCoolSat.toDouble())
            put("hslLuminance", hslLuminance.toDouble())
            put("curveBlacks", curveBlacks.toDouble())
            put("curveShadows", curveShadows.toDouble())
            put("curveMidtones", curveMidtones.toDouble())
            put("curveHighlights", curveHighlights.toDouble())
            put("curveWhites", curveWhites.toDouble())
            put("rotationSteps", rotationSteps)
            put("straightenAngle", straightenAngle.toDouble())
            put("flipHorizontal", flipHorizontal)
            put("flipVertical", flipVertical)
            put("cropZoom", cropZoom.toDouble())
            put("cropAspectRatio", cropAspectRatio.toDouble())
            put("cropLeft", cropLeft.toDouble())
            put("cropTop", cropTop.toDouble())
            put("cropRight", cropRight.toDouble())
            put("cropBottom", cropBottom.toDouble())
            put("frameStyleId", frameStyleId)
            put("cornerRadiusDp", cornerRadiusDp.toDouble())
            put("shadowStrength", shadowStrength.toDouble())
            put("borderThickness", borderThickness.toDouble())
            put("photoTiltDeg", photoTiltDeg.toDouble())
            put("showDateStamp", showDateStamp)
            put("useAmberFilmDate", useAmberFilmDate)
            put("showDustOverlay", showDustOverlay)
            put("dustStyleId", dustStyleId)
            put("lightLeakStyleId", lightLeakStyleId)
            put("lightLeakIntensity", lightLeakIntensity.toDouble())
            put("showWatermark", showWatermark)
            put("watermarkText", watermarkText)
            put("caption", caption)
            put("captionFontId", captionFontId)
            put("captionColorHex", captionColorHex)
            put("overlayText", overlayText)
            put("overlayTextY", overlayTextY.toDouble())
            put("overlayTextColorHex", overlayTextColorHex)
            val motionArr = JSONArray()
            motionFramePaths.forEach { motionArr.put(it) }
            put("motionFramePaths", motionArr)
            val arr = JSONArray()
            stickers.forEach { st ->
                arr.put(JSONObject().apply {
                    put("id", st.id)
                    put("content", st.content)
                    put("x", st.xFraction.toDouble())
                    put("y", st.yFraction.toDouble())
                    put("scale", st.scale.toDouble())
                    put("rot", st.rotationDeg.toDouble())
                    if (!st.imagePath.isNullOrBlank()) put("imagePath", st.imagePath)
                })
            }
            put("stickers", arr)
            val txtArr = JSONArray()
            textLayers.forEach { tl ->
                txtArr.put(JSONObject().apply {
                    put("id", tl.id)
                    put("text", tl.text)
                    put("x", tl.xFraction.toDouble())
                    put("y", tl.yFraction.toDouble())
                    put("scale", tl.scale.toDouble())
                    put("rot", tl.rotationDeg.toDouble())
                    put("colorHex", tl.colorHex)
                    put("bgColorHex", tl.bgColorHex)
                    put("fontId", tl.fontId)
                    put("isBold", tl.isBold)
                })
            }
            put("textLayers", txtArr)
            if (effectStack.isNotEmpty()) {
                put("effectStack", EffectStackItem.listToJsonArray(effectStack))
            }
            if (lutFilePath.isNotBlank()) {
                put("lutFilePath", lutFilePath)
                put("lutIntensity", lutIntensity.toDouble())
            }
        }
        return obj.toString()
    }

    companion object {
        fun fromJson(json: String?): PhotoAdjustments {
            if (json.isNullOrBlank()) return PhotoAdjustments()
            return try {
                val obj = JSONObject(json)
                val stickerList = mutableListOf<OverlaySticker>()
                val arr = obj.optJSONArray("stickers")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.getJSONObject(i)
                        val rawImg = s.optString("imagePath", "").ifBlank { null }
                        stickerList.add(
                            OverlaySticker(
                                id = s.optString("id", "s_$i"),
                                content = s.optString("content", "✨"),
                                xFraction = s.optDouble("x", 0.5).toFloat(),
                                yFraction = s.optDouble("y", 0.5).toFloat(),
                                scale = s.optDouble("scale", 1.0).toFloat(),
                                rotationDeg = s.optDouble("rot", 0.0).toFloat(),
                                imagePath = rawImg
                            )
                        )
                    }
                }
                val textLayerList = mutableListOf<TextOverlayItem>()
                val txtArr = obj.optJSONArray("textLayers")
                if (txtArr != null) {
                    for (i in 0 until txtArr.length()) {
                        val t = txtArr.getJSONObject(i)
                        textLayerList.add(
                            TextOverlayItem(
                                id = t.optString("id", "t_$i"),
                                text = t.optString("text", ""),
                                xFraction = t.optDouble("x", 0.5).toFloat(),
                                yFraction = t.optDouble("y", 0.78).toFloat(),
                                scale = t.optDouble("scale", 1.0).toFloat(),
                                rotationDeg = t.optDouble("rot", 0.0).toFloat(),
                                colorHex = t.optLong("colorHex", 0xFFFFFFFFL),
                                bgColorHex = t.optLong("bgColorHex", 0L),
                                fontId = t.optString("fontId", CaptionFontOption.HANDWRITTEN.id),
                                isBold = t.optBoolean("isBold", true)
                            )
                        )
                    }
                }
                val motionFrames = mutableListOf<String>()
                val mArr = obj.optJSONArray("motionFramePaths")
                if (mArr != null) {
                    for (i in 0 until mArr.length()) {
                        val p = mArr.optString(i, "")
                        if (p.isNotBlank()) motionFrames.add(p)
                    }
                }
                val rawShowDust = obj.optBoolean("showDustOverlay", false)
                val rawDustId = obj.optString(
                    "dustStyleId",
                    if (rawShowDust) DustStyle.FINE_SPECKS.id else DustStyle.NONE.id
                )
                val rawLeft = obj.optDouble("cropLeft", 0.0).toFloat().coerceIn(0f, 0.85f)
                val rawTop = obj.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.85f)
                val rawRight = obj.optDouble("cropRight", 1.0).toFloat().coerceIn((rawLeft + 0.1f).coerceAtMost(1f), 1f)
                val rawBottom = obj.optDouble("cropBottom", 1.0).toFloat().coerceIn((rawTop + 0.1f).coerceAtMost(1f), 1f)
                PhotoAdjustments(
                    filterId = obj.optString("filterId", "original"),
                    filterIntensity = obj.optDouble("filterIntensity", 0.85).toFloat(),
                    brightness = obj.optDouble("brightness", 0.0).toFloat(),
                    contrast = obj.optDouble("contrast", 0.0).toFloat(),
                    saturation = obj.optDouble("saturation", 0.0).toFloat(),
                    temperature = obj.optDouble("temperature", 0.0).toFloat(),
                    tint = obj.optDouble("tint", 0.0).toFloat(),
                    exposure = obj.optDouble("exposure", 0.0).toFloat(),
                    highlights = obj.optDouble("highlights", 0.0).toFloat(),
                    shadows = obj.optDouble("shadows", 0.0).toFloat(),
                    sharpness = obj.optDouble("sharpness", 0.0).toFloat(),
                    fade = obj.optDouble("fade", 0.0).toFloat(),
                    vignette = obj.optDouble("vignette", 0.0).toFloat(),
                    vignetteStyleId = obj.optString("vignetteStyleId", VignetteStyle.CLASSIC_DARK.id),
                    grain = obj.optDouble("grain", 0.0).toFloat(),
                    grainSize = obj.optDouble("grainSize", 1.0).toFloat(),
                    grainStyleId = obj.optString("grainStyleId", GrainTextureStyle.FINE_SILVER.id),
                    blur = obj.optDouble("blur", 0.0).toFloat(),
                    portraitBlur = obj.optDouble("portraitBlur", 0.0).toFloat().coerceIn(0f, 1f),
                    clarity = obj.optDouble("clarity", 0.0).toFloat(),
                    vibrance = obj.optDouble("vibrance", 0.0).toFloat(),
                    dehaze = obj.optDouble("dehaze", 0.0).toFloat(),
                    halation = obj.optDouble("halation", 0.0).toFloat(),
                    splitWarmth = obj.optDouble("splitWarmth", 0.0).toFloat(),
                    splitCool = obj.optDouble("splitCool", 0.0).toFloat(),
                    hslHueShift = obj.optDouble("hslHueShift", 0.0).toFloat(),
                    hslSaturationBoost = obj.optDouble("hslSaturationBoost", 0.0).toFloat(),
                    hslWarmSat = obj.optDouble("hslWarmSat", 0.0).toFloat(),
                    hslCoolSat = obj.optDouble("hslCoolSat", 0.0).toFloat(),
                    hslLuminance = obj.optDouble("hslLuminance", 0.0).toFloat(),
                    curveBlacks = obj.optDouble("curveBlacks", 0.0).toFloat(),
                    curveShadows = obj.optDouble("curveShadows", 0.25).toFloat(),
                    curveMidtones = obj.optDouble("curveMidtones", 0.5).toFloat(),
                    curveHighlights = obj.optDouble("curveHighlights", 0.75).toFloat(),
                    curveWhites = obj.optDouble("curveWhites", 1.0).toFloat(),
                    rotationSteps = obj.optInt("rotationSteps", 0),
                    straightenAngle = obj.optDouble("straightenAngle", 0.0).toFloat(),
                    flipHorizontal = obj.optBoolean("flipHorizontal", false),
                    flipVertical = obj.optBoolean("flipVertical", false),
                    cropZoom = obj.optDouble("cropZoom", 1.0).toFloat(),
                    cropAspectRatio = obj.optDouble("cropAspectRatio", 0.0).toFloat(),
                    cropLeft = rawLeft,
                    cropTop = rawTop,
                    cropRight = rawRight,
                    cropBottom = rawBottom,
                    frameStyleId = obj.optString("frameStyleId", FrameStyle.CLASSIC_POLAROID.id),
                    cornerRadiusDp = obj.optDouble("cornerRadiusDp", 6.0).toFloat(),
                    shadowStrength = obj.optDouble("shadowStrength", 0.45).toFloat(),
                    borderThickness = obj.optDouble("borderThickness", 1.0).toFloat(),
                    photoTiltDeg = obj.optDouble("photoTiltDeg", 0.0).toFloat(),
                    showDateStamp = obj.optBoolean("showDateStamp", true),
                    useAmberFilmDate = obj.optBoolean("useAmberFilmDate", false),
                    showDustOverlay = rawShowDust || rawDustId != DustStyle.NONE.id,
                    dustStyleId = rawDustId,
                    lightLeakStyleId = obj.optString("lightLeakStyleId", LightLeakStyle.NONE.id),
                    lightLeakIntensity = obj.optDouble("lightLeakIntensity", 0.72).toFloat(),
                    showWatermark = obj.optBoolean("showWatermark", false),
                    watermarkText = obj.optString("watermarkText", "MEMORIESSS"),
                    caption = obj.optString("caption", ""),
                    captionFontId = obj.optString("captionFontId", CaptionFontOption.HANDWRITTEN.id),
                    captionColorHex = obj.optLong("captionColorHex", 0xFF2F2620),
                    stickers = stickerList,
                    overlayText = obj.optString("overlayText", ""),
                    overlayTextY = obj.optDouble("overlayTextY", 0.82).toFloat(),
                    overlayTextColorHex = obj.optLong("overlayTextColorHex", 0xFFFFFFFF),
                    textLayers = textLayerList,
                    motionFramePaths = motionFrames,
                    effectStack = EffectStackItem.listFromJsonArray(obj.optJSONArray("effectStack")),
                    lutFilePath = obj.optString("lutFilePath", ""),
                    lutIntensity = obj.optDouble("lutIntensity", 1.0).toFloat().coerceIn(0f, 1f)
                )
            } catch (_: Exception) {
                PhotoAdjustments()
            }
        }
    }
}

/**
 * Reusable quick-access saved camera, resolution, sharpening, grain, and export setups.
 */
data class SavedSettingsProfile(
    val id: String,
    val name: String,
    val aspectRatioLabel: String = AspectRatioOption.RATIO_3_4.label,
    val customAspectW: Int = 4,
    val customAspectH: Int = 5,
    val megapixelName: String = CameraMegapixelOption.AUTO_MAX.name,
    val customCameraMp: Float = 12f,
    val exportFormatName: String = ExportFormat.JPEG.name,
    val exportQualityName: String = ExportQuality.HIGH.name,
    val exportResolutionName: String = ExportResolutionPreset.QHD_2K.name,
    val customExportMaxDim: Int = 2400,
    val filterId: String = "kodak_gold",
    val filterIntensity: Float = 0.85f,
    val sharpness: Float = 0f,
    val grain: Float = 0f,
    val grainStyleId: String = GrainTextureStyle.FINE_SILVER.id,
    val grainSize: Float = 1f,
    val frameStyleId: String = FrameStyle.CLASSIC_POLAROID.id,
    val timerSeconds: Int = 0,
    val gridName: String = GridMode.THIRDS.name,
    val flashName: String = FlashModeOption.AUTO.name,
    val focusName: String = FocusModeOption.AUTO.name
) {
    fun summaryLine(): String {
        val ratioOpt = AspectRatioOption.fromLabel(aspectRatioLabel)
        val ratioStr = aspectRatioDisplayLabel(ratioOpt, customAspectW, customAspectH)
        val mpOpt = CameraMegapixelOption.fromName(megapixelName)
        val mpStr = when (mpOpt) {
            CameraMegapixelOption.AUTO_MAX -> "Max MP"
            CameraMegapixelOption.CUSTOM -> "${customCameraMp.toInt()}MP"
            else -> mpOpt.label.replace(" ", "")
        }
        val fmt = runCatching { ExportFormat.valueOf(exportFormatName) }.getOrDefault(ExportFormat.JPEG)
        val extras = buildList {
            if (sharpness > 0.05f) add("Sharp ${(sharpness * 100).toInt()}%")
            if (grain > 0.05f) add("Grain ${(grain * 100).toInt()}%")
        }
        return listOf(ratioStr, mpStr, fmt.label).plus(extras).joinToString(" · ")
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("aspectRatioLabel", aspectRatioLabel)
        put("customAspectW", customAspectW)
        put("customAspectH", customAspectH)
        put("megapixelName", megapixelName)
        put("customCameraMp", customCameraMp.toDouble())
        put("exportFormatName", exportFormatName)
        put("exportQualityName", exportQualityName)
        put("exportResolutionName", exportResolutionName)
        put("customExportMaxDim", customExportMaxDim)
        put("filterId", filterId)
        put("filterIntensity", filterIntensity.toDouble())
        put("sharpness", sharpness.toDouble())
        put("grain", grain.toDouble())
        put("grainStyleId", grainStyleId)
        put("grainSize", grainSize.toDouble())
        put("frameStyleId", frameStyleId)
        put("timerSeconds", timerSeconds)
        put("gridName", gridName)
        put("flashName", flashName)
        put("focusName", focusName)
    }

    companion object {
        fun fromJson(obj: JSONObject): SavedSettingsProfile = SavedSettingsProfile(
            id = obj.optString("id", "p_${System.currentTimeMillis()}"),
            name = obj.optString("name", "Custom Setup"),
            aspectRatioLabel = obj.optString("aspectRatioLabel", AspectRatioOption.RATIO_3_4.label),
            customAspectW = obj.optInt("customAspectW", 4).coerceIn(1, 32),
            customAspectH = obj.optInt("customAspectH", 5).coerceIn(1, 32),
            megapixelName = obj.optString("megapixelName", CameraMegapixelOption.AUTO_MAX.name),
            customCameraMp = obj.optDouble("customCameraMp", 12.0).toFloat().coerceIn(2f, 64f),
            exportFormatName = obj.optString("exportFormatName", ExportFormat.JPEG.name),
            exportQualityName = obj.optString("exportQualityName", ExportQuality.HIGH.name),
            exportResolutionName = obj.optString("exportResolutionName", ExportResolutionPreset.QHD_2K.name),
            customExportMaxDim = obj.optInt("customExportMaxDim", 2400).coerceIn(720, 6144),
            filterId = obj.optString("filterId", "kodak_gold"),
            filterIntensity = obj.optDouble("filterIntensity", 0.85).toFloat().coerceIn(0f, 1f),
            sharpness = obj.optDouble("sharpness", 0.0).toFloat().coerceIn(0f, 1f),
            grain = obj.optDouble("grain", 0.0).toFloat().coerceIn(0f, 1f),
            grainStyleId = obj.optString("grainStyleId", GrainTextureStyle.FINE_SILVER.id),
            grainSize = obj.optDouble("grainSize", 1.0).toFloat().coerceIn(0.5f, 2.2f),
            frameStyleId = obj.optString("frameStyleId", FrameStyle.CLASSIC_POLAROID.id),
            timerSeconds = obj.optInt("timerSeconds", 0),
            gridName = obj.optString("gridName", GridMode.THIRDS.name),
            flashName = obj.optString("flashName", FlashModeOption.AUTO.name),
            focusName = obj.optString("focusName", FocusModeOption.AUTO.name)
        )

        fun listToJson(list: List<SavedSettingsProfile>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJson(json: String?): List<SavedSettingsProfile> {
            if (json.isNullOrBlank()) return defaultStarters()
            return try {
                val arr = JSONArray(json)
                val out = mutableListOf<SavedSettingsProfile>()
                for (i in 0 until arr.length()) {
                    out.add(fromJson(arr.getJSONObject(i)))
                }
                out
            } catch (_: Exception) {
                defaultStarters()
            }
        }

        fun defaultStarters(): List<SavedSettingsProfile> = listOf(
            SavedSettingsProfile(
                id = "starter_skylight_crisp",
                name = "Skylight Crisp 4:5",
                aspectRatioLabel = AspectRatioOption.RATIO_4_5.label,
                megapixelName = CameraMegapixelOption.MP_24.name,
                exportFormatName = ExportFormat.JPEG_MAX.name,
                exportQualityName = ExportQuality.LOSSLESS.name,
                exportResolutionName = ExportResolutionPreset.UHD_4K.name,
                filterId = "kodak_gold",
                filterIntensity = 0.85f,
                sharpness = 0.32f,
                grain = 0.08f,
                grainStyleId = GrainTextureStyle.FINE_SILVER.id,
                frameStyleId = FrameStyle.CLASSIC_POLAROID.id
            ),
            SavedSettingsProfile(
                id = "starter_35mm_grain",
                name = "35mm Analog 2:3",
                aspectRatioLabel = AspectRatioOption.RATIO_2_3.label,
                megapixelName = CameraMegapixelOption.MP_12.name,
                exportFormatName = ExportFormat.WEBP_LOSSLESS.name,
                exportQualityName = ExportQuality.HIGH.name,
                exportResolutionName = ExportResolutionPreset.QHD_2K.name,
                filterId = "portra",
                filterIntensity = 0.90f,
                sharpness = 0.14f,
                grain = 0.38f,
                grainStyleId = GrainTextureStyle.COARSE_3200.id,
                grainSize = 1.35f,
                frameStyleId = FrameStyle.FILM_STRIP.id
            ),
            SavedSettingsProfile(
                id = "starter_pro_5k",
                name = "5K Clean Master",
                aspectRatioLabel = AspectRatioOption.RATIO_3_4.label,
                megapixelName = CameraMegapixelOption.MP_50.name,
                exportFormatName = ExportFormat.PNG.name,
                exportQualityName = ExportQuality.LOSSLESS.name,
                exportResolutionName = ExportResolutionPreset.UHD_5K.name,
                filterId = "original",
                filterIntensity = 1.0f,
                sharpness = 0.42f,
                grain = 0.0f,
                frameStyleId = FrameStyle.BORDERLESS.id
            )
        )

        fun defaultStarterJson(): String = listToJson(defaultStarters())
    }
}

data class ExifMetadata(
    val cameraModel: String = "Memoriesss Instant",
    val aperture: String = "f/2.0",
    val shutterSpeed: String = "1/125s",
    val iso: String = "ISO 400",
    val focalLength: String = "28mm",
    val dimensions: String = "—",
    val dateTaken: String = "—",
    val fileSize: String = "—"
)

enum class MemorySortOption(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    CAPTION_AZ("Caption A–Z"),
    FAVORITES_FIRST("Favorites")
}

enum class GalleryLayoutMode {
    GRID,
    TIMELINE,
    HOOKS
}
