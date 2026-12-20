package com.example

import com.example.data.media.CameraSoundStyle
import com.example.data.media.PrintSoundStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraCaptureMode
import com.example.data.model.CameraMegapixelOption
import com.example.data.model.CaptionFontOption
import com.example.data.model.DustStyle
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.model.ExportResolutionPreset
import com.example.data.model.FilterCategory
import com.example.data.model.FrameStyle
import com.example.data.model.GrainTextureStyle
import com.example.data.model.OverlaySticker
import com.example.data.model.PhotoAdjustments
import com.example.data.model.PrinterEffectStyle
import com.example.data.model.SavedSettingsProfile
import com.example.data.model.TextOverlayItem
import com.example.data.model.VignetteStyle
import com.example.data.model.aspectRatioDisplayLabel
import com.example.data.model.resolveAspectRatio
import com.example.data.prefs.UserPreferences
import com.example.processing.FilmFilters
import com.example.ui.theme.MemoriesssThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExampleUnitTest {
    @Test
    fun aspectRatio_resolution_and_labels_work_correctly() {
        assertEquals(0.8f, resolveAspectRatio(AspectRatioOption.RATIO_4_5), 0.001f)
        assertEquals(2f / 3f, resolveAspectRatio(AspectRatioOption.RATIO_2_3), 0.001f)
        assertEquals(21f / 9f, resolveAspectRatio(AspectRatioOption.RATIO_21_9), 0.01f)
        assertEquals(1.6f, resolveAspectRatio(AspectRatioOption.CUSTOM, customW = 8, customH = 5), 0.001f)
        assertEquals("8:5", aspectRatioDisplayLabel(AspectRatioOption.CUSTOM, customW = 8, customH = 5))
        assertEquals("4:5", aspectRatioDisplayLabel(AspectRatioOption.RATIO_4_5, customW = 8, customH = 5))
    }

    @Test
    fun savedSettingsProfiles_jsonRoundTrip_preservesAllFields() {
        val sample = SavedSettingsProfile(
            id = "p_custom_1",
            name = "Skylight Pro 50MP",
            aspectRatioLabel = AspectRatioOption.CUSTOM.label,
            customAspectW = 7,
            customAspectH = 5,
            megapixelName = CameraMegapixelOption.MP_50.name,
            customCameraMp = 50f,
            exportFormatName = ExportFormat.WEBP_LOSSLESS.name,
            exportQualityName = ExportQuality.LOSSLESS.name,
            exportResolutionName = ExportResolutionPreset.UHD_5K.name,
            customExportMaxDim = 5120,
            filterId = "kodak_gold",
            filterIntensity = 0.92f,
            sharpness = 0.45f,
            grain = 0.28f,
            grainStyleId = GrainTextureStyle.COARSE_3200.id,
            grainSize = 1.6f
        )
        val json = SavedSettingsProfile.listToJson(listOf(sample))
        val parsed = SavedSettingsProfile.listFromJson(json)
        assertEquals(1, parsed.size)
        val restored = parsed.first()
        assertEquals(sample.id, restored.id)
        assertEquals(sample.name, restored.name)
        assertEquals(7, restored.customAspectW)
        assertEquals(5, restored.customAspectH)
        assertEquals(CameraMegapixelOption.MP_50.name, restored.megapixelName)
        assertEquals(ExportFormat.WEBP_LOSSLESS.name, restored.exportFormatName)
        assertEquals(0.45f, restored.sharpness, 0.001f)
        assertEquals(0.28f, restored.grain, 0.001f)
        assertEquals(GrainTextureStyle.COARSE_3200.id, restored.grainStyleId)
        assertEquals(1.6f, restored.grainSize, 0.001f)
    }

    @Test
    fun photoAdjustments_jsonRoundTrip_preservesSharpenGrainCropVignetteDustAndMotionFrames() {
        val original = PhotoAdjustments(
            sharpness = 0.62f,
            grain = 0.34f,
            grainSize = 1.8f,
            grainStyleId = GrainTextureStyle.CHROMA_FILM.id,
            cropAspectRatio = 0.8f,
            cropLeft = 0.12f,
            cropTop = 0.08f,
            cropRight = 0.88f,
            cropBottom = 0.92f,
            vignette = 0.45f,
            vignetteStyleId = VignetteStyle.OVAL_CINEMA.id,
            dustStyleId = DustStyle.HEAVY_ARCHIVE.id,
            showDustOverlay = true,
            motionFramePaths = listOf("/tmp/m1.jpg", "/tmp/m2.jpg", "/tmp/m3.jpg")
        )
        val decoded = PhotoAdjustments.fromJson(original.toJson())
        assertEquals(0.62f, decoded.sharpness, 0.001f)
        assertEquals(0.34f, decoded.grain, 0.001f)
        assertEquals(1.8f, decoded.grainSize, 0.001f)
        assertEquals(GrainTextureStyle.CHROMA_FILM.id, decoded.grainStyleId)
        assertEquals(0.8f, decoded.cropAspectRatio, 0.001f)
        assertEquals(0.12f, decoded.cropLeft, 0.001f)
        assertEquals(0.08f, decoded.cropTop, 0.001f)
        assertEquals(0.88f, decoded.cropRight, 0.001f)
        assertEquals(0.92f, decoded.cropBottom, 0.001f)
        assertTrue(decoded.hasManualCrop)
        assertEquals(VignetteStyle.OVAL_CINEMA.id, decoded.vignetteStyleId)
        assertEquals(DustStyle.HEAVY_ARCHIVE.id, decoded.dustStyleId)
        assertEquals(3, decoded.motionFramePaths.size)
    }

    @Test
    fun exportFormats_and_megapixel_estimation_produceExpectedDimensions() {
        val prefs = UserPreferences(
            defaultAspectRatio = AspectRatioOption.RATIO_4_3,
            cameraMegapixel = CameraMegapixelOption.MP_12,
            exportResolution = ExportResolutionPreset.UHD_5K,
            exportFormat = ExportFormat.PNG
        )
        assertEquals(100, prefs.exportFormat.forcedQuality)
        val (camW, camH) = prefs.estimateCameraMpSize()
        assertTrue(camW in 3800..4200 && camH in 2850..3150)
        val (expW, expH) = prefs.estimateExportPixelSize()
        assertEquals(5120, expW)
        assertEquals(3840, expH)
    }

    @Test
    fun eliteliscsFilters_proCameraFilters_styles_and_modes_areCompleteAndUnique() {
        val allIds = FilmFilters.all.map { it.id }
        assertEquals(allIds.size, allIds.toSet().size)

        val classicNames = FilmFilters.byCategory(FilterCategory.ELITELISCS_CLASSIC).map { it.name }.toSet()
        assertEquals(
            setOf("Vivid", "Vivid Warm", "Vivid Cool", "Dramatic", "Dramatic Warm", "Dramatic Cool", "Mono", "Silvertone", "Noir"),
            classicNames
        )

        val styleNames = FilmFilters.byCategory(FilterCategory.ELITELISCS_STYLES).map { it.name }.toSet()
        assertEquals(
            setOf("Rich Contrast", "Vibrant", "Warm", "Cool", "Stark B&W", "Amber", "Gold", "Rose Gold"),
            styleNames
        )

        val proFilters = FilmFilters.byCategory(FilterCategory.PRO_CAMERA)
        assertEquals(14, proFilters.size)
        assertEquals(100, FilmFilters.all.size)
        assertTrue(UserPreferences().showZoomOverlay)

        assertTrue(FilmFilters.byCategory(FilterCategory.BW).any { it.id == "noir" })
        assertTrue(FilmFilters.byCategory(FilterCategory.BW).any { it.id == "ios_mono" })
        assertTrue(FilmFilters.byCategory(FilterCategory.BW).any { it.id == "style_stark_bw" })

        assertEquals(17, FrameStyle.entries.size)
        assertEquals(6, VignetteStyle.entries.size)
        assertEquals(6, DustStyle.entries.size)
        assertEquals(8, PrinterEffectStyle.entries.size)
        assertEquals(7, CameraCaptureMode.entries.size)
        assertTrue(CameraSoundStyle.entries.size >= 18)
        assertTrue(PrintSoundStyle.entries.size >= 14)
        assertEquals(17, MemoriesssThemeId.entries.size)
        assertTrue(MemoriesssThemeId.NEON_NOIR.isDarkSwatch)
        assertFalse(MemoriesssThemeId.OCEAN_GLOW.isDarkSwatch)
        assertEquals(12, CaptionFontOption.entries.size)
    }

    @Test
    fun lutEngine_exportsAndImportsAllFormats_andBuildsFilterCode() {
        val spec = FilmFilters.byId("kodak_gold")
        val code = com.example.processing.LutAndBreakdownEngine.buildCopyableFilterCode(spec)
        assertTrue(code.contains("colorMatrix4x5"))
        assertTrue(code.contains("GOLD 200"))

        val cubeBytes = com.example.processing.LutAndBreakdownEngine.exportLutBytes(
            com.example.processing.LutExportFormat.CUBE, spec.name, spec
        )
        val parsedCube = com.example.processing.LutAndBreakdownEngine.parseTextLut(
            "kodak_gold.cube", cubeBytes.toString(Charsets.UTF_8)
        )
        assertTrue(parsedCube != null && parsedCube.formatLabel.startsWith("CUBE"))

        val dlBytes = com.example.processing.LutAndBreakdownEngine.exportLutBytes(
            com.example.processing.LutExportFormat.THREEDL, spec.name, spec
        )
        val parsed3dl = com.example.processing.LutAndBreakdownEngine.parseTextLut(
            "kodak_gold.3dl", dlBytes.toString(Charsets.UTF_8)
        )
        assertTrue(parsed3dl != null && parsed3dl.formatLabel.startsWith("3DL"))

        val jsonBytes = com.example.processing.LutAndBreakdownEngine.exportLutBytes(
            com.example.processing.LutExportFormat.JSON, spec.name, spec
        )
        val parsedJson = com.example.processing.LutAndBreakdownEngine.parseTextLut(
            "kodak_gold.json", jsonBytes.toString(Charsets.UTF_8)
        )
        assertTrue(parsedJson != null && parsedJson.formatLabel == "JSON LUT")

        val haldBytes = com.example.processing.LutAndBreakdownEngine.exportLutBytes(
            com.example.processing.LutExportFormat.HALD_PNG, spec.name, spec
        )
        val haldBmp = android.graphics.BitmapFactory.decodeByteArray(haldBytes, 0, haldBytes.size)
        val parsedHald = haldBmp?.let {
            com.example.processing.LutAndBreakdownEngine.parseHaldClutBitmap("gold_hald.png", it)
        }
        assertTrue(parsedHald != null && parsedHald.formatLabel.startsWith("HALD"))
        haldBmp?.recycle()
    }

    @Test
    fun nightModeStack_brightensDarkFramesWithoutCrashing() {
        val dark1 = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(20, 22, 26))
        }
        val dark2 = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(24, 24, 28))
        }
        val out = com.example.processing.ImageProcessor.mergeNightModeStack(listOf(dark1, dark2))
        val center = out.getPixel(8, 8)
        val avgOut = (((center ushr 16) and 0xFF) + ((center ushr 8) and 0xFF) + (center and 0xFF)) / 3
        assertTrue("Expected Night Mode output ($avgOut) brighter than dark input (24)", avgOut > 35)
        dark1.recycle(); dark2.recycle(); out.recycle()
    }

    @Test
    fun customStickers_and_textLayers_jsonRoundTrip_and_legacyMigration_work() {
        val customSticker = OverlaySticker(
            id = "stk_custom_1",
            content = "🖼️",
            xFraction = 0.25f,
            yFraction = 0.72f,
            scale = 1.45f,
            rotationDeg = -14f,
            imagePath = "/data/user/0/com.example/files/stickers/sticker_1.png"
        )
        val textLayer1 = TextOverlayItem(
            id = "txt_1",
            text = "Golden Hour",
            xFraction = 0.42f,
            yFraction = 0.22f,
            scale = 1.35f,
            rotationDeg = 8f,
            colorHex = 0xFFFFB74D,
            bgColorHex = 0x73000000L,
            fontId = CaptionFontOption.FRAUNCES.id,
            isBold = true
        )
        val textLayer2 = TextOverlayItem(
            id = "txt_2",
            text = "Memoriesss 2.0",
            xFraction = 0.6f,
            yFraction = 0.8f,
            scale = 0.9f,
            rotationDeg = -5f,
            colorHex = 0xFF00E5FF,
            bgColorHex = 0L,
            fontId = CaptionFontOption.UNBOUNDED.id,
            isBold = false
        )
        val adj = PhotoAdjustments(
            stickers = listOf(customSticker),
            textLayers = listOf(textLayer1, textLayer2)
        )
        val restored = PhotoAdjustments.fromJson(adj.toJson())
        assertEquals(1, restored.stickers.size)
        assertTrue(restored.stickers.first().isCustomImage)
        assertEquals(customSticker.imagePath, restored.stickers.first().imagePath)
        assertEquals(0.25f, restored.stickers.first().xFraction, 0.001f)
        assertEquals(-14f, restored.stickers.first().rotationDeg, 0.001f)

        assertEquals(2, restored.textLayers.size)
        assertEquals("Golden Hour", restored.textLayers[0].text)
        assertEquals(CaptionFontOption.FRAUNCES.id, restored.textLayers[0].fontId)
        assertEquals(0x73000000L, restored.textLayers[0].bgColorHex)
        assertTrue(restored.textLayers[0].isBold)
        assertEquals(0xFFFFB74D, restored.textLayers[0].colorHex)
        assertEquals(CaptionFontOption.UNBOUNDED.id, restored.textLayers[1].fontId)
        assertEquals(2, restored.effectiveTextLayers().size)

        val legacyAdj = PhotoAdjustments(
            overlayText = "Legacy Caption",
            overlayTextColorHex = 0xFF112233,
            captionFontId = CaptionFontOption.PLAYFAIR.id
        )
        val effectiveLegacy = legacyAdj.effectiveTextLayers()
        assertEquals(1, effectiveLegacy.size)
        assertEquals("Legacy Caption", effectiveLegacy.first().text)
        assertEquals(CaptionFontOption.PLAYFAIR.id, effectiveLegacy.first().fontId)
        assertEquals(0xFF112233, effectiveLegacy.first().colorHex)
    }

    @Test
    fun effectsEngine_hasAll74UniqueEffects_across7Categories() {
        val all = com.example.data.model.EffectType.entries
        assertEquals(74, all.size)
        assertEquals(74, all.map { it.id }.toSet().size)
        assertEquals(7, com.example.data.model.EffectCategory.entries.size)
        assertEquals(9, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.DREAMY).size)
        assertEquals(9, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.OPTICAL).size)
        assertEquals(9, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.MOTION_BLUR).size)
        assertEquals(10, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.LIGHT).size)
        assertEquals(12, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.FILM_VINTAGE).size)
        assertEquals(13, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.CREATIVE_GLITCH).size)
        assertEquals(12, com.example.data.model.EffectType.byCategory(com.example.data.model.EffectCategory.COLOR_MOOD).size)
    }

    @Test
    fun effectStack_jsonRoundTrip_preservesOrderParamsBlendAndMasks() {
        val fx1 = com.example.data.model.EffectStackItem.fromType(com.example.data.model.EffectType.SOFT_GLOW)
            .copy(
                intensity = 0.84f,
                blendMode = com.example.data.model.EffectBlendMode.SCREEN,
                enabled = true
            )
            .withParam("radius", 0.72f)
        val fx2 = com.example.data.model.EffectStackItem.fromType(com.example.data.model.EffectType.BACKGROUND_BLUR)
            .copy(
                enabled = false,
                intensity = 0.61f,
                colorHex = 0xFFFFB74DL,
                secondaryImagePath = "/tmp/second.jpg",
                maskStrokes = listOf(
                    com.example.data.model.MaskStroke(
                        points = listOf(0.2f to 0.3f, 0.5f to 0.5f),
                        radius = 0.11f,
                        isErase = false
                    )
                )
            )
        val adj = PhotoAdjustments(effectStack = listOf(fx1, fx2))
        val restored = PhotoAdjustments.fromJson(adj.toJson())
        assertEquals(2, restored.effectStack.size)
        assertEquals(fx1.typeId, restored.effectStack[0].typeId)
        assertEquals(0.84f, restored.effectStack[0].intensity, 0.001f)
        assertEquals(com.example.data.model.EffectBlendMode.SCREEN, restored.effectStack[0].blendMode)
        assertEquals(0.72f, restored.effectStack[0].param("radius"), 0.001f)
        assertFalse(restored.effectStack[1].enabled)
        assertEquals("/tmp/second.jpg", restored.effectStack[1].secondaryImagePath)
        assertEquals(1, restored.effectStack[1].maskStrokes.size)
        assertEquals(2, restored.effectStack[1].maskStrokes.first().points.size)
    }

    @Test
    fun effectsEngine_modifiesPixelsAcrossEveryCategory_andSkipsDisabled() {
        val w = 48
        val h = 48
        val src = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val initPx = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val dx = x - w * 0.5f
                val dy = y - h * 0.4f
                initPx[y * w + x] = if (dx * dx + dy * dy <= 64f) {
                    android.graphics.Color.WHITE
                } else {
                    android.graphics.Color.rgb(
                        (x * 255 / w),
                        (y * 255 / h),
                        (((x + y) * 127) / w).coerceIn(0, 255)
                    )
                }
            }
        }
        src.setPixels(initPx, 0, w, 0, 0, w, h)

        val basePixels = IntArray(w * h)
        src.getPixels(basePixels, 0, w, 0, 0, w, h)

        val sampleEffects = listOf(
            com.example.data.model.EffectType.SOFT_GLOW,
            com.example.data.model.EffectType.FISHEYE,
            com.example.data.model.EffectType.MOTION_BLUR,
            com.example.data.model.EffectType.LENS_FLARE,
            com.example.data.model.EffectType.FILM_GRAIN_35MM,
            com.example.data.model.EffectType.DIGITAL_GLITCH,
            com.example.data.model.EffectType.CINEMATIC_TEAL_ORANGE
        )
        sampleEffects.forEach { effectType ->
            val item = com.example.data.model.EffectStackItem.fromType(effectType)
            val out = com.example.processing.effects.EffectsEngine.applyStack(src, listOf(item))
            val outPixels = IntArray(w * h)
            out.getPixels(outPixels, 0, w, 0, 0, w, h)
            val changed = basePixels.indices.count { basePixels[it] != outPixels[it] }
            assertTrue("Effect ${effectType.id} must modify pixels (changed=$changed)", changed > 20)
            if (out !== src && !out.isRecycled) out.recycle()
        }

        // Disabled item returns original untouched
        val disabled = com.example.data.model.EffectStackItem.fromType(com.example.data.model.EffectType.NEGATIVE_INVERSION)
            .copy(enabled = false)
        val same = com.example.processing.effects.EffectsEngine.applyStack(src, listOf(disabled))
        assertTrue(same === src)

        // Stacked multi-effect pipeline executes cleanly
        val stacked = com.example.processing.effects.EffectsEngine.applyStack(
            src,
            listOf(
                com.example.data.model.EffectStackItem.fromType(com.example.data.model.EffectType.FILM_HALATION),
                com.example.data.model.EffectStackItem.fromType(com.example.data.model.EffectType.LIGHT_LEAKS),
                com.example.data.model.EffectStackItem.fromType(com.example.data.model.EffectType.GOLDEN_FILM)
            )
        )
        val stackedPx = IntArray(w * h)
        stacked.getPixels(stackedPx, 0, w, 0, 0, w, h)
        assertTrue(basePixels.indices.count { basePixels[it] != stackedPx[it] } > 100)
        stacked.recycle()
        src.recycle()
    }
}

