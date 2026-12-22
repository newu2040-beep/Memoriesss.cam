package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class MemoriesssThemeId(
    val title: String,
    val subtitle: String,
    val swatchPrimary: Color,
    val swatchSecondary: Color,
    val swatchSurface: Color,
    val isDarkSwatch: Boolean = false,
    val paradigmTag: String? = null
) {
    SKYLIGHT("Skylight", "Signature azure & apricot", SkylightPrimary, SkylightSecondary, SkylightBgLight),
    TANGERINE_POP("Tangerine Pop", "Sunset citrus & coral berry", TangerinePrimary, TangerineSecondary, TangerineBgLight),
    LAVENDER_FIZZ("Lavender Fizz", "Iris violet & peach soda", LavenderPrimary, LavenderSecondary, LavenderBgLight),
    MATCHA_BERRY("Matcha Berry", "Fresh matcha & mulberry pop", MatchaPrimary, MatchaSecondary, MatchaBgLight),
    COBALT_ELECTRIC("Cobalt Pop", "Google expressive cobalt & mint", CobaltPrimary, CobaltSecondary, CobaltBgLight),
    CITRUS_LIME("Citrus Lime", "Zesty lime & mango glow", CitrusPrimary, CitrusSecondary, CitrusBgLight),
    SOFT_PASTEL("Soft Pastel", "Dreamy rounded blush & cream", PastelPrimary, PastelSecondary, PastelBgLight),
    VINTAGE_FILM("Vintage Film", "Warm espresso & Kodak amber", VintagePrimary, VintageSecondary, VintageBgLight),
    MINIMAL_WHITE("Minimal White", "Clean gallery studio crispness", MinimalPrimary, MinimalSecondary, MinimalBgLight),
    MIDNIGHT("Midnight", "Obsidian slate & tungsten glow", MidnightPrimary, MidnightSecondary, MidnightBgDark, isDarkSwatch = true),
    SAKURA("Sakura", "Petal blush & soft matcha", SakuraPrimary, SakuraSecondary, SakuraBgLight),
    FOREST("Forest", "Muted sage & cedar parchment", ForestPrimary, ForestSecondary, ForestBgLight),
    CLASSIC_CAMERA("Classic Camera", "Leathered steel & shutter red", ClassicPrimary, ClassicSecondary, ClassicBgDark, isDarkSwatch = true),
    OCEAN_GLOW("Ocean Glow", "Lagoon teal & reef coral", OceanPrimary, OceanSecondary, OceanBgLight),
    AMETHYST_NEON("Amethyst Neon", "Royal iris & electric magenta", AmethystPrimary, AmethystSecondary, AmethystBgLight),
    MOCHA_CREAM("Mocha Cream", "Roast cocoa & warm caramel", MochaPrimary, MochaSecondary, MochaBgLight),
    NEON_NOIR("Neon Noir", "OLED charcoal & acid cyan", NeonNoirPrimary, NeonNoirSecondary, NeonNoirBgDark, isDarkSwatch = true),
    PRO_MASTER("Pro Master", "Fuji · Kodak · Canon · Sony HUD", ProMasterPrimary, ProMasterSecondary, ProMasterBgDark, isDarkSwatch = true, paradigmTag = "PRO UI"),
    RANGEFINDER_CLASSIC("Rangefinder", "Brass, leatherette & frame counter", RangefinderPrimary, RangefinderTertiary, RangefinderBgLight, paradigmTag = "CLASSIC UI"),
    NEUMORPHIC_SOFT("Neumorphic", "Soft dual-shadow clay controls", NeumorphicPrimary, NeumorphicSecondary, NeumorphicBgLight, paradigmTag = "NEUMORPHIC"),
    RETRO_CAMCORDER("Retro 90s", "CRT camcorder OSD & hard shadows", RetroPrimary, RetroSecondary, RetroBgLight, paradigmTag = "RETRO UI"),
    ELITE_ROYAL_INDIGO("Elite Indigo", "Flagship royal indigo & coral rose", EliteIndigoPrimary, EliteIndigoSecondary, EliteIndigoBgLight, paradigmTag = "ELITE YOU"),
    EMERALD_GLASS("Emerald Glass", "Botanical jade & aurora seafoam", EmeraldGlassPrimary, EmeraldGlassSecondary, EmeraldGlassBgLight, paradigmTag = "ELITE YOU"),
    CRIMSON_VELVET("Crimson Velvet", "Cinema carmine & amber glow", CrimsonVelvetPrimary, CrimsonVelvetSecondary, CrimsonVelvetBgDark, isDarkSwatch = true, paradigmTag = "ELITE YOU"),
    SOLAR_GOLD("Solar Gold", "Saffron bronze & warm tungsten", SolarGoldPrimary, SolarGoldSecondary, SolarGoldBgLight, paradigmTag = "ELITE YOU"),
    ARCTIC_COBALT("Arctic Cobalt", "Sapphire ice & electric cyan", ArcticCobaltPrimary, ArcticCobaltSecondary, ArcticCobaltBgDark, isDarkSwatch = true, paradigmTag = "ELITE YOU")
}

enum class CameraUiParadigm(val badge: String) {
    EXPRESSIVE("M3"),
    PRO_SYSTEM("PRO UI"),
    CLASSIC_VINTAGE("CLASSIC UI"),
    NEUMORPHIC_SOFT("NEUMORPHIC"),
    RETRO_PIXEL("RETRO UI")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
data class MemoriesssStyleSpec(
    val themeId: MemoriesssThemeId,
    val cardCorner: Dp,
    val chipCorner: Dp,
    val cardBorderWidth: Dp,
    val shutterRingColor: Color,
    val shutterInnerColor: Color,
    val shutterAccentColor: Color,
    val displayFont: FontFamily,
    val labelFont: FontFamily,
    val polaroidDefaultBg: Color,
    val filmAccentLabel: String,
    val uiParadigm: CameraUiParadigm = CameraUiParadigm.EXPRESSIVE
)

val LocalMemoriesssStyle = staticCompositionLocalOf {
    MemoriesssStyleSpec(
        themeId = MemoriesssThemeId.SKYLIGHT,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color.White,
        shutterInnerColor = Color.White,
        shutterAccentColor = SkylightPrimary,
        displayFont = OutfitFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFFAFCFF),
        filmAccentLabel = "SKY 200"
    )
}

/**
 * Material 3 Expressive Motion Scheme Tokens (m3.material.io/styles/motion).
 * Spatial springs intentionally overshoot subtly for playful, tactile physics.
 * Effects springs are critically damped for crisp alpha/color/elevation shifts.
 */
object MemoriesssMotion {
    // Spatial — lively overshoot for floating, morphing, and playful M3 Expressive motion
    fun <T> spatialFast(): SpringSpec<T> = spring(dampingRatio = 0.54f, stiffness = 780f)
    fun <T> spatialDefault(): SpringSpec<T> = spring(dampingRatio = 0.58f, stiffness = 360f)
    fun <T> spatialSlow(): SpringSpec<T> = spring(dampingRatio = 0.66f, stiffness = 175f)
    fun <T> spatialBouncy(): SpringSpec<T> = spring(dampingRatio = 0.44f, stiffness = 420f)

    // Effects — crisp critically damped color, alpha, and elevation shifts
    fun <T> effectsFast(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 1350f)
    fun <T> effectsDefault(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 520f)

    val SlideSpring: SpringSpec<IntOffset> = spring(dampingRatio = 0.68f, stiffness = 340f)
    val ExpressiveSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 360f)
    val SnappyDpSpring = spring<Dp>(dampingRatio = 0.54f, stiffness = 480f)
}

val MemoriesssThemeSpec: MemoriesssStyleSpec
    @Composable
    @ReadOnlyComposable
    get() = LocalMemoriesssStyle.current

private fun ColorScheme.withMemoriesssTonalRoles(
    containerLowest: Color,
    containerLow: Color,
    container: Color,
    containerHigh: Color,
    containerHighest: Color,
    onTertiaryColor: Color,
    tertiaryCont: Color,
    onTertiaryCont: Color,
    invSurface: Color,
    invOnSurface: Color,
    invPrimary: Color
): ColorScheme = copy(
    surfaceTint = primary,
    surfaceContainerLowest = containerLowest,
    surfaceContainerLow = containerLow,
    surfaceContainer = container,
    surfaceContainerHigh = containerHigh,
    surfaceContainerHighest = containerHighest,
    onTertiary = onTertiaryColor,
    tertiaryContainer = tertiaryCont,
    onTertiaryContainer = onTertiaryCont,
    inverseSurface = invSurface,
    inverseOnSurface = invOnSurface,
    inversePrimary = invPrimary
)

