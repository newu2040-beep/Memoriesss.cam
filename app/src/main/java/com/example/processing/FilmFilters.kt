package com.example.processing

import android.graphics.ColorMatrix
import androidx.compose.ui.graphics.Color
import com.example.data.model.FilmFilterSpec
import com.example.data.model.FilterCategory

object FilmFilters {

    private fun identity(): FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    internal fun buildMatrix(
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
    ): FloatArray {
        val mat = ColorMatrix()

        if (saturation != 1f) {
            val satMat = ColorMatrix().apply { setSaturation(saturation) }
            mat.postConcat(satMat)
        }

        if (sepia > 0f) {
            val s = sepia.coerceIn(0f, 1f)
            val inv = 1f - s
            val sepiaMat = ColorMatrix(
                floatArrayOf(
                    inv + 0.393f * s, 0.769f * s, 0.189f * s, 0f, 0f,
                    0.349f * s, inv + 0.686f * s, 0.168f * s, 0f, 0f,
                    0.272f * s, 0.534f * s, inv + 0.131f * s, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            mat.postConcat(sepiaMat)
        }

        val c = contrast
        val translate = (-0.5f * c + 0.5f) * 255f + brightness
        val toneMat = ColorMatrix(
            floatArrayOf(
                c * rScale, 0f, 0f, 0f, translate + rOffset,
                0f, c * gScale, 0f, 0f, translate + gOffset,
                0f, 0f, c * bScale, 0f, translate + bOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        mat.postConcat(toneMat)
        return mat.array.copyOf()
    }

    val all: List<FilmFilterSpec> = listOf(
        FilmFilterSpec(
            id = "original",
            name = "Original",
            category = FilterCategory.ALL,
            stockLabel = "RAW 100",
            colorMatrix = identity(),
            previewColor = Color(0xFFDED9D2)
        ),

        // ELITELISCS CLASSIC FILTERS
        FilmFilterSpec(
            id = "ios_vivid",
            name = "Vivid",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "ELITE VIVID",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 6f, saturation = 1.22f, rScale = 1.01f, gScale = 1.01f, bScale = 1.01f),
            vibranceBoost = 0.28f,
            skinSafe = true,
            previewColor = Color(0xFFFF7A59)
        ),
        FilmFilterSpec(
            id = "ios_vivid_warm",
            name = "Vivid Warm",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "VIVID WARM",
            colorMatrix = buildMatrix(contrast = 1.13f, brightness = 5f, saturation = 1.24f, rScale = 1.12f, gScale = 1.04f, bScale = 0.85f, rOffset = 8f, gOffset = 4f, bOffset = -8f),
            vibranceBoost = 0.24f,
            splitWarmthBoost = 0.26f,
            skinSafe = true,
            previewColor = Color(0xFFF59E3F)
        ),
        FilmFilterSpec(
            id = "ios_vivid_cool",
            name = "Vivid Cool",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "VIVID COOL",
            colorMatrix = buildMatrix(contrast = 1.13f, brightness = 4f, saturation = 1.20f, rScale = 0.90f, gScale = 1.04f, bScale = 1.16f, rOffset = -6f, gOffset = 3f, bOffset = 10f),
            vibranceBoost = 0.22f,
            splitCoolBoost = 0.24f,
            skinSafe = true,
            previewColor = Color(0xFF3DA5E8)
        ),
        FilmFilterSpec(
            id = "ios_dramatic",
            name = "Dramatic",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "DRAMATIC",
            colorMatrix = buildMatrix(contrast = 1.26f, brightness = -10f, saturation = 0.80f),
            clarityBoost = 0.36f,
            crushedBlacks = 0.24f,
            vignette = 0.16f,
            previewColor = Color(0xFF545A63)
        ),
        FilmFilterSpec(
            id = "ios_dramatic_warm",
            name = "Dramatic Warm",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "DRAM WARM",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -10f, saturation = 0.84f, rScale = 1.12f, gScale = 1.00f, bScale = 0.78f, rOffset = 8f, gOffset = 2f, bOffset = -10f, sepia = 0.16f),
            clarityBoost = 0.32f,
            crushedBlacks = 0.22f,
            splitWarmthBoost = 0.26f,
            vignette = 0.16f,
            previewColor = Color(0xFF8C6442)
        ),
        FilmFilterSpec(
            id = "ios_dramatic_cool",
            name = "Dramatic Cool",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "DRAM COOL",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -10f, saturation = 0.82f, rScale = 0.88f, gScale = 1.01f, bScale = 1.16f, rOffset = -6f, gOffset = 1f, bOffset = 10f),
            clarityBoost = 0.32f,
            crushedBlacks = 0.22f,
            splitCoolBoost = 0.28f,
            vignette = 0.16f,
            previewColor = Color(0xFF47637A)
        ),
        FilmFilterSpec(
            id = "ios_mono",
            name = "Mono",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "ELITE MONO",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 2f, saturation = 0f),
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFF8C8C90)
        ),
        FilmFilterSpec(
            id = "ios_silvertone",
            name = "Silvertone",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "SILVERTONE",
            colorMatrix = buildMatrix(contrast = 0.94f, brightness = 8f, saturation = 0.03f, rScale = 0.97f, gScale = 1.00f, bScale = 1.06f, bOffset = 5f),
            fade = 0.16f,
            splitCoolBoost = 0.16f,
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFFB3BAC2)
        ),
        FilmFilterSpec(
            id = "noir",
            name = "Noir",
            category = FilterCategory.ELITELISCS_CLASSIC,
            stockLabel = "ELITE NOIR",
            colorMatrix = buildMatrix(contrast = 1.44f, brightness = -12f, saturation = 0f),
            vignette = 0.42f,
            grain = 0.18f,
            clarityBoost = 0.28f,
            crushedBlacks = 0.34f,
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFF232427)
        ),

        // ELITELISCS PHOTOGRAPHIC STYLES
        FilmFilterSpec(
            id = "style_rich_contrast",
            name = "Rich Contrast",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "RICH CONT",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -6f, saturation = 1.14f),
            clarityBoost = 0.20f,
            crushedBlacks = 0.24f,
            skinSafe = true,
            previewColor = Color(0xFF5D4B43)
        ),
        FilmFilterSpec(
            id = "style_vibrant",
            name = "Vibrant",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "VIBRANT",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 6f, saturation = 1.16f),
            vibranceBoost = 0.34f,
            skinSafe = true,
            previewColor = Color(0xFF42C29A)
        ),
        FilmFilterSpec(
            id = "style_warm",
            name = "Warm",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "STYLE WARM",
            colorMatrix = buildMatrix(contrast = 1.03f, brightness = 3f, saturation = 1.06f, rScale = 1.09f, gScale = 1.02f, bScale = 0.88f, rOffset = 6f, gOffset = 2f, bOffset = -7f),
            splitWarmthBoost = 0.16f,
            skinSafe = true,
            previewColor = Color(0xFFE6AC70)
        ),
        FilmFilterSpec(
            id = "style_cool",
            name = "Cool",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "STYLE COOL",
            colorMatrix = buildMatrix(contrast = 1.04f, brightness = 2f, saturation = 1.04f, rScale = 0.91f, gScale = 1.01f, bScale = 1.13f, rOffset = -5f, gOffset = 0f, bOffset = 8f),
            splitCoolBoost = 0.18f,
            previewColor = Color(0xFF6EA5DB)
        ),
        FilmFilterSpec(
            id = "style_stark_bw",
            name = "Stark B&W",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "STARK B&W",
            colorMatrix = buildMatrix(contrast = 1.52f, brightness = -2f, saturation = 0f),
            clarityBoost = 0.24f,
            crushedBlacks = 0.28f,
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFF333438)
        ),
        FilmFilterSpec(
            id = "style_amber",
            name = "Amber",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "AMBER",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 4f, saturation = 1.12f, rScale = 1.15f, gScale = 1.03f, bScale = 0.80f, rOffset = 10f, gOffset = 3f, bOffset = -10f),
            splitWarmthBoost = 0.30f,
            skinSafe = true,
            previewColor = Color(0xFFE88D38)
        ),
        FilmFilterSpec(
            id = "style_gold",
            name = "Gold",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "GOLD",
            colorMatrix = buildMatrix(contrast = 1.02f, brightness = 8f, saturation = 1.08f, rScale = 1.13f, gScale = 1.06f, bScale = 0.82f, rOffset = 10f, gOffset = 6f, bOffset = -8f),
            splitWarmthBoost = 0.34f,
            softGlow = 0.12f,
            skinSafe = true,
            previewColor = Color(0xFFE8C15A)
        ),
        FilmFilterSpec(
            id = "style_rose_gold",
            name = "Rose Gold",
            category = FilterCategory.ELITELISCS_STYLES,
            stockLabel = "ROSE GOLD",
            colorMatrix = buildMatrix(contrast = 0.98f, brightness = 7f, saturation = 1.04f, rScale = 1.12f, gScale = 0.99f, bScale = 0.96f, rOffset = 10f, gOffset = 2f, bOffset = 3f),
            splitWarmthBoost = 0.22f,
            softGlow = 0.10f,
            skinSafe = true,
            previewColor = Color(0xFFE3A19F)
        ),

        // 10 NEW PRO CAMERA FILTERS (PRO CINEMA)
        FilmFilterSpec(
            id = "pro_cinelog_709",
            name = "CineLog 709",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "CINE 709",
            colorMatrix = buildMatrix(contrast = 1.15f, brightness = 2f, saturation = 1.08f, rScale = 1.04f, gScale = 1.02f, bScale = 0.97f, rOffset = 3f, bOffset = -3f),
            clarityBoost = 0.22f,
            vibranceBoost = 0.18f,
            crushedBlacks = 0.12f,
            skinSafe = true,
            previewColor = Color(0xFF4B6B7C)
        ),
        FilmFilterSpec(
            id = "pro_anamorphic_teal",
            name = "Anamorphic Teal",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "ANAMORPH",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = -4f, saturation = 1.12f, rScale = 1.06f, gScale = 1.00f, bScale = 1.14f, rOffset = -4f, gOffset = 2f, bOffset = 10f),
            clarityBoost = 0.24f,
            splitWarmthBoost = 0.22f,
            splitCoolBoost = 0.34f,
            vignette = 0.22f,
            skinSafe = true,
            previewColor = Color(0xFF287D8C)
        ),
        FilmFilterSpec(
            id = "pro_hasselblad_natural",
            name = "Hasselblad Natural",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "HNCS PRO",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 5f, saturation = 1.10f, rScale = 1.02f, gScale = 1.03f, bScale = 1.00f),
            clarityBoost = 0.18f,
            vibranceBoost = 0.28f,
            skinSafe = true,
            previewColor = Color(0xFF5D947E)
        ),
        FilmFilterSpec(
            id = "pro_leica_mono",
            name = "Leica M Mono",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "LEICA M",
            colorMatrix = buildMatrix(contrast = 1.34f, brightness = -4f, saturation = 0f),
            clarityBoost = 0.40f,
            crushedBlacks = 0.26f,
            grain = 0.12f,
            vignette = 0.20f,
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFF393B3E)
        ),
        FilmFilterSpec(
            id = "pro_promist_bloom",
            name = "ProMist Bloom",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "PROMIST",
            colorMatrix = buildMatrix(contrast = 0.98f, brightness = 9f, saturation = 1.06f, rScale = 1.08f, gScale = 1.03f, bScale = 0.92f, rOffset = 8f, gOffset = 4f),
            fade = 0.14f,
            softGlow = 0.34f,
            splitWarmthBoost = 0.20f,
            skinSafe = true,
            previewColor = Color(0xFFE7BA8C)
        ),
        FilmFilterSpec(
            id = "pro_arctic_cobalt",
            name = "Arctic Cobalt",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "COBALT",
            colorMatrix = buildMatrix(contrast = 1.16f, brightness = 2f, saturation = 0.94f, rScale = 0.88f, gScale = 1.00f, bScale = 1.20f, rOffset = -6f, bOffset = 14f),
            clarityBoost = 0.26f,
            splitCoolBoost = 0.30f,
            vignette = 0.16f,
            previewColor = Color(0xFF3B6FC2)
        ),
        FilmFilterSpec(
            id = "pro_desert_clay",
            name = "Desert Clay",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "CLAY 160",
            colorMatrix = buildMatrix(contrast = 1.10f, brightness = 4f, saturation = 1.04f, rScale = 1.14f, gScale = 1.00f, bScale = 0.82f, rOffset = 12f, gOffset = 4f, bOffset = -8f),
            fade = 0.10f,
            splitWarmthBoost = 0.28f,
            grain = 0.14f,
            skinSafe = true,
            previewColor = Color(0xFFC97852)
        ),
        FilmFilterSpec(
            id = "pro_twilight_neon",
            name = "Twilight Neon",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "NEON 800",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -6f, saturation = 1.28f, rScale = 1.10f, gScale = 0.92f, bScale = 1.24f, rOffset = 6f, gOffset = -4f, bOffset = 16f),
            clarityBoost = 0.22f,
            vibranceBoost = 0.32f,
            crushedBlacks = 0.20f,
            vignette = 0.28f,
            previewColor = Color(0xFF7B4EC4)
        ),
        FilmFilterSpec(
            id = "pro_emerald_cine",
            name = "Emerald Cine",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "EMERALD",
            colorMatrix = buildMatrix(contrast = 1.14f, brightness = -2f, saturation = 1.06f, rScale = 0.92f, gScale = 1.10f, bScale = 1.02f, rOffset = -4f, gOffset = 8f, bOffset = 2f),
            clarityBoost = 0.20f,
            splitWarmthBoost = 0.18f,
            splitCoolBoost = 0.22f,
            vignette = 0.20f,
            previewColor = Color(0xFF2D7A5E)
        ),
        FilmFilterSpec(
            id = "pro_velvet_obsidian",
            name = "Velvet Obsidian",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "OBSIDIAN",
            colorMatrix = buildMatrix(contrast = 1.32f, brightness = -10f, saturation = 0.92f, rScale = 1.04f, gScale = 1.01f, bScale = 1.05f),
            clarityBoost = 0.34f,
            crushedBlacks = 0.36f,
            vignette = 0.32f,
            skinSafe = true,
            previewColor = Color(0xFF26232B)
        ),

        // VINTAGE
        FilmFilterSpec(
            id = "vintage_70s",
            name = "Vintage 70s",
            category = FilterCategory.VINTAGE,
            stockLabel = "70S WARM",
            colorMatrix = buildMatrix(contrast = 0.94f, brightness = 6f, saturation = 0.88f, rScale = 1.09f, gScale = 1.02f, bScale = 0.80f, rOffset = 14f, gOffset = 6f, bOffset = -10f, sepia = 0.28f),
            fade = 0.18f, vignette = 0.35f, grain = 0.24f, lightLeak = 0.18f,
            previewColor = Color(0xFFC99B6B)
        ),
        FilmFilterSpec(
            id = "vintage_90s",
            name = "Vintage 90s",
            category = FilterCategory.VINTAGE,
            stockLabel = "90S SNAP",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 2f, saturation = 0.92f, rScale = 0.96f, gScale = 1.04f, bScale = 1.06f, rOffset = -4f, gOffset = 8f, bOffset = 10f),
            fade = 0.14f, vignette = 0.22f, grain = 0.26f,
            previewColor = Color(0xFF7FA39D)
        ),
        FilmFilterSpec(
            id = "retro_film",
            name = "Retro Film",
            category = FilterCategory.VINTAGE,
            stockLabel = "RETRO 200",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = -2f, saturation = 0.78f, rScale = 1.08f, gScale = 0.98f, bScale = 0.84f, rOffset = 10f, gOffset = 2f, bOffset = -4f, sepia = 0.22f),
            fade = 0.20f, vignette = 0.38f, grain = 0.28f,
            previewColor = Color(0xFFB38867)
        ),
        FilmFilterSpec(
            id = "old_memories",
            name = "Old Memories",
            category = FilterCategory.VINTAGE,
            stockLabel = "ARCHIVE",
            colorMatrix = buildMatrix(contrast = 0.86f, brightness = 12f, saturation = 0.62f, rScale = 1.06f, gScale = 1.0f, bScale = 0.82f, rOffset = 18f, gOffset = 10f, bOffset = 0f, sepia = 0.45f),
            fade = 0.32f, vignette = 0.45f, grain = 0.34f, lightLeak = 0.14f,
            previewColor = Color(0xFFB8A28B)
        ),

        // FILM
        FilmFilterSpec(
            id = "fuji_400",
            name = "Fuji 400",
            category = FilterCategory.FILM,
            stockLabel = "PRO 400H",
            colorMatrix = buildMatrix(contrast = 1.02f, brightness = 6f, saturation = 1.04f, rScale = 0.95f, gScale = 1.05f, bScale = 1.04f, rOffset = -4f, gOffset = 7f, bOffset = 6f),
            fade = 0.08f, grain = 0.14f, vignette = 0.12f,
            previewColor = Color(0xFF7CAFA3)
        ),
        FilmFilterSpec(
            id = "kodak_gold",
            name = "Kodak Gold",
            category = FilterCategory.FILM,
            stockLabel = "GOLD 200",
            colorMatrix = buildMatrix(contrast = 1.10f, brightness = 4f, saturation = 1.16f, rScale = 1.10f, gScale = 1.04f, bScale = 0.84f, rOffset = 10f, gOffset = 4f, bOffset = -8f),
            grain = 0.16f, vignette = 0.18f,
            previewColor = Color(0xFFE0A94A)
        ),
        FilmFilterSpec(
            id = "portra",
            name = "Portra",
            category = FilterCategory.FILM,
            stockLabel = "PORTRA 400",
            colorMatrix = buildMatrix(contrast = 0.95f, brightness = 8f, saturation = 0.96f, rScale = 1.05f, gScale = 1.01f, bScale = 0.96f, rOffset = 6f, gOffset = 3f, bOffset = 1f),
            fade = 0.10f, grain = 0.12f, softGlow = 0.10f,
            previewColor = Color(0xFFDAB3A1)
        ),
        FilmFilterSpec(
            id = "classic_film",
            name = "Classic Film",
            category = FilterCategory.FILM,
            stockLabel = "CLASSIC 400",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 0f, saturation = 0.90f, rScale = 1.02f, gScale = 1.00f, bScale = 0.95f, rOffset = 4f, gOffset = 2f, bOffset = 0f),
            fade = 0.10f, vignette = 0.24f, grain = 0.22f,
            previewColor = Color(0xFF8E8276)
        ),
        FilmFilterSpec(
            id = "warm_film",
            name = "Warm Film",
            category = FilterCategory.FILM,
            stockLabel = "WARM 800",
            colorMatrix = buildMatrix(contrast = 1.04f, brightness = 5f, saturation = 1.08f, rScale = 1.12f, gScale = 1.02f, bScale = 0.86f, rOffset = 12f, gOffset = 3f, bOffset = -6f),
            fade = 0.10f, grain = 0.18f, lightLeak = 0.10f,
            previewColor = Color(0xFFD48858)
        ),

        // AESTHETIC
        FilmFilterSpec(
            id = "soft",
            name = "Soft",
            category = FilterCategory.AESTHETIC,
            stockLabel = "SOFT GLOW",
            colorMatrix = buildMatrix(contrast = 0.90f, brightness = 10f, saturation = 0.88f, rScale = 1.02f, gScale = 1.00f, bScale = 1.02f, rOffset = 6f, gOffset = 4f, bOffset = 6f),
            fade = 0.16f, softGlow = 0.22f,
            previewColor = Color(0xFFE9DAE0)
        ),
        FilmFilterSpec(
            id = "dreamy",
            name = "Dreamy",
            category = FilterCategory.AESTHETIC,
            stockLabel = "DREAM 100",
            colorMatrix = buildMatrix(contrast = 0.88f, brightness = 12f, saturation = 0.94f, rScale = 1.06f, gScale = 0.98f, bScale = 1.08f, rOffset = 10f, gOffset = 2f, bOffset = 12f),
            fade = 0.18f, softGlow = 0.30f, lightLeak = 0.12f,
            previewColor = Color(0xFFCBB8DE)
        ),
        FilmFilterSpec(
            id = "melody",
            name = "Melody",
            category = FilterCategory.AESTHETIC,
            stockLabel = "MELODY",
            colorMatrix = buildMatrix(contrast = 0.94f, brightness = 8f, saturation = 0.90f, rScale = 1.03f, gScale = 1.01f, bScale = 1.09f, rOffset = 4f, gOffset = 4f, bOffset = 14f),
            fade = 0.14f, vignette = 0.12f,
            previewColor = Color(0xFFA9BFE0)
        ),
        FilmFilterSpec(
            id = "cream",
            name = "Cream",
            category = FilterCategory.AESTHETIC,
            stockLabel = "CREAM 160",
            colorMatrix = buildMatrix(contrast = 0.92f, brightness = 11f, saturation = 0.84f, rScale = 1.06f, gScale = 1.03f, bScale = 0.92f, rOffset = 10f, gOffset = 8f, bOffset = -2f),
            fade = 0.18f,
            previewColor = Color(0xFFF0E1CA)
        ),
        FilmFilterSpec(
            id = "peach",
            name = "Peach",
            category = FilterCategory.AESTHETIC,
            stockLabel = "PEACH 200",
            colorMatrix = buildMatrix(contrast = 0.96f, brightness = 8f, saturation = 1.04f, rScale = 1.11f, gScale = 1.00f, bScale = 0.92f, rOffset = 14f, gOffset = 3f, bOffset = -2f),
            fade = 0.10f, softGlow = 0.15f,
            previewColor = Color(0xFFEDB69E)
        ),
        FilmFilterSpec(
            id = "pastel",
            name = "Pastel",
            category = FilterCategory.AESTHETIC,
            stockLabel = "PASTEL 400",
            colorMatrix = buildMatrix(contrast = 0.86f, brightness = 14f, saturation = 0.82f, rScale = 1.04f, gScale = 1.02f, bScale = 1.05f, rOffset = 10f, gOffset = 8f, bOffset = 10f),
            fade = 0.22f,
            previewColor = Color(0xFFEBCED8)
        ),
        FilmFilterSpec(
            id = "romantic",
            name = "Romantic",
            category = FilterCategory.AESTHETIC,
            stockLabel = "ROSE 400",
            colorMatrix = buildMatrix(contrast = 0.95f, brightness = 6f, saturation = 0.96f, rScale = 1.09f, gScale = 0.96f, bScale = 1.02f, rOffset = 12f, gOffset = 0f, bOffset = 6f),
            fade = 0.14f, vignette = 0.20f, softGlow = 0.20f,
            previewColor = Color(0xFFDC9EB0)
        ),

        // BLACK & WHITE
        FilmFilterSpec(
            id = "classic_bw",
            name = "Classic B&W",
            category = FilterCategory.BW,
            stockLabel = "HP5 400",
            colorMatrix = buildMatrix(contrast = 1.16f, brightness = 0f, saturation = 0f),
            vignette = 0.18f, grain = 0.18f,
            previewColor = Color(0xFF707072)
        ),
        FilmFilterSpec(
            id = "grainy_bw",
            name = "Grainy B&W",
            category = FilterCategory.BW,
            stockLabel = "TRI-X 3200",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = 2f, saturation = 0f),
            fade = 0.14f, vignette = 0.30f, grain = 0.48f,
            previewColor = Color(0xFF565658)
        ),
        FilmFilterSpec(
            id = "soft_mono",
            name = "Soft Mono",
            category = FilterCategory.BW,
            stockLabel = "MONO 100",
            colorMatrix = buildMatrix(contrast = 0.92f, brightness = 10f, saturation = 0.08f, rScale = 1.02f, gScale = 1.0f, bScale = 0.97f),
            fade = 0.24f, grain = 0.10f,
            previewColor = Color(0xFFA9A6A1)
        ),

        // LIFESTYLE
        FilmFilterSpec(
            id = "summer",
            name = "Summer",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "SUMMER",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 8f, saturation = 1.20f, rScale = 1.07f, gScale = 1.04f, bScale = 0.95f, rOffset = 6f, gOffset = 4f, bOffset = -4f),
            previewColor = Color(0xFFF0C75E)
        ),
        FilmFilterSpec(
            id = "sunset",
            name = "Sunset",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "GOLDEN HR",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 2f, saturation = 1.18f, rScale = 1.18f, gScale = 0.98f, bScale = 0.80f, rOffset = 18f, gOffset = 2f, bOffset = -12f),
            vignette = 0.22f, lightLeak = 0.24f,
            previewColor = Color(0xFFDF7A57)
        ),
        FilmFilterSpec(
            id = "cafe",
            name = "Café",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "ESPRESSO",
            colorMatrix = buildMatrix(contrast = 1.02f, brightness = -2f, saturation = 0.82f, rScale = 1.08f, gScale = 0.98f, bScale = 0.82f, rOffset = 12f, gOffset = 4f, bOffset = -10f, sepia = 0.24f),
            fade = 0.16f, vignette = 0.28f, grain = 0.18f,
            previewColor = Color(0xFF8C6245)
        ),
        FilmFilterSpec(
            id = "travel",
            name = "Travel",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "EKTAR 100",
            colorMatrix = buildMatrix(contrast = 1.14f, brightness = 2f, saturation = 1.22f, rScale = 1.04f, gScale = 1.03f, bScale = 1.02f, rOffset = 2f, gOffset = 2f, bOffset = 2f),
            vignette = 0.16f, grain = 0.12f,
            previewColor = Color(0xFF568B9E)
        ),
        FilmFilterSpec(
            id = "night",
            name = "Night",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "CINE 800T",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = -8f, saturation = 1.06f, rScale = 0.90f, gScale = 0.98f, bScale = 1.18f, rOffset = -6f, gOffset = 2f, bOffset = 18f),
            vignette = 0.36f, grain = 0.30f,
            previewColor = Color(0xFF3E597A)
        ),
        FilmFilterSpec(
            id = "rainy_day",
            name = "Rainy Day",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "MIST 400",
            colorMatrix = buildMatrix(contrast = 0.96f, brightness = 0f, saturation = 0.68f, rScale = 0.92f, gScale = 0.99f, bScale = 1.10f, rOffset = -4f, gOffset = 2f, bOffset = 12f),
            fade = 0.18f, vignette = 0.25f, grain = 0.16f,
            previewColor = Color(0xFF7D909E)
        ),
        FilmFilterSpec(
            id = "cinestill_800t",
            name = "Cinestill 800T",
            category = FilterCategory.FILM,
            stockLabel = "800T CINE",
            colorMatrix = buildMatrix(contrast = 1.14f, brightness = -4f, saturation = 1.12f, rScale = 0.96f, gScale = 1.00f, bScale = 1.18f, rOffset = -4f, gOffset = 0f, bOffset = 16f),
            vignette = 0.30f, grain = 0.24f, lightLeak = 0.16f,
            previewColor = Color(0xFF3E708F)
        ),
        FilmFilterSpec(
            id = "velvia_50",
            name = "Velvia 50",
            category = FilterCategory.FILM,
            stockLabel = "VELVIA 50",
            colorMatrix = buildMatrix(contrast = 1.22f, brightness = 2f, saturation = 1.38f, rScale = 1.05f, gScale = 1.06f, bScale = 1.04f, rOffset = 2f, gOffset = 2f, bOffset = 0f),
            vignette = 0.18f, grain = 0.10f,
            previewColor = Color(0xFF4F8E6E)
        ),
        FilmFilterSpec(
            id = "polaroid_600",
            name = "Polaroid 600",
            category = FilterCategory.VINTAGE,
            stockLabel = "P-600",
            colorMatrix = buildMatrix(contrast = 0.94f, brightness = 8f, saturation = 0.92f, rScale = 1.07f, gScale = 1.03f, bScale = 0.88f, rOffset = 10f, gOffset = 6f, bOffset = -4f, sepia = 0.14f),
            fade = 0.16f, vignette = 0.22f, grain = 0.18f,
            previewColor = Color(0xFFD6B993)
        ),
        FilmFilterSpec(
            id = "instax_cool",
            name = "Instax Cool",
            category = FilterCategory.AESTHETIC,
            stockLabel = "MINI COOL",
            colorMatrix = buildMatrix(contrast = 1.04f, brightness = 6f, saturation = 0.90f, rScale = 0.94f, gScale = 1.01f, bScale = 1.12f, rOffset = -2f, gOffset = 4f, bOffset = 10f),
            fade = 0.12f,
            previewColor = Color(0xFF9EBAD1)
        ),
        FilmFilterSpec(
            id = "sepia_gold",
            name = "Sepia Gold",
            category = FilterCategory.VINTAGE,
            stockLabel = "SEPIA",
            colorMatrix = buildMatrix(contrast = 1.02f, brightness = 4f, saturation = 0.25f, rScale = 1.12f, gScale = 0.98f, bScale = 0.72f, rOffset = 14f, gOffset = 6f, bOffset = -12f, sepia = 0.72f),
            fade = 0.14f, vignette = 0.34f, grain = 0.24f,
            previewColor = Color(0xFFAA8459)
        ),
        FilmFilterSpec(
            id = "teal_orange",
            name = "Teal & Orange",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "BLOCKBUSTER",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = -2f, saturation = 1.24f, rScale = 1.16f, gScale = 0.98f, bScale = 1.14f, rOffset = 10f, gOffset = -4f, bOffset = 12f),
            vignette = 0.20f,
            previewColor = Color(0xFF428B94)
        ),
        FilmFilterSpec(
            id = "golden_hour",
            name = "Golden Hour",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "AMBER 100",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 8f, saturation = 1.18f, rScale = 1.18f, gScale = 1.05f, bScale = 0.78f, rOffset = 18f, gOffset = 8f, bOffset = -12f),
            softGlow = 0.20f, lightLeak = 0.18f,
            previewColor = Color(0xFFEBAC4E)
        ),
        FilmFilterSpec(
            id = "arctic_blue",
            name = "Arctic Blue",
            category = FilterCategory.AESTHETIC,
            stockLabel = "NORDIC 200",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 6f, saturation = 0.78f, rScale = 0.88f, gScale = 1.02f, bScale = 1.16f, rOffset = -6f, gOffset = 2f, bOffset = 14f),
            fade = 0.14f,
            previewColor = Color(0xFF8BB8D6)
        ),
        FilmFilterSpec(
            id = "matte_rose",
            name = "Matte Rose",
            category = FilterCategory.AESTHETIC,
            stockLabel = "BLUSH 160",
            colorMatrix = buildMatrix(contrast = 0.92f, brightness = 10f, saturation = 0.86f, rScale = 1.10f, gScale = 0.95f, bScale = 1.00f, rOffset = 12f, gOffset = 2f, bOffset = 6f),
            fade = 0.22f, softGlow = 0.16f,
            previewColor = Color(0xFFD99AA6)
        ),
        FilmFilterSpec(
            id = "cyberpunk",
            name = "Cyber Neon",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "NEON 3200",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -6f, saturation = 1.42f, rScale = 1.12f, gScale = 0.88f, bScale = 1.26f, rOffset = 10f, gOffset = -8f, bOffset = 18f),
            vignette = 0.34f, grain = 0.20f,
            previewColor = Color(0xFF9C54B8)
        ),
        FilmFilterSpec(
            id = "lomo_lca",
            name = "Lomo LC-A",
            category = FilterCategory.VINTAGE,
            stockLabel = "LOMO X-PRO",
            colorMatrix = buildMatrix(contrast = 1.26f, brightness = -2f, saturation = 1.32f, rScale = 1.04f, gScale = 1.10f, bScale = 0.86f, rOffset = 4f, gOffset = 8f, bOffset = -6f),
            vignette = 0.52f, grain = 0.26f,
            previewColor = Color(0xFF6B8F4E)
        ),
        FilmFilterSpec(
            id = "kodachrome_64",
            name = "Kodachrome 64",
            category = FilterCategory.FILM,
            stockLabel = "K64 SLIDE",
            colorMatrix = buildMatrix(contrast = 1.20f, brightness = 0f, saturation = 1.26f, rScale = 1.14f, gScale = 1.02f, bScale = 0.88f, rOffset = 8f, gOffset = 0f, bOffset = -6f),
            vignette = 0.24f, grain = 0.14f,
            previewColor = Color(0xFFD06040)
        ),
        FilmFilterSpec(
            id = "agfa_vista",
            name = "Agfa Vista",
            category = FilterCategory.FILM,
            stockLabel = "VISTA 200",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 5f, saturation = 1.18f, rScale = 1.12f, gScale = 0.98f, bScale = 0.94f, rOffset = 10f, gOffset = 0f, bOffset = 2f),
            fade = 0.08f, grain = 0.18f,
            previewColor = Color(0xFFD97268)
        ),
        FilmFilterSpec(
            id = "ektachrome",
            name = "Ektachrome",
            category = FilterCategory.FILM,
            stockLabel = "E100 SLIDE",
            colorMatrix = buildMatrix(contrast = 1.16f, brightness = 2f, saturation = 1.22f, rScale = 0.95f, gScale = 1.04f, bScale = 1.14f, rOffset = -4f, gOffset = 4f, bOffset = 10f),
            vignette = 0.18f, grain = 0.10f,
            previewColor = Color(0xFF4F87BA)
        ),
        FilmFilterSpec(
            id = "polaroid_sx70",
            name = "Polaroid SX-70",
            category = FilterCategory.VINTAGE,
            stockLabel = "SX-70",
            colorMatrix = buildMatrix(contrast = 0.92f, brightness = 8f, saturation = 0.86f, rScale = 1.08f, gScale = 1.02f, bScale = 0.86f, rOffset = 12f, gOffset = 6f, bOffset = -6f, sepia = 0.18f),
            fade = 0.22f, vignette = 0.28f, grain = 0.22f, softGlow = 0.14f,
            previewColor = Color(0xFFCBB18B)
        ),
        FilmFilterSpec(
            id = "ilford_delta",
            name = "Ilford Delta",
            category = FilterCategory.BW,
            stockLabel = "DELTA 400",
            colorMatrix = buildMatrix(contrast = 1.22f, brightness = 4f, saturation = 0f),
            vignette = 0.14f, grain = 0.22f,
            previewColor = Color(0xFF8A8A8E)
        ),
        FilmFilterSpec(
            id = "silver_gelatin",
            name = "Silver Gelatin",
            category = FilterCategory.BW,
            stockLabel = "GELATIN",
            colorMatrix = buildMatrix(contrast = 1.32f, brightness = -4f, saturation = 0f, rScale = 1.04f, gScale = 1.00f, bScale = 0.94f),
            fade = 0.06f, vignette = 0.34f, grain = 0.20f,
            previewColor = Color(0xFF4C4E52)
        ),
        FilmFilterSpec(
            id = "high_key_mono",
            name = "High-Key Mono",
            category = FilterCategory.BW,
            stockLabel = "HIGH KEY",
            colorMatrix = buildMatrix(contrast = 1.06f, brightness = 24f, saturation = 0f),
            fade = 0.20f, softGlow = 0.16f,
            previewColor = Color(0xFFD2D2D4)
        ),
        FilmFilterSpec(
            id = "matcha_latte",
            name = "Matcha Latte",
            category = FilterCategory.AESTHETIC,
            stockLabel = "MATCHA",
            colorMatrix = buildMatrix(contrast = 0.94f, brightness = 8f, saturation = 0.88f, rScale = 0.96f, gScale = 1.08f, bScale = 0.90f, rOffset = 2f, gOffset = 10f, bOffset = -4f),
            fade = 0.16f, softGlow = 0.10f,
            previewColor = Color(0xFF93B082)
        ),
        FilmFilterSpec(
            id = "honey_milk",
            name = "Honey Milk",
            category = FilterCategory.AESTHETIC,
            stockLabel = "HONEY 160",
            colorMatrix = buildMatrix(contrast = 0.90f, brightness = 12f, saturation = 0.94f, rScale = 1.10f, gScale = 1.05f, bScale = 0.84f, rOffset = 12f, gOffset = 8f, bOffset = -6f),
            fade = 0.18f, softGlow = 0.18f,
            previewColor = Color(0xFFF2D29B)
        ),
        FilmFilterSpec(
            id = "strawberry_soda",
            name = "Strawberry Soda",
            category = FilterCategory.AESTHETIC,
            stockLabel = "BERRY 400",
            colorMatrix = buildMatrix(contrast = 0.96f, brightness = 9f, saturation = 1.10f, rScale = 1.14f, gScale = 0.96f, bScale = 1.06f, rOffset = 12f, gOffset = 0f, bOffset = 8f),
            fade = 0.12f, softGlow = 0.18f, lightLeak = 0.10f,
            previewColor = Color(0xFFE88EA8)
        ),
        FilmFilterSpec(
            id = "sakura_bloom",
            name = "Sakura Bloom",
            category = FilterCategory.AESTHETIC,
            stockLabel = "SAKURA",
            colorMatrix = buildMatrix(contrast = 0.88f, brightness = 14f, saturation = 0.92f, rScale = 1.10f, gScale = 0.98f, bScale = 1.08f, rOffset = 12f, gOffset = 4f, bOffset = 10f),
            fade = 0.20f, softGlow = 0.26f,
            previewColor = Color(0xFFF4B6C9)
        ),
        FilmFilterSpec(
            id = "linen_matte",
            name = "Linen Matte",
            category = FilterCategory.AESTHETIC,
            stockLabel = "LINEN",
            colorMatrix = buildMatrix(contrast = 0.84f, brightness = 10f, saturation = 0.72f, rScale = 1.04f, gScale = 1.01f, bScale = 0.94f, rOffset = 10f, gOffset = 8f, bOffset = 4f),
            fade = 0.28f,
            previewColor = Color(0xFFDCD3C5)
        ),
        FilmFilterSpec(
            id = "tokyo_night",
            name = "Tokyo Night",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "SHIBUYA",
            colorMatrix = buildMatrix(contrast = 1.22f, brightness = -8f, saturation = 1.24f, rScale = 0.96f, gScale = 0.94f, bScale = 1.26f, rOffset = 4f, gOffset = -4f, bOffset = 20f),
            vignette = 0.34f, grain = 0.26f, lightLeak = 0.12f,
            previewColor = Color(0xFF4C5BA8)
        ),
        FilmFilterSpec(
            id = "seoul_cafe",
            name = "Seoul Café",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "SEOUL",
            colorMatrix = buildMatrix(contrast = 0.96f, brightness = 9f, saturation = 0.84f, rScale = 1.06f, gScale = 1.02f, bScale = 0.95f, rOffset = 8f, gOffset = 5f, bOffset = 0f),
            fade = 0.16f, softGlow = 0.12f, grain = 0.10f,
            previewColor = Color(0xFFCBB59D)
        ),
        FilmFilterSpec(
            id = "autumn_leaf",
            name = "Autumn Leaf",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "AUTUMN",
            colorMatrix = buildMatrix(contrast = 1.10f, brightness = 2f, saturation = 1.18f, rScale = 1.16f, gScale = 1.00f, bScale = 0.78f, rOffset = 14f, gOffset = 4f, bOffset = -10f),
            vignette = 0.24f, grain = 0.16f,
            previewColor = Color(0xFFC96838)
        ),
        FilmFilterSpec(
            id = "mediterranean",
            name = "Mediterranean",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "COAST 100",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 6f, saturation = 1.22f, rScale = 1.02f, gScale = 1.04f, bScale = 1.14f, rOffset = 0f, gOffset = 6f, bOffset = 10f),
            softGlow = 0.08f,
            previewColor = Color(0xFF4BA6BD)
        ),
        FilmFilterSpec(
            id = "desert_mirage",
            name = "Desert Mirage",
            category = FilterCategory.VINTAGE,
            stockLabel = "MIRAGE",
            colorMatrix = buildMatrix(contrast = 1.04f, brightness = 6f, saturation = 0.96f, rScale = 1.16f, gScale = 1.02f, bScale = 0.80f, rOffset = 16f, gOffset = 6f, bOffset = -12f, sepia = 0.18f),
            fade = 0.16f, vignette = 0.22f, grain = 0.20f, lightLeak = 0.16f,
            previewColor = Color(0xFFDDA16B)
        ),

        // 19 NEW FRESH FILTERS (TOTAL: 100 STOCKS)
        FilmFilterSpec(
            id = "pro_arri_alexa",
            name = "Alexa LogC",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "ALEXA 400",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 5f, saturation = 1.04f, rScale = 1.03f, gScale = 1.02f, bScale = 0.98f, rOffset = 3f, gOffset = 2f, bOffset = 0f),
            fade = 0.08f, clarityBoost = 0.18f, vibranceBoost = 0.22f, skinSafe = true,
            previewColor = Color(0xFF7D9396)
        ),
        FilmFilterSpec(
            id = "pro_kodak_2383",
            name = "Kodak 2383 Print",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "K-2383",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -4f, saturation = 1.16f, rScale = 1.08f, gScale = 1.00f, bScale = 0.94f, rOffset = 5f, gOffset = -2f, bOffset = 4f),
            crushedBlacks = 0.20f, splitWarmthBoost = 0.26f, splitCoolBoost = 0.24f, vignette = 0.22f, grain = 0.12f, skinSafe = true,
            previewColor = Color(0xFF53757D)
        ),
        FilmFilterSpec(
            id = "pro_tungsten_clean",
            name = "Tungsten Clean",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "T-3200",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 2f, saturation = 1.06f, rScale = 0.92f, gScale = 1.02f, bScale = 1.16f, rOffset = -5f, gOffset = 2f, bOffset = 10f),
            clarityBoost = 0.24f, splitCoolBoost = 0.26f, skinSafe = true,
            previewColor = Color(0xFF4D80AE)
        ),
        FilmFilterSpec(
            id = "pro_noir_chrome",
            name = "Noir Chrome",
            category = FilterCategory.PRO_CAMERA,
            stockLabel = "CHROME X",
            colorMatrix = buildMatrix(contrast = 1.30f, brightness = -6f, saturation = 0.56f, rScale = 0.98f, gScale = 1.01f, bScale = 1.07f, bOffset = 6f),
            clarityBoost = 0.34f, crushedBlacks = 0.28f, vignette = 0.28f, grain = 0.16f,
            previewColor = Color(0xFF4B5562)
        ),
        FilmFilterSpec(
            id = "portra_800",
            name = "Portra 800",
            category = FilterCategory.FILM,
            stockLabel = "PORTRA 800",
            colorMatrix = buildMatrix(contrast = 1.04f, brightness = 7f, saturation = 1.10f, rScale = 1.09f, gScale = 1.02f, bScale = 0.90f, rOffset = 8f, gOffset = 3f, bOffset = -4f),
            fade = 0.08f, grain = 0.18f, softGlow = 0.12f, skinSafe = true,
            previewColor = Color(0xFFE0B08E)
        ),
        FilmFilterSpec(
            id = "fuji_superia_400",
            name = "Superia 400",
            category = FilterCategory.FILM,
            stockLabel = "SUP 400",
            colorMatrix = buildMatrix(contrast = 1.10f, brightness = 3f, saturation = 1.12f, rScale = 0.98f, gScale = 1.06f, bScale = 1.02f, rOffset = -2f, gOffset = 6f, bOffset = 3f),
            grain = 0.20f, vignette = 0.14f, vibranceBoost = 0.18f,
            previewColor = Color(0xFF6FA489)
        ),
        FilmFilterSpec(
            id = "cinestill_50d",
            name = "CineStill 50D",
            category = FilterCategory.FILM,
            stockLabel = "50D DAY",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 6f, saturation = 1.14f, rScale = 1.07f, gScale = 1.03f, bScale = 0.92f, rOffset = 6f, gOffset = 4f, bOffset = -4f),
            softGlow = 0.18f, lightLeak = 0.10f, grain = 0.08f, skinSafe = true,
            previewColor = Color(0xFFE9BA80)
        ),
        FilmFilterSpec(
            id = "ektar_vivid",
            name = "Ektar Vivid",
            category = FilterCategory.FILM,
            stockLabel = "EKTAR 100V",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = 2f, saturation = 1.32f, rScale = 1.08f, gScale = 1.01f, bScale = 0.98f, rOffset = 4f, gOffset = 0f, bOffset = -2f),
            clarityBoost = 0.20f, vibranceBoost = 0.24f, vignette = 0.16f, grain = 0.10f,
            previewColor = Color(0xFFD86C4A)
        ),
        FilmFilterSpec(
            id = "kodak_tri_x",
            name = "Tri-X Push",
            category = FilterCategory.VINTAGE,
            stockLabel = "TRI-X 1600",
            colorMatrix = buildMatrix(contrast = 1.34f, brightness = -2f, saturation = 0.04f, rScale = 1.04f, gScale = 1.01f, bScale = 0.96f),
            grain = 0.42f, vignette = 0.28f, clarityBoost = 0.26f,
            secondaryCategories = setOf(FilterCategory.BW),
            previewColor = Color(0xFF4E4C48)
        ),
        FilmFilterSpec(
            id = "super_8_warm",
            name = "Super 8 Warm",
            category = FilterCategory.VINTAGE,
            stockLabel = "S8 HOME",
            colorMatrix = buildMatrix(contrast = 0.98f, brightness = 5f, saturation = 0.96f, rScale = 1.14f, gScale = 1.02f, bScale = 0.78f, rOffset = 14f, gOffset = 6f, bOffset = -10f, sepia = 0.24f),
            fade = 0.20f, grain = 0.36f, vignette = 0.38f, lightLeak = 0.26f,
            previewColor = Color(0xFFC88B54)
        ),
        FilmFilterSpec(
            id = "disposable_fun",
            name = "FunSaver 800",
            category = FilterCategory.VINTAGE,
            stockLabel = "FUN 800",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 4f, saturation = 1.18f, rScale = 1.00f, gScale = 1.08f, bScale = 0.94f, rOffset = 0f, gOffset = 8f, bOffset = -2f),
            fade = 0.14f, grain = 0.30f, vignette = 0.24f, lightLeak = 0.12f,
            previewColor = Color(0xFF83B176)
        ),
        FilmFilterSpec(
            id = "ivory_cream",
            name = "Ivory Cream",
            category = FilterCategory.AESTHETIC,
            stockLabel = "IVORY",
            colorMatrix = buildMatrix(contrast = 0.90f, brightness = 13f, saturation = 0.80f, rScale = 1.07f, gScale = 1.04f, bScale = 0.94f, rOffset = 10f, gOffset = 8f, bOffset = 2f),
            fade = 0.20f, softGlow = 0.16f, skinSafe = true,
            previewColor = Color(0xFFF3E9D8)
        ),
        FilmFilterSpec(
            id = "lavender_mist",
            name = "Lavender Mist",
            category = FilterCategory.AESTHETIC,
            stockLabel = "LILAC 200",
            colorMatrix = buildMatrix(contrast = 0.92f, brightness = 10f, saturation = 0.92f, rScale = 1.06f, gScale = 0.96f, bScale = 1.12f, rOffset = 8f, gOffset = 0f, bOffset = 14f),
            fade = 0.18f, softGlow = 0.22f,
            previewColor = Color(0xFFC4B0DF)
        ),
        FilmFilterSpec(
            id = "mint_film",
            name = "Mint Film",
            category = FilterCategory.AESTHETIC,
            stockLabel = "MINT 160",
            colorMatrix = buildMatrix(contrast = 0.96f, brightness = 8f, saturation = 0.96f, rScale = 0.92f, gScale = 1.09f, bScale = 1.06f, rOffset = -4f, gOffset = 10f, bOffset = 6f),
            fade = 0.14f, softGlow = 0.10f,
            previewColor = Color(0xFF91C9B9)
        ),
        FilmFilterSpec(
            id = "peach_velvet",
            name = "Peach Velvet",
            category = FilterCategory.AESTHETIC,
            stockLabel = "VELVET P",
            colorMatrix = buildMatrix(contrast = 0.94f, brightness = 9f, saturation = 1.02f, rScale = 1.12f, gScale = 0.99f, bScale = 0.90f, rOffset = 14f, gOffset = 4f, bOffset = -4f),
            fade = 0.16f, softGlow = 0.20f, skinSafe = true,
            previewColor = Color(0xFFF0B497)
        ),
        FilmFilterSpec(
            id = "amalfi_sun",
            name = "Amalfi Sun",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "AMALFI",
            colorMatrix = buildMatrix(contrast = 1.10f, brightness = 7f, saturation = 1.24f, rScale = 1.08f, gScale = 1.05f, bScale = 0.96f, rOffset = 8f, gOffset = 6f, bOffset = -2f),
            vibranceBoost = 0.26f, splitWarmthBoost = 0.20f, skinSafe = true,
            previewColor = Color(0xFFE7B658)
        ),
        FilmFilterSpec(
            id = "kyoto_maple",
            name = "Kyoto Maple",
            category = FilterCategory.LIFESTYLE,
            stockLabel = "KYOTO",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 1f, saturation = 1.16f, rScale = 1.15f, gScale = 0.98f, bScale = 0.86f, rOffset = 10f, gOffset = 0f, bOffset = -6f),
            vignette = 0.20f, grain = 0.16f, splitWarmthBoost = 0.22f,
            previewColor = Color(0xFFBC5A47)
        ),
        FilmFilterSpec(
            id = "selenium_bw",
            name = "Selenium B&W",
            category = FilterCategory.BW,
            stockLabel = "SELENIUM",
            colorMatrix = buildMatrix(contrast = 1.26f, brightness = -2f, saturation = 0.04f, rScale = 1.02f, gScale = 0.98f, bScale = 1.08f, rOffset = 4f, bOffset = 6f),
            vignette = 0.26f, grain = 0.16f, clarityBoost = 0.20f,
            previewColor = Color(0xFF625B6B)
        ),
        FilmFilterSpec(
            id = "platinum_print",
            name = "Platinum Print",
            category = FilterCategory.BW,
            stockLabel = "PLATINUM",
            colorMatrix = buildMatrix(contrast = 1.04f, brightness = 6f, saturation = 0.05f, rScale = 1.05f, gScale = 1.02f, bScale = 0.95f, rOffset = 6f, gOffset = 3f, bOffset = -3f),
            fade = 0.14f, grain = 0.14f, softGlow = 0.12f,
            previewColor = Color(0xFFB5ABA0)
        ),
        // ─── V4.1 OPENEYES: Fuji Simulations, Y2K Digicam & Unique Cinema Looks ───
        FilmFilterSpec(
            id = "fuji_classic_chrome",
            name = "Classic Chrome",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "X-CHROME",
            colorMatrix = buildMatrix(contrast = 1.14f, brightness = -3f, saturation = 0.78f, rScale = 1.02f, gScale = 1.01f, bScale = 0.94f, rOffset = 2f, gOffset = 3f, bOffset = 4f),
            fade = 0.08f, grain = 0.14f, clarityBoost = 0.28f, splitCoolBoost = 0.16f, crushedBlacks = 0.16f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.PRO_CAMERA, FilterCategory.FILM),
            previewColor = Color(0xFF7D8B86)
        ),
        FilmFilterSpec(
            id = "fuji_classic_neg",
            name = "Classic Neg",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "X-NEG 160",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = -4f, saturation = 1.08f, rScale = 1.12f, gScale = 0.97f, bScale = 0.92f, rOffset = 8f, gOffset = 2f, bOffset = 5f),
            grain = 0.18f, vignette = 0.16f, splitWarmthBoost = 0.22f, splitCoolBoost = 0.20f, crushedBlacks = 0.22f,
            secondaryCategories = setOf(FilterCategory.FILM, FilterCategory.VINTAGE),
            previewColor = Color(0xFFB85B4C)
        ),
        FilmFilterSpec(
            id = "fuji_eterna_cinema",
            name = "Eterna Cinema",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "ETERNA",
            colorMatrix = buildMatrix(contrast = 0.88f, brightness = 6f, saturation = 0.74f, rScale = 0.96f, gScale = 1.02f, bScale = 1.04f, rOffset = 0f, gOffset = 5f, bOffset = 8f),
            fade = 0.22f, softGlow = 0.14f, splitCoolBoost = 0.18f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.PRO_CAMERA),
            previewColor = Color(0xFF6B858C)
        ),
        FilmFilterSpec(
            id = "fuji_nostalgic_neg",
            name = "Nostalgic Neg",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "N-NEG",
            colorMatrix = buildMatrix(contrast = 1.10f, brightness = 2f, saturation = 1.14f, rScale = 1.14f, gScale = 1.02f, bScale = 0.85f, rOffset = 14f, gOffset = 5f, bOffset = -6f),
            fade = 0.12f, grain = 0.15f, splitWarmthBoost = 0.28f, softGlow = 0.10f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.FILM, FilterCategory.VINTAGE),
            previewColor = Color(0xFFD69A4C)
        ),
        FilmFilterSpec(
            id = "y2k_ccd_flash",
            name = "Y2K CCD Flash",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "CCD 2003",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = 10f, saturation = 1.22f, rScale = 1.04f, gScale = 1.06f, bScale = 1.14f, rOffset = 6f, gOffset = 8f, bOffset = 14f),
            softGlow = 0.24f, grain = 0.20f, clarityBoost = 0.18f,
            secondaryCategories = setOf(FilterCategory.AESTHETIC, FilterCategory.LIFESTYLE),
            previewColor = Color(0xFF7CA7E8)
        ),
        FilmFilterSpec(
            id = "y2k_cyber_blue",
            name = "Y2K Cyber Blue",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "CYBER 99",
            colorMatrix = buildMatrix(contrast = 1.22f, brightness = 0f, saturation = 1.16f, rScale = 0.84f, gScale = 1.06f, bScale = 1.26f, rOffset = -10f, gOffset = 6f, bOffset = 22f),
            softGlow = 0.22f, vignette = 0.24f, grain = 0.22f, splitCoolBoost = 0.30f,
            secondaryCategories = setOf(FilterCategory.AESTHETIC),
            previewColor = Color(0xFF39A9FF)
        ),
        FilmFilterSpec(
            id = "y2k_cherry_digicam",
            name = "Y2K Cherry Pop",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "DIGI POP",
            colorMatrix = buildMatrix(contrast = 1.16f, brightness = 6f, saturation = 1.30f, rScale = 1.18f, gScale = 0.94f, bScale = 1.08f, rOffset = 14f, gOffset = -4f, bOffset = 8f),
            softGlow = 0.26f, vibranceBoost = 0.32f, grain = 0.16f,
            secondaryCategories = setOf(FilterCategory.AESTHETIC),
            previewColor = Color(0xFFE65C9C)
        ),
        FilmFilterSpec(
            id = "y2k_dream_dv",
            name = "Y2K MiniDV",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "MINIDV",
            colorMatrix = buildMatrix(contrast = 0.95f, brightness = 7f, saturation = 0.92f, rScale = 1.02f, gScale = 1.07f, bScale = 1.09f, rOffset = 4f, gOffset = 9f, bOffset = 10f),
            fade = 0.20f, grain = 0.26f, softGlow = 0.18f, vignette = 0.18f,
            secondaryCategories = setOf(FilterCategory.VINTAGE, FilterCategory.AESTHETIC),
            previewColor = Color(0xFF8FB8B2)
        ),
        FilmFilterSpec(
            id = "openeyes_emerald",
            name = "OpenEyes Emerald",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "OPEN 400",
            colorMatrix = buildMatrix(contrast = 1.16f, brightness = -2f, saturation = 1.12f, rScale = 0.90f, gScale = 1.14f, bScale = 1.04f, rOffset = -4f, gOffset = 10f, bOffset = 6f),
            vignette = 0.20f, splitWarmthBoost = 0.14f, splitCoolBoost = 0.24f, clarityBoost = 0.24f,
            secondaryCategories = setOf(FilterCategory.PRO_CAMERA),
            previewColor = Color(0xFF288B6D)
        ),
        FilmFilterSpec(
            id = "solar_flare_80s",
            name = "Solar Flare 80s",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "FLARE 84",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = 4f, saturation = 1.28f, rScale = 1.20f, gScale = 1.02f, bScale = 0.80f, rOffset = 18f, gOffset = 4f, bOffset = -10f),
            lightLeak = 0.30f, softGlow = 0.28f, grain = 0.18f, splitWarmthBoost = 0.30f,
            secondaryCategories = setOf(FilterCategory.VINTAGE),
            previewColor = Color(0xFFFF7A36)
        ),
        FilmFilterSpec(
            id = "infrared_dream",
            name = "Infrared Dream",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "AERO IR",
            colorMatrix = buildMatrix(contrast = 1.22f, brightness = 3f, saturation = 1.32f, rScale = 1.28f, gScale = 0.78f, bScale = 1.06f, rOffset = 18f, gOffset = -12f, bOffset = 6f),
            softGlow = 0.24f, vignette = 0.22f, grain = 0.16f,
            secondaryCategories = setOf(FilterCategory.AESTHETIC),
            previewColor = Color(0xFFE04875)
        ),
        FilmFilterSpec(
            id = "cobalt_night",
            name = "Cobalt Night",
            category = FilterCategory.FUJI_Y2K,
            stockLabel = "NITE 3200",
            colorMatrix = buildMatrix(contrast = 1.26f, brightness = -6f, saturation = 1.14f, rScale = 0.86f, gScale = 0.96f, bScale = 1.24f, rOffset = -6f, gOffset = 0f, bOffset = 18f),
            vignette = 0.30f, grain = 0.24f, crushedBlacks = 0.24f, splitCoolBoost = 0.32f,
            secondaryCategories = setOf(FilterCategory.PRO_CAMERA),
            previewColor = Color(0xFF2B52A3)
        ),
        // ─── Signature Camera Body Stocks (Kodak · Polaroid · Fujifilm) ───
        FilmFilterSpec(
            id = "kodak_colorplus_200",
            name = "Kodak ColorPlus 200",
            category = FilterCategory.FILM,
            stockLabel = "COLORPLUS 200",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 4f, saturation = 1.18f, rScale = 1.14f, gScale = 1.03f, bScale = 0.84f, rOffset = 12f, gOffset = 3f, bOffset = -9f),
            grain = 0.22f, vignette = 0.16f, splitWarmthBoost = 0.24f, highlightRolloff = 0.20f, halation = 0.12f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.VINTAGE),
            previewColor = Color(0xFFD93E2F)
        ),
        FilmFilterSpec(
            id = "kodak_ultramax_400",
            name = "Kodak UltraMax 400",
            category = FilterCategory.FILM,
            stockLabel = "ULTRAMAX 400",
            colorMatrix = buildMatrix(contrast = 1.18f, brightness = 2f, saturation = 1.24f, rScale = 1.09f, gScale = 1.01f, bScale = 1.08f, rOffset = 6f, gOffset = 1f, bOffset = 6f),
            grain = 0.28f, vignette = 0.18f, vibranceBoost = 0.26f, splitCoolBoost = 0.18f, crushedBlacks = 0.14f, highlightRolloff = 0.16f, halation = 0.14f,
            secondaryCategories = setOf(FilterCategory.LIFESTYLE),
            previewColor = Color(0xFF2F84D6)
        ),
        FilmFilterSpec(
            id = "kodak_ektar_100",
            name = "Kodak Ektar 100",
            category = FilterCategory.FILM,
            stockLabel = "EKTAR 100",
            colorMatrix = buildMatrix(contrast = 1.22f, brightness = 0f, saturation = 1.34f, rScale = 1.12f, gScale = 1.00f, bScale = 1.04f, rOffset = 6f, gOffset = -1f, bOffset = 3f),
            grain = 0.08f, clarityBoost = 0.26f, vibranceBoost = 0.28f, crushedBlacks = 0.18f, highlightRolloff = 0.18f, sharpnessBoost = 0.22f,
            secondaryCategories = setOf(FilterCategory.PRO_CAMERA),
            previewColor = Color(0xFF2D2B29)
        ),
        FilmFilterSpec(
            id = "polaroid_classic",
            name = "Polaroid Classic",
            category = FilterCategory.VINTAGE,
            stockLabel = "P-CLASSIC",
            colorMatrix = buildMatrix(contrast = 0.96f, brightness = 7f, saturation = 0.94f, rScale = 1.06f, gScale = 1.03f, bScale = 0.90f, rOffset = 9f, gOffset = 7f, bOffset = -3f, sepia = 0.10f),
            fade = 0.16f, grain = 0.18f, vignette = 0.20f, softGlow = 0.14f, shadowToneLift = 0.26f, highlightRolloff = 0.28f, splitWarmthBoost = 0.14f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.AESTHETIC),
            previewColor = Color(0xFFE7D3B4)
        ),
        FilmFilterSpec(
            id = "polaroid_bw",
            name = "Polaroid B&W",
            category = FilterCategory.BW,
            stockLabel = "P-600 B&W",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 6f, saturation = 0.02f, rScale = 1.04f, gScale = 1.02f, bScale = 0.96f, rOffset = 5f, gOffset = 4f, bOffset = 2f),
            fade = 0.18f, grain = 0.24f, vignette = 0.24f, softGlow = 0.10f, shadowToneLift = 0.24f, highlightRolloff = 0.22f,
            secondaryCategories = setOf(FilterCategory.VINTAGE),
            previewColor = Color(0xFF8F8C88)
        ),
        FilmFilterSpec(
            id = "polaroid_retro",
            name = "Polaroid Retro",
            category = FilterCategory.VINTAGE,
            stockLabel = "P-RETRO",
            colorMatrix = buildMatrix(contrast = 1.02f, brightness = 4f, saturation = 0.92f, rScale = 1.16f, gScale = 1.02f, bScale = 0.78f, rOffset = 15f, gOffset = 6f, bOffset = -11f, sepia = 0.24f),
            fade = 0.22f, grain = 0.26f, vignette = 0.30f, lightLeak = 0.22f, splitWarmthBoost = 0.28f, shadowToneLift = 0.20f, halation = 0.18f,
            previewColor = Color(0xFFDA8A4E)
        ),
        FilmFilterSpec(
            id = "polaroid_faded",
            name = "Polaroid Faded",
            category = FilterCategory.AESTHETIC,
            stockLabel = "P-FADED",
            colorMatrix = buildMatrix(contrast = 0.84f, brightness = 12f, saturation = 0.76f, rScale = 1.05f, gScale = 1.04f, bScale = 0.94f, rOffset = 10f, gOffset = 9f, bOffset = 3f, sepia = 0.12f),
            fade = 0.32f, grain = 0.20f, vignette = 0.16f, softGlow = 0.18f, shadowToneLift = 0.38f, highlightRolloff = 0.30f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.VINTAGE),
            previewColor = Color(0xFFD7C8BE)
        ),
        FilmFilterSpec(
            id = "polaroid_dreamy",
            name = "Polaroid Dreamy",
            category = FilterCategory.AESTHETIC,
            stockLabel = "P-DREAMY",
            colorMatrix = buildMatrix(contrast = 0.90f, brightness = 11f, saturation = 0.96f, rScale = 1.07f, gScale = 0.98f, bScale = 1.10f, rOffset = 11f, gOffset = 3f, bOffset = 14f),
            fade = 0.20f, softGlow = 0.36f, lightLeak = 0.16f, halation = 0.22f, shadowToneLift = 0.22f, highlightRolloff = 0.26f, skinSafe = true,
            previewColor = Color(0xFFBFA8DF)
        ),
        FilmFilterSpec(
            id = "fujicolor_200",
            name = "Fujicolor 200",
            category = FilterCategory.FILM,
            stockLabel = "FUJICOLOR 200",
            colorMatrix = buildMatrix(contrast = 1.08f, brightness = 4f, saturation = 1.12f, rScale = 0.96f, gScale = 1.07f, bScale = 1.03f, rOffset = -3f, gOffset = 7f, bOffset = 4f),
            grain = 0.14f, vignette = 0.12f, vibranceBoost = 0.22f, splitCoolBoost = 0.16f, highlightRolloff = 0.22f, sharpnessBoost = 0.12f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.FUJI_Y2K),
            previewColor = Color(0xFF285940)
        ),
        FilmFilterSpec(
            id = "fujicolor_400",
            name = "Fujicolor 400",
            category = FilterCategory.FILM,
            stockLabel = "SUPERIA 400",
            colorMatrix = buildMatrix(contrast = 1.12f, brightness = 3f, saturation = 1.16f, rScale = 1.01f, gScale = 1.07f, bScale = 1.05f, rOffset = 2f, gOffset = 6f, bOffset = 5f),
            grain = 0.20f, vignette = 0.14f, clarityBoost = 0.14f, vibranceBoost = 0.24f, splitCoolBoost = 0.14f, highlightRolloff = 0.18f, skinSafe = true,
            secondaryCategories = setOf(FilterCategory.FUJI_Y2K),
            previewColor = Color(0xFFE7DFD0)
        ),
        FilmFilterSpec(
            id = "ilford_hp5",
            name = "Ilford HP5",
            category = FilterCategory.BW,
            stockLabel = "HP5",
            colorMatrix = buildMatrix(contrast = 1.24f, brightness = 2f, saturation = 0f),
            grain = 0.26f, vignette = 0.20f, clarityBoost = 0.28f, crushedBlacks = 0.18f, highlightRolloff = 0.24f, sharpnessBoost = 0.20f,
            secondaryCategories = setOf(FilterCategory.FILM),
            previewColor = Color(0xFFDDDDD8)
        )
    ) + UltraEliteFilters77.all

    fun makeMixId(filterAId: String, filterBId: String, mixRatio: Float): String {
        val pct = (mixRatio.coerceIn(0f, 1f) * 100).toInt()
        return "mix:$filterAId:$filterBId:$pct"
    }

    fun parseMixId(id: String): Triple<String, String, Float>? {
        if (!id.startsWith("mix:")) return null
        val parts = id.split(":")
        if (parts.size != 4) return null
        val pct = parts[3].toIntOrNull()?.coerceIn(0, 100) ?: 50
        return Triple(parts[1], parts[2], pct / 100f)
    }

    fun byId(id: String): FilmFilterSpec {
        all.find { it.id == id }?.let { return it }
        parseMixId(id)?.let { (aId, bId, t) ->
            val a = all.find { it.id == aId } ?: all.first()
            val b = all.find { it.id == bId } ?: all.first()
            return FilmFilterSpec(
                id = id,
                name = "${a.name} × ${b.name}",
                category = a.category,
                stockLabel = "MIX ${(t * 100).toInt()}%",
                colorMatrix = mixMatrices(aId, bId, t),
                warmth = a.warmth + (b.warmth - a.warmth) * t,
                tint = a.tint + (b.tint - a.tint) * t,
                fade = a.fade + (b.fade - a.fade) * t,
                vignette = a.vignette + (b.vignette - a.vignette) * t,
                grain = a.grain + (b.grain - a.grain) * t,
                softGlow = a.softGlow + (b.softGlow - a.softGlow) * t,
                lightLeak = a.lightLeak + (b.lightLeak - a.lightLeak) * t,
                clarityBoost = a.clarityBoost + (b.clarityBoost - a.clarityBoost) * t,
                vibranceBoost = a.vibranceBoost + (b.vibranceBoost - a.vibranceBoost) * t,
                splitWarmthBoost = a.splitWarmthBoost + (b.splitWarmthBoost - a.splitWarmthBoost) * t,
                splitCoolBoost = a.splitCoolBoost + (b.splitCoolBoost - a.splitCoolBoost) * t,
                crushedBlacks = a.crushedBlacks + (b.crushedBlacks - a.crushedBlacks) * t,
                highlightRolloff = a.highlightRolloff + (b.highlightRolloff - a.highlightRolloff) * t,
                shadowToneLift = a.shadowToneLift + (b.shadowToneLift - a.shadowToneLift) * t,
                halation = a.halation + (b.halation - a.halation) * t,
                sharpnessBoost = a.sharpnessBoost + (b.sharpnessBoost - a.sharpnessBoost) * t,
                skinSafe = a.skinSafe || b.skinSafe,
                previewColor = Color(
                    red = a.previewColor.red + (b.previewColor.red - a.previewColor.red) * t,
                    green = a.previewColor.green + (b.previewColor.green - a.previewColor.green) * t,
                    blue = a.previewColor.blue + (b.previewColor.blue - a.previewColor.blue) * t,
                    alpha = 1f
                )
            )
        }
        return all.first()
    }

    fun byCategory(category: FilterCategory): List<FilmFilterSpec> =
        if (category == FilterCategory.ALL) all else all.filter { it.category == category || category in it.secondaryCategories }

    fun blendedColorMatrix(filterId: String, intensity: Float): FloatArray {
        val spec = byId(filterId)
        val t = intensity.coerceIn(0f, 1f)
        val id = identity()
        return FloatArray(20) { i -> id[i] + (spec.colorMatrix[i] - id[i]) * t }
    }

    fun mixMatrices(filterAId: String, filterBId: String, mixRatio: Float): FloatArray {
        val a = byId(filterAId).colorMatrix
        val b = byId(filterBId).colorMatrix
        val t = mixRatio.coerceIn(0f, 1f)
        return FloatArray(20) { i -> a[i] + (b[i] - a[i]) * t }
    }
}
