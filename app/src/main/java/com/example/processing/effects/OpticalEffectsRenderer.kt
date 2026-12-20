package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Genuine pixel-warping and compositing renderers for all 9 Optical Effects.
 */
object OpticalEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.FISHEYE -> renderFisheye(src, item)
        EffectType.BARREL_DISTORTION -> renderBarrelDistortion(src, item)
        EffectType.CHROMATIC_ABERRATION -> renderChromaticAberration(src, item)
        EffectType.PRISM -> renderPrism(src, item)
        EffectType.KALEIDOSCOPE -> renderKaleidoscope(src, item)
        EffectType.DOUBLE_EXPOSURE -> renderDoubleExposure(src, item)
        EffectType.TILT_SHIFT -> renderTiltShift(src, item)
        EffectType.LENS_DISTORTION -> renderLensDistortion(src, item)
        EffectType.RGB_SPLIT -> renderRgbSplit(src, item)
        else -> EffectsCommon.copyMutable(src)
    }

    private fun renderFisheye(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val circular = item.intParam("mode") == 1
        val strength = 0.25f + item.param("strength") * 1.45f
        val cx = item.param("centerX") * w
        val cy = item.param("centerY") * h
        val baseR = if (circular) min(w, h) * 0.5f else hypot(w * 0.5f, h * 0.5f)
        val lensR = (baseR * (0.45f + item.param("radius") * 0.65f)).coerceAtLeast(10f)
        val edgeStretch = 0.7f + item.param("stretch") * 0.6f
        val drawBorder = item.boolParam("border") || circular

        for (y in 0 until h) {
            val dy = (y - cy) / lensR
            for (x in 0 until w) {
                val dx = (x - cx) / lensR
                val r = hypot(dx, dy)
                val idx = y * w + x
                if (circular && r > 1f) {
                    dPx[idx] = if (drawBorder) Color.BLACK else Color.TRANSPARENT
                    continue
                }
                if (r > 1f && drawBorder && item.boolParam("border")) {
                    dPx[idx] = Color.BLACK
                    continue
                }
                val nr = r.coerceAtLeast(0.0001f)
                val mappedR = nr.pow(strength) * edgeStretch * 0.88f
                val theta = atan2(dy, dx)
                val sx = cx + cos(theta) * mappedR * lensR
                val sy = cy + sin(theta) * mappedR * lensR
                if (sx < 0f || sx >= w || sy < 0f || sy >= h) {
                    dPx[idx] = if (circular) Color.BLACK else EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
                } else {
                    dPx[idx] = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        if (drawBorder && item.boolParam("border")) {
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = min(w, h) * 0.014f
                color = Color.argb(200, 12, 12, 12)
            }
            canvas.drawCircle(cx, cy, lensR, paint)
        }
        return out
    }

    private fun renderBarrelDistortion(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val pincushion = item.intParam("direction") == 1
        val k1 = (if (pincushion) -1f else 1f) * (0.12f + item.param("amount") * 0.78f)
        val k2 = (if (pincushion) -1f else 1f) * item.param("edge") * 0.35f
        val cx = item.param("centerX") * w
        val cy = item.param("centerY") * h
        val norm = max(w, h) * 0.5f

        for (y in 0 until h) {
            val ny = (y - cy) / norm
            for (x in 0 until w) {
                val nx = (x - cx) / norm
                val r2 = nx * nx + ny * ny
                val factor = (1f + k1 * r2 + k2 * r2 * r2).coerceIn(0.25f, 3.0f)
                val sx = cx + nx * factor * norm
                val sy = cy + ny * factor * norm
                dPx[y * w + x] = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderChromaticAberration(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val redAmt = (item.param("red") - 0.1f) * 2.2f
        val blueAmt = (item.param("blue") - 0.1f) * 2.2f
        val distScale = max(1f, (0.004f + item.param("distance") * 0.022f) * max(w, h))
        val dir = item.intParam("direction") // 0 Radial, 1 Horizontal, 2 Vertical, 3 Diagonal
        val cx = w * 0.5f
        val cy = h * 0.5f

        for (y in 0 until h) {
            for (x in 0 until w) {
                val dxR: Float; val dyR: Float; val dxB: Float; val dyB: Float
                when (dir) {
                    1 -> {
                        dxR = distScale * redAmt; dyR = 0f
                        dxB = -distScale * blueAmt; dyB = 0f
                    }
                    2 -> {
                        dxR = 0f; dyR = distScale * redAmt
                        dxB = 0f; dyB = -distScale * blueAmt
                    }
                    3 -> {
                        dxR = distScale * redAmt * 0.7f; dyR = distScale * redAmt * 0.7f
                        dxB = -distScale * blueAmt * 0.7f; dyB = -distScale * blueAmt * 0.7f
                    }
                    else -> {
                        val nx = (x - cx) / cx.coerceAtLeast(1f)
                        val ny = (y - cy) / cy.coerceAtLeast(1f)
                        dxR = nx * distScale * redAmt
                        dyR = ny * distScale * redAmt
                        dxB = -nx * distScale * blueAmt
                        dyB = -ny * distScale * blueAmt
                    }
                }
                val pG = sPx[y * w + x]
                val pR = EffectsCommon.sampleBilinear(sPx, w, h, x + dxR, y + dyR)
                val pB = EffectsCommon.sampleBilinear(sPx, w, h, x + dxB, y + dyB)
                val a = (pG ushr 24) and 0xFF
                dPx[y * w + x] = (a shl 24) or
                    (((pR ushr 16) and 0xFF) shl 16) or
                    (((pG ushr 8) and 0xFF) shl 8) or
                    (pB and 0xFF)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderPrism(src: Bitmap, item: EffectStackItem): Bitmap {
        val style = item.intParam("style")
        val sep = item.param("separation")
        val pos = item.param("position")
        val alpha = 0.28f + item.param("transparency") * 0.65f
        val angleRad = (item.param("angle") - 0.5f) * PI.toFloat()

        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)
        val minDim = min(w, h).toFloat()
        val shift = minDim * (0.04f + sep * 0.14f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val copies = when (style) {
            0 -> 2
            1 -> 3
            2 -> 4
            else -> 5
        }
        for (i in 1..copies) {
            val dx = cos(angleRad) * shift * i * 0.6f + (pos - 0.5f) * w * 0.18f
            val dy = sin(angleRad) * shift * i * 0.6f
            paint.alpha = (255f * (alpha / i.toFloat().pow(0.75f))).roundToInt().coerceIn(20, 180)
            canvas.save()
            canvas.translate(dx, dy)
            if (style == 3) canvas.rotate((i - 2) * 3.5f, w * 0.5f, h * 0.5f)
            canvas.drawBitmap(src, 0f, 0f, paint)
            canvas.restore()
        }

        // Spectral rainbow sheen overlay
        val spectrum = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                w * pos, 0f, w * (pos + 0.45f), h.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((alpha * 115).roundToInt(), 255, 70, 120),
                    Color.argb((alpha * 115).roundToInt(), 255, 220, 75),
                    Color.argb((alpha * 115).roundToInt(), 75, 225, 255),
                    Color.argb((alpha * 95).roundToInt(), 170, 95, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.25f, 0.48f, 0.68f, 0.85f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.rotate(Math.toDegrees(angleRad.toDouble()).toFloat(), w * 0.5f, h * 0.5f)
        canvas.drawRect(-w * 0.3f, -h * 0.3f, w * 1.3f, h * 1.3f, spectrum)
        canvas.restore()

        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, alpha)
        overlay.recycle()
        return out
    }

    private fun renderKaleidoscope(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val segments = (4 + (item.param("segments") * 12f).roundToInt()).coerceIn(3, 18)
        val sector = (2.0 * PI / segments).toFloat()
        val rot = item.param("rotation") * 2f * PI.toFloat()
        val cx = item.param("centerX") * w
        val cy = item.param("centerY") * h
        val mode = item.intParam("symmetry") // 0 Mirror, 1 Repeat, 2 Flip Alt
        val zoom = 0.65f + item.param("zoom") * 1.25f

        for (y in 0 until h) {
            val dy = y - cy
            for (x in 0 until w) {
                val dx = x - cx
                val r = hypot(dx, dy) / zoom
                var theta = atan2(dy, dx) + rot
                while (theta < 0f) theta += (2.0 * PI).toFloat()
                val segIndex = (theta / sector).toInt()
                var local = theta - segIndex * sector
                when (mode) {
                    0 -> if (local > sector * 0.5f) local = sector - local
                    2 -> if (segIndex % 2 == 1) local = sector - local
                }
                val sx = cx + cos(local) * r
                val sy = cy + sin(local) * r
                dPx[y * w + x] = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderDoubleExposure(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val path = item.secondaryImagePath
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val secondBmp = if (path.isNotBlank()) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            val maxDim = max(w, h).coerceAtLeast(1)
            while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim * 2) sample *= 2
            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        } else null

        val sourceToComposite = secondBmp ?: src
        val userScale = (0.4f + item.param("scale") * 1.4f)
        val baseScale = max(w.toFloat() / sourceToComposite.width, h.toFloat() / sourceToComposite.height)
        val scale = if (secondBmp != null) baseScale * userScale else userScale * 1.08f
        val offsetX = (item.param("offsetX") - 0.5f) * w * 0.9f
        val offsetY = (item.param("offsetY") - 0.5f) * h * 0.9f
        val rotDeg = (item.param("rotation") - 0.5f) * 180f + if (secondBmp == null) 4f else 0f

        val m = Matrix().apply {
            postTranslate(-sourceToComposite.width * 0.5f, -sourceToComposite.height * 0.5f)
            postScale(scale, scale)
            postRotate(rotDeg)
            postTranslate(w * 0.5f + offsetX, h * 0.5f + offsetY)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(sourceToComposite, m, paint)
        if (secondBmp != null && !secondBmp.isRecycled) secondBmp.recycle()

        // Apply optional manual erase mask strokes
        val finalOverlay = if (item.maskStrokes.isNotEmpty()) {
            val eraseMask = EffectsCommon.rasterizeMask(w, h, item.maskStrokes, featherPx = 14f)
            val masked = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val n = w * h
            val oPx = IntArray(n)
            val mPx = IntArray(n)
            overlay.getPixels(oPx, 0, w, 0, 0, w, h)
            eraseMask.getPixels(mPx, 0, w, 0, 0, w, h)
            eraseMask.recycle()
            for (i in 0 until n) {
                val keep = 1f - (((mPx[i] ushr 24) and 0xFF) / 255f)
                val p = oPx[i]
                val a = (((p ushr 24) and 0xFF) * keep).roundToInt().coerceIn(0, 255)
                oPx[i] = (a shl 24) or (p and 0x00FFFFFF)
            }
            masked.setPixels(oPx, 0, w, 0, 0, w, h)
            overlay.recycle()
            masked
        } else {
            overlay
        }

        val out = EffectsCommon.blendBitmaps(src, finalOverlay, item.blendMode, 0.72f)
        finalOverlay.recycle()
        return out
    }

    private fun renderTiltShift(src: Bitmap, item: EffectStackItem): Bitmap {
        val radial = item.intParam("mode") == 1
        val pos = item.param("position")
        val width = 0.08f + item.param("width") * 0.48f
        val blurPx = max(2, (item.param("blur") * min(src.width, src.height) * 0.032f).roundToInt())
        val softness = 0.08f + item.param("softness") * 0.42f
        val angleRad = (item.param("angle") - 0.5f) * PI.toFloat()

        return applySelectiveFocusBlur(
            src = src,
            blurPx = blurPx,
            radial = radial,
            pos = pos,
            bandWidth = width,
            softness = softness,
            angleRad = angleRad
        )
    }

    fun applySelectiveFocusBlur(
        src: Bitmap,
        blurPx: Int,
        radial: Boolean,
        pos: Float,
        bandWidth: Float,
        softness: Float,
        angleRad: Float = 0f
    ): Bitmap {
        val blurred = EffectsCommon.fastGaussianBlur(src, blurPx, passes = 2)
        val w = src.width
        val h = src.height
        val n = w * h
        val sPx = IntArray(n)
        val bPx = IntArray(n)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        blurred.getPixels(bPx, 0, w, 0, 0, w, h)
        blurred.recycle()

        val ca = cos(angleRad)
        val sa = sin(angleRad)
        val halfBand = bandWidth * 0.5f

        for (y in 0 until h) {
            val ny = y.toFloat() / h
            for (x in 0 until w) {
                val nx = x.toFloat() / w
                val dist = if (radial) {
                    hypot(nx - 0.5f, ny - pos) * 1.4f
                } else {
                    val rx = nx - 0.5f
                    val ry = ny - pos
                    abs(-rx * sa + ry * ca)
                }
                val t = EffectsCommon.smoothstep(halfBand, halfBand + softness, dist)
                if (t <= 0.002f) continue
                val idx = y * w + x
                val sp = sPx[idx]
                val bp = bPx[idx]
                val a = (sp ushr 24) and 0xFF
                val r = EffectsCommon.lerp(((sp ushr 16) and 0xFF).toFloat(), ((bp ushr 16) and 0xFF).toFloat(), t)
                val g = EffectsCommon.lerp(((sp ushr 8) and 0xFF).toFloat(), ((bp ushr 8) and 0xFF).toFloat(), t)
                val b = EffectsCommon.lerp((sp and 0xFF).toFloat(), (bp and 0xFF).toFloat(), t)
                sPx[idx] = (a shl 24) or
                    (EffectsCommon.clamp255(r) shl 16) or
                    (EffectsCommon.clamp255(g) shl 8) or
                    EffectsCommon.clamp255(b)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(sPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderLensDistortion(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val style = item.intParam("style") // 0 Anamorphic, 1 Swirl, 2 Pinch, 3 Wave, 4 Bulge
        val strength = item.param("strength")
        val scale = 0.6f + item.param("scale") * 1.1f
        val cx = item.param("centerX") * w
        val cy = item.param("centerY") * h
        val norm = min(w, h) * 0.5f

        for (y in 0 until h) {
            val dy = y - cy
            for (x in 0 until w) {
                val dx = x - cx
                val r = hypot(dx, dy) / norm
                var sx = x.toFloat()
                var sy = y.toFloat()
                when (style) {
                    0 -> {
                        // Anamorphic squeeze / stretch
                        sx = cx + (dx / (0.85f + strength * 0.4f)) * scale
                        sy = cy + (dy * (0.95f + strength * 0.16f)) / scale
                    }
                    1 -> {
                        // Swirl
                        val amount = (1f - r.coerceAtMost(1.35f) / 1.35f) * strength * 2.2f
                        val ang = atan2(dy, dx) + amount
                        val rad = r * norm / scale
                        sx = cx + cos(ang) * rad
                        sy = cy + sin(ang) * rad
                    }
                    2 -> {
                        // Pinch
                        val factor = if (r < 1.1f) r.pow(0.45f + strength * 0.65f) else r
                        val ang = atan2(dy, dx)
                        sx = cx + cos(ang) * factor * norm * (1f / scale.coerceAtLeast(0.5f))
                        sy = cy + sin(ang) * factor * norm * (1f / scale.coerceAtLeast(0.5f))
                    }
                    3 -> {
                        // Lens wave
                        sx = x + sin((y.toFloat() / h) * PI * 4.0 * scale).toFloat() * norm * strength * 0.08f
                        sy = y + cos((x.toFloat() / w) * PI * 4.0 * scale).toFloat() * norm * strength * 0.05f
                    }
                    else -> {
                        // Bulge
                        val factor = if (r < 1.0f) r.pow(1.0f + strength * 0.9f) else r
                        val ang = atan2(dy, dx)
                        sx = cx + cos(ang) * factor * norm
                        sy = cy + sin(ang) * factor * norm
                    }
                }
                dPx[y * w + x] = EffectsCommon.sampleBilinear(sPx, w, h, sx, sy)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderRgbSplit(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)

        val maxShift = max(w, h) * 0.05f
        val rX = (item.param("rX") - 0.5f) * 2f * maxShift
        val rY = (item.param("rY") - 0.5f) * 2f * maxShift
        val gX = (item.param("gX") - 0.5f) * 2f * maxShift
        val gY = (item.param("gY") - 0.5f) * 2f * maxShift
        val bX = (item.param("bX") - 0.5f) * 2f * maxShift
        val bY = (item.param("bY") - 0.5f) * 2f * maxShift

        for (y in 0 until h) {
            for (x in 0 until w) {
                val pR = EffectsCommon.sampleBilinear(sPx, w, h, x + rX, y + rY)
                val pG = EffectsCommon.sampleBilinear(sPx, w, h, x + gX, y + gY)
                val pB = EffectsCommon.sampleBilinear(sPx, w, h, x + bX, y + bY)
                val a = (sPx[y * w + x] ushr 24) and 0xFF
                dPx[y * w + x] = (a shl 24) or
                    (((pR ushr 16) and 0xFF) shl 16) or
                    (((pG ushr 8) and 0xFF) shl 8) or
                    (pB and 0xFF)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }
}