private fun buildColorScheme(id: MemoriesssThemeId, dark: Boolean): ColorScheme = when (id) {
    MemoriesssThemeId.SKYLIGHT -> if (dark) darkColorScheme(
        primary = Color(0xFF9AC9FF),
        onPrimary = Color(0xFF002F65),
        primaryContainer = Color(0xFF0B4696),
        onPrimaryContainer = Color(0xFFD6E9FF),
        secondary = Color(0xFFFFB48F),
        onSecondary = Color(0xFF4F1D04),
        secondaryContainer = Color(0xFF702D0B),
        onSecondaryContainer = Color(0xFFFFDFD1),
        tertiary = Color(0xFFF6CB62),
        background = SkylightBgDark,
        onBackground = Color(0xFFE8F1FC),
        surface = SkylightSurfaceDark,
        onSurface = Color(0xFFE8F1FC),
        surfaceVariant = SkylightSurfaceVarDark,
        onSurfaceVariant = Color(0xFFB3C7E0),
        outline = Color(0xFF4D6682),
        outlineVariant = Color(0xFF283B52)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF080E18),
        containerLow = Color(0xFF111C2B),
        container = Color(0xFF16253A),
        containerHigh = Color(0xFF1E304A),
        containerHighest = Color(0xFF273C5C),
        onTertiaryColor = Color(0xFF3A2800),
        tertiaryCont = Color(0xFF563D00),
        onTertiaryCont = Color(0xFFFFE5A6),
        invSurface = Color(0xFFE8F1FC),
        invOnSurface = Color(0xFF142030),
        invPrimary = SkylightPrimary
    ) else lightColorScheme(
        primary = SkylightPrimary,
        onPrimary = Color.White,
        primaryContainer = SkylightPrimaryContainer,
        onPrimaryContainer = Color(0xFF002B61),
        secondary = SkylightSecondary,
        onSecondary = Color.White,
        secondaryContainer = SkylightSecondaryContainer,
        onSecondaryContainer = Color(0xFF4C1B04),
        tertiary = SkylightTertiary,
        background = SkylightBgLight,
        onBackground = Color(0xFF0E1B2C),
        surface = SkylightSurfaceLight,
        onSurface = Color(0xFF0E1B2C),
        surfaceVariant = SkylightSurfaceVarLight,
        onSurfaceVariant = Color(0xFF435975),
        outline = Color(0xFFAEC3DF),
        outlineVariant = Color(0xFFD6E4F5)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF0F6FF),
        containerLow = Color(0xFFEEF5FF),
        container = Color(0xFFE2EEFF),
        containerHigh = Color(0xFFD5E6FF),
        containerHighest = Color(0xFFC6DCFF),
        onTertiaryColor = Color(0xFF2F2000),
        tertiaryCont = Color(0xFFFFECBB),
        onTertiaryCont = Color(0xFF3E2B00),
        invSurface = Color(0xFF142235),
        invOnSurface = Color(0xFFF0F6FF),
        invPrimary = Color(0xFF9AC9FF)
    )

    MemoriesssThemeId.TANGERINE_POP -> if (dark) darkColorScheme(
        primary = Color(0xFFFFB496),
        onPrimary = Color(0xFF521800),
        primaryContainer = Color(0xFF7A2806),
        onPrimaryContainer = Color(0xFFFFDFD2),
        secondary = Color(0xFFFFACC7),
        onSecondary = Color(0xFF520B2B),
        secondaryContainer = Color(0xFF751942),
        onSecondaryContainer = Color(0xFFFFDCE8),
        tertiary = Color(0xFFF3CE6D),
        background = TangerineBgDark,
        onBackground = Color(0xFFFCEEE6),
        surface = TangerineSurfaceDark,
        onSurface = Color(0xFFFCEEE6),
        surfaceVariant = TangerineSurfaceVarDark,
        onSurfaceVariant = Color(0xFFDCC0B0),
        outline = Color(0xFF785848),
        outlineVariant = Color(0xFF483126)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF150C08),
        containerLow = Color(0xFF251710),
        container = Color(0xFF2F1E16),
        containerHigh = Color(0xFF3B271D),
        containerHighest = Color(0xFF483125),
        onTertiaryColor = Color(0xFF3B2900),
        tertiaryCont = Color(0xFF583F00),
        onTertiaryCont = Color(0xFFFFE59D),
        invSurface = Color(0xFFFCEEE6),
        invOnSurface = Color(0xFF2B1B13),
        invPrimary = TangerinePrimary
    ) else lightColorScheme(
        primary = TangerinePrimary,
        onPrimary = Color.White,
        primaryContainer = TangerinePrimaryContainer,
        onPrimaryContainer = Color(0xFF4C1600),
        secondary = TangerineSecondary,
        onSecondary = Color.White,
        secondaryContainer = TangerineSecondaryContainer,
        onSecondaryContainer = Color(0xFF4C0926),
        tertiary = TangerineTertiary,
        background = TangerineBgLight,
        onBackground = Color(0xFF2E170B),
        surface = TangerineSurfaceLight,
        onSurface = Color(0xFF2E170B),
        surfaceVariant = TangerineSurfaceVarLight,
        onSurfaceVariant = Color(0xFF7A5340),
        outline = Color(0xFFDABBA9),
        outlineVariant = Color(0xFFF3DDD0)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFFF3E9),
        containerLow = Color(0xFFFFF2E8),
        container = Color(0xFFFEE7D8),
        containerHigh = Color(0xFFFCDCC7),
        containerHighest = Color(0xFFF9D0B6),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFFFF0C2),
        onTertiaryCont = Color(0xFF402C00),
        invSurface = Color(0xFF351D11),
        invOnSurface = Color(0xFFFFF3EC),
        invPrimary = Color(0xFFFFB496)
    )

    MemoriesssThemeId.LAVENDER_FIZZ -> if (dark) darkColorScheme(
        primary = Color(0xFFCBBFFF),
        onPrimary = Color(0xFF2D128A),
        primaryContainer = Color(0xFF4524BD),
        onPrimaryContainer = Color(0xFFEAE5FF),
        secondary = Color(0xFFFFB0CE),
        onSecondary = Color(0xFF560E30),
        secondaryContainer = Color(0xFF7A1E48),
        onSecondaryContainer = Color(0xFFFFDCE9),
        tertiary = Color(0xFF7CE6C6),
        background = LavenderBgDark,
        onBackground = Color(0xFFEEEAFF),
        surface = LavenderSurfaceDark,
        onSurface = Color(0xFFEEEAFF),
        surfaceVariant = LavenderSurfaceVarDark,
        onSurfaceVariant = Color(0xFFC5BBE3),
        outline = Color(0xFF5E5385),
        outlineVariant = Color(0xFF362E54)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0E0B1C),
        containerLow = Color(0xFF19152E),
        container = Color(0xFF211C3B),
        containerHigh = Color(0xFF2A244A),
        containerHighest = Color(0xFF342D5C),
        onTertiaryColor = Color(0xFF003829),
        tertiaryCont = Color(0xFF00523D),
        onTertiaryCont = Color(0xFFA7F7DF),
        invSurface = Color(0xFFEEEAFF),
        invOnSurface = Color(0xFF1D1833),
        invPrimary = LavenderPrimary
    ) else lightColorScheme(
        primary = LavenderPrimary,
        onPrimary = Color.White,
        primaryContainer = LavenderPrimaryContainer,
        onPrimaryContainer = Color(0xFF260D75),
        secondary = LavenderSecondary,
        onSecondary = Color.White,
        secondaryContainer = LavenderSecondaryContainer,
        onSecondaryContainer = Color(0xFF500A2B),
        tertiary = LavenderTertiary,
        background = LavenderBgLight,
        onBackground = Color(0xFF1E173B),
        surface = LavenderSurfaceLight,
        onSurface = Color(0xFF1E173B),
        surfaceVariant = LavenderSurfaceVarLight,
        onSurfaceVariant = Color(0xFF594F80),
        outline = Color(0xFFC4BBE8),
        outlineVariant = Color(0xFFE3DCFC)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF5F1FF),
        containerLow = Color(0xFFF1EDFF),
        container = Color(0xFFE9E2FF),
        containerHigh = Color(0xFFDFD6FF),
        containerHighest = Color(0xFFD4C9FF),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFCBF5E8),
        onTertiaryCont = Color(0xFF003829),
        invSurface = Color(0xFF241D44),
        invOnSurface = Color(0xFFF4F1FF),
        invPrimary = Color(0xFFCBBFFF)
    )

    MemoriesssThemeId.MATCHA_BERRY -> if (dark) darkColorScheme(
        primary = Color(0xFF93DC9F),
        onPrimary = Color(0xFF063915),
        primaryContainer = Color(0xFF145628),
        onPrimaryContainer = Color(0xFFCCF5D3),
        secondary = Color(0xFFFAACE0),
        onSecondary = Color(0xFF540E3D),
        secondaryContainer = Color(0xFF751D57),
        onSecondaryContainer = Color(0xFFFFD8F0),
        tertiary = Color(0xFFF2C27A),
        background = MatchaBgDark,
        onBackground = Color(0xFFE6F2E4),
        surface = MatchaSurfaceDark,
        onSurface = Color(0xFFE6F2E4),
        surfaceVariant = MatchaSurfaceVarDark,
        onSurfaceVariant = Color(0xFFB3C7B0),
        outline = Color(0xFF4A634A),
        outlineVariant = Color(0xFF2A3D2B)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0B120C),
        containerLow = Color(0xFF142117),
        container = Color(0xFF1B2C1F),
        containerHigh = Color(0xFF233828),
        containerHighest = Color(0xFF2D4733),
        onTertiaryColor = Color(0xFF3E2600),
        tertiaryCont = Color(0xFF5A3908),
        onTertiaryCont = Color(0xFFFFE3B5),
        invSurface = Color(0xFFE6F2E4),
        invOnSurface = Color(0xFF18271C),
        invPrimary = MatchaPrimary
    ) else lightColorScheme(
        primary = MatchaPrimary,
        onPrimary = Color.White,
        primaryContainer = MatchaPrimaryContainer,
        onPrimaryContainer = Color(0xFF063414),
        secondary = MatchaSecondary,
        onSecondary = Color.White,
        secondaryContainer = MatchaSecondaryContainer,
        onSecondaryContainer = Color(0xFF4E0B38),
        tertiary = MatchaTertiary,
        background = MatchaBgLight,
        onBackground = Color(0xFF172819),
        surface = MatchaSurfaceLight,
        onSurface = Color(0xFF172819),
        surfaceVariant = MatchaSurfaceVarLight,
        onSurfaceVariant = Color(0xFF4C634C),
        outline = Color(0xFFB3C9B0),
        outlineVariant = Color(0xFFD7E8D4)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFEFF7ED),
        containerLow = Color(0xFFECF5E9),
        container = Color(0xFFE2F0DD),
        containerHigh = Color(0xFFD6E9D0),
        containerHighest = Color(0xFFC8E0C0),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFFFE8C4),
        onTertiaryCont = Color(0xFF3E2700),
        invSurface = Color(0xFF1E3321),
        invOnSurface = Color(0xFFF0F8EE),
        invPrimary = Color(0xFF93DC9F)
    )

    MemoriesssThemeId.COBALT_ELECTRIC -> if (dark) darkColorScheme(
        primary = Color(0xFFB2C1FF),
        onPrimary = Color(0xFF001C8C),
        primaryContainer = Color(0xFF1230B8),
        onPrimaryContainer = Color(0xFFE0E5FF),
        secondary = Color(0xFF7BE5D6),
        onSecondary = Color(0xFF003731),
        secondaryContainer = Color(0xFF005148),
        onSecondaryContainer = Color(0xFFAFF7EB),
        tertiary = Color(0xFFF7CA74),
        background = CobaltBgDark,
        onBackground = Color(0xFFE8ECFF),
        surface = CobaltSurfaceDark,
        onSurface = Color(0xFFE8ECFF),
        surfaceVariant = CobaltSurfaceVarDark,
        onSurfaceVariant = Color(0xFFB2BBE0),
        outline = Color(0xFF4B5685),
        outlineVariant = Color(0xFF283257)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF080C1C),
        containerLow = Color(0xFF11172E),
        container = Color(0xFF18203D),
        containerHigh = Color(0xFF202A4E),
        containerHighest = Color(0xFF293661),
        onTertiaryColor = Color(0xFF3B2800),
        tertiaryCont = Color(0xFF563C00),
        onTertiaryCont = Color(0xFFFFE4A8),
        invSurface = Color(0xFFE8ECFF),
        invOnSurface = Color(0xFF151C36),
        invPrimary = CobaltPrimary
    ) else lightColorScheme(
        primary = CobaltPrimary,
        onPrimary = Color.White,
        primaryContainer = CobaltPrimaryContainer,
        onPrimaryContainer = Color(0xFF001775),
        secondary = CobaltSecondary,
        onSecondary = Color.White,
        secondaryContainer = CobaltSecondaryContainer,
        onSecondaryContainer = Color(0xFF00322D),
        tertiary = CobaltTertiary,
        background = CobaltBgLight,
        onBackground = Color(0xFF121A3B),
        surface = CobaltSurfaceLight,
        onSurface = Color(0xFF121A3B),
        surfaceVariant = CobaltSurfaceVarLight,
        onSurfaceVariant = Color(0xFF4B5682),
        outline = Color(0xFFB3BCE0),
        outlineVariant = Color(0xFFD8DDF5)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF0F2FF),
        containerLow = Color(0xFFECF0FF),
        container = Color(0xFFE2E7FF),
        containerHigh = Color(0xFFD6DCFF),
        containerHighest = Color(0xFFC8D0FF),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFFFEAC0),
        onTertiaryCont = Color(0xFF3D2900),
        invSurface = Color(0xFF192247),
        invOnSurface = Color(0xFFF0F3FF),
        invPrimary = Color(0xFFB2C1FF)
    )

    MemoriesssThemeId.CITRUS_LIME -> if (dark) darkColorScheme(
        primary = Color(0xFFB2E86B),
        onPrimary = Color(0xFF1E3900),
        primaryContainer = Color(0xFF315600),
        onPrimaryContainer = Color(0xFFD7F7A6),
        secondary = Color(0xFFFFB973),
        onSecondary = Color(0xFF4A2500),
        secondaryContainer = Color(0xFF6B3900),
        onSecondaryContainer = Color(0xFFFFE1C2),
        tertiary = Color(0xFF7CD5DF),
        background = CitrusBgDark,
        onBackground = Color(0xFFEBF4DE),
        surface = CitrusSurfaceDark,
        onSurface = Color(0xFFEBF4DE),
        surfaceVariant = CitrusSurfaceVarDark,
        onSurfaceVariant = Color(0xFFBDD0A6),
        outline = Color(0xFF53693B),
        outlineVariant = Color(0xFF314221)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0E1408),
        containerLow = Color(0xFF19220F),
        container = Color(0xFF212E15),
        containerHigh = Color(0xFF2B3B1B),
        containerHighest = Color(0xFF364923),
        onTertiaryColor = Color(0xFF00363C),
        tertiaryCont = Color(0xFF004F58),
        onTertiaryCont = Color(0xFFA7EFF7),
        invSurface = Color(0xFFEBF4DE),
        invOnSurface = Color(0xFF1E2912),
        invPrimary = CitrusPrimary
    ) else lightColorScheme(
        primary = CitrusPrimary,
        onPrimary = Color.White,
        primaryContainer = CitrusPrimaryContainer,
        onPrimaryContainer = Color(0xFF1A3300),
        secondary = CitrusSecondary,
        onSecondary = Color.White,
        secondaryContainer = CitrusSecondaryContainer,
        onSecondaryContainer = Color(0xFF452300),
        tertiary = CitrusTertiary,
        background = CitrusBgLight,
        onBackground = Color(0xFF1B280D),
        surface = CitrusSurfaceLight,
        onSurface = Color(0xFF1B280D),
        surfaceVariant = CitrusSurfaceVarLight,
        onSurfaceVariant = Color(0xFF52663D),
        outline = Color(0xFFBACBA5),
        outlineVariant = Color(0xFFDCE8CE)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF1F9E4),
        containerLow = Color(0xFFEFF6E4),
        container = Color(0xFFE4F0D3),
        containerHigh = Color(0xFFD8E8C1),
        containerHighest = Color(0xFFCBDFAD),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFC5EFF3),
        onTertiaryCont = Color(0xFF00363C),
        invSurface = Color(0xFF243413),
        invOnSurface = Color(0xFFF3FAEA),
        invPrimary = Color(0xFFB2E86B)
    )

    MemoriesssThemeId.SOFT_PASTEL -> if (dark) darkColorScheme(
        primary = Color(0xFFEDAEC0),
        onPrimary = Color(0xFF421C27),
        primaryContainer = Color(0xFF5D2F3C),
        onPrimaryContainer = Color(0xFFFADEE5),
        secondary = Color(0xFFC8BCEB),
        onSecondary = Color(0xFF2B2347),
        secondaryContainer = Color(0xFF413860),
        onSecondaryContainer = Color(0xFFECE7F7),
        tertiary = Color(0xFFE6BE8E),
        background = PastelBgDark,
        onBackground = Color(0xFFF6ECEF),
        surface = PastelSurfaceDark,
        onSurface = Color(0xFFF6ECEF),
        surfaceVariant = PastelSurfaceVarDark,
        onSurfaceVariant = Color(0xFFD5C4C9),
        outline = Color(0xFF6B585F),
        outlineVariant = Color(0xFF43363B)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF181215),
        containerLow = Color(0xFF251D21),
        container = Color(0xFF2D2328),
        containerHigh = Color(0xFF392D33),
        containerHighest = Color(0xFF45373E),
        onTertiaryColor = Color(0xFF3B2710),
        tertiaryCont = Color(0xFF543C20),
        onTertiaryCont = Color(0xFFF8E0C2),
        invSurface = Color(0xFFF6ECEF),
        invOnSurface = Color(0xFF2E2225),
        invPrimary = PastelPrimary
    ) else lightColorScheme(
        primary = PastelPrimary,
        onPrimary = Color.White,
        primaryContainer = PastelPrimaryContainer,
        onPrimaryContainer = Color(0xFF461F2A),
        secondary = PastelSecondary,
        onSecondary = Color.White,
        secondaryContainer = PastelSecondaryContainer,
        onSecondaryContainer = Color(0xFF2F264A),
        tertiary = PastelTertiary,
        background = PastelBgLight,
        onBackground = Color(0xFF2E2225),
        surface = PastelSurfaceLight,
        onSurface = Color(0xFF2E2225),
        surfaceVariant = PastelSurfaceVarLight,
        onSurfaceVariant = Color(0xFF6A575B),
        outline = Color(0xFFD1BFC3),
        outlineVariant = Color(0xFFEBDCDE)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFEF4F6),
        containerLow = Color(0xFFFDF3F4),
        container = Color(0xFFF8E8EC),
        containerHigh = Color(0xFFF3DCE2),
        containerHighest = Color(0xFFECD0D8),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFF6E3CE),
        onTertiaryCont = Color(0xFF422C14),
        invSurface = Color(0xFF36282C),
        invOnSurface = Color(0xFFFCF2F4),
        invPrimary = Color(0xFFEDAEC0)
    )

    MemoriesssThemeId.VINTAGE_FILM -> if (dark) darkColorScheme(
        primary = Color(0xFFE8AE82),
        onPrimary = Color(0xFF3E1D0C),
        primaryContainer = Color(0xFF5C311B),
        onPrimaryContainer = Color(0xFFF7DEC8),
        secondary = Color(0xFFE3BC6E),
        onSecondary = Color(0xFF3D2905),
        secondaryContainer = Color(0xFF573E11),
        onSecondaryContainer = Color(0xFFF7E9C8),
        tertiary = Color(0xFFAAB89D),
        background = VintageBgDark,
        onBackground = Color(0xFFF2E6D7),
        surface = VintageSurfaceDark,
        onSurface = Color(0xFFF2E6D7),
        surfaceVariant = VintageSurfaceVarDark,
        onSurfaceVariant = Color(0xFFCBBBA6),
        outline = Color(0xFF6B5A48),
        outlineVariant = Color(0xFF433629)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF15100C),
        containerLow = Color(0xFF231B15),
        container = Color(0xFF2B2119),
        containerHigh = Color(0xFF372A20),
        containerHighest = Color(0xFF443529),
        onTertiaryColor = Color(0xFF1F2A16),
        tertiaryCont = Color(0xFF36422C),
        onTertiaryCont = Color(0xFFDCE5D4),
        invSurface = Color(0xFFF2E6D7),
        invOnSurface = Color(0xFF2C2117),
        invPrimary = VintagePrimary
    ) else lightColorScheme(
        primary = VintagePrimary,
        onPrimary = Color(0xFFFFF8F0),
        primaryContainer = VintagePrimaryContainer,
        onPrimaryContainer = Color(0xFF3D1C0B),
        secondary = VintageSecondary,
        onSecondary = Color.White,
        secondaryContainer = VintageSecondaryContainer,
        onSecondaryContainer = Color(0xFF3D2806),
        tertiary = VintageTertiary,
        background = VintageBgLight,
        onBackground = Color(0xFF2C2117),
        surface = VintageSurfaceLight,
        onSurface = Color(0xFF2C2117),
        surfaceVariant = VintageSurfaceVarLight,
        onSurfaceVariant = Color(0xFF665646),
        outline = Color(0xFFC2B29C),
        outlineVariant = Color(0xFFE2D5C1)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFAF2E4),
        containerLow = Color(0xFFF6EFE2),
        container = Color(0xFFEEE3D1),
        containerHigh = Color(0xFFE6D6BF),
        containerHighest = Color(0xFFDECBB0),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFDCE3D5),
        onTertiaryCont = Color(0xFF25301D),
        invSurface = Color(0xFF33261B),
        invOnSurface = Color(0xFFFAF1E5),
        invPrimary = Color(0xFFE8AE82)
    )

    MemoriesssThemeId.MINIMAL_WHITE -> if (dark) darkColorScheme(
        primary = Color(0xFFF5F5F7),
        onPrimary = Color(0xFF141416),
        primaryContainer = Color(0xFF2C2C30),
        onPrimaryContainer = Color(0xFFEDEDEF),
        secondary = Color(0xFFB5B5BC),
        onSecondary = Color(0xFF1B1B1F),
        secondaryContainer = Color(0xFF27272B),
        onSecondaryContainer = Color(0xFFE1E1E6),
        tertiary = Color(0xFFCBB199),
        background = MinimalBgDark,
        onBackground = Color(0xFFF2F2F4),
        surface = MinimalSurfaceDark,
        onSurface = Color(0xFFF2F2F4),
        surfaceVariant = MinimalSurfaceVarDark,
        onSurfaceVariant = Color(0xFFA8A8B0),
        outline = Color(0xFF3F3F46),
        outlineVariant = Color(0xFF28282D)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0A0A0C),
        containerLow = Color(0xFF161619),
        container = Color(0xFF1E1E22),
        containerHigh = Color(0xFF27272C),
        containerHighest = Color(0xFF323238),
        onTertiaryColor = Color(0xFF2C2014),
        tertiaryCont = Color(0xFF433325),
        onTertiaryCont = Color(0xFFEEE0D3),
        invSurface = Color(0xFFF2F2F4),
        invOnSurface = Color(0xFF161618),
        invPrimary = MinimalPrimary
    ) else lightColorScheme(
        primary = MinimalPrimary,
        onPrimary = Color.White,
        primaryContainer = MinimalPrimaryContainer,
        onPrimaryContainer = Color(0xFF18181B),
        secondary = MinimalSecondary,
        onSecondary = Color.White,
        secondaryContainer = MinimalSecondaryContainer,
        onSecondaryContainer = Color(0xFF2C2C30),
        tertiary = MinimalTertiary,
        background = MinimalBgLight,
        onBackground = Color(0xFF161618),
        surface = MinimalSurfaceLight,
        onSurface = Color(0xFF161618),
        surfaceVariant = MinimalSurfaceVarLight,
        onSurfaceVariant = Color(0xFF5D5D65),
        outline = Color(0xFFD2D2D8),
        outlineVariant = Color(0xFFE7E7EB)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFFFFFF),
        containerLow = Color(0xFFF7F7F8),
        container = Color(0xFFF0F0F2),
        containerHigh = Color(0xFFE7E7EB),
        containerHighest = Color(0xFFDDDDE2),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFEEE4D9),
        onTertiaryCont = Color(0xFF332619),
        invSurface = Color(0xFF1F1F22),
        invOnSurface = Color(0xFFF5F5F7),
        invPrimary = Color(0xFFD4D4D8)
    )

    MemoriesssThemeId.MIDNIGHT -> if (dark) darkColorScheme(
        primary = MidnightPrimary,
        onPrimary = Color(0xFF2E1403),
        primaryContainer = MidnightPrimaryContainer,
        onPrimaryContainer = Color(0xFFFFDCC4),
        secondary = MidnightSecondary,
        onSecondary = Color(0xFF101D30),
        secondaryContainer = MidnightSecondaryContainer,
        onSecondaryContainer = Color(0xFFD9E5F7),
        tertiary = MidnightTertiary,
        background = MidnightBgDark,
        onBackground = Color(0xFFEAEFF7),
        surface = MidnightSurfaceDark,
        onSurface = Color(0xFFEAEFF7),
        surfaceVariant = MidnightSurfaceVarDark,
        onSurfaceVariant = Color(0xFFA6B2C7),
        outline = Color(0xFF3D475C),
        outlineVariant = Color(0xFF262D3B)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0A0D12),
        containerLow = Color(0xFF131822),
        container = Color(0xFF192130),
        containerHigh = Color(0xFF212B3E),
        containerHighest = Color(0xFF2B374F),
        onTertiaryColor = Color(0xFF2D2216),
        tertiaryCont = Color(0xFF433424),
        onTertiaryCont = Color(0xFFF0E1CE),
        invSurface = Color(0xFFEAEFF7),
        invOnSurface = Color(0xFF131822),
        invPrimary = Color(0xFFC76326)
    ) else lightColorScheme(
        primary = Color(0xFFC76326),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFBE0CE),
        onPrimaryContainer = Color(0xFF3F1C08),
        secondary = Color(0xFF425A80),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDCE5F2),
        onSecondaryContainer = Color(0xFF19283D),
        tertiary = Color(0xFF8C6E4F),
        background = MidnightBgLight,
        onBackground = Color(0xFF1A202C),
        surface = MidnightSurfaceLight,
        onSurface = Color(0xFF1A202C),
        surfaceVariant = MidnightSurfaceVarLight,
        onSurfaceVariant = Color(0xFF515E73),
        outline = Color(0xFFBBC4D4),
        outlineVariant = Color(0xFFD8DEE8)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFEFF3FA),
        containerLow = Color(0xFFEEF2F8),
        container = Color(0xFFE4EAF3),
        containerHigh = Color(0xFFD9E1EE),
        containerHighest = Color(0xFFCDD7E8),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFEFE3D6),
        onTertiaryCont = Color(0xFF352616),
        invSurface = Color(0xFF1E2636),
        invOnSurface = Color(0xFFEEF2F8),
        invPrimary = MidnightPrimary
    )

    MemoriesssThemeId.SAKURA -> if (dark) darkColorScheme(
        primary = Color(0xFFF4A8BB),
        onPrimary = Color(0xFF4A1424),
        primaryContainer = Color(0xFF692739),
        onPrimaryContainer = Color(0xFFFCE0E7),
        secondary = Color(0xFFA6C4AC),
        onSecondary = Color(0xFF1B3321),
        secondaryContainer = Color(0xFF2E4B35),
        onSecondaryContainer = Color(0xFFE2ECE4),
        tertiary = Color(0xFFEBBCC9),
        background = SakuraBgDark,
        onBackground = Color(0xFFFAECEF),
        surface = SakuraSurfaceDark,
        onSurface = Color(0xFFFAECEF),
        surfaceVariant = SakuraSurfaceVarDark,
        onSurfaceVariant = Color(0xFFD9BCC3),
        outline = Color(0xFF6F5059),
        outlineVariant = Color(0xFF442E34)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF170F12),
        containerLow = Color(0xFF24181C),
        container = Color(0xFF2E1E24),
        containerHigh = Color(0xFF3B272E),
        containerHighest = Color(0xFF493039),
        onTertiaryColor = Color(0xFF411B26),
        tertiaryCont = Color(0xFF5A2A38),
        onTertiaryCont = Color(0xFFFAE0E7),
        invSurface = Color(0xFFFAECEF),
        invOnSurface = Color(0xFF331C23),
        invPrimary = SakuraPrimary
    ) else lightColorScheme(
        primary = SakuraPrimary,
        onPrimary = Color.White,
        primaryContainer = SakuraPrimaryContainer,
        onPrimaryContainer = Color(0xFF4A1525),
        secondary = SakuraSecondary,
        onSecondary = Color.White,
        secondaryContainer = SakuraSecondaryContainer,
        onSecondaryContainer = Color(0xFF1D3622),
        tertiary = SakuraTertiary,
        background = SakuraBgLight,
        onBackground = Color(0xFF331C23),
        surface = SakuraSurfaceLight,
        onSurface = Color(0xFF331C23),
        surfaceVariant = SakuraSurfaceVarLight,
        onSurfaceVariant = Color(0xFF75525C),
        outline = Color(0xFFDDBFC8),
        outlineVariant = Color(0xFFF0DCE2)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFFF0F4),
        containerLow = Color(0xFFFFF1F4),
        container = Color(0xFFFCE5EB),
        containerHigh = Color(0xFFF8D8E1),
        containerHighest = Color(0xFFF2CAD6),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFFCE5EC),
        onTertiaryCont = Color(0xFF4A1E2A),
        invSurface = Color(0xFF3D222B),
        invOnSurface = Color(0xFFFFF3F6),
        invPrimary = Color(0xFFF4A8BB)
    )

    MemoriesssThemeId.FOREST -> if (dark) darkColorScheme(
        primary = Color(0xFF9AC2A5),
        onPrimary = Color(0xFF122C1B),
        primaryContainer = Color(0xFF254530),
        onPrimaryContainer = Color(0xFFD7E5DA),
        secondary = Color(0xFFD1B08C),
        onSecondary = Color(0xFF33210E),
        secondaryContainer = Color(0xFF4E3720),
        onSecondaryContainer = Color(0xFFEFE3D4),
        tertiary = Color(0xFFA7BFAD),
        background = ForestBgDark,
        onBackground = Color(0xFFE7EDE6),
        surface = ForestSurfaceDark,
        onSurface = Color(0xFFE7EDE6),
        surfaceVariant = ForestSurfaceVarDark,
        onSurfaceVariant = Color(0xFFB3C0B5),
        outline = Color(0xFF4A5C4E),
        outlineVariant = Color(0xFF2E3B31)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0E130F),
        containerLow = Color(0xFF171F19),
        container = Color(0xFF1F2A22),
        containerHigh = Color(0xFF28372C),
        containerHighest = Color(0xFF324437),
        onTertiaryColor = Color(0xFF182C1E),
        tertiaryCont = Color(0xFF2B4131),
        onTertiaryCont = Color(0xFFDCE8DF),
        invSurface = Color(0xFFE7EDE6),
        invOnSurface = Color(0xFF1E2920),
        invPrimary = ForestPrimary
    ) else lightColorScheme(
        primary = ForestPrimary,
        onPrimary = Color.White,
        primaryContainer = ForestPrimaryContainer,
        onPrimaryContainer = Color(0xFF122C1B),
        secondary = ForestSecondary,
        onSecondary = Color.White,
        secondaryContainer = ForestSecondaryContainer,
        onSecondaryContainer = Color(0xFF33210F),
        tertiary = ForestTertiary,
        background = ForestBgLight,
        onBackground = Color(0xFF1E2920),
        surface = ForestSurfaceLight,
        onSurface = Color(0xFF1E2920),
        surfaceVariant = ForestSurfaceVarLight,
        onSurfaceVariant = Color(0xFF536356),
        outline = Color(0xFFB8C4B8),
        outlineVariant = Color(0xFFD6DFD6)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFECF3E9),
        containerLow = Color(0xFFEEF2EA),
        container = Color(0xFFE3EADF),
        containerHigh = Color(0xFFD7E2D3),
        containerHighest = Color(0xFFCAD8C6),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFDCE7DE),
        onTertiaryCont = Color(0xFF1B2E20),
        invSurface = Color(0xFF233025),
        invOnSurface = Color(0xFFF0F4EE),
        invPrimary = Color(0xFF9AC2A5)
    )

    MemoriesssThemeId.CLASSIC_CAMERA -> if (dark) darkColorScheme(
        primary = Color(0xFFEA6E6A),
        onPrimary = Color(0xFF3D0C0B),
        primaryContainer = Color(0xFF5E1B19),
        onPrimaryContainer = Color(0xFFFADAD9),
        secondary = Color(0xFFB8BFC7),
        onSecondary = Color(0xFF1F2326),
        secondaryContainer = Color(0xFF32373C),
        onSecondaryContainer = Color(0xFFE1E4E7),
        tertiary = Color(0xFFD6B57D),
        background = ClassicBgDark,
        onBackground = Color(0xFFF0EFEA),
        surface = ClassicSurfaceDark,
        onSurface = Color(0xFFF0EFEA),
        surfaceVariant = ClassicSurfaceVarDark,
        onSurfaceVariant = Color(0xFFB6B8BA),
        outline = Color(0xFF4A4E52),
        outlineVariant = Color(0xFF2E3134)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0E0F10),
        containerLow = Color(0xFF1A1C1E),
        container = Color(0xFF232629),
        containerHigh = Color(0xFF2D3135),
        containerHighest = Color(0xFF383C41),
        onTertiaryColor = Color(0xFF33250C),
        tertiaryCont = Color(0xFF4B3818),
        onTertiaryCont = Color(0xFFF5E5C6),
        invSurface = Color(0xFFF0EFEA),
        invOnSurface = Color(0xFF1E2022),
        invPrimary = ClassicPrimary
    ) else lightColorScheme(
        primary = ClassicPrimary,
        onPrimary = Color.White,
        primaryContainer = ClassicPrimaryContainer,
        onPrimaryContainer = Color(0xFF420D0C),
        secondary = ClassicSecondary,
        onSecondary = Color.White,
        secondaryContainer = ClassicSecondaryContainer,
        onSecondaryContainer = Color(0xFF212529),
        tertiary = ClassicTertiary,
        background = ClassicBgLight,
        onBackground = Color(0xFF1E2022),
        surface = ClassicSurfaceLight,
        onSurface = Color(0xFF1E2022),
        surfaceVariant = ClassicSurfaceVarLight,
        onSurfaceVariant = Color(0xFF595C5F),
        outline = Color(0xFFBAB6AC),
        outlineVariant = Color(0xFFD9D5CC)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF3F1EA),
        containerLow = Color(0xFFEEECE5),
        container = Color(0xFFE5E2DA),
        containerHigh = Color(0xFFDBD7CD),
        containerHighest = Color(0xFFD0CBC0),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFF0E4CC),
        onTertiaryCont = Color(0xFF35270F),
        invSurface = Color(0xFF26282B),
        invOnSurface = Color(0xFFF4F2ED),
        invPrimary = Color(0xFFEA6E6A)
    )

    MemoriesssThemeId.OCEAN_GLOW -> if (dark) darkColorScheme(
        primary = Color(0xFF7BE2F0),
        onPrimary = Color(0xFF00363F),
        primaryContainer = Color(0xFF004F5C),
        onPrimaryContainer = Color(0xFFBBEFF7),
        secondary = Color(0xFFFFB4A1),
        onSecondary = Color(0xFF56180A),
        secondaryContainer = Color(0xFF7A2815),
        onSecondaryContainer = Color(0xFFFFDBD2),
        tertiary = Color(0xFF7FE3CF),
        background = OceanBgDark,
        onBackground = Color(0xFFE3F5F8),
        surface = OceanSurfaceDark,
        onSurface = Color(0xFFE3F5F8),
        surfaceVariant = OceanSurfaceVarDark,
        onSurfaceVariant = Color(0xFFA8CBD2),
        outline = Color(0xFF476A72),
        outlineVariant = Color(0xFF233E45)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF051114),
        containerLow = Color(0xFF0D1E23),
        container = Color(0xFF132A31),
        containerHigh = Color(0xFF1B3740),
        containerHighest = Color(0xFF244550),
        onTertiaryColor = Color(0xFF00382F),
        tertiaryCont = Color(0xFF0B5245),
        onTertiaryCont = Color(0xFFB8F5E8),
        invSurface = Color(0xFFE3F5F8),
        invOnSurface = Color(0xFF10242A),
        invPrimary = OceanPrimary
    ) else lightColorScheme(
        primary = OceanPrimary,
        onPrimary = Color.White,
        primaryContainer = OceanPrimaryContainer,
        onPrimaryContainer = Color(0xFF00313A),
        secondary = OceanSecondary,
        onSecondary = Color.White,
        secondaryContainer = OceanSecondaryContainer,
        onSecondaryContainer = Color(0xFF521608),
        tertiary = OceanTertiary,
        background = OceanBgLight,
        onBackground = Color(0xFF092227),
        surface = OceanSurfaceLight,
        onSurface = Color(0xFF092227),
        surfaceVariant = OceanSurfaceVarLight,
        onSurfaceVariant = Color(0xFF3E6169),
        outline = Color(0xFF9EC3CB),
        outlineVariant = Color(0xFFCDE6EC)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFEBF8FA),
        containerLow = Color(0xFFE8F7FA),
        container = Color(0xFFDCF1F6),
        containerHigh = Color(0xFFCFEAF0),
        containerHighest = Color(0xFFC0E1E9),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFC6F4EA),
        onTertiaryCont = Color(0xFF063A30),
        invSurface = Color(0xFF10282E),
        invOnSurface = Color(0xFFECFAFD),
        invPrimary = Color(0xFF7BE2F0)
    )

    MemoriesssThemeId.AMETHYST_NEON -> if (dark) darkColorScheme(
        primary = Color(0xFFD5B7FF),
        onPrimary = Color(0xFF3A0080),
        primaryContainer = Color(0xFF5915B5),
        onPrimaryContainer = Color(0xFFECDCFF),
        secondary = Color(0xFFFFABD1),
        onSecondary = Color(0xFF5C0034),
        secondaryContainer = Color(0xFF830D4D),
        onSecondaryContainer = Color(0xFFFFD8E9),
        tertiary = Color(0xFFFAD070),
        background = AmethystBgDark,
        onBackground = Color(0xFFF4ECFF),
        surface = AmethystSurfaceDark,
        onSurface = Color(0xFFF4ECFF),
        surfaceVariant = AmethystSurfaceVarDark,
        onSurfaceVariant = Color(0xFFCDBDE6),
        outline = Color(0xFF6B568A),
        outlineVariant = Color(0xFF3B2B54)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0E0818),
        containerLow = Color(0xFF19112A),
        container = Color(0xFF221838),
        containerHigh = Color(0xFF2D2049),
        containerHighest = Color(0xFF39295B),
        onTertiaryColor = Color(0xFF3C2800),
        tertiaryCont = Color(0xFF593D00),
        onTertiaryCont = Color(0xFFFFE5A6),
        invSurface = Color(0xFFF4ECFF),
        invOnSurface = Color(0xFF1E1431),
        invPrimary = AmethystPrimary
    ) else lightColorScheme(
        primary = AmethystPrimary,
        onPrimary = Color.White,
        primaryContainer = AmethystPrimaryContainer,
        onPrimaryContainer = Color(0xFF310070),
        secondary = AmethystSecondary,
        onSecondary = Color.White,
        secondaryContainer = AmethystSecondaryContainer,
        onSecondaryContainer = Color(0xFF52002D),
        tertiary = AmethystTertiary,
        background = AmethystBgLight,
        onBackground = Color(0xFF201036),
        surface = AmethystSurfaceLight,
        onSurface = Color(0xFF201036),
        surfaceVariant = AmethystSurfaceVarLight,
        onSurfaceVariant = Color(0xFF604982),
        outline = Color(0xFFC8B4E6),
        outlineVariant = Color(0xFFE3D5F7)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF6F0FF),
        containerLow = Color(0xFFF5EDFF),
        container = Color(0xFFECE0FF),
        containerHigh = Color(0xFFE2D1FF),
        containerHighest = Color(0xFFD6C0FF),
        onTertiaryColor = Color(0xFF322100),
        tertiaryCont = Color(0xFFFFEBB8),
        onTertiaryCont = Color(0xFF3E2900),
        invSurface = Color(0xFF26173E),
        invOnSurface = Color(0xFFF7F0FF),
        invPrimary = Color(0xFFD5B7FF)
    )

    MemoriesssThemeId.MOCHA_CREAM -> if (dark) darkColorScheme(
        primary = Color(0xFFF2BE9B),
        onPrimary = Color(0xFF47240B),
        primaryContainer = Color(0xFF62381A),
        onPrimaryContainer = Color(0xFFFADBC6),
        secondary = Color(0xFFF0BE82),
        onSecondary = Color(0xFF442804),
        secondaryContainer = Color(0xFF633E0F),
        onSecondaryContainer = Color(0xFFFFE5C7),
        tertiary = Color(0xFFA7CDA0),
        background = MochaBgDark,
        onBackground = Color(0xFFF7EDE5),
        surface = MochaSurfaceDark,
        onSurface = Color(0xFFF7EDE5),
        surfaceVariant = MochaSurfaceVarDark,
        onSurfaceVariant = Color(0xFFD4C0B0),
        outline = Color(0xFF755D4C),
        outlineVariant = Color(0xFF453428)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF120C08),
        containerLow = Color(0xFF201711),
        container = Color(0xFF291E16),
        containerHigh = Color(0xFF35271D),
        containerHighest = Color(0xFF423125),
        onTertiaryColor = Color(0xFF1A3516),
        tertiaryCont = Color(0xFF2D5028),
        onTertiaryCont = Color(0xFFCDECC6),
        invSurface = Color(0xFFF7EDE5),
        invOnSurface = Color(0xFF241A13),
        invPrimary = MochaPrimary
    ) else lightColorScheme(
        primary = MochaPrimary,
        onPrimary = Color.White,
        primaryContainer = MochaPrimaryContainer,
        onPrimaryContainer = Color(0xFF401F08),
        secondary = MochaSecondary,
        onSecondary = Color.White,
        secondaryContainer = MochaSecondaryContainer,
        onSecondaryContainer = Color(0xFF402502),
        tertiary = MochaTertiary,
        background = MochaBgLight,
        onBackground = Color(0xFF2A1B12),
        surface = MochaSurfaceLight,
        onSurface = Color(0xFF2A1B12),
        surfaceVariant = MochaSurfaceVarLight,
        onSurfaceVariant = Color(0xFF6E5748),
        outline = Color(0xFFD2BFB0),
        outlineVariant = Color(0xFFEBDCD0)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF7F0E9),
        containerLow = Color(0xFFF6EFE8),
        container = Color(0xFFEDE2D8),
        containerHigh = Color(0xFFE3D5C8),
        containerHighest = Color(0xFFD8C6B6),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFD5EAD0),
        onTertiaryCont = Color(0xFF1D3819),
        invSurface = Color(0xFF2B1C13),
        invOnSurface = Color(0xFFFAF3EC),
        invPrimary = Color(0xFFF2BE9B)
    )

    MemoriesssThemeId.NEON_NOIR -> if (dark) darkColorScheme(
        primary = NeonNoirPrimary,
        onPrimary = Color(0xFF002B24),
        primaryContainer = NeonNoirPrimaryContainer,
        onPrimaryContainer = Color(0xFFA6FFF0),
        secondary = NeonNoirSecondary,
        onSecondary = Color(0xFF450021),
        secondaryContainer = NeonNoirSecondaryContainer,
        onSecondaryContainer = Color(0xFFFFD6E6),
        tertiary = NeonNoirTertiary,
        background = NeonNoirBgDark,
        onBackground = Color(0xFFE9F4F2),
        surface = NeonNoirSurfaceDark,
        onSurface = Color(0xFFE9F4F2),
        surfaceVariant = NeonNoirSurfaceVarDark,
        onSurfaceVariant = Color(0xFFA4B8B5),
        outline = Color(0xFF3E524F),
        outlineVariant = Color(0xFF222C34)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF050608),
        containerLow = Color(0xFF0F1319),
        container = Color(0xFF151A23),
        containerHigh = Color(0xFF1D2430),
        containerHighest = Color(0xFF262F3E),
        onTertiaryColor = Color(0xFF22005E),
        tertiaryCont = Color(0xFF3F238F),
        onTertiaryCont = Color(0xFFE8DDFF),
        invSurface = Color(0xFFE9F4F2),
        invOnSurface = Color(0xFF12161D),
        invPrimary = Color(0xFF008F78)
    ) else lightColorScheme(
        primary = Color(0xFF00806B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFB5F7E9),
        onPrimaryContainer = Color(0xFF002921),
        secondary = Color(0xFFD61F69),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFD9E6),
        onSecondaryContainer = Color(0xFF470020),
        tertiary = Color(0xFF6646DB),
        background = NeonNoirBgLight,
        onBackground = Color(0xFF0B1C1A),
        surface = NeonNoirSurfaceLight,
        onSurface = Color(0xFF0B1C1A),
        surfaceVariant = NeonNoirSurfaceVarLight,
        onSurfaceVariant = Color(0xFF3D5955),
        outline = Color(0xFF9AC2BC),
        outlineVariant = Color(0xFFCDE6E2)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFECF7F5),
        containerLow = Color(0xFFE8F6F4),
        container = Color(0xFFDBF0EC),
        containerHigh = Color(0xFFCCE9E4),
        containerHighest = Color(0xFFBCE1DA),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFE4DCFF),
        onTertiaryCont = Color(0xFF240F6E),
        invSurface = Color(0xFF12161D),
        invOnSurface = Color(0xFFEBF7F5),
        invPrimary = NeonNoirPrimary
    )

    MemoriesssThemeId.PRO_MASTER -> if (dark) darkColorScheme(
        primary = Color(0xFFFF4B4B),
        onPrimary = Color.White,
        primaryContainer = ProMasterPrimaryContainer,
        onPrimaryContainer = Color(0xFFFFD6D6),
        secondary = ProMasterSecondary,
        onSecondary = Color.Black,
        secondaryContainer = ProMasterSecondaryContainer,
        onSecondaryContainer = Color(0xFFFFDEC2),
        tertiary = ProMasterTertiary,
        background = ProMasterBgDark,
        onBackground = Color(0xFFF2F3F5),
        surface = ProMasterSurfaceDark,
        onSurface = Color(0xFFF2F3F5),
        surfaceVariant = ProMasterSurfaceVarDark,
        onSurfaceVariant = Color(0xFF9EA5B0),
        outline = Color(0xFF3E4450),
        outlineVariant = Color(0xFF252A32)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF060709),
        containerLow = Color(0xFF101216),
        container = Color(0xFF15181E),
        containerHigh = Color(0xFF1E222A),
        containerHighest = Color(0xFF282D37),
        onTertiaryColor = Color.Black,
        tertiaryCont = Color(0xFF0C3B2A),
        onTertiaryCont = Color(0xFFA7F3D6),
        invSurface = Color(0xFFF2F3F5),
        invOnSurface = Color(0xFF101216),
        invPrimary = ProMasterGold
    ) else lightColorScheme(
        primary = ProMasterPrimary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDAD8),
        onPrimaryContainer = Color(0xFF410003),
        secondary = Color(0xFFD95800),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFE1CC),
        onSecondaryContainer = Color(0xFF451900),
        tertiary = ProMasterTertiary,
        background = ProMasterBgLight,
        onBackground = Color(0xFF121316),
        surface = ProMasterSurfaceLight,
        onSurface = Color(0xFF121316),
        surfaceVariant = ProMasterSurfaceVarLight,
        onSurfaceVariant = Color(0xFF4A4F58),
        outline = Color(0xFF9AA0AB),
        outlineVariant = Color(0xFFCFD3DA)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFECEEF2),
        containerLow = Color(0xFFE7E9EE),
        container = Color(0xFFDFE2E7),
        containerHigh = Color(0xFFD5D9E0),
        containerHighest = Color(0xFFCACFD8),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFC5F2E2),
        onTertiaryCont = Color(0xFF063827),
        invSurface = Color(0xFF14161A),
        invOnSurface = Color(0xFFF2F3F5),
        invPrimary = ProMasterGold
    )

    MemoriesssThemeId.RANGEFINDER_CLASSIC -> if (dark) darkColorScheme(
        primary = Color(0xFFE05A4D),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF4E1E19),
        onPrimaryContainer = Color(0xFFFFDAD5),
        secondary = Color(0xFFD4A373),
        onSecondary = Color(0xFF2B1808),
        secondaryContainer = Color(0xFF442F1E),
        onSecondaryContainer = Color(0xFFF6DFC6),
        tertiary = RangefinderTertiary,
        background = RangefinderBgDark,
        onBackground = Color(0xFFF3ECE0),
        surface = RangefinderSurfaceDark,
        onSurface = Color(0xFFF3ECE0),
        surfaceVariant = RangefinderSurfaceVarDark,
        onSurfaceVariant = Color(0xFFC2B59F),
        outline = Color(0xFF6B5D4A),
        outlineVariant = Color(0xFF3E3427)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF120E0B),
        containerLow = Color(0xFF1D1712),
        container = Color(0xFF271F18),
        containerHigh = Color(0xFF33291F),
        containerHighest = Color(0xFF403428),
        onTertiaryColor = Color(0xFF2B1F00),
        tertiaryCont = Color(0xFF523C0C),
        onTertiaryCont = Color(0xFFFCE29F),
        invSurface = Color(0xFFF3ECE0),
        invOnSurface = Color(0xFF231D17),
        invPrimary = RangefinderTertiary
    ) else lightColorScheme(
        primary = RangefinderPrimary,
        onPrimary = Color.White,
        primaryContainer = RangefinderPrimaryContainer,
        onPrimaryContainer = Color(0xFF450E08),
        secondary = RangefinderSecondary,
        onSecondary = Color.White,
        secondaryContainer = RangefinderSecondaryContainer,
        onSecondaryContainer = Color(0xFF3A2411),
        tertiary = RangefinderTertiary,
        background = RangefinderBgLight,
        onBackground = Color(0xFF221C14),
        surface = RangefinderSurfaceLight,
        onSurface = Color(0xFF221C14),
        surfaceVariant = RangefinderSurfaceVarLight,
        onSurfaceVariant = Color(0xFF665842),
        outline = Color(0xFFA8987D),
        outlineVariant = Color(0xFFD1C5AE)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFBF8F0),
        containerLow = Color(0xFFF4EFE4),
        container = Color(0xFFECE4D2),
        containerHigh = Color(0xFFE2D8C3),
        containerHighest = Color(0xFFD7CBB2),
        onTertiaryColor = Color(0xFF291D00),
        tertiaryCont = Color(0xFFFAE6B4),
        onTertiaryCont = Color(0xFF3B2A00),
        invSurface = Color(0xFF231D17),
        invOnSurface = Color(0xFFF4EFE4),
        invPrimary = RangefinderTertiary
    )

    MemoriesssThemeId.NEUMORPHIC_SOFT -> if (dark) darkColorScheme(
        primary = Color(0xFF7B90FF),
        onPrimary = Color(0xFF0A1647),
        primaryContainer = Color(0xFF262E48),
        onPrimaryContainer = Color(0xFFD8E0FF),
        secondary = Color(0xFFFF86A8),
        onSecondary = Color(0xFF4A0A1E),
        secondaryContainer = Color(0xFF3E2630),
        onSecondaryContainer = Color(0xFFFFD9E4),
        tertiary = Color(0xFF5AD2C5),
        background = NeumorphicBgDark,
        onBackground = Color(0xFFE6EAF0),
        surface = NeumorphicSurfaceDark,
        onSurface = Color(0xFFE6EAF0),
        surfaceVariant = NeumorphicSurfaceVarDark,
        onSurfaceVariant = Color(0xFF9EA7B6),
        outline = Color(0xFF383E4A),
        outlineVariant = Color(0xFF2B303A)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF191C22),
        containerLow = Color(0xFF1F2329),
        container = Color(0xFF23272F),
        containerHigh = Color(0xFF272C35),
        containerHighest = Color(0xFF2E343E),
        onTertiaryColor = Color(0xFF002E29),
        tertiaryCont = Color(0xFF163834),
        onTertiaryCont = Color(0xFFB5F2EB),
        invSurface = Color(0xFFE6EAF0),
        invOnSurface = Color(0xFF1F2329),
        invPrimary = NeumorphicPrimary
    ) else lightColorScheme(
        primary = NeumorphicPrimary,
        onPrimary = Color.White,
        primaryContainer = NeumorphicPrimaryContainer,
        onPrimaryContainer = Color(0xFF16246E),
        secondary = NeumorphicSecondary,
        onSecondary = Color.White,
        secondaryContainer = NeumorphicSecondaryContainer,
        onSecondaryContainer = Color(0xFF520C22),
        tertiary = NeumorphicTertiary,
        background = NeumorphicBgLight,
        onBackground = Color(0xFF242B37),
        surface = NeumorphicSurfaceLight,
        onSurface = Color(0xFF242B37),
        surfaceVariant = NeumorphicSurfaceVarLight,
        onSurfaceVariant = Color(0xFF5C677A),
        outline = Color(0xFFB6C0CF),
        outlineVariant = Color(0xFFD2DAE6)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF0F3F8),
        containerLow = Color(0xFFE6EAF0),
        container = Color(0xFFE6EAF0),
        containerHigh = Color(0xFFDDE2EB),
        containerHighest = Color(0xFFD3DAE5),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFC9EFEA),
        onTertiaryCont = Color(0xFF003B35),
        invSurface = Color(0xFF262D38),
        invOnSurface = Color(0xFFEBF0F7),
        invPrimary = Color(0xFF8C9EFF)
    )

    MemoriesssThemeId.RETRO_CAMCORDER -> if (dark) darkColorScheme(
        primary = Color(0xFFFF7A45),
        onPrimary = Color(0xFF2B0B00),
        primaryContainer = Color(0xFF52200D),
        onPrimaryContainer = Color(0xFFFFDBCB),
        secondary = Color(0xFF2ED3C2),
        onSecondary = Color(0xFF002B26),
        secondaryContainer = Color(0xFF0E3F39),
        onSecondaryContainer = Color(0xFFBEF2EC),
        tertiary = RetroTertiary,
        background = RetroBgDark,
        onBackground = Color(0xFFF7EED4),
        surface = RetroSurfaceDark,
        onSurface = Color(0xFFF7EED4),
        surfaceVariant = RetroSurfaceVarDark,
        onSurfaceVariant = Color(0xFFC9BEA0),
        outline = Color(0xFF7D745C),
        outlineVariant = Color(0xFF474132)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF0E0D0A),
        containerLow = Color(0xFF1A1813),
        container = Color(0xFF24211B),
        containerHigh = Color(0xFF302C23),
        containerHighest = Color(0xFF3D382D),
        onTertiaryColor = Color(0xFF2B1E00),
        tertiaryCont = Color(0xFF4D3900),
        onTertiaryCont = Color(0xFFFFE590),
        invSurface = Color(0xFFF7EED4),
        invOnSurface = Color(0xFF1F1D18),
        invPrimary = RetroPrimary
    ) else lightColorScheme(
        primary = RetroPrimary,
        onPrimary = Color.White,
        primaryContainer = RetroPrimaryContainer,
        onPrimaryContainer = Color(0xFF4A1300),
        secondary = RetroSecondary,
        onSecondary = Color.White,
        secondaryContainer = RetroSecondaryContainer,
        onSecondaryContainer = Color(0xFF00302B),
        tertiary = RetroTertiary,
        background = RetroBgLight,
        onBackground = Color(0xFF1A1710),
        surface = RetroSurfaceLight,
        onSurface = Color(0xFF1A1710),
        surfaceVariant = RetroSurfaceVarLight,
        onSurfaceVariant = Color(0xFF574F3D),
        outline = Color(0xFF1A1710),
        outlineVariant = Color(0xFF8E8367)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFFFAED),
        containerLow = Color(0xFFFBF5E4),
        container = Color(0xFFF2E8CE),
        containerHigh = Color(0xFFE7DBC0),
        containerHighest = Color(0xFFDBD0B3),
        onTertiaryColor = Color(0xFF261C00),
        tertiaryCont = Color(0xFFFFE9A3),
        onTertiaryCont = Color(0xFF382800),
        invSurface = Color(0xFF1A1710),
        invOnSurface = Color(0xFFFBF5E4),
        invPrimary = RetroTertiary
    )

    MemoriesssThemeId.ELITE_ROYAL_INDIGO -> if (dark) darkColorScheme(
        primary = Color(0xFFA5A6FF),
        onPrimary = Color(0xFF160E6B),
        primaryContainer = Color(0xFF2B2494),
        onPrimaryContainer = Color(0xFFE2E0FF),
        secondary = Color(0xFFFF86B7),
        onSecondary = Color(0xFF590029),
        secondaryContainer = Color(0xFF7D0940),
        onSecondaryContainer = Color(0xFFFFD8E8),
        tertiary = Color(0xFFFBBF24),
        background = EliteIndigoBgDark,
        onBackground = Color(0xFFECECFF),
        surface = EliteIndigoSurfaceDark,
        onSurface = Color(0xFFECECFF),
        surfaceVariant = EliteIndigoSurfaceVarDark,
        onSurfaceVariant = Color(0xFFC1C1E6),
        outline = Color(0xFF52528A),
        outlineVariant = Color(0xFF2E2E5C)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF070714),
        containerLow = Color(0xFF111126),
        container = Color(0xFF171732),
        containerHigh = Color(0xFF212144),
        containerHighest = Color(0xFF2B2B56),
        onTertiaryColor = Color(0xFF3E2800),
        tertiaryCont = Color(0xFF5B3B00),
        onTertiaryCont = Color(0xFFFFE59E),
        invSurface = Color(0xFFECECFF),
        invOnSurface = Color(0xFF14142B),
        invPrimary = EliteIndigoPrimary
    ) else lightColorScheme(
        primary = EliteIndigoPrimary,
        onPrimary = Color.White,
        primaryContainer = EliteIndigoPrimaryContainer,
        onPrimaryContainer = Color(0xFF140D66),
        secondary = EliteIndigoSecondary,
        onSecondary = Color.White,
        secondaryContainer = EliteIndigoSecondaryContainer,
        onSecondaryContainer = Color(0xFF520024),
        tertiary = EliteIndigoTertiary,
        background = EliteIndigoBgLight,
        onBackground = Color(0xFF121230),
        surface = EliteIndigoSurfaceLight,
        onSurface = Color(0xFF121230),
        surfaceVariant = EliteIndigoSurfaceVarLight,
        onSurfaceVariant = Color(0xFF474775),
        outline = Color(0xFFA7A7D9),
        outlineVariant = Color(0xFFD2D2F2)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFF0F0FD),
        containerLow = Color(0xFFEBEBFD),
        container = Color(0xFFDFDFFA),
        containerHigh = Color(0xFFD2D2F5),
        containerHighest = Color(0xFFC3C3EE),
        onTertiaryColor = Color(0xFF332000),
        tertiaryCont = Color(0xFFFFEBB8),
        onTertiaryCont = Color(0xFF402A00),
        invSurface = Color(0xFF161634),
        invOnSurface = Color(0xFFF0F0FD),
        invPrimary = Color(0xFFA5A6FF)
    )

    MemoriesssThemeId.EMERALD_GLASS -> if (dark) darkColorScheme(
        primary = Color(0xFF5EEAD4),
        onPrimary = Color(0xFF00382C),
        primaryContainer = Color(0xFF05523E),
        onPrimaryContainer = Color(0xFFA7F3D0),
        secondary = Color(0xFF7DD3FC),
        onSecondary = Color(0xFF003549),
        secondaryContainer = Color(0xFF084C6E),
        onSecondaryContainer = Color(0xFFCDEEFF),
        tertiary = Color(0xFFFBBF24),
        background = EmeraldGlassBgDark,
        onBackground = Color(0xFFE2F7F0),
        surface = EmeraldGlassSurfaceDark,
        onSurface = Color(0xFFE2F7F0),
        surfaceVariant = EmeraldGlassSurfaceVarDark,
        onSurfaceVariant = Color(0xFFAED3C7),
        outline = Color(0xFF3C6E5F),
        outlineVariant = Color(0xFF214237)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF05110E),
        containerLow = Color(0xFF0D1F1A),
        container = Color(0xFF132922),
        containerHigh = Color(0xFF1A352C),
        containerHighest = Color(0xFF234439),
        onTertiaryColor = Color(0xFF3D2700),
        tertiaryCont = Color(0xFF573900),
        onTertiaryCont = Color(0xFFFFE4A0),
        invSurface = Color(0xFFE2F7F0),
        invOnSurface = Color(0xFF10241E),
        invPrimary = EmeraldGlassPrimary
    ) else lightColorScheme(
        primary = EmeraldGlassPrimary,
        onPrimary = Color.White,
        primaryContainer = EmeraldGlassPrimaryContainer,
        onPrimaryContainer = Color(0xFF003826),
        secondary = EmeraldGlassSecondary,
        onSecondary = Color.White,
        secondaryContainer = EmeraldGlassSecondaryContainer,
        onSecondaryContainer = Color(0xFF003247),
        tertiary = EmeraldGlassTertiary,
        background = EmeraldGlassBgLight,
        onBackground = Color(0xFF0B241C),
        surface = EmeraldGlassSurfaceLight,
        onSurface = Color(0xFF0B241C),
        surfaceVariant = EmeraldGlassSurfaceVarLight,
        onSurfaceVariant = Color(0xFF3A6153),
        outline = Color(0xFF93C7B5),
        outlineVariant = Color(0xFFC2E3D7)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFEAF7F2),
        containerLow = Color(0xFFE2F4ED),
        container = Color(0xFFD2EDE3),
        containerHigh = Color(0xFFC1E4D7),
        containerHighest = Color(0xFFB0DBC9),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFFFE8BA),
        onTertiaryCont = Color(0xFF3E2600),
        invSurface = Color(0xFF10241E),
        invOnSurface = Color(0xFFEAF7F2),
        invPrimary = Color(0xFF5EEAD4)
    )

    MemoriesssThemeId.CRIMSON_VELVET -> if (dark) darkColorScheme(
        primary = Color(0xFFFF8A8A),
        onPrimary = Color(0xFF5C0505),
        primaryContainer = Color(0xFF841010),
        onPrimaryContainer = Color(0xFFFFDAD6),
        secondary = Color(0xFFFFB284),
        onSecondary = Color(0xFF522000),
        secondaryContainer = Color(0xFF753006),
        onSecondaryContainer = Color(0xFFFFDEC9),
        tertiary = Color(0xFFFACC15),
        background = CrimsonVelvetBgDark,
        onBackground = Color(0xFFFCECEC),
        surface = CrimsonVelvetSurfaceDark,
        onSurface = Color(0xFFFCECEC),
        surfaceVariant = CrimsonVelvetSurfaceVarDark,
        onSurfaceVariant = Color(0xFFDDBBBB),
        outline = Color(0xFF75474D),
        outlineVariant = Color(0xFF47252B)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF120709),
        containerLow = Color(0xFF200E11),
        container = Color(0xFF2B1418),
        containerHigh = Color(0xFF381C21),
        containerHighest = Color(0xFF47252B),
        onTertiaryColor = Color(0xFF3B2D00),
        tertiaryCont = Color(0xFF544100),
        onTertiaryCont = Color(0xFFFFEB99),
        invSurface = Color(0xFFFCECEC),
        invOnSurface = Color(0xFF261215),
        invPrimary = CrimsonVelvetPrimary
    ) else lightColorScheme(
        primary = CrimsonVelvetPrimary,
        onPrimary = Color.White,
        primaryContainer = CrimsonVelvetPrimaryContainer,
        onPrimaryContainer = Color(0xFF4D0505),
        secondary = CrimsonVelvetSecondary,
        onSecondary = Color.White,
        secondaryContainer = CrimsonVelvetSecondaryContainer,
        onSecondaryContainer = Color(0xFF471A00),
        tertiary = CrimsonVelvetTertiary,
        background = CrimsonVelvetBgLight,
        onBackground = Color(0xFF2B1012),
        surface = CrimsonVelvetSurfaceLight,
        onSurface = Color(0xFF2B1012),
        surfaceVariant = CrimsonVelvetSurfaceVarLight,
        onSurfaceVariant = Color(0xFF724A4E),
        outline = Color(0xFFD4A7AB),
        outlineVariant = Color(0xFFECD0D2)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFBF0F0),
        containerLow = Color(0xFFF9EAEB),
        container = Color(0xFFF3DDDD),
        containerHigh = Color(0xFFECCFCF),
        containerHighest = Color(0xFFE3C0C1),
        onTertiaryColor = Color(0xFF332600),
        tertiaryCont = Color(0xFFFFEEAC),
        onTertiaryCont = Color(0xFF3D2D00),
        invSurface = Color(0xFF281215),
        invOnSurface = Color(0xFFFBF0F0),
        invPrimary = Color(0xFFFF8A8A)
    )

    MemoriesssThemeId.SOLAR_GOLD -> if (dark) darkColorScheme(
        primary = Color(0xFFFBBF24),
        onPrimary = Color(0xFF422800),
        primaryContainer = Color(0xFF613D00),
        onPrimaryContainer = Color(0xFFFFE5BD),
        secondary = Color(0xFFFDBA74),
        onSecondary = Color(0xFF4A2200),
        secondaryContainer = Color(0xFF693304),
        onSecondaryContainer = Color(0xFFFFDEC2),
        tertiary = Color(0xFFA3E635),
        background = SolarGoldBgDark,
        onBackground = Color(0xFFFAF2E4),
        surface = SolarGoldSurfaceDark,
        onSurface = Color(0xFFFAF2E4),
        surfaceVariant = SolarGoldSurfaceVarDark,
        onSurfaceVariant = Color(0xFFD4C2A3),
        outline = Color(0xFF735E3C),
        outlineVariant = Color(0xFF45361F)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF120E06),
        containerLow = Color(0xFF20190C),
        container = Color(0xFF2B2111),
        containerHigh = Color(0xFF382B16),
        containerHighest = Color(0xFF46371D),
        onTertiaryColor = Color(0xFF1E3600),
        tertiaryCont = Color(0xFF2F5005),
        onTertiaryCont = Color(0xFFD9F99D),
        invSurface = Color(0xFFFAF2E4),
        invOnSurface = Color(0xFF261E0F),
        invPrimary = SolarGoldPrimary
    ) else lightColorScheme(
        primary = SolarGoldPrimary,
        onPrimary = Color.White,
        primaryContainer = SolarGoldPrimaryContainer,
        onPrimaryContainer = Color(0xFF402400),
        secondary = SolarGoldSecondary,
        onSecondary = Color.White,
        secondaryContainer = SolarGoldSecondaryContainer,
        onSecondaryContainer = Color(0xFF421D00),
        tertiary = SolarGoldTertiary,
        background = SolarGoldBgLight,
        onBackground = Color(0xFF291F0C),
        surface = SolarGoldSurfaceLight,
        onSurface = Color(0xFF291F0C),
        surfaceVariant = SolarGoldSurfaceVarLight,
        onSurfaceVariant = Color(0xFF6B5939),
        outline = Color(0xFFCBB68E),
        outlineVariant = Color(0xFFE7D7BA)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFFDF5E6),
        containerLow = Color(0xFFFAF0DA),
        container = Color(0xFFF3E4C6),
        containerHigh = Color(0xFFEBD7B0),
        containerHighest = Color(0xFFE2CA99),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFDCEFC2),
        onTertiaryCont = Color(0xFF1F3802),
        invSurface = Color(0xFF261E0F),
        invOnSurface = Color(0xFFFDF5E6),
        invPrimary = Color(0xFFFBBF24)
    )

    MemoriesssThemeId.ARCTIC_COBALT -> if (dark) darkColorScheme(
        primary = Color(0xFF93C5FD),
        onPrimary = Color(0xFF002D6B),
        primaryContainer = Color(0xFF0C4196),
        onPrimaryContainer = Color(0xFFD6E4FF),
        secondary = Color(0xFF67E8F9),
        onSecondary = Color(0xFF003640),
        secondaryContainer = Color(0xFF065260),
        onSecondaryContainer = Color(0xFFC5F4FC),
        tertiary = Color(0xFFA5B4FC),
        background = ArcticCobaltBgDark,
        onBackground = Color(0xFFE8F0FC),
        surface = ArcticCobaltSurfaceDark,
        onSurface = Color(0xFFE8F0FC),
        surfaceVariant = ArcticCobaltSurfaceVarDark,
        onSurfaceVariant = Color(0xFFB3C4E0),
        outline = Color(0xFF47608C),
        outlineVariant = Color(0xFF243554)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFF060B16),
        containerLow = Color(0xFF0E1729),
        container = Color(0xFF142038),
        containerHigh = Color(0xFF1C2C4A),
        containerHighest = Color(0xFF25395E),
        onTertiaryColor = Color(0xFF1B1F6B),
        tertiaryCont = Color(0xFF313894),
        onTertiaryCont = Color(0xFFE0E5FF),
        invSurface = Color(0xFFE8F0FC),
        invOnSurface = Color(0xFF121C30),
        invPrimary = ArcticCobaltPrimary
    ) else lightColorScheme(
        primary = ArcticCobaltPrimary,
        onPrimary = Color.White,
        primaryContainer = ArcticCobaltPrimaryContainer,
        onPrimaryContainer = Color(0xFF06256E),
        secondary = ArcticCobaltSecondary,
        onSecondary = Color.White,
        secondaryContainer = ArcticCobaltSecondaryContainer,
        onSecondaryContainer = Color(0xFF003540),
        tertiary = ArcticCobaltTertiary,
        background = ArcticCobaltBgLight,
        onBackground = Color(0xFF0C1830),
        surface = ArcticCobaltSurfaceLight,
        onSurface = Color(0xFF0C1830),
        surfaceVariant = ArcticCobaltSurfaceVarLight,
        onSurfaceVariant = Color(0xFF3E5275),
        outline = Color(0xFF9DB4D9),
        outlineVariant = Color(0xFFC8D8F0)
    ).withMemoriesssTonalRoles(
        containerLowest = Color(0xFFECF2FC),
        containerLow = Color(0xFFE3ECFB),
        container = Color(0xFFD4E2F8),
        containerHigh = Color(0xFFC4D7F4),
        containerHighest = Color(0xFFB3CBEF),
        onTertiaryColor = Color.White,
        tertiaryCont = Color(0xFFE0E3FF),
        onTertiaryCont = Color(0xFF191D6E),
        invSurface = Color(0xFF121C30),
        invOnSurface = Color(0xFFECF2FC),
        invPrimary = Color(0xFF93C5FD)
    )
}

