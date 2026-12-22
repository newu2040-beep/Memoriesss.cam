package com.example.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AspectRatioOption
import com.example.data.model.CaptionFontOption
import com.example.data.model.LightLeakStyle
import com.example.data.model.PhotoAdjustments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

enum class PhotoBoothLayout(val label: String, val shotCount: Int, val isGrid: Boolean) {
    STRIP_4("4-Cut Strip", 4, false),
    GRID_2X2("2×2 Grid", 4, true),
    STRIP_3("3-Shot Strip", 3, false),
    DUO_2("2-Shot Duo", 2, false)
}

enum class BoothPaperTheme(
    val label: String,
    val bgHex: Long,
    val textHex: Long,
    val hasSprockets: Boolean = false,
    val hasGoldRim: Boolean = false,
    val hasChecks: Boolean = false
) {
    CREAM("Cream", 0xFFFFFDF8, 0xFF2F2620),
    LINEN("Linen", 0xFFF2E8D8, 0xFF4A3B2D),
    NOIR("Noir", 0xFF18181B, 0xFFECEAE6),
    BLUSH("Blush", 0xFFFAE4EC, 0xFF6B3E4E, hasChecks = true),
    MATCHA("Matcha", 0xFFE6EFE4, 0xFF2D4230),
    FILM("35mm", 0xFF1B1A18, 0xFFE6A24C, hasSprockets = true),
    GOLD("Gold", 0xFFF5E6C0, 0xFF4B3614, hasGoldRim = true)
}

data class PhotoBoothOptions(
    val layout: PhotoBoothLayout = PhotoBoothLayout.STRIP_4,
    val slotAspectRatio: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val paperTheme: BoothPaperTheme = BoothPaperTheme.CREAM,
    val spacingScale: Float = 1f,          // 0.6f..1.5f
    val cornerRadiusRatio: Float = 0.03f,  // 0f..0.08f
    val title: String = "memoriesss",
    val locationLabel: String = "",
    val showDate: Boolean = true,
    val showNumbers: Boolean = true,
    val captionFontId: String = CaptionFontOption.HANDWRITTEN.id,
    val filterId: String = "kodak_gold",
    val filterIntensity: Float = 0.85f,
    val lightLeakStyleId: String = LightLeakStyle.NONE.id,
    val exposure: Float = 0f,
    val brightness: Float = 0f,
    val showDust: Boolean = false
)

object PhotoBoothRenderer {

