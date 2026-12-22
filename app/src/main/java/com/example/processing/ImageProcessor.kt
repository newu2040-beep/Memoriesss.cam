package com.example.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.CaptionFontOption
import com.example.data.model.DustStyle
import com.example.data.model.FrameStyle
import com.example.data.model.GrainTextureStyle
import com.example.data.model.LightLeakStyle
import com.example.data.model.PhotoAdjustments
import com.example.data.model.VignetteStyle
import com.example.processing.effects.EffectsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

object ImageProcessor {

    /**
     * Builds the combined ColorMatrix used both for ultra-fast live preview overlays
     * and for full bitmap rendering.
     */
    fun buildCombinedColorMatrix(adj: PhotoAdjustments): ColorMatrix {
        val filterMat = ColorMatrix(FilmFilters.blendedColorMatrix(adj.filterId, adj.filterIntensity))
        val filterSpec = FilmFilters.byId(adj.filterId)

        // Exposure + Brightness
        val totalBrightness = (adj.brightness * 70f) + (adj.exposure * 85f)
        val expScale = 1f + adj.exposure * 0.35f

        // Contrast + Fade + Dehaze + Clarity
        val totalFade = (adj.fade + filterSpec.fade * adj.filterIntensity).coerceIn(0f, 0.85f)
        val dehazeBoost = adj.dehaze.coerceIn(0f, 1f)
        val filterClarity = filterSpec.clarityBoost * adj.filterIntensity
        val clarityBoost = (adj.clarity + filterClarity * 0.45f).coerceIn(-1f, 1.3f)
        val c = (1f + adj.contrast * 0.65f + clarityBoost * 0.22f) *
            (1f + dehazeBoost * 0.28f) *
            (1f - totalFade * 0.28f) * expScale
        val cTrans = (-0.5f * c + 0.5f) * 255f + totalBrightness + totalFade * 36f - dehazeBoost * 18f

        // Saturation + Vibrance
        val filterVibrance = filterSpec.vibranceBoost * adj.filterIntensity
        val sat = (1f + adj.saturation * 0.95f + (adj.vibrance + filterVibrance * 0.45f) * 0.45f + adj.hslSaturationBoost * 0.7f).coerceAtLeast(0f)
        filterMat.postConcat(ColorMatrix().apply { setSaturation(sat) })

        // Temperature & Tint
        val tempR = adj.temperature * 28f
        val tempB = -adj.temperature * 28f
        val tintG = -adj.tint * 22f
        val tintR = adj.tint * 11f
        val tintB = adj.tint * 11f

        val lumBoost = adj.hslLuminance * 28f

        val tone = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, cTrans + tempR + tintR + lumBoost,
                0f, c, 0f, 0f, cTrans + tintG + lumBoost,
                0f, 0f, c, 0f, cTrans + tempB + tintB + lumBoost,
                0f, 0f, 0f, 1f, 0f
            )
        )
        filterMat.postConcat(tone)

        // Hue shift via rotate matrix
        if (abs(adj.hslHueShift) > 0.01f) {
            val angle = adj.hslHueShift * 60f
            val rad = angle * PI.toFloat() / 180f
            val cosA = cos(rad)
            val sinA = sin(rad)
            val hueMat = ColorMatrix(
                floatArrayOf(
                    0.213f + cosA * 0.787f - sinA * 0.213f, 0.715f - cosA * 0.715f - sinA * 0.715f, 0.072f - cosA * 0.072f + sinA * 0.928f, 0f, 0f,
                    0.213f - cosA * 0.213f + sinA * 0.143f, 0.715f + cosA * 0.285f + sinA * 0.140f, 0.072f - cosA * 0.072f - sinA * 0.283f, 0f, 0f,
                    0.213f - cosA * 0.213f - sinA * 0.787f, 0.715f - cosA * 0.715f + sinA * 0.715f, 0.072f + cosA * 0.928f + sinA * 0.072f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            filterMat.postConcat(hueMat)
        }

        return filterMat
    }

    /**
     * Full bitmap editing pipeline run off the UI thread.
     * Applies transforms, color matrix, curves LUT, highlights/shadows, warm/cool HSL,
     * blur, sharpness convolution, vignette, grain, dust, and light leaks.
     */
    suspend fun processPhoto(
        source: Bitmap,
        adjustments: PhotoAdjustments,
        maxDimension: Int = 1400,
        skipFilterAndColor: Boolean = false
    ): Bitmap = withContext(Dispatchers.Default) {
        val working = scaleDownIfNeeded(applyTransform(source, adjustments), maxDimension)
        if (skipFilterAndColor) return@withContext working

        val w = working.width
        val h = working.height
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(buildCombinedColorMatrix(adjustments))
        canvas.drawBitmap(working, 0f, 0f, paint)
        if (working !== source && working !== output) working.recycle()

        var current = output

        // Lossless 3D LUT pass (matches real-time OpenGL ES 3.0 sampler3D camera viewfinder)
        if (adjustments.lutFilePath.isNotBlank() && adjustments.lutIntensity > 0.001f) {
            val lut = RealTimeLut3D.loadFromFile(adjustments.lutFilePath)
            if (lut != null) {
                val graded = lut.applyToBitmap(current, adjustments.lutIntensity)
                if (graded !== current) {
                    if (current !== source && !current.isRecycled) current.recycle()
                    current = graded
                }
            }
        }

        val filterSpec = FilmFilters.byId(adjustments.filterId)

        // Pixel-level tone curve, highlights/shadows, warm/cool HSL saturation, split-toning, crushed blacks & skin-safe vibrance
        val needsCurve = abs(adjustments.curveBlacks) > 0.01f ||
            abs(adjustments.curveShadows - 0.25f) > 0.01f ||
            abs(adjustments.curveMidtones - 0.5f) > 0.01f ||
            abs(adjustments.curveHighlights - 0.75f) > 0.01f ||
            abs(adjustments.curveWhites - 1f) > 0.01f
        val needsHS = abs(adjustments.highlights) > 0.01f || abs(adjustments.shadows) > 0.01f
        val needsWarmCool = abs(adjustments.hslWarmSat) > 0.01f || abs(adjustments.hslCoolSat) > 0.01f
        val effSplitWarm = (adjustments.splitWarmth + filterSpec.splitWarmthBoost * adjustments.filterIntensity).coerceIn(0f, 1f)
        val effSplitCool = (adjustments.splitCool + filterSpec.splitCoolBoost * adjustments.filterIntensity).coerceIn(0f, 1f)
        val effCrushedBlacks = (filterSpec.crushedBlacks * adjustments.filterIntensity).coerceIn(0f, 1f)
        val effHighlightRolloff = (filterSpec.highlightRolloff * adjustments.filterIntensity).coerceIn(0f, 1f)
        val effShadowLift = (filterSpec.shadowToneLift * adjustments.filterIntensity).coerceIn(0f, 1f)
        val effVibrance = (filterSpec.vibranceBoost * adjustments.filterIntensity).coerceIn(0f, 1f)
        val needsSplitTone = effSplitWarm > 0.02f || effSplitCool > 0.02f
        val needsFilterTone = effCrushedBlacks > 0.02f || effHighlightRolloff > 0.02f ||
            effShadowLift > 0.02f || effVibrance > 0.02f || filterSpec.skinSafe

        if (needsCurve || needsHS || needsWarmCool || needsSplitTone || needsFilterTone) {
            current = applyPixelToneAdjustments(
                src = current,
                adj = adjustments,
                needsCurve = needsCurve,
                needsHS = needsHS,
                needsWarmCool = needsWarmCool,
                needsSplitTone = needsSplitTone,
                effSplitWarm = effSplitWarm,
                effSplitCool = effSplitCool,
                crushedBlacks = effCrushedBlacks,
                highlightRolloff = effHighlightRolloff,
                shadowToneLift = effShadowLift,
                vibranceBoost = effVibrance,
                skinSafe = filterSpec.skinSafe
            )
        }

        // Optical Portrait depth-of-field bokeh (sharp center subject, creamy background blur)
        if (adjustments.portraitBlur > 0.02f) {
            current = applyPortraitDepthBokeh(current, adjustments.portraitBlur)
        }

        // Blur
        if (adjustments.blur > 0.02f) {
            val radius = (adjustments.blur * 14f).roundToInt().coerceIn(1, 14)
            current = applyFastBoxBlur(current, radius)
        }

        // Sharpness & local clarity micro-contrast
        val effSharpness = (adjustments.sharpness +
            filterSpec.clarityBoost * adjustments.filterIntensity * 0.42f +
            filterSpec.sharpnessBoost * adjustments.filterIntensity * 0.55f).coerceIn(0f, 1f)
        if (effSharpness > 0.03f) {
            current = applySharpness(current, effSharpness)
        }

        // Soft glow from filter
        val glowStrength = filterSpec.softGlow * adjustments.filterIntensity
        if (glowStrength > 0.04f) {
            val glowCanvas = Canvas(current)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                alpha = (glowStrength * 70f).roundToInt().coerceIn(0, 90)
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
            }
            val tiny = Bitmap.createScaledBitmap(current, max(12, w / 10), max(12, h / 10), true)
            glowCanvas.drawBitmap(tiny, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), glowPaint)
            tiny.recycle()
        }

        // Warm film halation bloom around bright highlights
        val effHalation = max(adjustments.halation, filterSpec.halation * adjustments.filterIntensity).coerceIn(0f, 1f)
        if (effHalation > 0.03f) {
            val halCanvas = Canvas(current)
            val tiny = Bitmap.createScaledBitmap(current, max(14, w / 12), max(14, h / 12), true)
            val halMatrix = ColorMatrix(
                floatArrayOf(
                    1.35f, 0f, 0f, 0f, -85f,
                    0f, 0.42f, 0f, 0f, -95f,
                    0f, 0f, 0.14f, 0f, -110f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val halPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(halMatrix)
                alpha = (effHalation * 135f).roundToInt().coerceIn(0, 150)
                xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
            }
            halCanvas.drawBitmap(tiny, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), halPaint)
            tiny.recycle()
        }

        val effectCanvas = Canvas(current)

        // Vignette (with 6 customizable VignetteStyle moods)
        val totalVignette = (adjustments.vignette + filterSpec.vignette * adjustments.filterIntensity).coerceIn(0f, 1f)
        if (totalVignette > 0.02f) {
            drawVignette(
                canvas = effectCanvas,
                w = w.toFloat(),
                h = h.toFloat(),
                strength = totalVignette,
                style = VignetteStyle.fromId(adjustments.vignetteStyleId)
            )
        }

        // Light leaks
        val leakStyle = LightLeakStyle.fromId(adjustments.lightLeakStyleId)
        val effectiveLeak = if (leakStyle != LightLeakStyle.NONE) leakStyle
        else if (filterSpec.lightLeak * adjustments.filterIntensity > 0.08f) LightLeakStyle.WARM_EDGE
        else LightLeakStyle.NONE
        val leakAlpha = if (leakStyle != LightLeakStyle.NONE) adjustments.lightLeakIntensity.coerceIn(0.05f, 1f)
        else (filterSpec.lightLeak * adjustments.filterIntensity).coerceIn(0f, 0.7f)
        if (effectiveLeak != LightLeakStyle.NONE) {
            drawLightLeak(effectCanvas, w.toFloat(), h.toFloat(), effectiveLeak, leakAlpha)
        }

        // Film grain texture
        val totalGrain = (adjustments.grain + filterSpec.grain * adjustments.filterIntensity).coerceIn(0f, 1f)
        if (totalGrain > 0.03f) {
            applyFilmGrain(
                bitmap = current,
                intensity = totalGrain,
                style = GrainTextureStyle.fromId(adjustments.grainStyleId),
                grainSize = adjustments.grainSize
            )
        }

        // Dust & scratches overlay styles
        val requestedDust = DustStyle.fromId(adjustments.dustStyleId)
        val effectiveDust = when {
            requestedDust != DustStyle.NONE -> requestedDust
            adjustments.showDustOverlay -> DustStyle.FINE_SPECKS
            else -> DustStyle.NONE
        }
        if (effectiveDust != DustStyle.NONE) {
            drawDustStyle(effectCanvas, w.toFloat(), h.toFloat(), effectiveDust)
        }

        // Memoriesss v3.0 Aestheticplay — non-destructive 7-category Effect Stack
        if (adjustments.effectStack.isNotEmpty()) {
            current = EffectsEngine.applyStack(current, adjustments.effectStack)
        }

        current
    }

    /**
     * Renders the processed photo into a realistic instant-film Polaroid/Instax/35mm frame
     * with captions, date stamp, location label, stickers, overlay text, and optional watermark.
     */
    suspend fun renderFramedMemory(
        context: Context,
        processedPhoto: Bitmap,
        adjustments: PhotoAdjustments,
        dateLabel: String,
        locationLabel: String
    ): Bitmap = withContext(Dispatchers.Default) {
        val frame = FrameStyle.fromId(adjustments.frameStyleId)
        val photoW = processedPhoto.width.toFloat()
        val photoH = processedPhoto.height.toFloat()

        if (frame.isBorderless) {
            val out = processedPhoto.copy(Bitmap.Config.ARGB_8888, true)
            val c = Canvas(out)
            drawPhotoOverlays(context, c, RectF(0f, 0f, photoW, photoH), adjustments, dateLabel, locationLabel)
            return@withContext out
        }

        val bScale = adjustments.borderThickness.coerceIn(0.4f, 1.8f)
        val sidePad = (photoW * frame.sideRatio * bScale).roundToInt().coerceAtLeast(10)
        val topPad = (photoW * frame.topRatio * bScale).roundToInt().coerceAtLeast(10)
        val bottomPad = (photoW * frame.bottomExtraRatio * bScale).roundToInt().coerceAtLeast(48)
        val shadowMargin = (photoW * 0.045f * adjustments.shadowStrength).roundToInt()

        val cardW = processedPhoto.width + sidePad * 2
        val cardH = processedPhoto.height + topPad + bottomPad
        val totalW = cardW + shadowMargin * 2
        val totalH = cardH + shadowMargin * 2

        val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Subtle warm backdrop for border export
        val cardRect = RectF(
            shadowMargin.toFloat(),
            shadowMargin.toFloat(),
            (shadowMargin + cardW).toFloat(),
            (shadowMargin + cardH).toFloat()
        )
        val cardCornerPx = (adjustments.cornerRadiusDp / 100f) * photoW * 0.25f

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frame.borderHex.toInt()
            if (adjustments.shadowStrength > 0.02f) {
                setShadowLayer(
                    shadowMargin * 0.72f,
                    0f,
                    shadowMargin * 0.24f,
                    Color.argb((adjustments.shadowStrength * 95f).roundToInt(), 24, 18, 14)
                )
            }
        }
        canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, cardPaint)

        // Optional pastel gingham check border pattern
        if (frame.hasCheckPattern) {
            canvas.save()
            val clipPath = Path().apply { addRoundRect(cardRect, cardCornerPx, cardCornerPx, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            val checkSize = (photoW * 0.042f).coerceAtLeast(14f)
            val checkPaint = Paint().apply { color = Color.argb(38, 208, 128, 152) }
            var y = cardRect.top
            var row = 0
            while (y < cardRect.bottom) {
                var x = cardRect.left + (if (row % 2 == 0) 0f else checkSize)
                while (x < cardRect.right) {
                    canvas.drawRect(x, y, x + checkSize, y + checkSize, checkPaint)
                    x += checkSize * 2f
                }
                y += checkSize
                row++
            }
            canvas.restore()
        }

        // Optional 35mm sprocket holes
        if (frame.hasSprockets) {
            val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECE8E0") }
            val holeW = sidePad * 0.44f
            val holeH = holeW * 1.45f
            val step = holeH * 2.15f
            var sy = cardRect.top + topPad * 0.8f
            while (sy + holeH < cardRect.bottom - topPad * 0.6f) {
                val leftX = cardRect.left + (sidePad - holeW) * 0.5f
                val rightX = cardRect.right - sidePad + (sidePad - holeW) * 0.5f
                canvas.drawRoundRect(leftX, sy, leftX + holeW, sy + holeH, 6f, 6f, holePaint)
                canvas.drawRoundRect(rightX, sy, rightX + holeW, sy + holeH, 6f, 6f, holePaint)
                sy += step
            }
        }

        // Distinct outer rim styling per instant-film frame
        when (frame) {
            FrameStyle.GOLDEN_FOIL -> {
                val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.014f).coerceIn(4f, 18f)
                    shader = LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                        intArrayOf(
                            Color.parseColor("#B8892E"),
                            Color.parseColor("#F5DF98"),
                            Color.parseColor("#C7983E"),
                            Color.parseColor("#F7E5A8")
                        ),
                        floatArrayOf(0f, 0.35f, 0.7f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, goldStroke)
            }
            FrameStyle.POSTAGE_STAMP -> {
                val perfPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(120, 62, 56, 48)
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.008f).coerceIn(2f, 8f)
                    pathEffect = android.graphics.DashPathEffect(
                        floatArrayOf((photoW * 0.020f).coerceAtLeast(8f), (photoW * 0.016f).coerceAtLeast(6f)),
                        0f
                    )
                }
                val inset = (photoW * 0.018f).coerceAtLeast(6f)
                val perfRect = RectF(cardRect.left + inset, cardRect.top + inset, cardRect.right - inset, cardRect.bottom - inset)
                canvas.drawRect(perfRect, perfPaint)
            }
            FrameStyle.POLAROID_600 -> {
                val borderStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.argb(40, 92, 74, 54)
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, borderStroke)
                val ridgeTop = cardRect.bottom - bottomPad * 0.10f
                val ridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(18, 0, 0, 0)
                    strokeWidth = 2f
                }
                canvas.drawLine(cardRect.left + 8f, ridgeTop, cardRect.right - 8f, ridgeTop, ridgePaint)
            }
            FrameStyle.SLIDE_MOUNT -> {
                val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(26, 20, 18, 14)
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.008f).coerceIn(2f, 8f)
                }
                val notchInset = (photoW * 0.025f).coerceAtLeast(8f)
                canvas.drawRoundRect(
                    cardRect.left + notchInset,
                    cardRect.top + notchInset,
                    cardRect.right - notchInset,
                    cardRect.bottom - notchInset,
                    cardCornerPx * 0.5f,
                    cardCornerPx * 0.5f,
                    notchPaint
                )
            }
            FrameStyle.BRUSHED_SILVER -> {
                val silverRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.015f).coerceIn(4f, 18f)
                    shader = LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                        intArrayOf(
                            Color.parseColor("#8E969E"),
                            Color.parseColor("#E9EEF3"),
                            Color.parseColor("#9AA3AC"),
                            Color.parseColor("#F5F8FA")
                        ),
                        floatArrayOf(0f, 0.35f, 0.7f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, silverRim)
            }
            FrameStyle.WALNUT_WOOD -> {
                canvas.save()
                val clipPath = Path().apply { addRoundRect(cardRect, cardCornerPx, cardCornerPx, Path.Direction.CW) }
                canvas.clipPath(clipPath)
                val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(38, 28, 14, 8)
                    strokeWidth = (photoW * 0.004f).coerceIn(1.5f, 5f)
                }
                var gy = cardRect.top + 8f
                val step = (photoW * 0.024f).coerceAtLeast(8f)
                while (gy < cardRect.bottom) {
                    canvas.drawLine(cardRect.left, gy, cardRect.right, gy + 4f, grainPaint)
                    gy += step
                }
                canvas.restore()
                val brassRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.009f).coerceIn(2.5f, 10f)
                    color = Color.parseColor("#C49A5C")
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, brassRim)
            }
            FrameStyle.CRYSTAL_GLASS -> {
                val frostRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.012f).coerceIn(3f, 14f)
                    shader = LinearGradient(
                        cardRect.left, cardRect.top, cardRect.right, cardRect.bottom,
                        intArrayOf(
                            Color.argb(190, 255, 255, 255),
                            Color.argb(120, 180, 212, 240),
                            Color.argb(210, 255, 255, 255)
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, frostRim)
            }
            FrameStyle.PASTEL_LILAC -> {
                val lilacRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.010f).coerceIn(2.5f, 12f)
                    color = Color.parseColor("#BFA7E6")
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, lilacRim)
            }
            FrameStyle.GALLERY_BEVEL -> {
                val outerMuseum = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = (photoW * 0.014f).coerceIn(4f, 16f)
                    color = Color.parseColor("#2A2622")
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, outerMuseum)
            }
            else -> {
                val borderStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = Color.argb(26, 0, 0, 0)
                }
                canvas.drawRoundRect(cardRect, cardCornerPx, cardCornerPx, borderStroke)
            }
        }

        // Photo rect
        val photoRect = RectF(
            cardRect.left + sidePad,
            cardRect.top + topPad,
            cardRect.right - sidePad,
            cardRect.top + topPad + processedPhoto.height
        )
        val innerCorner = max(4f, cardCornerPx * 0.45f)
        canvas.save()
        val photoClip = Path().apply { addRoundRect(photoRect, innerCorner, innerCorner, Path.Direction.CW) }
        canvas.clipPath(photoClip)
        canvas.drawBitmap(processedPhoto, null, photoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        drawPhotoOverlays(context, canvas, photoRect, adjustments, dateLabel, locationLabel)
        canvas.restore()

        // Inner bevel stroke around photo window (museum double bevel for Gallery Bevel)
        if (frame == FrameStyle.GALLERY_BEVEL) {
            val matteGap = (photoW * 0.014f).coerceAtLeast(4f)
            canvas.drawRoundRect(
                RectF(
                    photoRect.left - matteGap,
                    photoRect.top - matteGap,
                    photoRect.right + matteGap,
                    photoRect.bottom + matteGap
                ),
                innerCorner, innerCorner,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = Color.argb(72, 60, 52, 44)
                }
            )
        }
        canvas.drawRoundRect(
            photoRect, innerCorner, innerCorner,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = Color.argb(35, 0, 0, 0)
            }
        )

        // Bottom caption area
        val captionTop = photoRect.bottom + bottomPad * 0.14f
        val captionWidth = (photoRect.width() * 0.94f).roundToInt().coerceAtLeast(100)
        val captionTypeface = resolveTypeface(context, CaptionFontOption.fromId(adjustments.captionFontId))
        val textColor = if (frame == FrameStyle.OBSIDIAN_NOIR || frame == FrameStyle.FILM_STRIP || frame == FrameStyle.WALNUT_WOOD) {
            if (adjustments.captionColorHex == 0xFF2F2620) frame.textHex.toInt() else adjustments.captionColorHex.toInt()
        } else adjustments.captionColorHex.toInt()

        if (adjustments.caption.isNotBlank()) {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = (photoW * if (adjustments.captionFontId == CaptionFontOption.HANDWRITTEN.id) 0.088f else 0.056f)
                    .coerceIn(24f, 92f)
                typeface = captionTypeface
            }
            val layout = StaticLayout.Builder.obtain(
                adjustments.caption, 0, adjustments.caption.length, textPaint, captionWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            canvas.save()
            val tx = photoRect.centerX() - captionWidth / 2f
            val ty = captionTop + ((bottomPad * 0.56f) - layout.height) * 0.5f
            canvas.translate(tx, max(captionTop, ty))
            layout.draw(canvas)
            canvas.restore()
        }

        // Bottom metadata row (date + location)
        val metaParts = mutableListOf<String>()
        if (adjustments.showDateStamp && !adjustments.useAmberFilmDate && dateLabel.isNotBlank()) {
            metaParts.add(dateLabel)
        }
        if (locationLabel.isNotBlank()) {
            metaParts.add(locationLabel)
        }
        if (metaParts.isNotEmpty() || frame.hasSprockets) {
            val metaText = if (frame.hasSprockets) "MEMORIESSS • 400   ${metaParts.joinToString(" · ")}"
            else metaParts.joinToString("  ·  ")
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (frame.hasSprockets) Color.parseColor("#E6A24C")
                else Color.argb(155, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                textSize = (photoW * 0.029f).coerceIn(14f, 34f)
                typeface = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.06f
            }
            val metaY = cardRect.bottom - bottomPad * 0.19f
            canvas.drawText(metaText, photoRect.centerX(), metaY, metaPaint)
        }

        out
    }

    private fun drawPhotoOverlays(
        context: Context,
        canvas: Canvas,
        photoRect: RectF,
        adj: PhotoAdjustments,
        dateLabel: String,
        locationLabel: String
    ) {
        val pw = photoRect.width()
        val ph = photoRect.height()

        // Stickers (emoji text or custom imported PNG image stickers)
        adj.stickers.forEach { sticker ->
            canvas.save()
            val sx = photoRect.left + sticker.xFraction * pw
            val sy = photoRect.top + sticker.yFraction * ph
            canvas.translate(sx, sy)
            canvas.rotate(sticker.rotationDeg)
            val customBmp = sticker.imagePath
                ?.takeIf { it.isNotBlank() && java.io.File(it).exists() }
                ?.let { path ->
                    val opts = android.graphics.BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    runCatching { android.graphics.BitmapFactory.decodeFile(path, opts) }.getOrNull()
                }
            if (customBmp != null) {
                val targetDim = (pw * 0.24f * sticker.scale).coerceIn(36f, pw * 0.9f)
                val aspect = customBmp.width.toFloat() / customBmp.height.coerceAtLeast(1)
                val drawW = if (aspect >= 1f) targetDim else targetDim * aspect
                val drawH = if (aspect >= 1f) targetDim / aspect else targetDim
                val dst = RectF(-drawW / 2f, -drawH / 2f, drawW / 2f, drawH / 2f)
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(customBmp, null, dst, bmpPaint)
                customBmp.recycle()
            } else {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = (pw * 0.11f * sticker.scale).coerceIn(22f, 220f)
                    textAlign = Paint.Align.CENTER
                }
                val yOffset = -(paint.descent() + paint.ascent()) / 2f
                canvas.drawText(sticker.content, 0f, yOffset, paint)
            }
            canvas.restore()
        }

        // Custom multi-layer overlay text (x/y positioning, scale, rotation, custom font, color & pill bg)
        adj.effectiveTextLayers().forEach { item ->
            if (item.text.isNotBlank()) {
                canvas.save()
                val tx = photoRect.left + item.xFraction.coerceIn(0.02f, 0.98f) * pw
                val ty = photoRect.top + item.yFraction.coerceIn(0.02f, 0.98f) * ph
                canvas.translate(tx, ty)
                canvas.rotate(item.rotationDeg)
                val baseTf = resolveTypeface(context, CaptionFontOption.fromId(item.fontId))
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = item.colorHex.toInt()
                    textSize = (pw * 0.068f * item.scale).coerceIn(16f, 210f)
                    typeface = if (item.isBold) Typeface.create(baseTf, Typeface.BOLD) else baseTf
                    textAlign = Paint.Align.CENTER
                    if (item.bgColorHex == 0L) {
                        setShadowLayer(8f, 0f, 2f, Color.argb(145, 0, 0, 0))
                    }
                }
                val lines = item.text.split("\n")
                val fm = tp.fontMetrics
                val lineHeight = (fm.descent - fm.ascent) * 1.15f
                val maxLineW = lines.maxOfOrNull { tp.measureText(it) } ?: 0f
                val totalH = lineHeight * lines.size
                if (item.bgColorHex != 0L) {
                    val padH = tp.textSize * 0.55f
                    val padV = tp.textSize * 0.30f
                    val bgRect = RectF(
                        -maxLineW / 2f - padH,
                        -totalH / 2f - padV,
                        maxLineW / 2f + padH,
                        totalH / 2f + padV
                    )
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = item.bgColorHex.toInt()
                    }
                    canvas.drawRoundRect(bgRect, tp.textSize * 0.38f, tp.textSize * 0.38f, bgPaint)
                }
                lines.forEachIndexed { idx, line ->
                    val baselineY = -totalH / 2f - fm.ascent + idx * lineHeight
                    canvas.drawText(line, 0f, baselineY, tp)
                }
                canvas.restore()
            }
        }

        // Classic amber film camera date stamp
        if (adj.showDateStamp && adj.useAmberFilmDate && dateLabel.isNotBlank()) {
            val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
            val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF9E3D")
                textSize = (pw * 0.042f).coerceIn(18f, 48f)
                typeface = mono
                textAlign = Paint.Align.RIGHT
                letterSpacing = 0.08f
                setShadowLayer(10f, 0f, 0f, Color.argb(190, 255, 92, 0))
            }
            canvas.drawText(
                "'${dateLabel.takeLast(8).replace("-", " ")}",
                photoRect.right - pw * 0.055f,
                photoRect.bottom - ph * 0.055f,
                stampPaint
            )
        }

        // Custom watermark
        if (adj.showWatermark && adj.watermarkText.isNotBlank()) {
            val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 255, 255, 255)
                textSize = (pw * 0.028f).coerceIn(12f, 34f)
                typeface = mono
                textAlign = Paint.Align.LEFT
                letterSpacing = 0.14f
                setShadowLayer(6f, 0f, 1f, Color.argb(120, 0, 0, 0))
            }
            canvas.drawText(
                adj.watermarkText.uppercase(),
                photoRect.left + pw * 0.045f,
                photoRect.bottom - ph * 0.05f,
                wmPaint
            )
        }
    }

    private fun resolveTypeface(context: Context, font: CaptionFontOption): Typeface {
        val resId = when (font) {
            CaptionFontOption.HANDWRITTEN -> R.font.caveat
            CaptionFontOption.SERIF -> R.font.instrument_serif
            CaptionFontOption.MONO -> R.font.jetbrains_mono
            CaptionFontOption.SANS -> R.font.plus_jakarta_sans
            CaptionFontOption.FRAUNCES -> R.font.fraunces
            CaptionFontOption.PLAYFAIR -> R.font.playfair_display
            CaptionFontOption.BRICOLAGE -> R.font.bricolage_grotesque
            CaptionFontOption.FREDOKA -> R.font.fredoka
            CaptionFontOption.SYNE -> R.font.syne
            CaptionFontOption.OUTFIT -> R.font.outfit
            CaptionFontOption.SPACE_GROTESK -> R.font.space_grotesk
            CaptionFontOption.UNBOUNDED -> R.font.unbounded
            CaptionFontOption.OSWALD -> R.font.oswald
            CaptionFontOption.BEBAS_NEUE -> R.font.bebas_neue
            CaptionFontOption.CINZEL -> R.font.cinzel
            CaptionFontOption.BODONI_MODA -> R.font.bodoni_moda
            CaptionFontOption.RIGHTEOUS -> R.font.righteous
            CaptionFontOption.PERMANENT_MARKER -> R.font.permanent_marker
            CaptionFontOption.VT323 -> R.font.vt323
            CaptionFontOption.SILKSCREEN -> R.font.silkscreen
        }
        return ResourcesCompat.getFont(context, resId) ?: Typeface.DEFAULT
    }

    private fun applyTransform(source: Bitmap, adj: PhotoAdjustments): Bitmap {
        val hasRotation = (adj.rotationSteps % 4) != 0
        val hasFlip = adj.flipHorizontal || adj.flipVertical
        val hasManual = adj.hasManualCrop
        val hasStraighten = abs(adj.straightenAngle) > 0.1f
        val hasZoom = adj.cropZoom > 1.01f
        val hasAspectCrop = !hasManual && adj.cropAspectRatio > 0.25f

        var working = source

        // 1. 90-degree orientation & flips first
        if (hasRotation || hasFlip) {
            val matrix = Matrix()
            val cx = working.width / 2f
            val cy = working.height / 2f
            matrix.postTranslate(-cx, -cy)
            matrix.postScale(if (adj.flipHorizontal) -1f else 1f, if (adj.flipVertical) -1f else 1f)
            matrix.postRotate(adj.rotationSteps * 90f)
            val rotatedW = if (adj.rotationSteps % 2 == 1) working.height else working.width
            val rotatedH = if (adj.rotationSteps % 2 == 1) working.width else working.height
            matrix.postTranslate(rotatedW / 2f, rotatedH / 2f)

            val out = Bitmap.createBitmap(rotatedW, rotatedH, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(working, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (working !== source) working.recycle()
            working = out
        }

        // 2. Manual freeform normalized crop rect (0..1)
        if (hasManual) {
            val cLeft = adj.cropLeft.coerceIn(0f, 0.92f)
            val cTop = adj.cropTop.coerceIn(0f, 0.92f)
            val cRight = adj.cropRight.coerceIn((cLeft + 0.08f).coerceAtMost(1f), 1f)
            val cBottom = adj.cropBottom.coerceIn((cTop + 0.08f).coerceAtMost(1f), 1f)
            val px = (cLeft * working.width).roundToInt().coerceIn(0, working.width - 16)
            val py = (cTop * working.height).roundToInt().coerceIn(0, working.height - 16)
            val pw = ((cRight - cLeft) * working.width).roundToInt().coerceIn(16, working.width - px)
            val ph = ((cBottom - cTop) * working.height).roundToInt().coerceIn(16, working.height - py)
            val cropped = Bitmap.createBitmap(working, px, py, pw, ph)
            if (working !== source && working !== cropped) working.recycle()
            working = cropped
        }

        // 3. Fine straighten & center zoom
        if (hasStraighten || hasZoom) {
            val matrix = Matrix()
            val cx = working.width / 2f
            val cy = working.height / 2f
            matrix.postTranslate(-cx, -cy)
            if (hasStraighten) {
                matrix.postRotate(adj.straightenAngle)
                val rad = abs(adj.straightenAngle) * PI / 180.0
                val zoomFix = (cos(rad) + sin(rad) * (max(working.width, working.height).toDouble() / min(working.width, working.height))).toFloat()
                matrix.postScale(zoomFix, zoomFix)
            }
            if (hasZoom) {
                matrix.postScale(adj.cropZoom, adj.cropZoom)
            }
            matrix.postTranslate(cx, cy)
            val out = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(working, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (working !== source) working.recycle()
            working = out
        }

        // 4. Optional aspect-ratio center crop when no manual box is set
        if (hasAspectCrop) {
            val targetR = adj.cropAspectRatio.coerceIn(0.42f, 2.38f)
            val curR = working.width.toFloat() / working.height.toFloat().coerceAtLeast(1f)
            if (abs(curR - targetR) > 0.02f) {
                val cw: Int
                val ch: Int
                if (curR > targetR) {
                    ch = working.height
                    cw = (ch * targetR).roundToInt().coerceIn(32, working.width)
                } else {
                    cw = working.width
                    ch = (cw / targetR).roundToInt().coerceIn(32, working.height)
                }
                val left = ((working.width - cw) / 2).coerceAtLeast(0)
                val top = ((working.height - ch) / 2).coerceAtLeast(0)
                val cropped = Bitmap.createBitmap(working, left, top, cw, ch)
                if (working !== source && working !== cropped) working.recycle()
                working = cropped
            }
        }
        return working
    }

    private fun scaleDownIfNeeded(bmp: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bmp.width, bmp.height)
        if (largest <= maxDim) return bmp
        val ratio = maxDim.toFloat() / largest
        val nw = (bmp.width * ratio).roundToInt().coerceAtLeast(1)
        val nh = (bmp.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bmp, nw, nh, true)
    }

    private fun applyPixelToneAdjustments(
        src: Bitmap,
        adj: PhotoAdjustments,
        needsCurve: Boolean,
        needsHS: Boolean,
        needsWarmCool: Boolean,
        needsSplitTone: Boolean,
        effSplitWarm: Float = adj.splitWarmth,
        effSplitCool: Float = adj.splitCool,
        crushedBlacks: Float = 0f,
        highlightRolloff: Float = 0f,
        shadowToneLift: Float = 0f,
        vibranceBoost: Float = 0f,
        skinSafe: Boolean = false
    ): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val lut = if (needsCurve) buildCurveLut(adj) else null
        val hi = adj.highlights
        val sh = adj.shadows
        val warmSat = adj.hslWarmSat
        val coolSat = adj.hslCoolSat
        val splitWarm = effSplitWarm.coerceIn(0f, 1f)
        val splitCool = effSplitCool.coerceIn(0f, 1f)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            var r = (p ushr 16) and 0xFF
            var g = (p ushr 8) and 0xFF
            var b = p and 0xFF

            if (needsHS) {
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val shadowWeight = (1f - lum) * (1f - lum)
                val highWeight = lum * lum
                val delta = (sh * 62f * shadowWeight) + (hi * 62f * highWeight)
                r = (r + delta).roundToInt().coerceIn(0, 255)
                g = (g + delta).roundToInt().coerceIn(0, 255)
                b = (b + delta).roundToInt().coerceIn(0, 255)
            }

            if (crushedBlacks > 0.02f) {
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                if (lum < 0.32f) {
                    val crushFactor = ((0.32f - lum) / 0.32f) * crushedBlacks * 42f
                    r = (r - crushFactor).roundToInt().coerceIn(0, 255)
                    g = (g - crushFactor).roundToInt().coerceIn(0, 255)
                    b = (b - crushFactor).roundToInt().coerceIn(0, 255)
                }
            }

            if (shadowToneLift > 0.02f) {
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                if (lum < 0.38f) {
                    val lift = ((0.38f - lum) / 0.38f) * shadowToneLift * 24f
                    r = (r + lift).roundToInt().coerceIn(0, 255)
                    g = (g + lift).roundToInt().coerceIn(0, 255)
                    b = (b + lift * 1.05f).roundToInt().coerceIn(0, 255)
                }
            }

            if (highlightRolloff > 0.02f) {
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                if (lum > 0.65f) {
                    val compress = ((lum - 0.65f) / 0.35f) * highlightRolloff * 46f
                    r = (r - compress * 0.85f).roundToInt().coerceIn(0, 255)
                    g = (g - compress).roundToInt().coerceIn(0, 255)
                    b = (b - compress * 1.08f).roundToInt().coerceIn(0, 255)
                }
            }

            if (lut != null) {
                r = lut[r]
                g = lut[g]
                b = lut[b]
            }

            if (vibranceBoost > 0.02f || skinSafe) {
                val isSkinTone = r > g && g > b && (r - b) in 18..130 && r > 65
                val maxC = max(r, max(g, b))
                val minC = min(r, min(g, b))
                val chroma = (maxC - minC) / 255f
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                val vibFactor = when {
                    skinSafe && isSkinTone -> 0.88f + vibranceBoost * 0.12f
                    vibranceBoost > 0.02f -> 1f + vibranceBoost * (1f - chroma) * 0.72f
                    else -> 1f
                }
                if (abs(vibFactor - 1f) > 0.01f) {
                    r = (lum + (r - lum) * vibFactor).roundToInt().coerceIn(0, 255)
                    g = (lum + (g - lum) * vibFactor).roundToInt().coerceIn(0, 255)
                    b = (lum + (b - lum) * vibFactor).roundToInt().coerceIn(0, 255)
                }
            }

            if (needsWarmCool) {
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                val isWarm = r >= b
                val satFactor = if (isWarm) 1f + warmSat * 0.75f else 1f + coolSat * 0.75f
                r = (lum + (r - lum) * satFactor).roundToInt().coerceIn(0, 255)
                g = (lum + (g - lum) * satFactor).roundToInt().coerceIn(0, 255)
                b = (lum + (b - lum) * satFactor).roundToInt().coerceIn(0, 255)
            }

            if (needsSplitTone) {
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                val hiW = (lum * lum) * splitWarm
                val shW = ((1f - lum) * (1f - lum)) * splitCool
                r = (r + hiW * 38f - shW * 16f).roundToInt().coerceIn(0, 255)
                g = (g + hiW * 18f + shW * 6f).roundToInt().coerceIn(0, 255)
                b = (b - hiW * 20f + shW * 36f).roundToInt().coerceIn(0, 255)
            }

            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        src.setPixels(pixels, 0, w, 0, 0, w, h)
        return src
    }

    private fun buildCurveLut(adj: PhotoAdjustments): IntArray {
        val xs = floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f)
        val ys = floatArrayOf(
            adj.curveBlacks.coerceIn(0f, 1f),
            adj.curveShadows.coerceIn(0f, 1f),
            adj.curveMidtones.coerceIn(0f, 1f),
            adj.curveHighlights.coerceIn(0f, 1f),
            adj.curveWhites.coerceIn(0f, 1f)
        )
        return IntArray(256) { i ->
            val x = i / 255f
            val y = interpolateSmooth(xs, ys, x)
            (y * 255f).roundToInt().coerceIn(0, 255)
        }
    }

    private fun interpolateSmooth(xs: FloatArray, ys: FloatArray, x: Float): Float {
        var seg = 0
        while (seg < xs.size - 2 && x > xs[seg + 1]) seg++
        val t = ((x - xs[seg]) / (xs[seg + 1] - xs[seg])).coerceIn(0f, 1f)
        // Smoothstep interpolation
        val st = t * t * (3f - 2f * t)
        return ys[seg] + (ys[seg + 1] - ys[seg]) * st
    }

    private fun applySharpness(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val s = amount.coerceIn(0f, 1f) * 2.4f
        val maxBoost = 68f
        val inPx = IntArray(w * h)
        val outPx = IntArray(w * h)
        src.getPixels(inPx, 0, w, 0, 0, w, h)

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = inPx[idx]
                val u = inPx[idx - w]
                val d = inPx[idx + w]
                val l = inPx[idx - 1]
                val r = inPx[idx + 1]
                val ul = inPx[idx - w - 1]
                val ur = inPx[idx - w + 1]

                val cr = (c ushr 16) and 0xFF
                val cg = (c ushr 8) and 0xFF
                val cb = c and 0xFF

                val avgR = (((u ushr 16) and 0xFF) + ((d ushr 16) and 0xFF) + ((l ushr 16) and 0xFF) + ((r ushr 16) and 0xFF) + ((ul ushr 16) and 0xFF) * 0.5f + ((ur ushr 16) and 0xFF) * 0.5f) * 0.2f
                val avgG = (((u ushr 8) and 0xFF) + ((d ushr 8) and 0xFF) + ((l ushr 8) and 0xFF) + ((r ushr 8) and 0xFF) + ((ul ushr 8) and 0xFF) * 0.5f + ((ur ushr 8) and 0xFF) * 0.5f) * 0.2f
                val avgB = ((u and 0xFF) + (d and 0xFF) + (l and 0xFF) + (r and 0xFF) + (ul and 0xFF) * 0.5f + (ur and 0xFF) * 0.5f) * 0.2f

                val dr = ((cr - avgR) * s).coerceIn(-maxBoost, maxBoost)
                val dg = ((cg - avgG) * s).coerceIn(-maxBoost, maxBoost)
                val db = ((cb - avgB) * s).coerceIn(-maxBoost, maxBoost)

                val nr = (cr + dr).roundToInt().coerceIn(0, 255)
                val ng = (cg + dg).roundToInt().coerceIn(0, 255)
                val nb = (cb + db).roundToInt().coerceIn(0, 255)
                outPx[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }
        for (x in 0 until w) {
            outPx[x] = inPx[x]
            outPx[(h - 1) * w + x] = inPx[(h - 1) * w + x]
        }
        for (y in 0 until h) {
            outPx[y * w] = inPx[y * w]
            outPx[y * w + (w - 1)] = inPx[y * w + (w - 1)]
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(outPx, 0, w, 0, 0, w, h)
        src.recycle()
        return out
    }

    private fun applyFastBoxBlur(src: Bitmap, radius: Int): Bitmap {
        // Fast downscale-upscale stack blur approximation keeping memory tight
        val scale = (1f / (1f + radius * 0.55f)).coerceIn(0.08f, 0.85f)
        val tw = max(12, (src.width * scale).roundToInt())
        val th = max(12, (src.height * scale).roundToInt())
        val small = Bitmap.createScaledBitmap(src, tw, th, true)
        val blurred = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        small.recycle()
        src.recycle()
        return blurred
    }

    private fun applyPortraitDepthBokeh(src: Bitmap, amount: Float): Bitmap {
        val w = src.width
        val h = src.height
        val s = amount.coerceIn(0f, 1f)
        val blurScale = (1f / (1f + s * 10f)).coerceIn(0.09f, 0.4f)
        val sw = max(16, (w * blurScale).roundToInt())
        val sh = max(16, (h * blurScale).roundToInt())
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val blurred = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()

        val sharpPx = IntArray(w * h)
        val blurPx = IntArray(w * h)
        src.getPixels(sharpPx, 0, w, 0, 0, w, h)
        blurred.getPixels(blurPx, 0, w, 0, 0, w, h)
        blurred.recycle()

        val cx = w * 0.5f
        val cy = h * 0.44f
        val invRx = 1f / (w * 0.34f).coerceAtLeast(1f)
        val invRy = 1f / (h * 0.42f).coerceAtLeast(1f)

        for (y in 0 until h) {
            val dy = (y - cy) * invRy
            val dy2 = dy * dy
            val row = y * w
            for (x in 0 until w) {
                val dx = (x - cx) * invRx
                val dist = kotlin.math.sqrt(dx * dx + dy2)
                val tRaw = ((dist - 0.55f) / 0.72f).coerceIn(0f, 1f)
                val blend = (tRaw * tRaw * (3f - 2f * tRaw)) * (0.45f + 0.55f * s)
                if (blend > 0.01f) {
                    val idx = row + x
                    val sp = sharpPx[idx]
                    val bp = blurPx[idx]
                    val sr = (sp ushr 16) and 0xFF
                    val sg = (sp ushr 8) and 0xFF
                    val sb = sp and 0xFF
                    val br = (bp ushr 16) and 0xFF
                    val bg = (bp ushr 8) and 0xFF
                    val bb = bp and 0xFF
                    val mr = (sr + (br - sr) * blend).roundToInt().coerceIn(0, 255)
                    val mg = (sg + (bg - sg) * blend).roundToInt().coerceIn(0, 255)
                    val mb = (sb + (bb - sb) * blend).roundToInt().coerceIn(0, 255)
                    sharpPx[idx] = (0xFF shl 24) or (mr shl 16) or (mg shl 8) or mb
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(sharpPx, 0, w, 0, 0, w, h)
        src.recycle()
        return out
    }

    private fun applyFilmGrain(
        bitmap: Bitmap,
        intensity: Float,
        style: GrainTextureStyle = GrainTextureStyle.FINE_SILVER,
        grainSize: Float = 1f
    ) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val sizeFactor = when (style) {
            GrainTextureStyle.FINE_SILVER -> 1f
            GrainTextureStyle.MEDIUM_400 -> 1.35f
            GrainTextureStyle.COARSE_3200 -> 2.05f
            GrainTextureStyle.CHROMA_FILM -> 1.45f
            GrainTextureStyle.SOFT_ORGANIC -> 1.6f
        } * grainSize.coerceIn(0.5f, 2.2f)

        val cell = sizeFactor.roundToInt().coerceIn(1, 3)
        val baseAmp = when (style) {
            GrainTextureStyle.FINE_SILVER -> intensity * 34f
            GrainTextureStyle.MEDIUM_400 -> intensity * 46f
            GrainTextureStyle.COARSE_3200 -> intensity * 64f
            GrainTextureStyle.CHROMA_FILM -> intensity * 44f
            GrainTextureStyle.SOFT_ORGANIC -> intensity * 40f
        }

        val gw = (w + cell - 1) / cell
        val gh = (h + cell - 1) / cell
        val rng = Random(4207 + style.ordinal * 31)
        val cellLum = IntArray(gw * gh) { rng.nextInt((-baseAmp).roundToInt().coerceAtMost(-1), baseAmp.roundToInt().coerceAtLeast(1) + 1) }
        val cellChroma = if (style == GrainTextureStyle.CHROMA_FILM) {
            IntArray(gw * gh) { rng.nextInt((-baseAmp * 0.45f).roundToInt().coerceAtMost(-1), (baseAmp * 0.45f).roundToInt().coerceAtLeast(1) + 1) }
        } else null

        for (y in 0 until h) {
            val cy = (y / cell) * gw
            val row = y * w
            for (x in 0 until w) {
                val idx = row + x
                val p = pixels[idx]
                val cIdx = cy + (x / cell)
                val fineJitter = if (cell > 1) rng.nextInt(-6, 7) else 0
                val nBase = cellLum[cIdx] + fineJitter

                val pr = (p ushr 16) and 0xFF
                val pg = (p ushr 8) and 0xFF
                val pb = p and 0xFF

                val weight = if (style == GrainTextureStyle.SOFT_ORGANIC) {
                    val lum = (pr + pg + pb) / (3f * 255f)
                    (1.15f - lum * 0.55f).coerceIn(0.45f, 1.15f)
                } else 1f

                val deltaL = (nBase * weight).roundToInt()
                val cDelta = if (cellChroma != null) cellChroma[cIdx] else 0
                val r = (pr + deltaL + cDelta).coerceIn(0, 255)
                val g = (pg + deltaL - cDelta / 2).coerceIn(0, 255)
                val b = (pb + deltaL - cDelta).coerceIn(0, 255)
                pixels[idx] = (p and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun drawLightLeak(canvas: Canvas, w: Float, h: Float, style: LightLeakStyle, strength: Float) {
        val aStrong = (strength * 150f).roundToInt().coerceIn(0, 200)
        val aMid = (strength * 75f).roundToInt().coerceIn(0, 120)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
        }
        when (style) {
            LightLeakStyle.WARM_EDGE -> {
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.55f, h * 0.35f,
                    intArrayOf(Color.argb(aStrong, 255, 118, 48), Color.argb(aMid, 255, 184, 92), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.SUNSET_FLARE -> {
                paint.shader = RadialGradient(
                    w * 0.88f, h * 0.14f, max(w, h) * 0.7f,
                    intArrayOf(Color.argb(aStrong, 255, 132, 62), Color.argb(aMid, 245, 76, 110), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.4f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.PASTEL_MIST -> {
                paint.shader = LinearGradient(
                    0f, h, w * 0.7f, 0f,
                    intArrayOf(Color.argb(aStrong, 236, 168, 210), Color.argb(aMid, 168, 204, 245), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.RETRO_STREAK -> {
                paint.shader = LinearGradient(
                    w * 0.12f, 0f, w * 0.36f, 0f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(aStrong, 255, 92, 42), Color.argb(aMid, 255, 200, 96), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.CYAN_EDGE -> {
                paint.shader = LinearGradient(
                    w, 0f, w * 0.48f, h * 0.6f,
                    intArrayOf(Color.argb(aStrong, 64, 210, 232), Color.argb(aMid, 120, 180, 255), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.RAINBOW_PRISM -> {
                paint.shader = LinearGradient(
                    0f, 0f, w, h * 0.85f,
                    intArrayOf(
                        Color.argb(aMid, 255, 98, 130),
                        Color.argb(aStrong, 255, 202, 86),
                        Color.argb(aMid, 96, 224, 188),
                        Color.argb(aMid, 136, 148, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.25f, 0.50f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.AMBER_CORNER -> {
                paint.shader = RadialGradient(
                    w * 0.06f, h * 0.94f, max(w, h) * 0.82f,
                    intArrayOf(Color.argb(aStrong, 255, 190, 74), Color.argb(aMid, 232, 118, 36), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.42f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.CRIMSON_BURN -> {
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.48f, 0f,
                    intArrayOf(Color.argb(aStrong, 238, 46, 56), Color.argb(aMid, 255, 112, 54), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.GOLDEN_RAY -> {
                paint.shader = LinearGradient(
                    w * 0.08f, 0f, w * 0.78f, h,
                    intArrayOf(Color.TRANSPARENT, Color.argb(aMid, 255, 222, 118), Color.argb(aStrong, 255, 196, 80), Color.TRANSPARENT),
                    floatArrayOf(0.08f, 0.36f, 0.52f, 0.85f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.ROSE_HALATION -> {
                paint.shader = RadialGradient(
                    w * 0.5f, h * 0.08f, max(w, h) * 0.72f,
                    intArrayOf(Color.argb(aStrong, 255, 118, 162), Color.argb(aMid, 245, 178, 198), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.DOUBLE_EDGE -> {
                paint.shader = LinearGradient(
                    0f, 0f, w * 0.38f, 0f,
                    intArrayOf(Color.argb(aStrong, 255, 98, 42), Color.argb(aMid, 255, 172, 76), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = LinearGradient(
                    w, h, w * 0.62f, h * 0.4f,
                    intArrayOf(Color.argb(aStrong, 255, 84, 128), Color.argb(aMid, 255, 196, 110), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.EMERALD_WASH -> {
                paint.shader = LinearGradient(
                    0f, h * 0.8f, w * 0.75f, h * 0.1f,
                    intArrayOf(Color.argb(aStrong, 64, 212, 186), Color.argb(aMid, 128, 224, 178), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.VINTAGE_STRIPE -> {
                paint.shader = LinearGradient(
                    0f, h * 0.18f, 0f, h * 0.56f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(aStrong, 218, 92, 34), Color.argb(aMid, 255, 192, 82), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.35f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
            }
            LightLeakStyle.NONE -> Unit
        }
    }

    private fun drawVignette(
        canvas: Canvas,
        w: Float,
        h: Float,
        strength: Float,
        style: VignetteStyle
    ) {
        val cx = w / 2f
        val cy = h / 2f
        val radius = max(w, h) * 0.78f
        val maxAlpha = (strength * 195f).roundToInt().coerceIn(0, 230)
        val midAlpha = (strength * 72f).roundToInt().coerceIn(0, 120)

        when (style) {
            VignetteStyle.CLASSIC_DARK -> {
                val shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(maxAlpha, 10, 8, 6)),
                    floatArrayOf(0f, 0.44f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
            }
            VignetteStyle.WARM_AMBER -> {
                val shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.TRANSPARENT, Color.argb(midAlpha / 2, 118, 58, 18), Color.argb(maxAlpha, 48, 20, 6)),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
            }
            VignetteStyle.SOFT_WHITE -> {
                val shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((strength * 175f).roundToInt(), 250, 244, 234)),
                    floatArrayOf(0f, 0.46f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
            }
            VignetteStyle.COOL_EDGE -> {
                val shader = RadialGradient(
                    cx, cy, radius,
                    intArrayOf(Color.TRANSPARENT, Color.argb(midAlpha / 2, 24, 48, 78), Color.argb(maxAlpha, 10, 22, 40)),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
            }
            VignetteStyle.OVAL_CINEMA -> {
                canvas.save()
                canvas.scale(1f, 0.72f, cx, cy)
                val shader = RadialGradient(
                    cx, cy, max(w, h) * 0.72f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(midAlpha, 12, 10, 14), Color.argb((maxAlpha * 1.1f).roundToInt().coerceIn(0, 240), 6, 5, 8)),
                    floatArrayOf(0f, 0.56f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(-w * 0.25f, -h * 0.4f, w * 1.25f, h * 1.4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
                canvas.restore()
            }
            VignetteStyle.RADIAL_HALO -> {
                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN)
                    shader = RadialGradient(
                        cx, cy, radius * 0.65f,
                        intArrayOf(Color.argb((strength * 64f).roundToInt(), 255, 242, 220), Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, haloPaint)
                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy, radius,
                        intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(maxAlpha, 16, 12, 10)),
                        floatArrayOf(0f, 0.52f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, darkPaint)
            }
        }
    }

    private fun drawDustStyle(canvas: Canvas, w: Float, h: Float, style: DustStyle) {
        if (style == DustStyle.NONE) return
        val rng = Random(8831 + style.ordinal * 97)
        val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val scratchPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (style) {
            DustStyle.FINE_SPECKS -> {
                repeat(44) {
                    speckPaint.color = Color.argb(rng.nextInt(70, 170), 255, 252, 244)
                    canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 2.1f + 0.6f, speckPaint)
                }
                scratchPaint.color = Color.argb(46, 255, 248, 236)
                scratchPaint.strokeWidth = 1.2f
                repeat(4) {
                    val sx = rng.nextFloat() * w
                    val sy = rng.nextFloat() * h
                    canvas.drawLine(sx, sy, sx + rng.nextFloat() * 14f - 7f, sy + rng.nextFloat() * h * 0.18f, scratchPaint)
                }
            }
            DustStyle.VINTAGE_HAIRS -> {
                repeat(28) {
                    speckPaint.color = Color.argb(rng.nextInt(60, 145), 252, 246, 234)
                    canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 1.8f + 0.5f, speckPaint)
                }
                scratchPaint.style = Paint.Style.STROKE
                scratchPaint.strokeWidth = 1.3f
                repeat(16) {
                    scratchPaint.color = Color.argb(rng.nextInt(55, 130), 255, 244, 224)
                    val sx = rng.nextFloat() * w
                    val sy = rng.nextFloat() * h
                    val cx = sx + rng.nextFloat() * 26f - 13f
                    val cy = sy + rng.nextFloat() * 26f - 13f
                    val ex = sx + rng.nextFloat() * 44f - 22f
                    val ey = sy + rng.nextFloat() * 44f - 22f
                    val path = Path().apply {
                        moveTo(sx, sy)
                        quadTo(cx, cy, ex, ey)
                    }
                    canvas.drawPath(path, scratchPaint)
                }
            }
            DustStyle.HEAVY_ARCHIVE -> {
                repeat(105) {
                    speckPaint.color = if (it % 4 == 0) Color.argb(rng.nextInt(70, 140), 28, 22, 18)
                    else Color.argb(rng.nextInt(80, 195), 255, 248, 234)
                    canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 3.0f + 0.7f, speckPaint)
                }
                scratchPaint.color = Color.argb(88, 255, 242, 220)
                scratchPaint.strokeWidth = 1.6f
                repeat(12) {
                    val sx = rng.nextFloat() * w
                    val sy = rng.nextFloat() * h
                    canvas.drawLine(sx, sy, sx + rng.nextFloat() * 22f - 11f, sy + rng.nextFloat() * h * 0.36f, scratchPaint)
                }
            }
            DustStyle.DARKROOM_LINT -> {
                scratchPaint.style = Paint.Style.STROKE
                scratchPaint.strokeCap = Paint.Cap.ROUND
                repeat(22) {
                    scratchPaint.color = Color.argb(rng.nextInt(60, 150), 248, 250, 255)
                    scratchPaint.strokeWidth = rng.nextFloat() * 1.4f + 0.7f
                    val sx = rng.nextFloat() * w
                    val sy = rng.nextFloat() * h
                    val ex = sx + rng.nextFloat() * 36f - 18f
                    val ey = sy + rng.nextFloat() * 36f - 18f
                    canvas.drawLine(sx, sy, ex, ey, scratchPaint)
                }
                repeat(32) {
                    speckPaint.color = Color.argb(rng.nextInt(55, 130), 255, 255, 255)
                    canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 1.9f + 0.6f, speckPaint)
                }
            }
            DustStyle.LIGHT_DUST -> {
                repeat(64) {
                    speckPaint.color = Color.argb(rng.nextInt(80, 200), 255, 252, 246)
                    val radius = rng.nextFloat() * 2.8f + 0.8f
                    canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, radius, speckPaint)
                }
                repeat(10) {
                    speckPaint.color = Color.argb(rng.nextInt(32, 72), 255, 248, 232)
                    canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h, rng.nextFloat() * 6f + 3f, speckPaint)
                }
            }
            DustStyle.NONE -> Unit
        }
    }

    /**
     * Multi-frame Night Mode temporal stacking: averages aligned exposures to cut sensor noise,
     * then applies adaptive low-light luminance recovery and highlight protection.
     */
    fun mergeNightModeStack(frames: List<Bitmap>): Bitmap {
        if (frames.isEmpty()) return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        if (frames.size == 1) return enhanceNightMode(frames.first())
        val base = frames.first()
        val w = base.width
        val h = base.height
        val count = frames.size
        val sumR = IntArray(w * h)
        val sumG = IntArray(w * h)
        val sumB = IntArray(w * h)
        val rowBuf = IntArray(w)

        frames.forEach { frame ->
            val scaled = if (frame.width == w && frame.height == h) frame
            else Bitmap.createScaledBitmap(frame, w, h, true)
            for (y in 0 until h) {
                scaled.getPixels(rowBuf, 0, w, 0, y, w, 1)
                val rowStart = y * w
                for (x in 0 until w) {
                    val p = rowBuf[x]
                    sumR[rowStart + x] += (p ushr 16) and 0xFF
                    sumG[rowStart + x] += (p ushr 8) and 0xFF
                    sumB[rowStart + x] += p and 0xFF
                }
            }
            if (scaled !== frame) scaled.recycle()
        }

        val mergedPixels = IntArray(w * h)
        for (i in mergedPixels.indices) {
            val r = (sumR[i] / count).coerceIn(0, 255)
            val g = (sumG[i] / count).coerceIn(0, 255)
            val b = (sumB[i] / count).coerceIn(0, 255)
            mergedPixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val merged = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        merged.setPixels(mergedPixels, 0, w, 0, 0, w, h)
        return enhanceNightMode(merged).also {
            if (it !== merged) merged.recycle()
        }
    }

    /**
     * Night mode enhancement: measures scene brightness, lifts deep shadows adaptively
     * with highlight roll-off, suppresses low-light shadow noise, and restores edge clarity.
     */
    fun enhanceNightMode(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample average luminance so dark scenes get stronger boost without overexposing bright scenes
        var lumSum = 0.0
        var lumCount = 0
        val step = max(1, (w * h) / 4096)
        var si = 0
        while (si < pixels.size) {
            val p = pixels[si]
            val r = ((p ushr 16) and 0xFF) / 255.0
            val g = ((p ushr 8) and 0xFF) / 255.0
            val b = (p and 0xFF) / 255.0
            lumSum += 0.299 * r + 0.587 * g + 0.114 * b
            lumCount++
            si += step
        }
        val avgLum = (lumSum / max(1, lumCount)).toFloat().coerceIn(0.02f, 0.85f)
        val adaptiveLift = (1.65f - avgLum * 1.3f).coerceIn(0.45f, 1.55f)
        val gamma = (0.72f + avgLum * 0.24f).coerceIn(0.68f, 0.94f)

        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            var r = ((p ushr 16) and 0xFF) / 255f
            var g = ((p ushr 8) and 0xFF) / 255f
            var b = (p and 0xFF) / 255f

            val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 1f)
            val shadowWeight = (1f - lum) * (1f - lum)
            val shadowLift = 1f + shadowWeight * adaptiveLift
            // Soft highlight shoulder prevents lamps/neon from clipping to white
            val gain = if (lum > 0.72f) {
                1f - (lum - 0.72f) * 0.42f
            } else {
                shadowLift
            }
            r = Math.pow((r * gain).coerceIn(0f, 1f).toDouble(), gamma.toDouble()).toFloat()
            g = Math.pow((g * gain).coerceIn(0f, 1f).toDouble(), gamma.toDouble()).toFloat()
            b = Math.pow((b * gain).coerceIn(0f, 1f).toDouble(), gamma.toDouble()).toFloat()

            // Slight black-point anchor + vibrance recovery for crisp night color
            val outLum = 0.299f * r + 0.587f * g + 0.114f * b
            val satBoost = if (outLum < 0.12f) 0.90f else 1.08f
            r = (outLum + (r - outLum) * satBoost).coerceIn(0f, 1f)
            g = (outLum + (g - outLum) * satBoost).coerceIn(0f, 1f)
            b = (outLum + (b - outLum) * satBoost).coerceIn(0f, 1f)

            val nr = (r * 255f).roundToInt().coerceIn(0, 255)
            val ng = (g * 255f).roundToInt().coerceIn(0, 255)
            val nb = (b * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }

        // Fast 3-tap horizontal shadow denoise pass (keeps bright edges crisp)
        val denoised = pixels.copyOf()
        for (y in 0 until h) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = pixels[idx]
                val cr = (c ushr 16) and 0xFF
                val cg = (c ushr 8) and 0xFF
                val cb = c and 0xFF
                val lum = (cr + cg + cb) / 3
                if (lum < 78) {
                    val l = pixels[idx - 1]
                    val rPx = pixels[idx + 1]
                    val nr = (((l ushr 16) and 0xFF) + cr * 2 + ((rPx ushr 16) and 0xFF)) shr 2
                    val ng = (((l ushr 8) and 0xFF) + cg * 2 + ((rPx ushr 8) and 0xFF)) shr 2
                    val nb = ((l and 0xFF) + cb * 2 + (rPx and 0xFF)) shr 2
                    denoised[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(denoised, 0, w, 0, 0, w, h)
        return applySharpness(out, 0.28f)
    }

    /**
     * Ultra Steady Zoom (5x–100x) sharpening and edge clarity pass.
     */
    fun enhanceUltraZoomCapture(source: Bitmap, sharpnessBoost: Float = 0.68f): Bitmap {
        val copy = source.copy(Bitmap.Config.ARGB_8888, true)
        return applySharpness(copy, sharpnessBoost.coerceIn(0.15f, 1f))
    }
}
