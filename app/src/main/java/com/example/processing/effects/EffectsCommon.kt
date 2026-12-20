package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import com.example.data.model.EffectBlendMode
import com.example.data.model.MaskStroke
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Shared high-performance image processing utilities for Memoriesss v3.0 Aestheticplay.
 * Uses pure Android Bitmap / Canvas / integer ARGB math with zero extra dependencies.
 */
object EffectsCommon {

    fun copyMutable(src: Bitmap): Bitmap =
        src.copy(Bitmap.Config.ARGB_8888, true) ?: Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)

    fun clamp255(v: Int): Int = if (v < 0) 0 else if (v > 255) 255 else v

    fun clamp255(v: Float): Int = clamp255(v.roundToInt())

    fun luminance(r: Int, g: Int, b: Int): Float =
        (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f

    /**
     * Smoothstep helper matching photographic roll-off curves.
     */
    fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (abs(edge1 - edge0) < 1e-5f) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /**
     * Fast separable O(N) sliding-window box blur run [passes] times to approximate Gaussian.
     * Downscales internally only when radius is very large for smooth real-time previews.
     */
    fun fastGaussianBlur(src: Bitmap, radiusPx: Int, passes: Int = 2): Bitmap {
        val r = radiusPx.coerceIn(0, 64)
        if (r == 0 || src.width < 2 || src.height < 2) return copyMutable(src)

        val scale = when {
            r > 24 && max(src.width, src.height) > 640 -> 0.35f
            r > 12 && max(src.width, src.height) > 640 -> 0.5f
            r > 8 && max(src.width, src.height) > 1000 -> 0.6f
            else -> 1f
        }
        val workW = max(2, (src.width * scale).roundToInt())
        val workH = max(2, (src.height * scale).roundToInt())
        val scaledR = max(1, (r * scale).roundToInt())

        val work = if (scale < 0.99f) Bitmap.createScaledBitmap(src, workW, workH, true) else src
        val n = workW * workH
        val pixels = IntArray(n)
        val temp = IntArray(n)
        work.getPixels(pixels, 0, workW, 0, 0, workW, workH)
        if (work !== src && !work.isRecycled) work.recycle()

        repeat(passes.coerceIn(1, 3)) {
            boxBlurHorizontal(pixels, temp, workW, workH, scaledR)
            boxBlurVertical(temp, pixels, workW, workH, scaledR)
        }

        val blurredWork = Bitmap.createBitmap(workW, workH, Bitmap.Config.ARGB_8888)
        blurredWork.setPixels(pixels, 0, workW, 0, 0, workW, workH)
        return if (scale < 0.99f) {
            val up = Bitmap.createScaledBitmap(blurredWork, src.width, src.height, true)
            if (up !== blurredWork && !blurredWork.isRecycled) blurredWork.recycle()
            up
        } else {
            blurredWork
        }
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val diam = radius * 2 + 1
        for (y in 0 until h) {
            val rowOff = y * w
            var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
            for (i in -radius..radius) {
                val p = src[rowOff + i.coerceIn(0, w - 1)]
                aSum += (p ushr 24) and 0xFF
                rSum += (p ushr 16) and 0xFF
                gSum += (p ushr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (x in 0 until w) {
                dst[rowOff + x] =
                    ((aSum / diam) shl 24) or
                        ((rSum / diam) shl 16) or
                        ((gSum / diam) shl 8) or
                        (bSum / diam)
                val outX = (x - radius).coerceIn(0, w - 1)
                val inX = (x + radius + 1).coerceIn(0, w - 1)
                val pOut = src[rowOff + outX]
                val pIn = src[rowOff + inX]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val diam = radius * 2 + 1
        for (x in 0 until w) {
            var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
            for (i in -radius..radius) {
                val p = src[i.coerceIn(0, h - 1) * w + x]
                aSum += (p ushr 24) and 0xFF
                rSum += (p ushr 16) and 0xFF
                gSum += (p ushr 8) and 0xFF
                bSum += p and 0xFF
            }
            for (y in 0 until h) {
                dst[y * w + x] =
                    ((aSum / diam) shl 24) or
                        ((rSum / diam) shl 16) or
                        ((gSum / diam) shl 8) or
                        (bSum / diam)
                val outY = (y - radius).coerceIn(0, h - 1)
                val inY = (y + radius + 1).coerceIn(0, h - 1)
                val pOut = src[outY * w + x]
                val pIn = src[inY * w + x]
                aSum += ((pIn ushr 24) and 0xFF) - ((pOut ushr 24) and 0xFF)
                rSum += ((pIn ushr 16) and 0xFF) - ((pOut ushr 16) and 0xFF)
                gSum += ((pIn ushr 8) and 0xFF) - ((pOut ushr 8) and 0xFF)
                bSum += (pIn and 0xFF) - (pOut and 0xFF)
            }
        }
    }

    /**
     * Extracts bright regions above [threshold] (0..1) with soft knee and optional color tint.
     */
    fun extractHighlights(
        src: Bitmap,
        threshold: Float,
        softness: Float = 0.25f,
        tintColor: Int = Color.WHITE,
        tintStrength: Float = 0f,
        boost: Float = 1f
    ): Bitmap {
        val w = src.width
        val h = src.height
        val n = w * h
        val pixels = IntArray(n)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val tr = Color.red(tintColor) / 255f
        val tg = Color.green(tintColor) / 255f
        val tb = Color.blue(tintColor) / 255f
        val tLow = (threshold - softness * 0.45f).coerceIn(0f, 0.96f)
        val tHigh = (threshold + softness * 0.45f + 0.04f).coerceIn(tLow + 0.04f, 1.05f)

        for (i in 0 until n) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val lum = luminance(r, g, b)
            val mask = smoothstep(tLow, tHigh, lum) * boost
            if (mask <= 0.004f) {
                pixels[i] = 0
            } else {
                val nr = lerp(r.toFloat(), r * tr * 1.15f, tintStrength) * mask
                val ng = lerp(g.toFloat(), g * tg * 1.15f, tintStrength) * mask
                val nb = lerp(b.toFloat(), b * tb * 1.15f, tintStrength) * mask
                val na = clamp255(a * mask.coerceAtMost(1f))
                pixels[i] = (na shl 24) or
                    (clamp255(nr) shl 16) or
                    (clamp255(ng) shl 8) or
                    clamp255(nb)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Composites [overlay] onto [base] using exact per-pixel blend math (supports all 7 modes).
     */
    fun blendBitmaps(
        base: Bitmap,
        overlay: Bitmap,
        mode: EffectBlendMode,
        opacity: Float
    ): Bitmap {
        val alpha = opacity.coerceIn(0f, 1f)
        if (alpha <= 0.001f) return copyMutable(base)
        val w = base.width
        val h = base.height
        val ov = if (overlay.width != w || overlay.height != h) {
            Bitmap.createScaledBitmap(overlay, w, h, true)
        } else overlay

        if (mode == EffectBlendMode.NORMAL) {
            val out = copyMutable(base)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                this.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
            }
            Canvas(out).drawBitmap(ov, 0f, 0f, paint)
            if (ov !== overlay && !ov.isRecycled) ov.recycle()
            return out
        }

        val n = w * h
        val bPx = IntArray(n)
        val oPx = IntArray(n)
        base.getPixels(bPx, 0, w, 0, 0, w, h)
        ov.getPixels(oPx, 0, w, 0, 0, w, h)
        if (ov !== overlay && !ov.isRecycled) ov.recycle()

        for (i in 0 until n) {
            val bp = bPx[i]
            val op = oPx[i]
            val oa = ((op ushr 24) and 0xFF) / 255f * alpha
            if (oa <= 0.001f) continue
            val ba = (bp ushr 24) and 0xFF
            val br = ((bp ushr 16) and 0xFF) / 255f
            val bg = ((bp ushr 8) and 0xFF) / 255f
            val bb = (bp and 0xFF) / 255f

            val or = ((op ushr 16) and 0xFF) / 255f
            val og = ((op ushr 8) and 0xFF) / 255f
            val ob = (op and 0xFF) / 255f

            val rr = blendChannel(br, or, mode)
            val rg = blendChannel(bg, og, mode)
            val rb = blendChannel(bb, ob, mode)

            val outR = lerp(br, rr, oa)
            val outG = lerp(bg, rg, oa)
            val outB = lerp(bb, rb, oa)
            bPx[i] = (ba shl 24) or
                (clamp255(outR * 255f) shl 16) or
                (clamp255(outG * 255f) shl 8) or
                clamp255(outB * 255f)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(bPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun blendChannel(b: Float, o: Float, mode: EffectBlendMode): Float = when (mode) {
        EffectBlendMode.NORMAL -> o
        EffectBlendMode.SCREEN -> 1f - (1f - b) * (1f - o)
        EffectBlendMode.MULTIPLY -> b * o
        EffectBlendMode.OVERLAY -> if (b < 0.5f) 2f * b * o else 1f - 2f * (1f - b) * (1f - o)
        EffectBlendMode.LIGHTEN -> max(b, o)
        EffectBlendMode.SOFT_LIGHT -> {
            if (o < 0.5f) b - (1f - 2f * o) * b * (1f - b)
            else b + (2f * o - 1f) * (kotlin.math.sqrt(b.coerceAtLeast(0f)) - b)
        }
        EffectBlendMode.ADD -> min(1f, b + o)
    }

    fun toPorterDuff(mode: EffectBlendMode): PorterDuffXfermode? = when (mode) {
        EffectBlendMode.NORMAL -> null
        EffectBlendMode.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        EffectBlendMode.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        EffectBlendMode.OVERLAY -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
        EffectBlendMode.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        EffectBlendMode.ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
        EffectBlendMode.SOFT_LIGHT -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
    }

    /**
     * Bilinear pixel sampling with clamped edge coordinates.
     */
    fun sampleBilinear(pixels: IntArray, w: Int, h: Int, fx: Float, fy: Float): Int {
        val x = fx.coerceIn(0f, (w - 1).toFloat())
        val y = fy.coerceIn(0f, (h - 1).toFloat())
        val x0 = x.toInt()
        val y0 = y.toInt()
        val x1 = min(w - 1, x0 + 1)
        val y1 = min(h - 1, y0 + 1)
        val dx = x - x0
        val dy = y - y0

        val p00 = pixels[y0 * w + x0]
        val p10 = pixels[y0 * w + x1]
        val p01 = pixels[y1 * w + x0]
        val p11 = pixels[y1 * w + x1]

        fun mix(shift: Int): Int {
            val c00 = (p00 ushr shift) and 0xFF
            val c10 = (p10 ushr shift) and 0xFF
            val c01 = (p01 ushr shift) and 0xFF
            val c11 = (p11 ushr shift) and 0xFF
            val top = c00 + (c10 - c00) * dx
            val bot = c01 + (c11 - c01) * dx
            return clamp255(top + (bot - top) * dy)
        }
        return (mix(24) shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    /**
     * Renders normalized [MaskStroke]s onto an alpha mask bitmap (white = painted subject/keep).
     */
    fun rasterizeMask(w: Int, h: Int, strokes: List<MaskStroke>, featherPx: Float = 12f): Bitmap {
        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(mask)
        val ref = min(w, h).toFloat()
        strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (stroke.radius * ref * 2f).coerceAtLeast(8f)
                color = Color.WHITE
                if (stroke.isErase) {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
            }
            if (stroke.points.size == 1) {
                val (px, py) = stroke.points[0]
                paint.style = Paint.Style.FILL
                canvas.drawCircle(px * w, py * h, paint.strokeWidth * 0.5f, paint)
            } else {
                val path = Path()
                path.moveTo(stroke.points[0].first * w, stroke.points[0].second * h)
                for (i in 1 until stroke.points.size) {
                    path.lineTo(stroke.points[i].first * w, stroke.points[i].second * h)
                }
                canvas.drawPath(path, paint)
            }
        }
        if (featherPx > 1f) {
            val blurred = fastGaussianBlur(mask, featherPx.roundToInt().coerceIn(1, 24), passes = 1)
            mask.recycle()
            return blurred
        }
        return mask
    }

    /**
     * Blends two identically sized bitmaps using a grayscale/alpha mask bitmap:
     * white/opaque mask pixels pick [fg], transparent mask pixels pick [bg].
     */
    fun mixWithMask(bg: Bitmap, fg: Bitmap, mask: Bitmap): Bitmap {
        val w = bg.width
        val h = bg.height
        val n = w * h
        val bgPx = IntArray(n)
        val fgPx = IntArray(n)
        val mPx = IntArray(n)
        bg.getPixels(bgPx, 0, w, 0, 0, w, h)
        fg.getPixels(fgPx, 0, w, 0, 0, w, h)
        mask.getPixels(mPx, 0, w, 0, 0, w, h)

        for (i in 0 until n) {
            val t = ((mPx[i] ushr 24) and 0xFF) / 255f
            if (t <= 0.002f) continue
            val bp = bgPx[i]
            val fp = fgPx[i]
            val a = lerp(((bp ushr 24) and 0xFF).toFloat(), ((fp ushr 24) and 0xFF).toFloat(), t)
            val r = lerp(((bp ushr 16) and 0xFF).toFloat(), ((fp ushr 16) and 0xFF).toFloat(), t)
            val g = lerp(((bp ushr 8) and 0xFF).toFloat(), ((fp ushr 8) and 0xFF).toFloat(), t)
            val b = lerp((bp and 0xFF).toFloat(), (fp and 0xFF).toFloat(), t)
            bgPx[i] = (clamp255(a) shl 24) or (clamp255(r) shl 16) or (clamp255(g) shl 8) or clamp255(b)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(bgPx, 0, w, 0, 0, w, h)
        return out
    }
}