    suspend fun renderStrip(
        context: Context,
        sourceBitmaps: List<Bitmap>,
        options: PhotoBoothOptions,
        dateLabel: String,
        targetWidthPx: Int = 1440
    ): Bitmap = withContext(Dispatchers.Default) {
        require(sourceBitmaps.isNotEmpty()) { "Need at least one photo for Photo Booth." }

        val adj = PhotoAdjustments(
            filterId = options.filterId,
            filterIntensity = options.filterIntensity,
            lightLeakStyleId = options.lightLeakStyleId,
            exposure = options.exposure,
            brightness = options.brightness,
            showDustOverlay = options.showDust
        )

        val shotDim = if (options.layout.isGrid) (targetWidthPx / 2).coerceAtLeast(480)
        else targetWidthPx.coerceAtLeast(640)

        val processedShots = sourceBitmaps.take(options.layout.shotCount).map { raw ->
            ImageProcessor.processPhoto(raw, adj, maxDimension = shotDim)
        }
        val shots = List(options.layout.shotCount) { idx -> processedShots[idx % processedShots.size] }

        val ratio = options.slotAspectRatio.ratio.coerceIn(0.45f, 2.35f)
        val scale = options.spacingScale.coerceIn(0.6f, 1.5f)
        val theme = options.paperTheme

        val outW: Int
        val outH: Int
        val rects = mutableListOf<RectF>()
        val sidePad: Float
        val topPad: Float
        val bottomPad: Float

        if (options.layout.isGrid) {
            // 2×2 Grid
            outW = targetWidthPx
            sidePad = (outW * (0.055f * scale + if (theme.hasSprockets) 0.045f else 0f))
            val gap = outW * 0.030f * scale
            topPad = outW * 0.055f * scale
            val cellW = (outW - sidePad * 2 - gap) / 2f
            val cellH = cellW / ratio
            bottomPad = outW * 0.14f
            outH = (topPad + cellH * 2 + gap + bottomPad).roundToInt().coerceAtLeast(400)

            for (i in 0 until 4) {
                val r = i / 2
                val col = i % 2
                val left = sidePad + col * (cellW + gap)
                val top = topPad + r * (cellH + gap)
                rects.add(RectF(left, top, left + cellW, top + cellH))
            }
        } else {
            // Classic Vertical Photo Booth Strip (2, 3, or 4 cuts)
            val count = options.layout.shotCount
            // Narrower width for tall strips with square/portrait slots so proportions stay iconic
            val widthBase = if (count >= 4 && ratio < 1f) (targetWidthPx * 0.72f).roundToInt() else targetWidthPx
            outW = widthBase.coerceAtLeast(560)
            sidePad = outW * (0.075f * scale + if (theme.hasSprockets) 0.055f else 0f)
            val gap = outW * 0.040f * scale
            topPad = outW * 0.075f * scale
            val slotW = outW - sidePad * 2
            val slotH = (slotW / ratio).coerceAtMost(outW * 1.45f)
            bottomPad = outW * 0.21f
            outH = (topPad + count * slotH + (count - 1) * gap + bottomPad).roundToInt().coerceAtLeast(400)

            for (i in 0 until count) {
                val top = topPad + i * (slotH + gap)
                rects.add(RectF(sidePad, top, sidePad + slotW, top + slotH))
            }
        }

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(theme.bgHex.toInt())

        // Optional gingham pastel check background
        if (theme.hasChecks) {
            val checkSize = (outW * 0.045f).coerceAtLeast(18f)
            val checkPaint = Paint().apply { color = Color.argb(34, 212, 122, 152) }
            var y = 0f
            var row = 0
            while (y < outH) {
                var x = if (row % 2 == 0) 0f else checkSize
                while (x < outW) {
                    canvas.drawRect(x, y, x + checkSize, y + checkSize, checkPaint)
                    x += checkSize * 2f
                }
                y += checkSize
                row++
            }
        }

        // Optional 35mm film sprocket holes along both vertical edges
        if (theme.hasSprockets) {
            val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ECE8E0") }
            val holeW = (sidePad * 0.40f).coerceAtLeast(12f)
            val holeH = holeW * 1.45f
            val step = holeH * 2.15f
            var sy = topPad * 0.6f
            while (sy + holeH < outH - topPad * 0.5f) {
                val leftX = (sidePad - holeW) * 0.46f
                val rightX = outW - sidePad + (sidePad - holeW) * 0.54f
                canvas.drawRoundRect(leftX, sy, leftX + holeW, sy + holeH, 6f, 6f, holePaint)
                canvas.drawRoundRect(rightX, sy, rightX + holeW, sy + holeH, 6f, 6f, holePaint)
                sy += step
            }
        }

        // Optional gold foil metallic rim
        if (theme.hasGoldRim) {
            val goldStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (outW * 0.018f).coerceIn(8f, 24f)
                shader = LinearGradient(
                    0f, 0f, outW.toFloat(), outH.toFloat(),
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
            val half = goldStroke.strokeWidth / 2f
            canvas.drawRect(half, half, outW - half, outH - half, goldStroke)
        }

        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 255, 255, 255)
            textSize = (outW * 0.026f).coerceIn(14f, 34f)
            typeface = mono
            setShadowLayer(6f, 0f, 1f, Color.argb(140, 0, 0, 0))
        }
        val cornerPx = (outW * options.cornerRadiusRatio).coerceAtLeast(4f)
        val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = Color.argb(30, 0, 0, 0)
        }

        // Draw each cropped slot precisely in its target aspect ratio
        rects.forEachIndexed { idx, rect ->
            val bmp = shots[idx]
            drawCenterCrop(canvas, bmp, rect, cornerPx)
            canvas.drawRoundRect(rect, cornerPx, cornerPx, bevelPaint)
            if (options.showNumbers) {
                canvas.drawText(
                    String.format(Locale.US_TAG, "%02d", idx + 1),
                    rect.left + rect.width() * 0.04f,
                    rect.bottom - rect.height() * 0.06f,
                    numPaint
                )
            }
        }

        // Footer Title & Date / Location
        val textInk = theme.textHex.toInt()
        val footerTop = outH - bottomPad
        val titleTypeface = resolveTypeface(context, CaptionFontOption.fromId(options.captionFontId))
        val titleText = options.title.ifBlank { "memoriesss" }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textInk
            textSize = (outW * if (options.captionFontId == CaptionFontOption.HANDWRITTEN.id) 0.088f else 0.056f)
                .coerceIn(28f, 96f)
            typeface = titleTypeface
            textAlign = Paint.Align.CENTER
        }
        val titleY = footerTop + bottomPad * 0.46f
        canvas.drawText(titleText, outW / 2f, titleY, titlePaint)

        val metaParts = buildList {
            if (options.showDate && dateLabel.isNotBlank()) add(dateLabel)
            if (options.locationLabel.isNotBlank()) add(options.locationLabel)
            add(options.slotAspectRatio.label)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, Color.red(textInk), Color.green(textInk), Color.blue(textInk))
            textSize = (outW * 0.024f).coerceIn(13f, 28f)
            typeface = mono
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(metaParts.joinToString("  ·  ").uppercase(), outW / 2f, footerTop + bottomPad * 0.72f, metaPaint)

        // Subtle perforation line at very bottom of classic vertical strips
        if (!options.layout.isGrid && !theme.hasGoldRim) {
            val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(32, Color.red(textInk), Color.green(textInk), Color.blue(textInk))
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f)
            }
            val ly = outH - 18f
            canvas.drawLine(sidePad, ly, outW - sidePad, ly, dash)
        }

        // Clean up temporary processed bitmaps
        processedShots.forEach { if (it !== out) it.recycle() }
        out
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF, radius: Float) {
        val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
        val sw = bmp.width * scale
        val sh = bmp.height * scale
        val left = dst.centerX() - sw / 2f
        val top = dst.centerY() - sh / 2f
        canvas.save()
        val path = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
        canvas.clipPath(path)
        canvas.drawBitmap(
            bmp,
            null,
            RectF(left, top, left + sw, top + sh),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
        canvas.restore()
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

    private object Locale {
        val US_TAG: java.util.Locale = java.util.Locale.US
    }
}
