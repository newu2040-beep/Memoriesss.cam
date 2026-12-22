package com.example.processing

import androidx.compose.ui.graphics.Color
import com.example.data.model.FilmFilterSpec
import com.example.data.model.FilterCategory

/**
 * V8.9ULTRAELITE Expansion Pack: EXACTLY 77 unique, individually engineered film & scene filters.
 * Combined with the 123 core filters in [FilmFilters], total filter count is EXACTLY 200.
 *
 * Breakdown (must equal 77 exactly):
 * - Signature Rolls (Golden Roll, VHS Diary, CCD Memories, Disposable 99): 4
 * - Places & Destinations: 12
 * - Nature & Landscapes: 12
 * - Family & Warm Moments: 10
 * - Animals & Wildlife: 10
 * - Houses & Interiors: 10
 * - Buildings & Skylines: 10
 * - Shops & Everyday Life: 9
 */
internal object UltraEliteFilters77 {
    private fun m(
        contrast: Float = 1f,
        brightness: Float = 0f,
        saturation: Float = 1f,
        rScale: Float = 1f,
        gScale: Float = 1f,
        bScale: Float = 1f,
        rOffset: Float = 0f,
        gOffset: Float = 0f,
        bOffset: Float = 0f,
        sepia: Float = 0f
    ): FloatArray = FilmFilters.buildMatrix(
        contrast = contrast,
        brightness = brightness,
        saturation = saturation,
        rScale = rScale,
        gScale = gScale,
        bScale = bScale,
        rOffset = rOffset,
        gOffset = gOffset,
        bOffset = bOffset,
        sepia = sepia
    )

