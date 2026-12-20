package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Genuine algorithmic renderers for all 13 Creative & Glitch Effects.
 */
object CreativeGlitchEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.DIGITAL_GLITCH -> renderDigitalGlitch(src, item)
        EffectType.RGB_GLITCH -> renderRgbGlitch(src, item)
        EffectType.PIXEL_SORTING -> renderPixelSorting(src, item)
        EffectType.VHS_DISTORTION -> renderVhsDistortion(src, item)
        EffectType.SCANLINES -> renderScanlines(src, item)
        EffectType.DIGITAL_NOISE -> renderDigitalNoise(src, item)
        EffectType.DOUBLE_VISION -> renderDoubleVision(src, item)
        EffectType.COLOR_SEPARATION -> renderColorSeparation(src, item)
        EffectType.MIRROR_REFLECTION -> renderMirrorReflection(src, item)
        EffectType.POSTERIZATION -> renderPosterization(src, item)
        EffectType.DUOTONE_CREATIVE -> renderGraphicDuotone(src, item)
        EffectType.NEGATIVE_INVERSION -> renderNegativeInversion(src, item)
        EffectType.LIQUID_DISTORTION -> renderLiquidDistortion(src, item)
        else -> EffectsCommon.copyMutable(src)
    }

    private fun renderDigitalGlitch(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        System.arraycopy(sPx, 0, dPx, 0, sPx.size)

        val slices = (6 + (item.param("slices") * 26f).roundToInt())
        val maxShift = (w * (0.03f + item.param("shift") * 0.14f)).roundToInt().coerceAtLeast(2)
        val seed = (item.param("seed") * 999f).roundToInt() + item.uid.hashCode()
        val rng = Random(seed)

        for (s in 0 until slices) {
            val y0 = rng.nextInt(h)
            val bandH = rng.nextInt(max(2, h / 28), max(6, h / 10)).coerceAtMost(h - y0)
            val shift = rng.nextInt(-maxShift, maxShift + 1)
            val rShift = rng.nextInt(-maxShift / 2, maxShift / 2 + 1)
            for (y in y0 until (y0 + bandH).coerceAtMost(h)) {
                val row = y * w
                for (x in 0 until w) {
                    val sx = (x + shift + w) % w
                    val rx = (sx + rShift + w) % w
                    val p = sPx[row + sx]
                    val pr = sPx[row + rx]
                    dPx[row + x] = (p and 0xFF000000.toInt()) or
                        (pr and 0x00FF0000) or
                        (p and 0x0000FFFF)
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderRgbGlitch(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val split = max(2, (item.param("split") * w * 0.045f).roundToInt())
        val bands = (4 + (item.param("bands") * 18f).roundToInt())
        val rng = Random((item.param("seed") * 555f).roundToInt() + 17)

        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                val rx = (x + split).coerceIn(0, w - 1)
                val bx = (x - split).coerceIn(0, w - 1)
                val pr = sPx[row + rx]
                val pg = sPx[row + x]
                val pb = sPx[row + bx]
                dPx[row + x] = (pg and 0xFF000000.toInt()) or
                    (pr and 0x00FF0000) or
                    (pg and 0x0000FF00) or
                    (pb and 0x000000FF)
            }
        }
        repeat(bands) {
            val y0 = rng.nextInt(h)
            val bh = rng.nextInt(2, max(4, h / 22)).coerceAtMost(h - y0)
            val extra = rng.nextInt(-split * 3, split * 3 + 1)
            for (y in y0 until y0 + bh) {
                val row = y * w
                for (x in 0 until w) {
                    val rx = (x + extra + w) % w
                    val bx = (x - extra + w) % w
                    val pg = dPx[row + x]
                    dPx[row + x] = (pg and 0xFF000000.toInt()) or
                        (sPx[row + rx] and 0x00FF0000) or
                        (pg and 0x0000FF00) or
                        (sPx[row + bx] and 0x000000FF)
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderPixelSorting(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        val mode = item.intParam("mode") // 0 Brightness, 1 Hue, 2 Saturation
        val vertical = item.intParam("axis") == 1
        val threshold = item.param("threshold")
        val maxRun = max(12, ((0.15f + item.param("length") * 0.85f) * (if (vertical) h else w) * 0.45f).roundToInt())

        fun key(color: Int): Float {
            val r = ((color ushr 16) and 0xFF) / 255f
            val g = ((color ushr 8) and 0xFF) / 255f
            val b = (color and 0xFF) / 255f
            return when (mode) {
                0 -> 0.2126f * r + 0.7152f * g + 0.0722f * b
                1 -> {
                    val mx = max(r, max(g, b))
                    val mn = min(r, min(g, b))
                    val d = mx - mn
                    if (d < 0.001f) 0f
                    else when (mx) {
                        r -> ((g - b) / d + 6f) % 6f / 6f
                        g -> ((b - r) / d + 2f) / 6f
                        else -> ((r - g) / d + 4f) / 6f
                    }
                }
                else -> {
                    val mx = max(r, max(g, b))
                    val mn = min(r, min(g, b))
                    if (mx <= 0.001f) 0f else (mx - mn) / mx
                }
            }
        }

        if (!vertical) {
            for (y in 0 until h) {
                var x = 0
                val row = y * w
                while (x < w) {
                    if (key(px[row + x]) >= threshold) {
                        val start = x
                        while (x < w && x - start < maxRun && key(px[row + x]) >= threshold * 0.82f) x++
                        if (x - start > 2) {
                            val slice = px.copyOfRange(row + start, row + x).sortedBy { key(it) }
                            for (k in slice.indices) px[row + start + k] = slice[k]
                        }
                    } else x++
                }
            }
        } else {
            val colBuf = IntArray(h)
            for (x in 0 until w) {
                for (y in 0 until h) colBuf[y] = px[y * w + x]
                var y = 0
                while (y < h) {
                    if (key(colBuf[y]) >= threshold) {
                        val start = y
                        while (y < h && y - start < maxRun && key(colBuf[y]) >= threshold * 0.82f) y++
                        if (y - start > 2) {
                            val slice = colBuf.copyOfRange(start, y).sortedBy { key(it) }
                            for (k in slice.indices) colBuf[start + k] = slice[k]
                        }
                    } else y++
                }
                for (y2 in 0 until h) px[y2 * w + x] = colBuf[y2]
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderVhsDistortion(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val waveAmp = item.param("wave") * w * 0.028f
        val barStrength = item.param("tracking")
        val barY = (item.param("position") * h).roundToInt()
        val barHalf = max(6, (h * 0.055f).roundToInt())
        val rng = Random(42)

        for (y in 0 until h) {
            val inBar = abs(y - barY) < barHalf
            val distBar = if (inBar) 1f - abs(y - barY).toFloat() / barHalf else 0f
            val shift = (sin(y * 0.09f) * waveAmp +
                if (inBar) (rng.nextFloat() - 0.5f) * barStrength * w * 0.09f * distBar else 0f).roundToInt()
            val row = y * w
            for (x in 0 until w) {
                val sx = (x + shift + w) % w
                var p = sPx[row + sx]
                if (inBar && barStrength > 0.1f) {
                    val staticAmt = (rng.nextFloat() - 0.35f) * distBar * barStrength * 120f
                    val r = EffectsCommon.clamp255(((p ushr 16) and 0xFF) + staticAmt)
                    val g = EffectsCommon.clamp255(((p ushr 8) and 0xFF) + staticAmt)
                    val b = EffectsCommon.clamp255((p and 0xFF) + staticAmt)
                    p = (p and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
                }
                dPx[row + x] = p
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderScanlines(src: Bitmap, item: EffectStackItem): Bitmap {
        val out = EffectsCommon.copyMutable(src)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val step = max(2f, 2f + item.param("spacing") * 9f)
        val dark = (item.param("darkness") * 205f).roundToInt().coerceIn(0, 215)
        val horizontal = item.boolParam("horizontal")

        val paint = Paint().apply {
            color = Color.argb(dark, 0, 0, 0)
            strokeWidth = max(1f, step * 0.42f)
        }
        if (horizontal) {
            var y = 0f
            while (y < h) {
                canvas.drawLine(0f, y, w, y, paint)
                y += step
            }
        } else {
            var x = 0f
            while (x < w) {
                canvas.drawLine(x, 0f, x, h, paint)
                x += step
            }
        }
        return out
    }

    private fun renderDigitalNoise(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val chroma = item.param("chroma")
        val cell = max(1, (1f + item.param("size") * 3f).roundToInt())
        val gw = (w + cell - 1) / cell
        val gh = (h + cell - 1) / cell
        val rng = Random(item.uid.hashCode() + 99)
        val rr = FloatArray(gw * gh) { (rng.nextFloat() - 0.5f) * 140f }
        val gg = FloatArray(gw * gh) { (rng.nextFloat() - 0.5f) * 140f }
        val bb = FloatArray(gw * gh) { (rng.nextFloat() - 0.5f) * 140f }

        for (y in 0 until h) {
            val gy = (y / cell).coerceAtMost(gh - 1)
            for (x in 0 until w) {
                val gx = (x / cell).coerceAtMost(gw - 1)
                val gi = gy * gw + gx
                val idx = y * w + x
                val p = px[idx]
                val a = (p ushr 24) and 0xFF
                val l = (rr[gi] + gg[gi] + bb[gi]) / 3f
                val nr = ((p ushr 16) and 0xFF) + EffectsCommon.lerp(l, rr[gi], chroma)
                val ng = ((p ushr 8) and 0xFF) + EffectsCommon.lerp(l, gg[gi], chroma)
                val nb = (p and 0xFF) + EffectsCommon.lerp(l, bb[gi], chroma)
                px[idx] = (a shl 24) or
                    (EffectsCommon.clamp255(nr) shl 16) or
                    (EffectsCommon.clamp255(ng) shl 8) or
                    EffectsCommon.clamp255(nb)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderDoubleVision(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val dx = (item.param("offsetX") - 0.5f) * w * 0.22f
        val dy = (item.param("offsetY") - 0.5f) * h * 0.22f
        val opacity = item.param("opacity").coerceIn(0.15f, 1f)

        val ghost = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(ghost).drawBitmap(src, dx, dy, Paint(Paint.FILTER_BITMAP_FLAG))
        val out = EffectsCommon.blendBitmaps(src, ghost, item.blendMode, opacity)
        ghost.recycle()
        return out
    }

    private fun renderColorSeparation(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val off = max(2f, item.param("offset") * min(w, h) * 0.045f)
        val ang = item.param("angle") * 2f * PI.toFloat()
        val punch = 1f + item.param("contrast") * 0.45f
        val dx = cos(ang) * off
        val dy = sin(ang) * off

        for (y in 0 until h) {
            for (x in 0 until w) {
                val pC = EffectsCommon.sampleBilinear(sPx, w, h, x - dx, y - dy)
                val pM = sPx[y * w + x]
                val pY = EffectsCommon.sampleBilinear(sPx, w, h, x + dx, y + dy)
                val r = EffectsCommon.clamp255((((pC ushr 16) and 0xFF) - 128f) * punch + 128f)
                val g = EffectsCommon.clamp255((((pM ushr 8) and 0xFF) - 128f) * punch + 128f)
                val b = EffectsCommon.clamp255(((pY and 0xFF) - 128f) * punch + 128f)
                dPx[y * w + x] = (pM and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderMirrorReflection(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val mode = item.intParam("mode") // 0 Horizontal, 1 Vertical, 2 Quad, 3 Water Below
        val split = item.param("split").coerceIn(0.15f, 0.85f)
        val sxAxis = (w * split).roundToInt().coerceIn(1, w - 1)
        val syAxis = (h * split).roundToInt().coerceIn(1, h - 1)

        for (y in 0 until h) {
            for (x in 0 until w) {
                var rx = x; var ry = y
                when (mode) {
                    0 -> if (x >= sxAxis) rx = (2 * sxAxis - x).coerceIn(0, w - 1)
                    1 -> if (y >= syAxis) ry = (2 * syAxis - y).coerceIn(0, h - 1)
                    2 -> {
                        if (x >= sxAxis) rx = (2 * sxAxis - x).coerceIn(0, w - 1)
                        if (y >= syAxis) ry = (2 * syAxis - y).coerceIn(0, h - 1)
                    }
                    else -> {
                        if (y >= syAxis) {
                            ry = (2 * syAxis - y).coerceIn(0, h - 1)
                            val ripple = (sin((y - syAxis) * 0.35f) * 4f).roundToInt()
                            rx = (x + ripple).coerceIn(0, w - 1)
                        }
                    }
                }
                var p = sPx[ry * w + rx]
                if (mode == 3 && y >= syAxis) {
                    // Subtle cool water tint
                    val r = EffectsCommon.clamp255(((p ushr 16) and 0xFF) * 0.84f)
                    val g = EffectsCommon.clamp255(((p ushr 8) and 0xFF) * 0.92f)
                    val b = EffectsCommon.clamp255((p and 0xFF) * 1.04f)
                    p = (p and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
                }
                dPx[y * w + x] = p
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderPosterization(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val levels = (2 + (item.param("levels") * 10f).roundToInt()).coerceIn(2, 12)
        val sat = 0.6f + item.param("saturation") * 1.1f
        val step = 255f / (levels - 1)

        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            var r = ((p ushr 16) and 0xFF).toFloat()
            var g = ((p ushr 8) and 0xFF).toFloat()
            var b = (p and 0xFF).toFloat()
            val l = 0.299f * r + 0.587f * g + 0.114f * b
            r = (l + (r - l) * sat).coerceIn(0f, 255f)
            g = (l + (g - l) * sat).coerceIn(0f, 255f)
            b = (l + (b - l) * sat).coerceIn(0f, 255f)
            val qr = ((r / step).roundToInt() * step)
            val qg = ((g / step).roundToInt() * step)
            val qb = ((b / step).roundToInt() * step)
            px[i] = (a shl 24) or
                (EffectsCommon.clamp255(qr) shl 16) or
                (EffectsCommon.clamp255(qg) shl 8) or
                EffectsCommon.clamp255(qb)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderGraphicDuotone(src: Bitmap, item: EffectStackItem): Bitmap =
        applyDuotone(
            src = src,
            lightColor = item.colorHex.toInt(),
            darkColor = item.secondaryColorHex.toInt(),
            contrast = 0.85f + item.param("contrast") * 0.95f,
            midpoint = item.param("midpoint"),
            strength = 1f
        )

    fun applyDuotone(
        src: Bitmap,
        lightColor: Int,
        darkColor: Int,
        contrast: Float,
        midpoint: Float,
        strength: Float
    ): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val lr = Color.red(lightColor).toFloat()
        val lg = Color.green(lightColor).toFloat()
        val lb = Color.blue(lightColor).toFloat()
        val dr = Color.red(darkColor).toFloat()
        val dg = Color.green(darkColor).toFloat()
        val db = Color.blue(darkColor).toFloat()

        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            val sr = (p ushr 16) and 0xFF
            val sg = (p ushr 8) and 0xFF
            val sb = p and 0xFF
            var lum = EffectsCommon.luminance(sr, sg, sb)
            lum = ((lum - midpoint) * contrast + 0.5f).coerceIn(0f, 1f)
            val nr = EffectsCommon.lerp(dr, lr, lum)
            val ng = EffectsCommon.lerp(dg, lg, lum)
            val nb = EffectsCommon.lerp(db, lb, lum)
            px[i] = (a shl 24) or
                (EffectsCommon.clamp255(EffectsCommon.lerp(sr.toFloat(), nr, strength)) shl 16) or
                (EffectsCommon.clamp255(EffectsCommon.lerp(sg.toFloat(), ng, strength)) shl 8) or
                EffectsCommon.clamp255(EffectsCommon.lerp(sb.toFloat(), nb, strength))
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderNegativeInversion(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val mode = item.intParam("mode") // 0 Full Negative, 1 Luminance, 2 Solarize, 3 R/B Swap
        val thresh = (item.param("threshold") * 255f).roundToInt()

        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            var r = (p ushr 16) and 0xFF
            var g = (p ushr 8) and 0xFF
            var b = p and 0xFF
            when (mode) {
                0 -> { r = 255 - r; g = 255 - g; b = 255 - b }
                1 -> {
                    val l = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt()
                    val inv = 255 - l
                    r = inv; g = inv; b = inv
                }
                2 -> {
                    if (r > thresh) r = 255 - r
                    if (g > thresh) g = 255 - g
                    if (b > thresh) b = 255 - b
                }
                else -> {
                    val tmp = r; r = 255 - b; b = 255 - tmp
                }
            }
            px[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderLiquidDistortion(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val style = item.intParam("style") // 0 Horizontal Wave, 1 Ripple Rings, 2 Turbulence
        val amp = item.param("amplitude") * min(w, h) * 0.045f
        val freq = 2f + item.param("frequency") * 10f
        val phase = item.param("phase") * 2f * PI.toFloat()
        val cx = w * 0.5f; val cy = h * 0.5f

        for (y in 0 until h) {
            val ny = y.toFloat() / h
            for (x in 0 until w) {
                val nx = x.toFloat() / w
                val sx: Float; val sy: Float
                when (style) {
                    0 -> {
                        sx = x + sin(ny * freq * PI.toFloat() + phase) * amp
                        sy = y + cos(nx * freq * 0.6f * PI.toFloat() + phase) * amp * 0.45f
                    }
                    1 -> {
                        val dx = x - cx; val dy = y - cy
                        val dist = hypot(dx, dy)
                        val wave = sin(dist / max(10f, min(w, h).toFloat()) * freq * PI.toFloat() * 1.6f + phase) * amp
                        val norm = dist.coerceAtLeast(1f)
                        sx = x + dx / norm * wave
                        sy = y + dy / norm * wave
                    }
                    else -> {
                        sx = x + sin((nx + ny) * freq * PI.toFloat() + phase) * amp
                        sy = y + cos((nx - ny) * freq * PI.toFloat() + phase) * amp
                    }
                }
                dPx[y * w + x] = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }
}
