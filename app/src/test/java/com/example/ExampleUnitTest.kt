package com.example

import com.example.data.media.CameraSoundStyle
import com.example.data.media.PrintSoundStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.CameraBodyStyle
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
        assertEquals(19, proFilters.size)
        assertEquals(16, FilmFilters.byCategory(FilterCategory.FUJI_Y2K).size)
        assertEquals(200, FilmFilters.all.size)
        assertTrue(UserPreferences().showZoomOverlay)

        assertTrue(FilmFilters.byCategory(FilterCategory.BW).any { it.id == "noir" })
        assertTrue(FilmFilters.byCategory(FilterCategory.BW).any { it.id == "ios_mono" })
        assertTrue(FilmFilters.byCategory(FilterCategory.BW).any { it.id == "style_stark_bw" })

        assertEquals(17, FrameStyle.entries.size)
        assertEquals(6, VignetteStyle.entries.size)
        assertEquals(6, DustStyle.entries.size)
        assertEquals(8, PrinterEffectStyle.entries.size)
        assertEquals(36, CameraCaptureMode.entries.size)
        assertEquals(4, CameraBodyStyle.entries.size)
        assertEquals(CameraBodyStyle.DEFAULT_CAMERA, CameraBodyStyle.entries.last())
        assertTrue(CameraSoundStyle.entries.size >= 23)
        assertTrue(PrintSoundStyle.entries.size >= 14)
        assertEquals(26, MemoriesssThemeId.entries.size)
        assertTrue(MemoriesssThemeId.NEON_NOIR.isDarkSwatch)
        assertTrue(MemoriesssThemeId.PRO_MASTER.isDarkSwatch)
        assertFalse(MemoriesssThemeId.OCEAN_GLOW.isDarkSwatch)
        assertEquals(20, CaptionFontOption.entries.size)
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

    @Test
    fun realTimeLut3D_parseCube_preservesNonLinearTransformsAndMidpointTrilinear() {
        // Non-linear 2x2x2 cube that swaps G/B and inverts R at highlights (impossible for any 4x5 matrix)
        val cubeText = """
            TITLE "NonLinear Twist"
            LUT_3D_SIZE 2
            DOMAIN_MIN 0.0 0.0 0.0
            DOMAIN_MAX 1.0 1.0 1.0
            0.0 0.0 0.0
            1.0 0.0 0.0
            0.0 0.0 1.0
            0.8 0.2 1.0
            0.0 1.0 0.0
            0.2 1.0 0.0
            0.0 1.0 1.0
            0.5 0.9 0.7
        """.trimIndent()
        val lut = com.example.processing.RealTimeLut3D.parseText("twist.cube", cubeText)
        assertTrue(lut != null)
        lut!!
        assertEquals("NonLinear Twist", lut.name)
        assertEquals("CUBE 2³", lut.formatLabel)
        assertEquals(2, lut.size)

        val out = FloatArray(3)
        // Corner (0, 1, 0) -> (0.0, 0.0, 1.0)
        lut.sampleTrilinear(0f, 1f, 0f, out)
        assertEquals(0.0f, out[0], 0.001f)
        assertEquals(0.0f, out[1], 0.001f)
        assertEquals(1.0f, out[2], 0.001f)

        // Corner (1, 1, 1) -> (0.5, 0.9, 0.7)
        lut.sampleTrilinear(1f, 1f, 1f, out)
        assertEquals(0.5f, out[0], 0.001f)
        assertEquals(0.9f, out[1], 0.001f)
        assertEquals(0.7f, out[2], 0.001f)

        // Midpoint along R at (0.5, 1, 0) between (0,0,1) and (0.8,0.2,1) -> (0.4, 0.1, 1.0)
        lut.sampleTrilinear(0.5f, 1f, 0f, out)
        assertEquals(0.4f, out[0], 0.001f)
        assertEquals(0.1f, out[1], 0.001f)
        assertEquals(1.0f, out[2], 0.001f)
    }

    @Test
    fun realTimeLut3D_parse3dl_reordersBFastestAndNormalizes12Bit() {
        // 2x2x2 .3dl in B-fastest order (r,g,b): 000, 001, 010, 011, 100, 101, 110, 111
        val dlText = """
            0 0 0
            0 0 4095
            0 4095 0
            0 4095 4095
            4095 0 0
            4095 0 2048
            2048 4095 0
            4095 4095 4095
        """.trimIndent()
        val lut = com.example.processing.RealTimeLut3D.parseText("twelve_bit.3dl", dlText)
        assertTrue(lut != null)
        lut!!
        assertEquals("3DL 2³", lut.formatLabel)
        val out = FloatArray(3)
        // (1, 0, 1) -> (1.0, 0.0, ~0.5)
        lut.sampleTrilinear(1f, 0f, 1f, out)
        assertEquals(1.0f, out[0], 0.002f)
        assertEquals(0.0f, out[1], 0.002f)
        assertEquals(2048f / 4095f, out[2], 0.002f)
        // (1, 1, 0) -> (~0.5, 1.0, 0.0)
        lut.sampleTrilinear(1f, 1f, 0f, out)
        assertEquals(2048f / 4095f, out[0], 0.002f)
        assertEquals(1.0f, out[1], 0.002f)
        assertEquals(0.0f, out[2], 0.002f)
    }

    @Test
    fun realTimeLut3D_binaryRoundTrip_and_bitmapApply_matchExactly() {
        val cube = com.example.processing.RealTimeLut3D.fromFilmFilter(
            FilmFilters.byId("kodak_gold"),
            PhotoAdjustments(filterId = "kodak_gold", filterIntensity = 0.9f),
            size = 9
        )
        val tmpFile = java.io.File.createTempFile("test_lut_", ".mlut3d")
        try {
            cube.saveToFile(tmpFile)
            val loaded = com.example.processing.RealTimeLut3D.loadFromFile(tmpFile.absolutePath)
            assertTrue(loaded != null)
            loaded!!
            assertEquals(cube.size, loaded.size)
            assertEquals(cube.name, loaded.name)
            for (i in cube.data.indices step 17) {
                assertEquals(cube.data[i], loaded.data[i], 0.0001f)
            }

            // Apply to bitmap and verify pixel modification matches sampleTrilinear
            val bmp = android.graphics.Bitmap.createBitmap(4, 4, android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.rgb(120, 140, 160))
            val outBmp = loaded.applyToBitmap(bmp, 1f)
            val px = outBmp.getPixel(1, 1)
            val expected = FloatArray(3)
            loaded.sampleTrilinear(120f / 255f, 140f / 255f, 160f / 255f, expected)
            assertEquals((expected[0] * 255f + 0.5f).toInt(), (px ushr 16) and 0xFF)
            assertEquals((expected[1] * 255f + 0.5f).toInt(), (px ushr 8) and 0xFF)
            assertEquals((expected[2] * 255f + 0.5f).toInt(), px and 0xFF)
            bmp.recycle()
            outBmp.recycle()
        } finally {
            tmpFile.delete()
        }
    }

    @Test
    fun photoAdjustments_jsonRoundTrip_preservesLutFilePathAndIntensity() {
        val adj = PhotoAdjustments(
            filterId = "original",
            lutFilePath = "/data/user/0/com.memoriesss.camera/files/luts/lut_abc123.mlut3d",
            lutIntensity = 0.72f
        )
        val restored = PhotoAdjustments.fromJson(adj.toJson())
        assertEquals(adj.lutFilePath, restored.lutFilePath)
        assertEquals(0.72f, restored.lutIntensity, 0.001f)
    }

    @Test
    fun v41OpenEyes_fujiY2kFilters_cinemaAspectRatios_and_themes_areConfigured() {
        val fujiChrome = FilmFilters.byId("fuji_classic_chrome")
        assertEquals("X-CHROME", fujiChrome.stockLabel)
        assertEquals(FilterCategory.FUJI_Y2K, fujiChrome.category)

        val y2kFlash = FilmFilters.byId("y2k_ccd_flash")
        assertEquals("CCD 2003", y2kFlash.stockLabel)
        assertEquals(FilterCategory.FUJI_Y2K, y2kFlash.category)

        val openEyes = FilmFilters.byId("openeyes_emerald")
        assertEquals("OpenEyes Emerald", openEyes.name)

        // Cinema video mode & widescreen presets
        assertTrue(CameraCaptureMode.VIDEO in CameraCaptureMode.entries)
        assertEquals("CINEMA", CameraCaptureMode.VIDEO.badge)
        assertEquals(1.85f, resolveAspectRatio(AspectRatioOption.RATIO_1_85_1), 0.001f)
        assertEquals(2.00f, resolveAspectRatio(AspectRatioOption.RATIO_2_00_1), 0.001f)
        assertEquals(2.35f, resolveAspectRatio(AspectRatioOption.RATIO_2_35_1), 0.001f)
        assertEquals(2.39f, resolveAspectRatio(AspectRatioOption.RATIO_2_39_1), 0.001f)
        assertTrue(AspectRatioOption.RATIO_2_39_1 in AspectRatioOption.cinemaPresets)

        // Distinct UI paradigms for the V4.1 themes
        assertEquals("PRO UI", MemoriesssThemeId.PRO_MASTER.paradigmTag)
        assertEquals("CLASSIC UI", MemoriesssThemeId.RANGEFINDER_CLASSIC.paradigmTag)
        assertEquals("NEUMORPHIC", MemoriesssThemeId.NEUMORPHIC_SOFT.paradigmTag)
        assertEquals("RETRO UI", MemoriesssThemeId.RETRO_CAMCORDER.paradigmTag)
    }

    @Test
    fun videoCapabilitiesProber_resolves16AlignedCinemaSizes_and_picksBestFpsRange() {
        val (w239, h239) = com.example.video.VideoCapabilitiesProber.resolveTargetSize(
            preset = com.example.video.VideoResolutionPreset.FHD_1080P,
            aspectRatio = 2.39f,
            maxEncWidth = 1920,
            maxEncHeight = 1080
        )
        assertEquals(0, w239 % 16)
        assertEquals(0, h239 % 16)
        assertEquals(1920, w239)
        assertTrue(h239 in 784..816)

        val (w4kClamped, h4kClamped) = com.example.video.VideoCapabilitiesProber.resolveTargetSize(
            preset = com.example.video.VideoResolutionPreset.UHD_4K,
            aspectRatio = 16f / 9f,
            maxEncWidth = 1920,
            maxEncHeight = 1080
        )
        assertTrue(w4kClamped <= 1920)
        assertTrue(h4kClamped <= 1080)

        val ranges = listOf(
            android.util.Range(15, 30),
            android.util.Range(30, 30),
            android.util.Range(24, 60),
            android.util.Range(60, 60)
        )
        assertEquals(android.util.Range(30, 30), com.example.video.VideoCapabilitiesProber.pickBestFpsRange(ranges, 30))
        assertEquals(android.util.Range(60, 60), com.example.video.VideoCapabilitiesProber.pickBestFpsRange(ranges, 60))

        // Must never pick [10, 60] (causes ~11fps AE drops indoors) when tighter 60fps range exists
        val wideVsTight = listOf(
            android.util.Range(10, 60),
            android.util.Range(30, 60),
            android.util.Range(15, 30)
        )
        assertEquals(
            android.util.Range(30, 60),
            com.example.video.VideoCapabilitiesProber.pickBestFpsRange(wideVsTight, 60)
        )
    }

    @Test
    fun expressiveV45Bewell_zoomSliderPref_11FilmStocks_and_portraitBlur_processDistinctImages() {
        assertTrue(UserPreferences().showZoomOverlay)
        assertEquals(CameraBodyStyle.POLAROID_INSTANT, CameraBodyStyle.fromId("polaroid_instant"))
        assertEquals(CameraBodyStyle.FUJIFILM_CLASSIC, CameraBodyStyle.fromId("fujifilm_classic"))
        assertEquals(CameraBodyStyle.DEFAULT_CAMERA, CameraBodyStyle.fromId("default_camera"))

        val requiredStocks = listOf(
            "kodak_colorplus_200", "kodak_ultramax_400", "kodak_ektar_100",
            "polaroid_classic", "polaroid_bw", "polaroid_retro", "polaroid_faded", "polaroid_dreamy",
            "fujicolor_200", "fujicolor_400", "ilford_hp5"
        )
        val specs = requiredStocks.map { FilmFilters.byId(it) }
        assertTrue(specs.all { it.id in requiredStocks })

        val polaroidRetro = FilmFilters.byId("polaroid_retro")
        val fujicolor200 = FilmFilters.byId("fujicolor_200")
        assertTrue(polaroidRetro.lightLeak > 0f && polaroidRetro.splitWarmthBoost > 0f)
        assertTrue(fujicolor200.vibranceBoost > 0f && fujicolor200.splitCoolBoost > 0f)

        val adj = PhotoAdjustments(filterId = "polaroid_retro", portraitBlur = 0.65f)
        val decoded = PhotoAdjustments.fromJson(adj.toJson())
        assertEquals(0.65f, decoded.portraitBlur, 0.001f)

        val src = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) {
            for (x in 0 until 64) {
                val edgeChecker = if ((x + y) % 4 < 2) 220 else 60
                src.setPixel(x, y, android.graphics.Color.rgb(edgeChecker, 120, 140))
            }
        }
        val processed = kotlinx.coroutines.runBlocking {
            com.example.processing.ImageProcessor.processPhoto(src, decoded, maxDimension = 128)
        }
        assertEquals(64, processed.width)
        val origCorner = src.getPixel(4, 4)
        val outCorner = processed.getPixel(4, 4)
        assertTrue(origCorner != outCorner)
        src.recycle()
        processed.recycle()
    }

    @Test
    fun v56Upgrade_portraitRemoved_previewAspectUnstretched_roundedThemes_and_storageCleanup() {
        // 1. Portrait mode is completely removed
        assertFalse(CameraCaptureMode.entries.any { it.name == "PORTRAIT" })
        assertTrue(CameraCaptureMode.INSTANT in CameraCaptureMode.entries)
        assertTrue(CameraCaptureMode.VIDEO in CameraCaptureMode.entries)

        // 2. Preview aspect math prevents stretching on 1:1 and 9:16 viewports with rotated 16:9 sensor buffers
        val rotated90 = floatArrayOf(
            0f, 1f, 0f, 0f,
            -1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f
        )
        // Buffer is 1920x1080 rotated 90deg -> oriented aspect is 1080/1920 = 0.5625 (9:16)
        val (sxSquare, sySquare) = com.example.ui.camera.CameraPreviewAspectMath.computeClipFillScale(
            viewW = 1000,
            viewH = 1000,
            bufW = 1920,
            bufH = 1080,
            texMatrix = rotated90
        )
        assertEquals(1f, sxSquare, 0.01f)
        assertEquals(16f / 9f, sySquare, 0.01f)

        val (sxTall, syTall) = com.example.ui.camera.CameraPreviewAspectMath.computeClipFillScale(
            viewW = 1080,
            viewH = 1920,
            bufW = 1920,
            bufH = 1080,
            texMatrix = rotated90
        )
        assertEquals(1f, sxTall, 0.01f)
        assertEquals(1f, syTall, 0.01f)

        // 3. All 5 requested themes keep rounded corners (>= 18.dp)
        val requiredThemes = listOf(
            MemoriesssThemeId.CLASSIC_CAMERA,
            MemoriesssThemeId.PRO_MASTER,
            MemoriesssThemeId.RANGEFINDER_CLASSIC,
            MemoriesssThemeId.NEUMORPHIC_SOFT,
            MemoriesssThemeId.RETRO_CAMCORDER
        )
        requiredThemes.forEach { themeId ->
            val lightSpec = com.example.ui.theme.buildStyleSpec(themeId, dark = false)
            assertTrue("Theme ${themeId.name} cardCorner must stay rounded", lightSpec.cardCorner.value >= 18f)
            assertTrue("Theme ${themeId.name} chipCorner must stay rounded", lightSpec.chipCorner.value >= 18f)
        }

        // 4. Local storage formatting & cleanup prefs defaults
        assertEquals("0 B", com.example.data.media.formatStorageSize(0L))
        assertEquals("1.50 GB", com.example.data.media.formatStorageSize((1.5 * 1024 * 1024 * 1024).toLong()))
        val prefs = UserPreferences()
        assertFalse(prefs.navBarHidden)
        assertFalse(prefs.autoCleanupEnabled)
        assertEquals(com.example.data.model.AutoCleanupScope.PHOTOS_AND_VIDEOS, prefs.autoCleanupScope)
        assertEquals(3, com.example.data.model.AutoCleanupScope.entries.size)
    }

    @Test
    fun v69EliteYou_orientation_60fps_stab_codecs_themes_fonts_motionPhotoXmp_and_hardware() {
        assertEquals(26, com.example.ui.theme.AppFontStyle.entries.size)
        assertEquals(26, MemoriesssThemeId.entries.size)
        assertEquals(3, com.example.data.model.ShootOrientation.entries.size)
        assertEquals(6, com.example.data.model.VideoStabilizationMode.entries.size)
        assertEquals(5, com.example.video.VideoCodecOption.entries.size)

        val caps = com.example.video.DeviceVideoCapabilities(
            supportedCodecs = com.example.video.VideoCodecOption.entries,
            supportedResolutions = listOf(com.example.video.VideoResolutionPreset.FHD_1080P),
            fpsByResolution = mapOf("1080p" to listOf(30, 60)),
            maxWidthByCodec = com.example.video.VideoCodecOption.entries.associateWith { 3840 },
            maxHeightByCodec = com.example.video.VideoCodecOption.entries.associateWith { 2160 },
            minBitrateMbps = 4f,
            maxBitrateMbps = 60f,
            supportedAudioPresets = listOf(com.example.video.VideoAudioPreset.HIFI_256),
            resolvedSampleRate = 48_000,
            supportsStereoAudio = true,
            sensorFpsRanges = emptyList(),
            supportsUnlocked60Fps = true
        )

        val vertCfg = com.example.video.VideoRecordingConfig(
            resolution = com.example.video.VideoResolutionPreset.FHD_1080P,
            aspectRatio = AspectRatioOption.RATIO_16_9,
            shootOrientation = com.example.data.model.ShootOrientation.VERTICAL
        )
        val (vw, vh) = vertCfg.resolvedVideoSize(caps, isPortraitOrientation = false)
        assertTrue("Vertical video size should have height > width ($vw x $vh)", vh > vw)

        val horizCfg = vertCfg.copy(shootOrientation = com.example.data.model.ShootOrientation.HORIZONTAL)
        val (hw, hh) = horizCfg.resolvedVideoSize(caps, isPortraitOrientation = true)
        assertTrue("Horizontal video size should have width > height ($hw x $hh)", hw > hh)

        // Verify Android Motion Photo XMP injection + MP4 tail append
        val minimalJpeg = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(),
            0xFF.toByte(), 0xDA.toByte(), 0x00, 0x02,
            0xFF.toByte(), 0xD9.toByte()
        )
        val fakeMp4 = "ftypmp42_motion_payload".toByteArray(Charsets.UTF_8)
        val combined = com.example.data.media.MotionPhotoXmpHelper.injectXmpAndAppendMp4(
            jpegBytes = minimalJpeg,
            mp4Bytes = fakeMp4,
            presentationTimestampUs = 120_000L
        )
        assertEquals(0xFF.toByte(), combined[0])
        assertEquals(0xD8.toByte(), combined[1])
        assertEquals(0xFF.toByte(), combined[2])
        assertEquals(0xE1.toByte(), combined[3])
        val combinedStr = combined.toString(Charsets.ISO_8859_1)
        assertTrue(combinedStr.contains("GCamera:MotionPhoto=\"1\""))
        assertTrue(combined.copyOfRange(combined.size - fakeMp4.size, combined.size).contentEquals(fakeMp4))

        // Verify DeviceHardwareSnapshot RAM math
        val snap = com.example.data.hardware.DeviceHardwareSnapshot(
            totalRamBytes = 8L * 1024 * 1024 * 1024,
            availableRamBytes = 3L * 1024 * 1024 * 1024
        )
        assertEquals(5L * 1024 * 1024 * 1024, snap.usedRamBytes)
        assertEquals(0.625f, snap.ramUsedFraction, 0.001f)
    }

    @Test
    fun v89UltraElite_200Filters_signatureStocks_36Modes_and_modeProcessor() {
        // Exactly 200 unique filters (123 existing + 77 new)
        val all = FilmFilters.all
        assertEquals(200, all.size)
        assertEquals(200, all.map { it.id }.toSet().size)
        assertEquals(77, com.example.processing.UltraEliteFilters77.all.size)

        // Requested signature filters must be present inside the 77
        val required = setOf("golden_roll", "vhs_diary", "ccd_memories", "disposable_99")
        val ultraIds = com.example.processing.UltraEliteFilters77.all.map { it.id }.toSet()
        assertTrue(required.all { it in ultraIds })

        // New subject categories populated
        listOf(
            FilterCategory.PLACES,
            FilterCategory.NATURE,
            FilterCategory.FAMILY,
            FilterCategory.ANIMALS,
            FilterCategory.ARCHITECTURE,
            FilterCategory.SHOPS
        ).forEach { cat ->
            assertTrue("Category ${cat.name} must contain filters", FilmFilters.byCategory(cat).isNotEmpty())
        }

        // Exactly 36 unique modes, zero duplicates of Photo Booth (BOOTH) / Macro World (MICRO)
        val modes = CameraCaptureMode.entries
        assertEquals(36, modes.size)
        assertEquals(36, modes.map { it.label }.toSet().size)
        assertTrue(CameraCaptureMode.BOOTH in modes)
        assertTrue(CameraCaptureMode.MICRO in modes)
        assertTrue(CameraCaptureMode.PANO_360.isPanoramaFamily)
        assertTrue(CameraCaptureMode.PANORAMA.isPanoramaFamily)

        // Test CameraModeProcessor Double Exposure blend + key mode effects
        val a = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(200, 40, 40))
        }
        val b = android.graphics.Bitmap.createBitmap(32, 32, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(30, 80, 210))
        }
        val blended = com.example.processing.CameraModeProcessor.blendDoubleExposure(a, b, mix = 0.5f)
        assertEquals(32, blended.width)
        val bPx = blended.getPixel(16, 16)
        assertTrue(((bPx ushr 16) and 0xFF) > 100 && (bPx and 0xFF) > 100)
        blended.recycle()
        b.recycle()

        // Test gradient image through optical & vision modes
        val grad = android.graphics.Bitmap.createBitmap(40, 40, android.graphics.Bitmap.Config.ARGB_8888)
        for (y in 0 until 40) {
            for (x in 0 until 40) {
                grad.setPixel(x, y, android.graphics.Color.rgb(x * 6, y * 6, ((x + y) * 3).coerceIn(0, 255)))
            }
        }
        listOf(
            CameraCaptureMode.THERMAL_VISION,
            CameraCaptureMode.INFRARED_VISION,
            CameraCaptureMode.NIGHT_VISION,
            CameraCaptureMode.NOIR,
            CameraCaptureMode.MIRROR_WORLD,
            CameraCaptureMode.KALEIDOSCOPE,
            CameraCaptureMode.FISHEYE_STUDIO,
            CameraCaptureMode.XPAN_PANORAMA
        ).forEach { mode ->
            val out = com.example.processing.CameraModeProcessor.applyModeEffect(grad, mode)
            assertTrue("Mode ${mode.name} produced empty bitmap", out.width > 0 && out.height > 0)
            if (mode == CameraCaptureMode.XPAN_PANORAMA) {
                assertTrue("XPan should crop wider than source", out.width.toFloat() / out.height > 1.8f)
            }
            if (out !== grad) out.recycle()
        }
        grad.recycle()
        a.recycle()
    }
}