internal fun buildStyleSpec(id: MemoriesssThemeId, dark: Boolean): MemoriesssStyleSpec = when (id) {
    MemoriesssThemeId.SKYLIGHT -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFE8F3FF),
        shutterInnerColor = Color.White,
        shutterAccentColor = SkylightPrimary,
        displayFont = OutfitFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFFAFCFF),
        filmAccentLabel = "SKY 200"
    )
    MemoriesssThemeId.TANGERINE_POP -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 30.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFFFE6DA),
        shutterInnerColor = Color.White,
        shutterAccentColor = TangerinePrimary,
        displayFont = FredokaFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFFFFBF7),
        filmAccentLabel = "POP 400"
    )
    MemoriesssThemeId.LAVENDER_FIZZ -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 30.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFECE6FF),
        shutterInnerColor = Color.White,
        shutterAccentColor = LavenderPrimary,
        displayFont = SyneFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFFCFBFF),
        filmAccentLabel = "FIZZ 400"
    )
    MemoriesssThemeId.MATCHA_BERRY -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 26.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFD9F3DD),
        shutterInnerColor = Color.White,
        shutterAccentColor = MatchaPrimary,
        displayFont = FrauncesFontFamily,
        labelFont = PlusJakartaSansFontFamily,
        polaroidDefaultBg = Color(0xFFFBFDF9),
        filmAccentLabel = "LEAF 100"
    )
    MemoriesssThemeId.COBALT_ELECTRIC -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFE0E5FF),
        shutterInnerColor = Color.White,
        shutterAccentColor = CobaltPrimary,
        displayFont = UnboundedFontFamily,
        labelFont = OutfitFontFamily,
        polaroidDefaultBg = Color(0xFFFAFBFF),
        filmAccentLabel = "BLUE 800"
    )
    MemoriesssThemeId.CITRUS_LIME -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFE4F7C8),
        shutterInnerColor = Color.White,
        shutterAccentColor = CitrusPrimary,
        displayFont = BricolageGrotesqueFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFFCFEF7),
        filmAccentLabel = "ZEST 200"
    )
    MemoriesssThemeId.SOFT_PASTEL -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFFFF4F6),
        shutterInnerColor = Color.White,
        shutterAccentColor = PastelPrimary,
        displayFont = BricolageGrotesqueFontFamily,
        labelFont = PlusJakartaSansFontFamily,
        polaroidDefaultBg = Color(0xFFFFFBF7),
        filmAccentLabel = "SOFT 200"
    )
    MemoriesssThemeId.VINTAGE_FILM -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 22.dp,
        chipCorner = 18.dp,
        cardBorderWidth = 1.5.dp,
        shutterRingColor = Color(0xFFF6E6CD),
        shutterInnerColor = Color(0xFFFFFAF2),
        shutterAccentColor = VintageSecondary,
        displayFont = FrauncesFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFFF9F1E2),
        filmAccentLabel = "GOLD 400"
    )
    MemoriesssThemeId.MINIMAL_WHITE -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 22.dp,
        chipCorner = 18.dp,
        cardBorderWidth = 0.75.dp,
        shutterRingColor = if (dark) Color(0xFFFAFAFA) else Color.White,
        shutterInnerColor = Color.White,
        shutterAccentColor = Color(0xFF1D1D1F),
        displayFont = BricolageGrotesqueFontFamily,
        labelFont = PlusJakartaSansFontFamily,
        polaroidDefaultBg = Color.White,
        filmAccentLabel = "MONO 100"
    )
    MemoriesssThemeId.MIDNIGHT -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 24.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFE68A4C),
        shutterInnerColor = Color(0xFFF5F7FA),
        shutterAccentColor = MidnightPrimary,
        displayFont = SpaceGroteskFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFF191F2B),
        filmAccentLabel = "CINE 800T"
    )
    MemoriesssThemeId.SAKURA -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 30.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFFFE5EC),
        shutterInnerColor = Color.White,
        shutterAccentColor = SakuraPrimary,
        displayFont = FrauncesFontFamily,
        labelFont = PlusJakartaSansFontFamily,
        polaroidDefaultBg = Color(0xFFFFF8FA),
        filmAccentLabel = "PETAL 400"
    )
    MemoriesssThemeId.FOREST -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 22.dp,
        chipCorner = 20.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFD7E5DA),
        shutterInnerColor = Color(0xFFF8FAF6),
        shutterAccentColor = ForestPrimary,
        displayFont = FrauncesFontFamily,
        labelFont = PlusJakartaSansFontFamily,
        polaroidDefaultBg = Color(0xFFF6F7F1),
        filmAccentLabel = "VELVIA 50"
    )
    MemoriesssThemeId.CLASSIC_CAMERA -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 22.dp,
        chipCorner = 20.dp,
        cardBorderWidth = 1.5.dp,
        shutterRingColor = Color(0xFFDADCE0),
        shutterInnerColor = Color(0xFFC73E3A),
        shutterAccentColor = ClassicPrimary,
        displayFont = SpaceGroteskFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFFF5F3EC),
        filmAccentLabel = "RANGE 400"
    )
    MemoriesssThemeId.OCEAN_GLOW -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFD2F4FA),
        shutterInnerColor = Color.White,
        shutterAccentColor = OceanPrimary,
        displayFont = OutfitFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFF7FCFD),
        filmAccentLabel = "AQUA 200"
    )
    MemoriesssThemeId.AMETHYST_NEON -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 30.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFECDCFF),
        shutterInnerColor = Color.White,
        shutterAccentColor = AmethystPrimary,
        displayFont = SyneFontFamily,
        labelFont = OutfitFontFamily,
        polaroidDefaultBg = Color(0xFFFBF8FF),
        filmAccentLabel = "IRIS 800"
    )
    MemoriesssThemeId.MOCHA_CREAM -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 22.dp,
        chipCorner = 20.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFF4E4D6),
        shutterInnerColor = Color(0xFFFFFCF9),
        shutterAccentColor = MochaPrimary,
        displayFont = FrauncesFontFamily,
        labelFont = PlusJakartaSansFontFamily,
        polaroidDefaultBg = Color(0xFFFAF3EC),
        filmAccentLabel = "CREMA 100"
    )
    MemoriesssThemeId.NEON_NOIR -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 20.dp,
        chipCorner = 16.dp,
        cardBorderWidth = 1.25.dp,
        shutterRingColor = Color(0xFF00E5C3),
        shutterInnerColor = Color(0xFF141820),
        shutterAccentColor = NeonNoirSecondary,
        displayFont = UnboundedFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFF12161D),
        filmAccentLabel = "CYBER 1600"
    )
    MemoriesssThemeId.PRO_MASTER -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 20.dp,
        chipCorner = 18.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = ProMasterGold,
        shutterInnerColor = ProMasterPrimary,
        shutterAccentColor = ProMasterSecondary,
        displayFont = SpaceGroteskFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFF131519),
        filmAccentLabel = "PRO 100",
        uiParadigm = CameraUiParadigm.PRO_SYSTEM
    )
    MemoriesssThemeId.RANGEFINDER_CLASSIC -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 22.dp,
        chipCorner = 18.dp,
        cardBorderWidth = 1.5.dp,
        shutterRingColor = RangefinderTertiary,
        shutterInnerColor = RangefinderPrimary,
        shutterAccentColor = RangefinderTertiary,
        displayFont = FrauncesFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFFF6F1E6),
        filmAccentLabel = "M-EXP 400",
        uiParadigm = CameraUiParadigm.CLASSIC_VINTAGE
    )
    MemoriesssThemeId.NEUMORPHIC_SOFT -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 26.dp,
        chipCorner = 24.dp,
        cardBorderWidth = 0.dp,
        shutterRingColor = if (dark) Color(0xFF282D35) else Color(0xFFE6EAF0),
        shutterInnerColor = if (dark) Color(0xFF7B90FF) else NeumorphicPrimary,
        shutterAccentColor = NeumorphicSecondary,
        displayFont = OutfitFontFamily,
        labelFont = DmSansFontFamily,
        polaroidDefaultBg = Color(0xFFEBF0F6),
        filmAccentLabel = "CLAY 200",
        uiParadigm = CameraUiParadigm.NEUMORPHIC_SOFT
    )
    MemoriesssThemeId.RETRO_CAMCORDER -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 20.dp,
        chipCorner = 18.dp,
        cardBorderWidth = 2.dp,
        shutterRingColor = RetroTertiary,
        shutterInnerColor = RetroPrimary,
        shutterAccentColor = RetroSecondary,
        displayFont = UnboundedFontFamily,
        labelFont = JetBrainsMonoFontFamily,
        polaroidDefaultBg = Color(0xFFFBF5E4),
        filmAccentLabel = "VHS SP",
        uiParadigm = CameraUiParadigm.RETRO_PIXEL
    )
    MemoriesssThemeId.ELITE_ROYAL_INDIGO -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFE0DEFF),
        shutterInnerColor = Color.White,
        shutterAccentColor = EliteIndigoPrimary,
        displayFont = SoraFontFamily,
        labelFont = InterFontFamily,
        polaroidDefaultBg = Color(0xFFF2F2FD),
        filmAccentLabel = "ELITE 400"
    )
    MemoriesssThemeId.EMERALD_GLASS -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFC2F5E3),
        shutterInnerColor = Color.White,
        shutterAccentColor = EmeraldGlassPrimary,
        displayFont = ManropeFontFamily,
        labelFont = InterFontFamily,
        polaroidDefaultBg = Color(0xFFEBF7F2),
        filmAccentLabel = "JADE 200"
    )
    MemoriesssThemeId.CRIMSON_VELVET -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 24.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.25.dp,
        shutterRingColor = Color(0xFFFFDAD6),
        shutterInnerColor = Color(0xFFFFF2F2),
        shutterAccentColor = CrimsonVelvetPrimary,
        displayFont = CormorantGaramondFontFamily,
        labelFont = RobotoMonoFontFamily,
        polaroidDefaultBg = Color(0xFFF9ECEC),
        filmAccentLabel = "CINE 500T"
    )
    MemoriesssThemeId.SOLAR_GOLD -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 26.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFFFE5BD),
        shutterInnerColor = Color.White,
        shutterAccentColor = SolarGoldPrimary,
        displayFont = LexendFontFamily,
        labelFont = RobotoMonoFontFamily,
        polaroidDefaultBg = Color(0xFFFAF2E1),
        filmAccentLabel = "GOLD 800"
    )
    MemoriesssThemeId.ARCTIC_COBALT -> MemoriesssStyleSpec(
        themeId = id,
        cardCorner = 28.dp,
        chipCorner = 50.dp,
        cardBorderWidth = 1.dp,
        shutterRingColor = Color(0xFFD6E4FF),
        shutterInnerColor = Color.White,
        shutterAccentColor = ArcticCobaltPrimary,
        displayFont = ArchivoFontFamily,
        labelFont = RobotoMonoFontFamily,
        polaroidDefaultBg = Color(0xFFEBF1FB),
        filmAccentLabel = "ICE 100"
    )
}

