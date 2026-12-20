package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Genuine pixel & multi-sample renderers for all 9 Motion & Blur Effects.
 */
object MotionBlurEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.MOTION_BLUR -> renderMotionBlur(src, item)
        EffectType.RADIAL_BLUR -> renderRadialBlur(src, item)
        EffectType.ZOOM_BLUR -> renderZoomBlur(src, item)
        EffectType.GAUSSIAN_BLUR -> renderGaussianBlur(src, item)
        EffectType.LENS_BLUR -> renderLensBlur(src, item)
        EffectType.TILT_SHIFT_BLUR -> renderTiltShiftBlur(src, item)
        EffectType.BACKGROUND_BLUR -> renderBackgroundBlur(src, item)
        EffectType.GHOST_TRAIL -> renderGhostTrail(src, item)
        EffectType.DIRECTIONAL_BLUR -> renderDirectionalBlur(src, item)
        else -> EffectsCommon.copyMutable(src)
    }

    private fun renderMotionBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val angleRad = item.param("angle") * PI.toFloat() * 2f
        val distance = (item.param("distance") * min(src.width, src.height) * 0.08f).coerceAtLeast(2f)
        return directionalStreak(src, cos(angleRad) * distance, sin(angleRad) * distance, samples = 13)
    }

    private fun renderDirectionalBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val dist = (item.param("distance") * min(src.width, src.height) * 0.09f).coerceAtLeast(2f)
        val (dx, dy) = when (item.intParam("axis")) {
            0 -> dist to 0f
            1 -> 0f to dist
            2 -> dist * 0.707f to -dist * 0.707f
            else -> dist * 0.707f to dist * 0.707f
        }
        return directionalStreak(src, dx, dy, samples = 13)
    }

    private fun directionalStreak(src: Bitmap, dx: Float, dy: Float, samples: Int): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        val half = (samples - 1) * 0.5f

        for (y in 0 until h) {
            for (x in 0 until w) {
                var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
                for (i in 0 until samples) {
                    val t = (i - half) / half.coerceAtLeast(1f)
                    val p = EffectsCommon.sampleBilinear(sPx, w, h, x + dx * t, y + dy * t)
                    aSum += (p ushr 24) and 0xFF
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                dPx[y * w + x] =
                    ((aSum / samples) shl 24) or
                        ((rSum / samples) shl 16) or
                        ((gSum / samples) shl 8) or
                        (bSum / samples)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderRadialBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val spinRad = (0.04f + item.param("spin") * 0.42f)
        val cx = item.param("centerX") * w
        val cy = item.param("centerY") * h
        val samples = 11
        val half = (samples - 1) * 0.5f

        for (y in 0 until h) {
            val dy = y - cy
            for (x in 0 until w) {
                val dx = x - cx
                var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
                for (i in 0 until samples) {
                    val ang = ((i - half) / half) * spinRad
                    val ca = cos(ang)
                    val sa = sin(ang)
                    val sx = cx + dx * ca - dy * sa
                    val sy = cy + dx * sa + dy * ca
                    val p = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
                    aSum += (p ushr 24) and 0xFF
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                dPx[y * w + x] =
                    ((aSum / samples) shl 24) or
                        ((rSum / samples) shl 16) or
                        ((gSum / samples) shl 8) or
                        (bSum / samples)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderZoomBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val inward = item.intParam("direction") == 1
        val strength = 0.04f + item.param("strength") * 0.28f
        val cx = item.param("centerX") * w
        val cy = item.param("centerY") * h
        val samples = 11

        for (y in 0 until h) {
            val dy = y - cy
            for (x in 0 until w) {
                val dx = x - cx
                var aSum = 0; var rSum = 0; var gSum = 0; var bSum = 0
                for (i in 0 until samples) {
                    val t = i.toFloat() / (samples - 1)
                    val scale = if (inward) 1f + t * strength else 1f - t * strength
                    val sx = cx + dx * scale
                    val sy = cy + dy * scale
                    val p = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
                    aSum += (p ushr 24) and 0xFF
                    rSum += (p ushr 16) and 0xFF
                    gSum += (p ushr 8) and 0xFF
                    bSum += p and 0xFF
                }
                dPx[y * w + x] =
                    ((aSum / samples) shl 24) or
                        ((rSum / samples) shl 16) or
                        ((gSum / samples) shl 8) or
                        (bSum / samples)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderGaussianBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val radius = max(1, (item.param("radius") * min(src.width, src.height) * 0.055f).roundToInt())
        return EffectsCommon.fastGaussianBlur(src, radius, passes = 3)
    }

    private fun renderLensBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val minDim = min(src.width, src.height).toFloat()
        val radius = max(2, (item.param("radius") * minDim * 0.036f).roundToInt())
        val bokeh = item.param("bokeh")
        val threshold = 0.42f + item.param("threshold") * 0.50f

        val blurred = EffectsCommon.fastGaussianBlur(src, radius, passes = 2)
        if (bokeh <= 0.05f) return blurred

        val hi = EffectsCommon.extractHighlights(
            src = src,
            threshold = threshold,
            softness = 0.22f,
            boost = 0.9f + bokeh * 0.9f
        )
        val bokehGlow = EffectsCommon.fastGaussianBlur(hi, max(2, (radius * 1.15f).roundToInt()), passes = 1)
        hi.recycle()

        val out = EffectsCommon.blendBitmaps(
            blurred,
            bokehGlow,
            com.example.data.model.EffectBlendMode.SCREEN,
            bokeh * 0.65f
        )
        blurred.recycle()
        bokehGlow.recycle()
        return out
    }

    private fun renderTiltShiftBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val mode = item.intParam("mode") // 0 Horizontal, 1 Vertical, 2 Circular
        val pos = item.param("position")
        val width = 0.08f + item.param("width") * 0.48f
        val blurPx = max(2, (item.param("blur") * min(src.width, src.height) * 0.038f).roundToInt())
        val softness = 0.08f + item.param("softness") * 0.45f
        return OpticalEffectsRenderer.applySelectiveFocusBlur(
            src = src,
            blurPx = blurPx,
            radial = mode == 2,
            pos = pos,
            bandWidth = width,
            softness = softness,
            angleRad = if (mode == 1) (PI * 0.5).toFloat() else 0f
        )
    }

    private fun renderBackgroundBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val mode = item.intParam("mode") // 0 Auto Center, 1 Manual Mask, 2 Edge Soft
        val blurPx = max(2, (item.param("blur") * min(w, h) * 0.042f).roundToInt())
        val radius = 0.16f + item.param("subjectSize") * 0.48f
        val edge = 0.06f + item.param("edge") * 0.35f
        val cx = item.param("centerX")
        val cy = item.param("centerY")

        val blurredBg = EffectsCommon.fastGaussianBlur(src, blurPx, passes = 2)
        val result = if (mode == 1 && item.maskStrokes.isNotEmpty()) {
            val mask = EffectsCommon.rasterizeMask(
                w = w,
                h = h,
                strokes = item.maskStrokes,
                featherPx = (edge * min(w, h) * 0.06f).coerceIn(2f, 24f)
            )
            val mixed = EffectsCommon.mixWithMask(blurredBg, src, mask)
            mask.recycle()
            mixed
        } else {
            // Auto center subject ellipse or edge-soft depth isolation
            val n = w * h
            val bgPx = IntArray(n)
            val fgPx = IntArray(n)
            blurredBg.getPixels(bgPx, 0, w, 0, 0, w, h)
            src.getPixels(fgPx, 0, w, 0, 0, w, h)
            val aspect = w.toFloat() / h.coerceAtLeast(1)
            for (y in 0 until h) {
                val ny = y.toFloat() / h
                for (x in 0 until w) {
                    val nx = x.toFloat() / w
                    val dx = (nx - cx) * (if (mode == 2) 1.0f else aspect * 1.15f)
                    val dy = (ny - cy) * (if (mode == 2) 1.0f else 0.92f)
                    val dist = hypot(dx, dy)
                    val keep = 1f - EffectsCommon.smoothstep(radius, radius + edge, dist)
                    if (keep <= 0.002f) continue
                    val idx = y * w + x
                    val bp = bgPx[idx]
                    val fp = fgPx[idx]
                    val a = (fp ushr 24) and 0xFF
                    val r = EffectsCommon.lerp(((bp ushr 16) and 0xFF).toFloat(), ((fp ushr 16) and 0xFF).toFloat(), keep)
                    val g = EffectsCommon.lerp(((bp ushr 8) and 0xFF).toFloat(), ((fp ushr 8) and 0xFF).toFloat(), keep)
                    val b = EffectsCommon.lerp((bp and 0xFF).toFloat(), (fp and 0xFF).toFloat(), keep)
                    bgPx[idx] = (a shl 24) or
                        (EffectsCommon.clamp255(r) shl 16) or
                        (EffectsCommon.clamp255(g) shl 8) or
                        EffectsCommon.clamp255(b)
                }
            }
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(bgPx, 0, w, 0, 0, w, h)
            out
        }
        blurredBg.recycle()
        return result
    }

    private fun renderGhostTrail(src: Bitmap, item: EffectStackItem): Bitmap {
        val copies = (2 + (item.param("copies") * 6f).roundToInt()).coerceIn(2, 8)
        val dist = item.param("distance") * min(src.width, src.height) * 0.06f
        val angleRad = item.param("angle") * 2f * PI.toFloat()
        val decay = 0.42f + item.param("decay") * 0.48f

        val trailLayer = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(trailLayer)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        var alpha = 0.65f
        for (i in 1..copies) {
            val dx = cos(angleRad) * dist * i * 0.45f
            val dy = sin(angleRad) * dist * i * 0.45f
            paint.alpha = (alpha * 255f).roundToInt().coerceIn(10, 200)
            canvas.drawBitmap(src, dx, dy, paint)
            alpha *= decay
        }
        val out = EffectsCommon.blendBitmaps(src, trailLayer, item.blendMode, 0.78f)
        trailLayer.recycle()
        return out
    }
}