    val all: List<FilmFilterSpec> = listOf(
        // ============================================================
        // 1. SIGNATURE REQUESTED ROLLS (4 filters)
        // ============================================================
        FilmFilterSpec(
            id = "golden_roll",
            name = "Golden Roll",
            category = FilterCategory.FILM,
            stockLabel = "GOLD ROLL 200",
            colorMatrix = m(contrast = 1.11f, brightness = 6f, saturation = 1.18f, rScale = 1.12f, gScale = 1.04f, bScale = 0.84f, rOffset = 10f, gOffset = 5f, bOffset = -8f),
            warmth = 0.24f, grain = 0.16f, vignette = 0.16f, halation = 0.22f, splitWarmthBoost = 0.26f, highlightRolloff = 0.28f, vibranceBoost = 0.20f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.VINTAGE, FilterCategory.FAMILY),
            previewColor = Color(0xFFD99A3B)
        ),
        FilmFilterSpec(
            id = "vhs_diary",
            name = "VHS Diary",
            category = FilterCategory.VINTAGE,
            stockLabel = "VHS SP-94",
            colorMatrix = m(contrast = 0.94f, brightness = 7f, saturation = 0.92f, rScale = 1.09f, gScale = 0.96f, bScale = 1.08f, rOffset = 9f, gOffset = 2f, bOffset = 10f),
            fade = 0.26f, grain = 0.34f, vignette = 0.28f, softGlow = 0.24f, lightLeak = 0.18f, shadowToneLift = 0.30f, splitCoolBoost = 0.20f,
            secondaryCategories = setOf(FilterCategory.FUJI_Y2K, FilterCategory.FAMILY),
            previewColor = Color(0xFF9C7AA6)
        ),
        FilmFilterSpec(
            id = "ccd_memories",
            name = "CCD Memories",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "CCD 2004",
            colorMatrix = m(contrast = 1.16f, brightness = 5f, saturation = 1.14f, rScale = 0.97f, gScale = 1.04f, bScale = 1.12f, rOffset = -2f, gOffset = 4f, bOffset = 9f),
            grain = 0.14f, vignette = 0.12f, softGlow = 0.16f, sharpnessBoost = 0.26f, clarityBoost = 0.18f, splitCoolBoost = 0.22f, halation = 0.14f,
            secondaryCategories = setOf(FilterCategory.AESTHETIC, FilterCategory.VINTAGE),
            previewColor = Color(0xFF6EA5C7)
        ),
        FilmFilterSpec(
            id = "disposable_99",
            name = "Disposable 99",
            category = FilterCategory.VINTAGE,
            stockLabel = "FLASH 99",
            colorMatrix = m(contrast = 1.14f, brightness = 9f, saturation = 1.08f, rScale = 1.06f, gScale = 1.09f, bScale = 0.89f, rOffset = 6f, gOffset = 8f, bOffset = -6f),
            fade = 0.18f, grain = 0.32f, vignette = 0.26f, lightLeak = 0.20f, shadowToneLift = 0.22f, halation = 0.18f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.FILM, FilterCategory.FAMILY),
            previewColor = Color(0xFF79A372)
        ),

        // ============================================================
        // 2. PLACES & DESTINATIONS (12 filters)
        // ============================================================
        FilmFilterSpec(
            id = "amalfi_lemon",
            name = "Amalfi Lemon",
            category = FilterCategory.PLACES,
            stockLabel = "AMALFI 100",
            colorMatrix = m(contrast = 1.10f, brightness = 8f, saturation = 1.24f, rScale = 1.07f, gScale = 1.05f, bScale = 0.94f, rOffset = 6f, gOffset = 6f, bOffset = -2f),
            warmth = 0.16f, vibranceBoost = 0.30f, highlightRolloff = 0.24f, splitWarmthBoost = 0.18f, skinSafe = true,
            previewColor = Color(0xFFEBD05B)
        ),
        FilmFilterSpec(
            id = "santorini_cobalt",
            name = "Santorini Cobalt",
            category = FilterCategory.PLACES,
            stockLabel = "AEGEAN 50",
            colorMatrix = m(contrast = 1.18f, brightness = 7f, saturation = 1.20f, rScale = 0.94f, gScale = 1.02f, bScale = 1.18f, rOffset = -4f, gOffset = 2f, bOffset = 10f),
            clarityBoost = 0.24f, sharpnessBoost = 0.18f, vibranceBoost = 0.26f, splitCoolBoost = 0.22f,
            previewColor = Color(0xFF2866C9)
        ),
        FilmFilterSpec(
            id = "kyoto_bamboo",
            name = "Kyoto Bamboo",
            category = FilterCategory.PLACES,
            stockLabel = "KYOTO 400",
            colorMatrix = m(contrast = 1.05f, brightness = 3f, saturation = 0.96f, rScale = 0.92f, gScale = 1.09f, bScale = 0.97f, rOffset = -5f, gOffset = 8f, bOffset = 1f),
            fade = 0.14f, grain = 0.16f, shadowToneLift = 0.20f, splitCoolBoost = 0.16f, highlightRolloff = 0.24f,
            previewColor = Color(0xFF4C7C5B)
        ),
        FilmFilterSpec(
            id = "lisbon_tram",
            name = "Lisbon Tram",
            category = FilterCategory.PLACES,
            stockLabel = "LISBOA 200",
            colorMatrix = m(contrast = 1.12f, brightness = 5f, saturation = 1.15f, rScale = 1.14f, gScale = 1.03f, bScale = 0.86f, rOffset = 11f, gOffset = 5f, bOffset = -7f),
            grain = 0.18f, vignette = 0.14f, splitWarmthBoost = 0.22f, clarityBoost = 0.16f,
            previewColor = Color(0xFFDFB13E)
        ),
        FilmFilterSpec(
            id = "marrakech_spice",
            name = "Marrakech Spice",
            category = FilterCategory.PLACES,
            stockLabel = "SOUK 400",
            colorMatrix = m(contrast = 1.16f, brightness = 2f, saturation = 1.22f, rScale = 1.18f, gScale = 0.98f, bScale = 0.80f, rOffset = 14f, gOffset = 2f, bOffset = -12f),
            grain = 0.20f, vignette = 0.22f, halation = 0.18f, splitWarmthBoost = 0.30f, crushedBlacks = 0.12f,
            previewColor = Color(0xFFC45B37)
        ),
        FilmFilterSpec(
            id = "parisian_mist",
            name = "Parisian Mist",
            category = FilterCategory.PLACES,
            stockLabel = "SEINE 160",
            colorMatrix = m(contrast = 0.94f, brightness = 9f, saturation = 0.82f, rScale = 1.02f, gScale = 1.00f, bScale = 1.05f, rOffset = 6f, gOffset = 5f, bOffset = 8f),
            fade = 0.22f, softGlow = 0.20f, shadowToneLift = 0.28f, highlightRolloff = 0.30f, skinSafe = true,
            previewColor = Color(0xFFBDC3CC)
        ),
        FilmFilterSpec(
            id = "reykjavik_ice",
            name = "Reykjavik Ice",
            category = FilterCategory.PLACES,
            stockLabel = "NORDIC 100",
            colorMatrix = m(contrast = 1.12f, brightness = 6f, saturation = 0.78f, rScale = 0.88f, gScale = 1.01f, bScale = 1.16f, rOffset = -6f, gOffset = 2f, bOffset = 12f),
            clarityBoost = 0.22f, splitCoolBoost = 0.28f, highlightRolloff = 0.22f,
            previewColor = Color(0xFF9AC5DC)
        ),
        FilmFilterSpec(
            id = "havana_sunset",
            name = "Havana Sunset",
            category = FilterCategory.PLACES,
            stockLabel = "HAVANA 800",
            colorMatrix = m(contrast = 1.08f, brightness = 4f, saturation = 1.26f, rScale = 1.19f, gScale = 1.01f, bScale = 0.88f, rOffset = 14f, gOffset = 3f, bOffset = -5f),
            grain = 0.24f, halation = 0.28f, lightLeak = 0.16f, splitWarmthBoost = 0.26f,
            previewColor = Color(0xFFEB7C55)
        ),
        FilmFilterSpec(
            id = "venice_canal",
            name = "Venice Canal",
            category = FilterCategory.PLACES,
            stockLabel = "VENETO 200",
            colorMatrix = m(contrast = 1.06f, brightness = 4f, saturation = 1.06f, rScale = 1.08f, gScale = 1.03f, bScale = 0.98f, rOffset = 7f, gOffset = 5f, bOffset = 1f),
            fade = 0.12f, grain = 0.16f, vignette = 0.18f, splitWarmthBoost = 0.18f, splitCoolBoost = 0.14f,
            previewColor = Color(0xFF5D9297)
        ),
        FilmFilterSpec(
            id = "cappadocia_dawn",
            name = "Cappadocia Dawn",
            category = FilterCategory.PLACES,
            stockLabel = "DAWN 400",
            colorMatrix = m(contrast = 1.03f, brightness = 8f, saturation = 1.12f, rScale = 1.15f, gScale = 0.99f, bScale = 0.96f, rOffset = 12f, gOffset = 3f, bOffset = 2f),
            softGlow = 0.24f, halation = 0.22f, highlightRolloff = 0.30f, shadowToneLift = 0.18f,
            previewColor = Color(0xFFE6A299)
        ),
        FilmFilterSpec(
            id = "big_sur_fog",
            name = "Big Sur Fog",
            category = FilterCategory.PLACES,
            stockLabel = "COAST 400",
            colorMatrix = m(contrast = 0.98f, brightness = 5f, saturation = 0.86f, rScale = 0.95f, gScale = 1.03f, bScale = 1.07f, rOffset = 2f, gOffset = 6f, bOffset = 7f),
            fade = 0.20f, grain = 0.18f, shadowToneLift = 0.26f, splitCoolBoost = 0.22f,
            previewColor = Color(0xFF7FA3A6)
        ),
        FilmFilterSpec(
            id = "alpine_pass",
            name = "Alpine Pass",
            category = FilterCategory.PLACES,
            stockLabel = "ALPS 50",
            colorMatrix = m(contrast = 1.15f, brightness = 4f, saturation = 1.14f, rScale = 0.94f, gScale = 1.04f, bScale = 1.10f, rOffset = -3f, gOffset = 3f, bOffset = 6f),
            clarityBoost = 0.28f, sharpnessBoost = 0.24f, highlightRolloff = 0.18f,
            previewColor = Color(0xFF4F7EA8)
        ),

        // ============================================================
        // 3. NATURE & LANDSCAPES (12 filters)
        // ============================================================
        FilmFilterSpec(
            id = "pine_valley",
            name = "Pine Valley",
            category = FilterCategory.NATURE,
            stockLabel = "PINE 100",
            colorMatrix = m(contrast = 1.12f, brightness = 1f, saturation = 1.08f, rScale = 0.90f, gScale = 1.10f, bScale = 0.95f, rOffset = -5f, gOffset = 7f, bOffset = -1f),
            clarityBoost = 0.22f, crushedBlacks = 0.12f, splitCoolBoost = 0.18f,
            previewColor = Color(0xFF2D593D)
        ),
        FilmFilterSpec(
            id = "wildflower_field",
            name = "Wildflower Field",
            category = FilterCategory.NATURE,
            stockLabel = "FLORA 200",
            colorMatrix = m(contrast = 1.07f, brightness = 6f, saturation = 1.24f, rScale = 1.06f, gScale = 1.06f, bScale = 1.00f, rOffset = 5f, gOffset = 5f, bOffset = 2f),
            vibranceBoost = 0.30f, softGlow = 0.12f, highlightRolloff = 0.22f,
            previewColor = Color(0xFFD57CB8)
        ),
        FilmFilterSpec(
            id = "mossy_creek",
            name = "Mossy Creek",
            category = FilterCategory.NATURE,
            stockLabel = "MOSS 400",
            colorMatrix = m(contrast = 1.08f, brightness = -2f, saturation = 0.92f, rScale = 0.89f, gScale = 1.08f, bScale = 0.93f, rOffset = -6f, gOffset = 5f, bOffset = -2f),
            grain = 0.20f, vignette = 0.20f, shadowToneLift = 0.14f, clarityBoost = 0.20f,
            previewColor = Color(0xFF4F6940)
        ),
        FilmFilterSpec(
            id = "golden_meadow",
            name = "Golden Meadow",
            category = FilterCategory.NATURE,
            stockLabel = "MEADOW 160",
            colorMatrix = m(contrast = 1.06f, brightness = 7f, saturation = 1.16f, rScale = 1.14f, gScale = 1.07f, bScale = 0.84f, rOffset = 10f, gOffset = 7f, bOffset = -9f),
            softGlow = 0.18f, halation = 0.18f, splitWarmthBoost = 0.24f, highlightRolloff = 0.26f,
            previewColor = Color(0xFFCBB151)
        ),
        FilmFilterSpec(
            id = "red_canyon",
            name = "Red Canyon",
            category = FilterCategory.NATURE,
            stockLabel = "CANYON 50",
            colorMatrix = m(contrast = 1.20f, brightness = 2f, saturation = 1.22f, rScale = 1.20f, gScale = 0.96f, bScale = 0.82f, rOffset = 12f, gOffset = -1f, bOffset = -10f),
            clarityBoost = 0.30f, sharpnessBoost = 0.22f, crushedBlacks = 0.14f,
            previewColor = Color(0xFFB85432)
        ),
        FilmFilterSpec(
            id = "emerald_canopy",
            name = "Emerald Canopy",
            category = FilterCategory.NATURE,
            stockLabel = "CANOPY 200",
            colorMatrix = m(contrast = 1.14f, brightness = 2f, saturation = 1.18f, rScale = 0.86f, gScale = 1.14f, bScale = 1.02f, rOffset = -7f, gOffset = 9f, bOffset = 2f),
            vibranceBoost = 0.26f, highlightRolloff = 0.20f, splitCoolBoost = 0.20f,
            previewColor = Color(0xFF1F7A5D)
        ),
        FilmFilterSpec(
            id = "misty_summit",
            name = "Misty Summit",
            category = FilterCategory.NATURE,
            stockLabel = "SUMMIT 800",
            colorMatrix = m(contrast = 0.96f, brightness = 8f, saturation = 0.72f, rScale = 0.94f, gScale = 1.00f, bScale = 1.09f, rOffset = 4f, gOffset = 6f, bOffset = 10f),
            fade = 0.26f, softGlow = 0.22f, shadowToneLift = 0.28f,
            previewColor = Color(0xFF9FB0BE)
        ),
        FilmFilterSpec(
            id = "ocean_drift",
            name = "Ocean Drift",
            category = FilterCategory.NATURE,
            stockLabel = "TIDE 100",
            colorMatrix = m(contrast = 1.10f, brightness = 5f, saturation = 1.12f, rScale = 0.90f, gScale = 1.05f, bScale = 1.16f, rOffset = -6f, gOffset = 4f, bOffset = 9f),
            clarityBoost = 0.18f, splitCoolBoost = 0.24f, highlightRolloff = 0.22f,
            previewColor = Color(0xFF3387A6)
        ),
        FilmFilterSpec(
            id = "autumn_birch",
            name = "Autumn Birch",
            category = FilterCategory.NATURE,
            stockLabel = "BIRCH 400",
            colorMatrix = m(contrast = 1.11f, brightness = 4f, saturation = 1.18f, rScale = 1.16f, gScale = 1.02f, bScale = 0.80f, rOffset = 10f, gOffset = 4f, bOffset = -11f),
            grain = 0.16f, halation = 0.14f, splitWarmthBoost = 0.22f,
            previewColor = Color(0xFFD8842E)
        ),
        FilmFilterSpec(
            id = "starry_tundra",
            name = "Starry Tundra",
            category = FilterCategory.NATURE,
            stockLabel = "ASTRO 3200",
            colorMatrix = m(contrast = 1.24f, brightness = -4f, saturation = 0.90f, rScale = 0.88f, gScale = 0.97f, bScale = 1.18f, rOffset = -6f, gOffset = -2f, bOffset = 10f),
            grain = 0.28f, crushedBlacks = 0.24f, clarityBoost = 0.26f, sharpnessBoost = 0.22f,
            previewColor = Color(0xFF1F2B4D)
        ),
        FilmFilterSpec(
            id = "coral_tide",
            name = "Coral Tide",
            category = FilterCategory.NATURE,
            stockLabel = "CORAL 200",
            colorMatrix = m(contrast = 1.08f, brightness = 6f, saturation = 1.20f, rScale = 1.13f, gScale = 1.00f, bScale = 1.04f, rOffset = 9f, gOffset = 2f, bOffset = 4f),
            vibranceBoost = 0.26f, softGlow = 0.16f, splitWarmthBoost = 0.18f,
            previewColor = Color(0xFFEA7D72)
        ),
        FilmFilterSpec(
            id = "rainy_forest",
            name = "Rainy Forest",
            category = FilterCategory.NATURE,
            stockLabel = "FERN 800",
            colorMatrix = m(contrast = 1.04f, brightness = -1f, saturation = 0.88f, rScale = 0.88f, gScale = 1.06f, bScale = 1.04f, rOffset = -4f, gOffset = 5f, bOffset = 5f),
            fade = 0.16f, grain = 0.22f, vignette = 0.22f, shadowToneLift = 0.18f, splitCoolBoost = 0.20f,
            previewColor = Color(0xFF3E6158)
        ),

        // ============================================================
        // 4. FAMILY & WARM MOMENTS (10 filters)
        // ============================================================
        FilmFilterSpec(
            id = "sunday_brunch",
            name = "Sunday Brunch",
            category = FilterCategory.FAMILY,
            stockLabel = "BRUNCH 200",
            colorMatrix = m(contrast = 1.02f, brightness = 9f, saturation = 1.06f, rScale = 1.07f, gScale = 1.03f, bScale = 0.94f, rOffset = 8f, gOffset = 5f, bOffset = -1f),
            softGlow = 0.16f, highlightRolloff = 0.30f, shadowToneLift = 0.22f, skinSafe = true,
            previewColor = Color(0xFFF0D4B4)
        ),
        FilmFilterSpec(
            id = "hearth_glow",
            name = "Hearth Glow",
            category = FilterCategory.FAMILY,
            stockLabel = "HEARTH 800",
            colorMatrix = m(contrast = 1.08f, brightness = 4f, saturation = 1.12f, rScale = 1.15f, gScale = 1.00f, bScale = 0.84f, rOffset = 12f, gOffset = 4f, bOffset = -9f),
            grain = 0.20f, vignette = 0.20f, halation = 0.24f, splitWarmthBoost = 0.28f, skinSafe = true,
            previewColor = Color(0xFFD67E44)
        ),
        FilmFilterSpec(
            id = "porch_swing",
            name = "Porch Swing",
            category = FilterCategory.FAMILY,
            stockLabel = "PORCH 400",
            colorMatrix = m(contrast = 1.00f, brightness = 6f, saturation = 0.96f, rScale = 1.09f, gScale = 1.04f, bScale = 0.92f, rOffset = 8f, gOffset = 6f, bOffset = -3f),
            fade = 0.16f, grain = 0.14f, shadowToneLift = 0.24f, highlightRolloff = 0.26f, skinSafe = true,
            previewColor = Color(0xFFCBB092)
        ),
        FilmFilterSpec(
            id = "picnic_blanket",
            name = "Picnic Blanket",
            category = FilterCategory.FAMILY,
            stockLabel = "PICNIC 200",
            colorMatrix = m(contrast = 1.08f, brightness = 7f, saturation = 1.16f, rScale = 1.06f, gScale = 1.05f, bScale = 0.95f, rOffset = 6f, gOffset = 5f, bOffset = -2f),
            vibranceBoost = 0.22f, highlightRolloff = 0.24f, skinSafe = true,
            previewColor = Color(0xFFDC6E67)
        ),
        FilmFilterSpec(
            id = "birthday_candle",
            name = "Birthday Candle",
            category = FilterCategory.FAMILY,
            stockLabel = "CANDLE 1600",
            colorMatrix = m(contrast = 1.06f, brightness = 6f, saturation = 1.14f, rScale = 1.17f, gScale = 1.02f, bScale = 0.85f, rOffset = 13f, gOffset = 5f, bOffset = -6f),
            grain = 0.24f, softGlow = 0.26f, halation = 0.28f, skinSafe = true,
            previewColor = Color(0xFFF2B154)
        ),
        FilmFilterSpec(
            id = "living_room_98",
            name = "Living Room 98",
            category = FilterCategory.FAMILY,
            stockLabel = "HOME 98",
            colorMatrix = m(contrast = 1.02f, brightness = 5f, saturation = 0.94f, rScale = 1.08f, gScale = 1.02f, bScale = 0.91f, rOffset = 9f, gOffset = 5f, bOffset = -3f, sepia = 0.12f),
            fade = 0.22f, grain = 0.26f, vignette = 0.22f, shadowToneLift = 0.24f, skinSafe = true,
            previewColor = Color(0xFFBFA184)
        ),
        FilmFilterSpec(
            id = "summer_reunion",
            name = "Summer Reunion",
            category = FilterCategory.FAMILY,
            stockLabel = "REUNION 400",
            colorMatrix = m(contrast = 1.09f, brightness = 7f, saturation = 1.14f, rScale = 1.09f, gScale = 1.05f, bScale = 0.93f, rOffset = 7f, gOffset = 5f, bOffset = -3f),
            grain = 0.12f, splitWarmthBoost = 0.18f, highlightRolloff = 0.26f, skinSafe = true,
            previewColor = Color(0xFFE6BD72)
        ),
        FilmFilterSpec(
            id = "cozy_quilt",
            name = "Cozy Quilt",
            category = FilterCategory.FAMILY,
            stockLabel = "QUILT 160",
            colorMatrix = m(contrast = 0.96f, brightness = 8f, saturation = 0.90f, rScale = 1.06f, gScale = 1.01f, bScale = 0.98f, rOffset = 7f, gOffset = 4f, bOffset = 3f),
            fade = 0.20f, softGlow = 0.18f, shadowToneLift = 0.26f, skinSafe = true,
            previewColor = Color(0xFFD1B3B3)
        ),
        FilmFilterSpec(
            id = "grandmas_kitchen",
            name = "Grandma's Kitchen",
            category = FilterCategory.FAMILY,
            stockLabel = "KITCHEN 400",
            colorMatrix = m(contrast = 1.04f, brightness = 5f, saturation = 0.98f, rScale = 1.12f, gScale = 1.04f, bScale = 0.87f, rOffset = 10f, gOffset = 6f, bOffset = -7f, sepia = 0.14f),
            fade = 0.16f, grain = 0.18f, vignette = 0.18f, skinSafe = true,
            previewColor = Color(0xFFC99D6B)
        ),
        FilmFilterSpec(
            id = "childhood_swing",
            name = "Childhood Swing",
            category = FilterCategory.FAMILY,
            stockLabel = "YOUTH 200",
            colorMatrix = m(contrast = 1.01f, brightness = 9f, saturation = 1.08f, rScale = 1.07f, gScale = 1.06f, bScale = 0.97f, rOffset = 8f, gOffset = 6f, bOffset = 1f),
            fade = 0.18f, softGlow = 0.22f, lightLeak = 0.14f, skinSafe = true,
            previewColor = Color(0xFFA9CCA8)
        ),

        // ============================================================
        // 5. ANIMALS & WILDLIFE (10 filters)
        // ============================================================
        FilmFilterSpec(
            id = "golden_fur",
            name = "Golden Fur",
            category = FilterCategory.ANIMALS,
            stockLabel = "FUR 200",
            colorMatrix = m(contrast = 1.10f, brightness = 5f, saturation = 1.14f, rScale = 1.12f, gScale = 1.05f, bScale = 0.88f, rOffset = 8f, gOffset = 4f, bOffset = -6f),
            sharpnessBoost = 0.24f, clarityBoost = 0.18f, highlightRolloff = 0.22f,
            previewColor = Color(0xFFD7A14E)
        ),
        FilmFilterSpec(
            id = "tabby_noon",
            name = "Tabby Noon",
            category = FilterCategory.ANIMALS,
            stockLabel = "TABBY 400",
            colorMatrix = m(contrast = 1.12f, brightness = 4f, saturation = 1.04f, rScale = 1.08f, gScale = 1.02f, bScale = 0.92f, rOffset = 6f, gOffset = 3f, bOffset = -3f),
            grain = 0.14f, sharpnessBoost = 0.26f, vignette = 0.12f,
            previewColor = Color(0xFFAC8460)
        ),
        FilmFilterSpec(
            id = "velvet_fox",
            name = "Velvet Fox",
            category = FilterCategory.ANIMALS,
            stockLabel = "FOX 400",
            colorMatrix = m(contrast = 1.14f, brightness = 2f, saturation = 1.22f, rScale = 1.18f, gScale = 0.98f, bScale = 0.82f, rOffset = 12f, gOffset = 0f, bOffset = -10f),
            sharpnessBoost = 0.22f, crushedBlacks = 0.12f, splitWarmthBoost = 0.22f,
            previewColor = Color(0xFFC95A2C)
        ),
        FilmFilterSpec(
            id = "meadow_doe",
            name = "Meadow Doe",
            category = FilterCategory.ANIMALS,
            stockLabel = "FAWN 160",
            colorMatrix = m(contrast = 1.02f, brightness = 7f, saturation = 0.96f, rScale = 1.05f, gScale = 1.05f, bScale = 0.94f, rOffset = 5f, gOffset = 6f, bOffset = -1f),
            softGlow = 0.16f, highlightRolloff = 0.26f, shadowToneLift = 0.18f,
            previewColor = Color(0xFFB39C7E)
        ),
        FilmFilterSpec(
            id = "reef_blue",
            name = "Reef Blue",
            category = FilterCategory.ANIMALS,
            stockLabel = "REEF 100",
            colorMatrix = m(contrast = 1.16f, brightness = 5f, saturation = 1.26f, rScale = 0.94f, gScale = 1.08f, bScale = 1.18f, rOffset = -4f, gOffset = 5f, bOffset = 10f),
            clarityBoost = 0.24f, sharpnessBoost = 0.20f, vibranceBoost = 0.28f,
            previewColor = Color(0xFF1F93C1)
        ),
        FilmFilterSpec(
            id = "barn_owl",
            name = "Barn Owl",
            category = FilterCategory.ANIMALS,
            stockLabel = "OWL 800",
            colorMatrix = m(contrast = 1.14f, brightness = 2f, saturation = 0.78f, rScale = 1.06f, gScale = 1.02f, bScale = 0.92f, rOffset = 5f, gOffset = 4f, bOffset = -4f),
            grain = 0.24f, clarityBoost = 0.26f, vignette = 0.22f, sharpnessBoost = 0.24f,
            previewColor = Color(0xFF8B7968)
        ),
        FilmFilterSpec(
            id = "honey_bee",
            name = "Honey Bee",
            category = FilterCategory.ANIMALS,
            stockLabel = "MACRO 100",
            colorMatrix = m(contrast = 1.16f, brightness = 5f, saturation = 1.20f, rScale = 1.14f, gScale = 1.08f, bScale = 0.82f, rOffset = 8f, gOffset = 6f, bOffset = -10f),
            sharpnessBoost = 0.30f, clarityBoost = 0.24f, vibranceBoost = 0.22f,
            previewColor = Color(0xFFE5B822)
        ),
        FilmFilterSpec(
            id = "arctic_wolf",
            name = "Arctic Wolf",
            category = FilterCategory.ANIMALS,
            stockLabel = "WOLF 400",
            colorMatrix = m(contrast = 1.16f, brightness = 4f, saturation = 0.56f, rScale = 0.94f, gScale = 1.00f, bScale = 1.10f, rOffset = -3f, gOffset = 1f, bOffset = 8f),
            clarityBoost = 0.28f, sharpnessBoost = 0.28f, splitCoolBoost = 0.24f,
            previewColor = Color(0xFFAEB9C4)
        ),
        FilmFilterSpec(
            id = "savanna_dust",
            name = "Savanna Dust",
            category = FilterCategory.ANIMALS,
            stockLabel = "SAFARI 200",
            colorMatrix = m(contrast = 1.10f, brightness = 4f, saturation = 1.06f, rScale = 1.16f, gScale = 1.04f, bScale = 0.80f, rOffset = 12f, gOffset = 5f, bOffset = -12f),
            fade = 0.14f, grain = 0.18f, splitWarmthBoost = 0.24f,
            previewColor = Color(0xFFCFA76F)
        ),
        FilmFilterSpec(
            id = "cozy_paw",
            name = "Cozy Paw",
            category = FilterCategory.ANIMALS,
            stockLabel = "PET 400",
            colorMatrix = m(contrast = 1.03f, brightness = 8f, saturation = 1.08f, rScale = 1.06f, gScale = 1.02f, bScale = 0.96f, rOffset = 6f, gOffset = 4f, bOffset = 2f),
            softGlow = 0.14f, highlightRolloff = 0.26f, shadowToneLift = 0.20f,
            previewColor = Color(0xFFE0BEA6)
        ),

        // ============================================================
        // 6. HOUSES & INTERIORS (10 filters)
        // ============================================================
        FilmFilterSpec(
            id = "terracotta_villa",
            name = "Terracotta Villa",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "VILLA 200",
            colorMatrix = m(contrast = 1.12f, brightness = 5f, saturation = 1.14f, rScale = 1.15f, gScale = 1.00f, bScale = 0.86f, rOffset = 10f, gOffset = 3f, bOffset = -7f),
            sharpnessBoost = 0.20f, clarityBoost = 0.18f, splitWarmthBoost = 0.22f,
            previewColor = Color(0xFFC96B4B)
        ),
        FilmFilterSpec(
            id = "whitewashed_porch",
            name = "Whitewashed Porch",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "WHITE 100",
            colorMatrix = m(contrast = 1.04f, brightness = 10f, saturation = 0.88f, rScale = 1.03f, gScale = 1.03f, bScale = 1.00f, rOffset = 8f, gOffset = 7f, bOffset = 5f),
            highlightRolloff = 0.28f, shadowToneLift = 0.22f, sharpnessBoost = 0.16f,
            previewColor = Color(0xFFECEAE2)
        ),
        FilmFilterSpec(
            id = "cedar_cabin",
            name = "Cedar Cabin",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "CABIN 400",
            colorMatrix = m(contrast = 1.10f, brightness = 2f, saturation = 1.06f, rScale = 1.14f, gScale = 1.02f, bScale = 0.82f, rOffset = 10f, gOffset = 4f, bOffset = -9f),
            grain = 0.18f, vignette = 0.20f, splitWarmthBoost = 0.24f,
            previewColor = Color(0xFF8E5A38)
        ),
        FilmFilterSpec(
            id = "brick_brownstone",
            name = "Brick Brownstone",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "BRICK 400",
            colorMatrix = m(contrast = 1.15f, brightness = 2f, saturation = 1.08f, rScale = 1.12f, gScale = 0.96f, bScale = 0.90f, rOffset = 8f, gOffset = 0f, bOffset = -5f),
            clarityBoost = 0.24f, sharpnessBoost = 0.22f, crushedBlacks = 0.12f,
            previewColor = Color(0xFF9C4E41)
        ),
        FilmFilterSpec(
            id = "sunroom_linen",
            name = "Sunroom Linen",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "LINEN 160",
            colorMatrix = m(contrast = 0.97f, brightness = 10f, saturation = 0.86f, rScale = 1.06f, gScale = 1.04f, bScale = 0.94f, rOffset = 8f, gOffset = 7f, bOffset = 2f),
            fade = 0.18f, softGlow = 0.18f, highlightRolloff = 0.30f, shadowToneLift = 0.24f,
            previewColor = Color(0xFFE5DCCB)
        ),
        FilmFilterSpec(
            id = "attic_window",
            name = "Attic Window",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "ATTIC 800",
            colorMatrix = m(contrast = 1.08f, brightness = 1f, saturation = 0.76f, rScale = 1.02f, gScale = 1.00f, bScale = 0.96f, rOffset = 5f, gOffset = 4f, bOffset = 3f, sepia = 0.16f),
            fade = 0.22f, grain = 0.26f, vignette = 0.26f, shadowToneLift = 0.22f,
            previewColor = Color(0xFF9C9082)
        ),
        FilmFilterSpec(
            id = "courtyard_stone",
            name = "Courtyard Stone",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "STONE 100",
            colorMatrix = m(contrast = 1.13f, brightness = 4f, saturation = 0.82f, rScale = 1.02f, gScale = 1.02f, bScale = 0.98f, rOffset = 3f, gOffset = 3f, bOffset = 1f),
            clarityBoost = 0.28f, sharpnessBoost = 0.26f, highlightRolloff = 0.18f,
            previewColor = Color(0xFFADA89D)
        ),
        FilmFilterSpec(
            id = "glass_atrium",
            name = "Glass Atrium",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "ATRIUM 50",
            colorMatrix = m(contrast = 1.10f, brightness = 8f, saturation = 0.94f, rScale = 0.94f, gScale = 1.04f, bScale = 1.08f, rOffset = -2f, gOffset = 4f, bOffset = 6f),
            sharpnessBoost = 0.24f, highlightRolloff = 0.22f, splitCoolBoost = 0.16f,
            previewColor = Color(0xFFBFD7DC)
        ),
        FilmFilterSpec(
            id = "victorian_dusk",
            name = "Victorian Dusk",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "DUSK 800",
            colorMatrix = m(contrast = 1.12f, brightness = 0f, saturation = 0.96f, rScale = 1.06f, gScale = 0.96f, bScale = 1.12f, rOffset = 6f, gOffset = -2f, bOffset = 10f),
            grain = 0.20f, vignette = 0.24f, splitCoolBoost = 0.24f, halation = 0.16f,
            previewColor = Color(0xFF5D5378)
        ),
        FilmFilterSpec(
            id = "slate_roof",
            name = "Slate Roof",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "SLATE 200",
            colorMatrix = m(contrast = 1.14f, brightness = 3f, saturation = 0.72f, rScale = 0.93f, gScale = 0.99f, bScale = 1.08f, rOffset = -3f, gOffset = 1f, bOffset = 7f),
            clarityBoost = 0.26f, sharpnessBoost = 0.24f, splitCoolBoost = 0.20f,
            previewColor = Color(0xFF5D6A78)
        ),

        // ============================================================
        // 7. BUILDINGS & SKYLINES (10 filters)
        // ============================================================
        FilmFilterSpec(
            id = "brutalist_concrete",
            name = "Brutalist Concrete",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "CONCRETE",
            colorMatrix = m(contrast = 1.22f, brightness = 1f, saturation = 0.34f, rScale = 0.99f, gScale = 1.00f, bScale = 1.02f),
            clarityBoost = 0.34f, sharpnessBoost = 0.28f, crushedBlacks = 0.16f,
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFF7D8082)
        ),
        FilmFilterSpec(
            id = "art_deco_brass",
            name = "Art Deco Brass",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "DECO 100",
            colorMatrix = m(contrast = 1.18f, brightness = 2f, saturation = 1.02f, rScale = 1.12f, gScale = 1.04f, bScale = 0.84f, rOffset = 9f, gOffset = 4f, bOffset = -10f),
            crushedBlacks = 0.14f, vignette = 0.20f, sharpnessBoost = 0.24f, splitWarmthBoost = 0.22f,
            previewColor = Color(0xFFC19D52)
        ),
        FilmFilterSpec(
            id = "neon_arcade",
            name = "Neon Arcade",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "ARCADE 800",
            colorMatrix = m(contrast = 1.20f, brightness = 0f, saturation = 1.28f, rScale = 1.10f, gScale = 0.92f, bScale = 1.20f, rOffset = 5f, gOffset = -3f, bOffset = 12f),
            halation = 0.30f, softGlow = 0.20f, grain = 0.20f, splitCoolBoost = 0.24f,
            secondaryCategories = setOf(FilterCategory.PLACES),
            previewColor = Color(0xFF9E4CE0)
        ),
        FilmFilterSpec(
            id = "harbor_crane",
            name = "Harbor Crane",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "HARBOR 400",
            colorMatrix = m(contrast = 1.14f, brightness = 2f, saturation = 1.04f, rScale = 1.04f, gScale = 1.02f, bScale = 1.08f, rOffset = 2f, gOffset = 2f, bOffset = 6f),
            clarityBoost = 0.26f, sharpnessBoost = 0.20f, splitCoolBoost = 0.18f,
            previewColor = Color(0xFF56748A)
        ),
        FilmFilterSpec(
            id = "steel_spire",
            name = "Steel Spire",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "SPIRE 50",
            colorMatrix = m(contrast = 1.20f, brightness = 4f, saturation = 0.68f, rScale = 0.90f, gScale = 1.00f, bScale = 1.14f, rOffset = -5f, gOffset = 0f, bOffset = 9f),
            clarityBoost = 0.30f, sharpnessBoost = 0.30f,
            previewColor = Color(0xFF6B8196)
        ),
        FilmFilterSpec(
            id = "subway_tile",
            name = "Subway Tile",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "METRO 800",
            colorMatrix = m(contrast = 1.12f, brightness = 3f, saturation = 0.88f, rScale = 0.92f, gScale = 1.08f, bScale = 1.00f, rOffset = -5f, gOffset = 6f, bOffset = 1f),
            grain = 0.24f, sharpnessBoost = 0.18f, splitCoolBoost = 0.18f,
            previewColor = Color(0xFF5F8D7E)
        ),
        FilmFilterSpec(
            id = "museum_marble",
            name = "Museum Marble",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "MARBLE 100",
            colorMatrix = m(contrast = 1.04f, brightness = 9f, saturation = 0.72f, rScale = 1.02f, gScale = 1.01f, bScale = 1.00f, rOffset = 7f, gOffset = 6f, bOffset = 5f),
            highlightRolloff = 0.28f, shadowToneLift = 0.22f, sharpnessBoost = 0.22f,
            previewColor = Color(0xFFE0DDD5)
        ),
        FilmFilterSpec(
            id = "rooftop_twilight",
            name = "Rooftop Twilight",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "ROOF 800",
            colorMatrix = m(contrast = 1.14f, brightness = 1f, saturation = 1.12f, rScale = 1.08f, gScale = 0.96f, bScale = 1.16f, rOffset = 6f, gOffset = -2f, bOffset = 11f),
            halation = 0.20f, grain = 0.18f, splitCoolBoost = 0.24f, splitWarmthBoost = 0.18f,
            previewColor = Color(0xFF475B8A)
        ),
        FilmFilterSpec(
            id = "glass_tower",
            name = "Glass Tower",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "TOWER 100",
            colorMatrix = m(contrast = 1.16f, brightness = 5f, saturation = 1.02f, rScale = 0.92f, gScale = 1.04f, bScale = 1.16f, rOffset = -4f, gOffset = 3f, bOffset = 8f),
            clarityBoost = 0.26f, sharpnessBoost = 0.28f,
            previewColor = Color(0xFF4587B5)
        ),
        FilmFilterSpec(
            id = "clocktower_gold",
            name = "Clocktower Gold",
            category = FilterCategory.ARCHITECTURE,
            stockLabel = "TOWER 400",
            colorMatrix = m(contrast = 1.12f, brightness = 3f, saturation = 1.08f, rScale = 1.15f, gScale = 1.04f, bScale = 0.85f, rOffset = 10f, gOffset = 5f, bOffset = -8f),
            vignette = 0.20f, halation = 0.18f, splitWarmthBoost = 0.24f,
            previewColor = Color(0xFFC59348)
        ),

        // ============================================================
        // 8. SHOPS & EVERYDAY LIFE (9 filters)
        // ============================================================
        FilmFilterSpec(
            id = "bakery_morning",
            name = "Bakery Morning",
            category = FilterCategory.SHOPS,
            stockLabel = "BAKERY 200",
            colorMatrix = m(contrast = 1.05f, brightness = 7f, saturation = 1.10f, rScale = 1.12f, gScale = 1.04f, bScale = 0.88f, rOffset = 10f, gOffset = 6f, bOffset = -5f),
            softGlow = 0.18f, highlightRolloff = 0.26f, splitWarmthBoost = 0.22f,
            previewColor = Color(0xFFE0B17A)
        ),
        FilmFilterSpec(
            id = "corner_florist",
            name = "Corner Florist",
            category = FilterCategory.SHOPS,
            stockLabel = "FLORIST 200",
            colorMatrix = m(contrast = 1.08f, brightness = 6f, saturation = 1.20f, rScale = 1.07f, gScale = 1.06f, bScale = 1.01f, rOffset = 5f, gOffset = 5f, bOffset = 2f),
            vibranceBoost = 0.28f, softGlow = 0.14f, highlightRolloff = 0.22f,
            previewColor = Color(0xFFD97C93)
        ),
        FilmFilterSpec(
            id = "vinyl_shop",
            name = "Vinyl Shop",
            category = FilterCategory.SHOPS,
            stockLabel = "VINYL 800",
            colorMatrix = m(contrast = 1.14f, brightness = 1f, saturation = 0.94f, rScale = 1.10f, gScale = 1.00f, bScale = 0.92f, rOffset = 8f, gOffset = 3f, bOffset = -3f),
            fade = 0.16f, grain = 0.26f, vignette = 0.24f, crushedBlacks = 0.14f,
            previewColor = Color(0xFF7D5540)
        ),
        FilmFilterSpec(
            id = "bookshop_lamp",
            name = "Bookshop Lamp",
            category = FilterCategory.SHOPS,
            stockLabel = "BOOKS 400",
            colorMatrix = m(contrast = 1.08f, brightness = 3f, saturation = 0.96f, rScale = 1.14f, gScale = 1.03f, bScale = 0.83f, rOffset = 11f, gOffset = 5f, bOffset = -9f, sepia = 0.12f),
            grain = 0.20f, vignette = 0.22f, halation = 0.16f,
            previewColor = Color(0xFFB5894F)
        ),
        FilmFilterSpec(
            id = "ramen_counter",
            name = "Ramen Counter",
            category = FilterCategory.SHOPS,
            stockLabel = "RAMEN 1600",
            colorMatrix = m(contrast = 1.14f, brightness = 2f, saturation = 1.18f, rScale = 1.16f, gScale = 1.02f, bScale = 0.88f, rOffset = 11f, gOffset = 4f, bOffset = -5f),
            grain = 0.24f, halation = 0.26f, softGlow = 0.18f, splitWarmthBoost = 0.24f,
            previewColor = Color(0xFFD9643A)
        ),
        FilmFilterSpec(
            id = "vintage_thrift",
            name = "Vintage Thrift",
            category = FilterCategory.SHOPS,
            stockLabel = "THRIFT 400",
            colorMatrix = m(contrast = 0.98f, brightness = 5f, saturation = 0.88f, rScale = 1.08f, gScale = 1.04f, bScale = 0.92f, rOffset = 8f, gOffset = 6f, bOffset = -2f, sepia = 0.14f),
            fade = 0.24f, grain = 0.24f, shadowToneLift = 0.26f,
            previewColor = Color(0xFFA89979)
        ),
        FilmFilterSpec(
            id = "barber_pole",
            name = "Barber Pole",
            category = FilterCategory.SHOPS,
            stockLabel = "BARBER 200",
            colorMatrix = m(contrast = 1.16f, brightness = 4f, saturation = 1.14f, rScale = 1.08f, gScale = 1.00f, bScale = 1.06f, rOffset = 5f, gOffset = 0f, bOffset = 4f),
            clarityBoost = 0.20f, grain = 0.16f, splitCoolBoost = 0.14f,
            previewColor = Color(0xFFC2434B)
        ),
        FilmFilterSpec(
            id = "tea_house",
            name = "Tea House",
            category = FilterCategory.SHOPS,
            stockLabel = "TEA 160",
            colorMatrix = m(contrast = 1.02f, brightness = 6f, saturation = 0.92f, rScale = 0.98f, gScale = 1.07f, bScale = 0.92f, rOffset = 2f, gOffset = 7f, bOffset = -2f),
            fade = 0.14f, softGlow = 0.16f, shadowToneLift = 0.20f, highlightRolloff = 0.24f,
            previewColor = Color(0xFF7CA17A)
        ),
        FilmFilterSpec(
            id = "night_bodega",
            name = "Night Bodega",
            category = FilterCategory.SHOPS,
            stockLabel = "BODEGA 800",
            colorMatrix = m(contrast = 1.16f, brightness = 1f, saturation = 1.16f, rScale = 1.02f, gScale = 1.08f, bScale = 1.06f, rOffset = 1f, gOffset = 6f, bOffset = 6f),
            grain = 0.26f, halation = 0.24f, vignette = 0.20f, splitCoolBoost = 0.20f,
            previewColor = Color(0xFF39A89B)
        )
    )
}