@Composable
fun MemoriesssTheme(
    themeId: MemoriesssThemeId = MemoriesssThemeId.SKYLIGHT,
    fontStyle: AppFontStyle = AppFontStyle.THEME_DEFAULT,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = buildColorScheme(themeId, darkTheme)
    val styleSpec = buildStyleSpec(themeId, darkTheme)
    val resolvedDisplay = fontStyle.displayOverride ?: styleSpec.displayFont
    val resolvedBody = fontStyle.bodyOverride ?: PlusJakartaSansFontFamily
    val resolvedLabel = fontStyle.labelOverride ?: styleSpec.labelFont
    val effectiveSpec = styleSpec.copy(displayFont = resolvedDisplay, labelFont = resolvedLabel)

    val shapes = Shapes(
        extraSmall = RoundedCornerShape((styleSpec.cardCorner * 0.35f).coerceAtLeast(8.dp)),
        small = RoundedCornerShape((styleSpec.cardCorner * 0.55f).coerceAtLeast(12.dp)),
        medium = RoundedCornerShape(styleSpec.cardCorner),
        large = RoundedCornerShape(styleSpec.cardCorner + 6.dp),
        extraLarge = RoundedCornerShape(styleSpec.cardCorner + 14.dp)
    )
    val typography = buildMemoriesssTypography(
        displayFamily = resolvedDisplay,
        bodyFamily = resolvedBody,
        labelFamily = resolvedLabel
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.decorView.setBackgroundColor(colorScheme.background.toArgb())
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMemoriesssStyle provides effectiveSpec) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
