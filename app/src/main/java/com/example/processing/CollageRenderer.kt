package com.example.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

enum class CollageTemplate(val label: String, val subtitle: String, val minPhotos: Int, val maxPhotos: Int) {
    GRID_2X2("2×2 Grid", "Classic four-frame square collage", 2, 4),
    PHOTO_STRIP("Film Strip", "Vertical 3-frame photobooth strip", 2, 3),
    CONTACT_SHEET("Contact Sheet", "35mm darkroom proof sheet with indices", 2, 6),
    SCRAPBOOK("Scrapbook", "Tactile tilted Polaroids with tape", 2, 4)
}

object CollageRenderer {

    suspend fun renderCollage(
        context: Context,
        bitmaps: List<Bitmap>,
        template: CollageTemplate,
        title: String = "Memories"
    ): Bitmap = withContext(Dispatchers.Default) {
        when (template) {
            CollageTemplate.GRID_2X2 -> renderGrid2x2(context, bitmaps.take(4), title)
            CollageTemplate.PHOTO_STRIP -> renderPhotoStrip(context, bitmaps.take(3), title)
            CollageTemplate.CONTACT_SHEET -> renderContactSheet(context, bitmaps.take(6), title)
            CollageTemplate.SCRAPBOOK -> renderScrapbook(context, bitmaps.take(4), title)
        }
    }

    private fun renderGrid2x2(context: Context, bmps: List<Bitmap>, title: String): Bitmap {
        val w = 1400
        val h = 1620
        val pad = 48f
        val gap = 28f
        val cellW = (w - pad * 2 - gap) / 2f
        val cellH = cellW * 1.06f

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.parseColor("#FAF6F0"))

        val items = List(4) { bmps[it % bmps.size] }
        items.forEachIndexed { idx, bmp ->
            val col = idx % 2
            val row = idx / 2
            val left = pad + col * (cellW + gap)
            val top = pad + row * (cellH + gap)
            val rect = RectF(left, top, left + cellW, top + cellH)
            drawRoundedCenterCrop(c, bmp, rect, 22f)
        }

        drawTitleFooter(context, c, w.toFloat(), h.toFloat(), title, Color.parseColor("#3B2E26"))
        return out
    }

    private fun renderPhotoStrip(context: Context, bmps: List<Bitmap>, title: String): Bitmap {
        val count = bmps.size.coerceIn(2, 3)
        val w = 860
        val frameW = 740f
        val frameH = 560f
        val gap = 34f
        val topPad = 60f
        val bottomPad = 170f
        val h = (topPad + count * frameH + (count - 1) * gap + bottomPad).toInt()

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.parseColor("#FFFDF9"))

        bmps.forEachIndexed { i, bmp ->
            val top = topPad + i * (frameH + gap)
            val rect = RectF((w - frameW) / 2f, top, (w + frameW) / 2f, top + frameH)
            drawRoundedCenterCrop(c, bmp, rect, 14f)
        }

        drawTitleFooter(context, c, w.toFloat(), h.toFloat(), title, Color.parseColor("#2F2620"))
        return out
    }

    private fun renderContactSheet(context: Context, bmps: List<Bitmap>, title: String): Bitmap {
        val w = 1480
        val h = 1920
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.parseColor("#141413"))

        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6A24C")
            textSize = 32f
            typeface = mono
            letterSpacing = 0.08f
        }
        val dateStr = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        c.drawText("MEMORIESSS 400  •  $title  •  $dateStr", 64f, 92f, headerPaint)

        val cols = 2
        val rows = 3
        val padX = 64f
        val topStart = 148f
        val gapX = 48f
        val gapY = 82f
        val cellW = (w - padX * 2 - gapX) / cols
        val cellH = (h - topStart - 120f - gapY * (rows - 1)) / rows

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E6A24C")
            textSize = 24f
            typeface = mono
        }
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E9E4DB") }

        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val idx = r * cols + col
                val bmp = bmps[idx % bmps.size]
                val left = padX + col * (cellW + gapX)
                val top = topStart + r * (cellH + gapY)
                val rect = RectF(left, top, left + cellW, top + cellH)
                c.drawText("▶ ${String.format(Locale.US, "%02dA", idx + 1)}", left, top - 16f, labelPaint)
                drawRoundedCenterCrop(c, bmp, rect, 6f)
                // Mini sprocket strip underneath each frame
                var hx = left + 10f
                while (hx + 22f < rect.right) {
                    c.drawRoundRect(hx, rect.bottom + 14f, hx + 22f, rect.bottom + 34f, 4f, 4f, holePaint)
                    hx += 52f
                }
            }
        }
        return out
    }

    private fun renderScrapbook(context: Context, bmps: List<Bitmap>, title: String): Bitmap {
        val w = 1400
        val h = 1760
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.drawColor(Color.parseColor("#F1E9DD"))

        // Faint dot-grid paper
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, 120, 96, 76) }
        var dy = 48f
        while (dy < h) {
            var dx = 48f
            while (dx < w) {
                c.drawCircle(dx, dy, 2.5f, dotPaint)
                dx += 52f
            }
            dy += 52f
        }

        val layouts = listOf(
            Triple(390f, 460f, -6f),
            Triple(980f, 520f, 5f),
            Triple(430f, 1140f, 4f),
            Triple(970f, 1190f, -5f)
        )
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFDF8")
            setShadowLayer(26f, 0f, 10f, Color.argb(65, 42, 32, 22))
        }
        val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 232, 206, 178)
        }

        val count = bmps.size.coerceIn(2, 4)
        for (i in 0 until count) {
            val (cx, cy, angle) = layouts[i]
            val bmp = bmps[i]
            c.save()
            c.translate(cx, cy)
            c.rotate(angle)
            val cardW = 540f
            val cardH = 640f
            c.drawRoundRect(-cardW / 2f, -cardH / 2f, cardW / 2f, cardH / 2f, 12f, 12f, cardPaint)
            val photoRect = RectF(-cardW / 2f + 28f, -cardH / 2f + 28f, cardW / 2f - 28f, cardH / 2f - 120f)
            drawRoundedCenterCrop(c, bmp, photoRect, 6f)
            // Masking tape strip
            c.drawRect(-76f, -cardH / 2f - 22f, 76f, -cardH / 2f + 24f, tapePaint)
            c.restore()
        }

        drawTitleFooter(context, c, w.toFloat(), h.toFloat(), title, Color.parseColor("#4A3A2E"))
        return out
    }

    private fun drawRoundedCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF, radius: Float) {
        val scale = max(dst.width() / bmp.width, dst.height() / bmp.height)
        val sw = bmp.width * scale
        val sh = bmp.height * scale
        val left = dst.centerX() - sw / 2f
        val top = dst.centerY() - sh / 2f
        canvas.save()
        val path = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
        canvas.clipPath(path)
        canvas.drawBitmap(bmp, null, RectF(left, top, left + sw, top + sh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    private fun drawTitleFooter(context: Context, canvas: Canvas, w: Float, h: Float, title: String, color: Int) {
        val caveat = ResourcesCompat.getFont(context, R.font.caveat) ?: Typeface.DEFAULT
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = 68f
            typeface = caveat
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title, w / 2f, h - 78f, titlePaint)
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        val mono = ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(150, Color.red(color), Color.green(color), Color.blue(color))
            textSize = 22f
            typeface = mono
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(dateStr.uppercase(), w / 2f, h - 38f, subPaint)
    }
}
