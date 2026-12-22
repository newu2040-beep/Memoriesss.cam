package com.example.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.model.CameraCaptureMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Applies the optical & color pipeline matching [CameraCaptureMode.glModeId]
 * when saving captured photographs so saved outputs faithfully mirror the live GPU viewfinder.
 */
object CameraModeProcessor {

    /**
     * Real two-exposure additive/screen blend used by [CameraCaptureMode.DOUBLE_EXPOSURE].
     */
    fun blendDoubleExposure(first: Bitmap, second: Bitmap, mix: Float = 0.52f): Bitmap {
        val w = first.width.coerceAtLeast(1)
        val h = first.height.coerceAtLeast(1)
        val scaledSecond = if (second.width != w || second.height != h) {
            Bitmap.createScaledBitmap(second, w, h, true)
        } else second
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val p1 = IntArray(w * h)
        val p2 = IntArray(w * h)
        val dst = IntArray(w * h)
        first.getPixels(p1, 0, w, 0, 0, w, h)
        scaledSecond.getPixels(p2, 0, w, 0, 0, w, h)
        val t = mix.coerceIn(0.1f, 0.9f)
        for (i in p1.indices) {
            val c1 = p1[i]
            val c2 = p2[i]
            val r1 = (c1 ushr 16) and 0xFF
            val g1 = (c1 ushr 8) and 0xFF
            val b1 = c1 and 0xFF
            val r2 = (c2 ushr 16) and 0xFF
            val g2 = (c2 ushr 8) and 0xFF
            val b2 = c2 and 0xFF
            // Screen-weighted blend preserves bright silhouettes without clipping to gray
            val sr = 255 - ((255 - r1) * (255 - r2)) / 255
            val sg = 255 - ((255 - g1) * (255 - g2)) / 255
            val sb = 255 - ((255 - b1) * (255 - b2)) / 255
            val r = (r1 * (1f - t) + r2 * t) * 0.45f + sr * 0.55f
            val g = (g1 * (1f - t) + g2 * t) * 0.45f + sg * 0.55f
            val b = (b1 * (1f - t) + b2 * t) * 0.45f + sb * 0.55f
            dst[i] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
        }
        out.setPixels(dst, 0, w, 0, 0, w, h)
        if (scaledSecond !== second && !scaledSecond.isRecycled) scaledSecond.recycle()
        return out
    }

    /**
     * Transforms [source] according to [mode] and returns a new processed Bitmap
     * (or [source] unchanged for modes with no post-optical transform).
     */
    fun applyModeEffect(source: Bitmap, mode: CameraCaptureMode): Bitmap {
        return when (mode) {
            CameraCaptureMode.MIRROR_WORLD -> applyMirror(source)
            CameraCaptureMode.KALEIDOSCOPE -> applyKaleidoscope(source)
            CameraCaptureMode.FISHEYE_STUDIO -> applyFisheye(source)
            CameraCaptureMode.THERMAL_VISION -> applyThermal(source)
            CameraCaptureMode.INFRARED_VISION -> applyInfrared(source)
            CameraCaptureMode.NIGHT_VISION -> applyNightVision(source)
            CameraCaptureMode.NOIR -> applyNoir(source)
            CameraCaptureMode.GLITCH_VISION -> applyGlitch(source)
            CameraCaptureMode.SPLIT_SHOT -> applySplitShot(source)
            CameraCaptureMode.ANAMORPHIC -> applyAnamorphic(source)
            CameraCaptureMode.XPAN_PANORAMA -> applyXPanCrop(source)
            CameraCaptureMode.VHS_CAMCORDER -> applyVhs(source)
            CameraCaptureMode.SUPER_8 -> applySuper8(source)
            CameraCaptureMode.MINI_DV -> applyMiniDv(source)
            CameraCaptureMode.MOTION_BLUR -> applyMotionBlur(source)
            CameraCaptureMode.TILT_SHIFT -> applyBandFocus(source, saturate = false)
            CameraCaptureMode.MINIATURE_WORLD -> applyBandFocus(source, saturate = true)
            CameraCaptureMode.CINEMATIC_PORTRAIT -> applyRadialBokeh(source)
            CameraCaptureMode.CCD_DIGITAL -> applyTintAndScan(source, r = 0.96f, g = 1.03f, b = 1.12f, scanAlpha = 0, grain = 10)
            CameraCaptureMode.DISPOSABLE -> applyDisposable(source)
            CameraCaptureMode.DREAMSCAPE -> applyDreamscape(source)
            CameraCaptureMode.POLAROID_INSTANT -> applyPolaroidTone(source)
            CameraCaptureMode.STAR_TRAIL -> applyStarTrail(source)
            CameraCaptureMode.LIGHT_PAINTING,
            CameraCaptureMode.SLOW_SHUTTER -> applyHighlightGlow(source)
            CameraCaptureMode.MOTION_FREEZE -> applyCrispPunch(source)
            else -> source
        }
    }

    private fun applyMirror(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val half = w / 2
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until half) {
                px[row + (w - 1 - x)] = px[row + x]
            }
        }
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyKaleidoscope(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sector = (PI / 3.0).toFloat() // 6-fold radial symmetry
        for (y in 0 until h) {
            val dy = y - cy
            val row = y * w
            for (x in 0 until w) {
                val dx = x - cx
                val r = hypot(dx, dy)
                var angle = atan2(dy, dx)
                if (angle < 0f) angle += (2.0 * PI).toFloat()
                val modA = angle % sector
                val mirrored = if ((angle / sector).toInt() % 2 == 1) sector - modA else modA
                val sx = (cx + cos(mirrored) * r).toInt().coerceIn(0, w - 1)
                val sy = (cy + sin(mirrored) * r).toInt().coerceIn(0, h - 1)
                dPx[row + x] = sPx[sy * w + sx]
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyFisheye(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = min(w, h) * 0.5f
        for (y in 0 until h) {
            val ny = (y - cy) / maxR
            val row = y * w
            for (x in 0 until w) {
                val nx = (x - cx) / maxR
                val r = hypot(nx, ny)
                if (r > 1.06f) {
                    dPx[row + x] = Color.BLACK
                } else {
                    val nr = (r * (0.62f + 0.38f * r * r)) / (r + 1e-5f)
                    val sx = (cx + nx * nr * maxR).toInt().coerceIn(0, w - 1)
                    val sy = (cy + ny * nr * maxR).toInt().coerceIn(0, h - 1)
                    val c = sPx[sy * w + sx]
                    val vig = if (r > 0.78f) (1f - ((r - 0.78f) / 0.28f).coerceIn(0f, 1f)) else 1f
                    dPx[row + x] = Color.rgb(
                        (((c ushr 16) and 0xFF) * vig).toInt(),
                        (((c ushr 8) and 0xFF) * vig).toInt(),
                        ((c and 0xFF) * vig).toInt()
                    )
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyThermal(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val l = (0.299f * ((c ushr 16) and 0xFF) + 0.587f * ((c ushr 8) and 0xFF) + 0.114f * (c and 0xFF)) / 255f
            val (r, g, b) = when {
                l < 0.25f -> Triple(l * 4f * 90f, 0f, 60f + l * 4f * 140f)
                l < 0.50f -> {
                    val t = (l - 0.25f) * 4f
                    Triple(90f + t * 145f, t * 25f, 200f - t * 90f)
                }
                l < 0.75f -> {
                    val t = (l - 0.50f) * 4f
                    Triple(235f + t * 20f, 25f + t * 170f, 110f - t * 95f)
                }
                else -> {
                    val t = (l - 0.75f) * 4f
                    Triple(255f, 195f + t * 60f, 15f + t * 240f)
                }
            }
            px[i] = Color.rgb(r.toInt().coerceIn(0, 255), g.toInt().coerceIn(0, 255), b.toInt().coerceIn(0, 255))
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyInfrared(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            // Aerochrome false-color IR: swap foliage green into glowing crimson/magenta
            val nr = (g * 1.18f + r * 0.28f - b * 0.14f).toInt().coerceIn(0, 255)
            val ng = (b * 0.65f + r * 0.18f).toInt().coerceIn(0, 255)
            val nb = (r * 0.45f + b * 0.52f).toInt().coerceIn(0, 255)
            px[i] = Color.rgb(nr, ng, nb)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyNightVision(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxR = min(w, h) * 0.56f
        for (y in 0 until h) {
            val scan = if (y % 4 == 0) 0.84f else 1f
            val dy = y - cy
            val row = y * w
            for (x in 0 until w) {
                val c = px[row + x]
                val l = ((0.299f * ((c ushr 16) and 0xFF) + 0.587f * ((c ushr 8) and 0xFF) + 0.114f * (c and 0xFF)) / 255f)
                val boosted = sqrt(l.coerceIn(0f, 1f)) * 1.15f
                val vig = (1f - ((hypot(x - cx, dy) / maxR - 0.72f) / 0.35f).coerceIn(0f, 1f)).coerceIn(0f, 1f)
                val factor = boosted * scan * vig
                px[row + x] = Color.rgb(
                    (factor * 42f).toInt().coerceIn(0, 255),
                    (factor * 255f).toInt().coerceIn(0, 255),
                    (factor * 92f).toInt().coerceIn(0, 255)
                )
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyNoir(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val l = (0.2126f * ((c ushr 16) and 0xFF) + 0.7152f * ((c ushr 8) and 0xFF) + 0.0722f * (c and 0xFF)) / 255f
            val curved = (((l - 0.46f) * 1.48f) + 0.46f).coerceIn(0f, 1f)
            val v = (curved * 255f).toInt()
            px[i] = Color.rgb(v, v, v)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyGlitch(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        val shift = (w * 0.018f).toInt().coerceAtLeast(3)
        for (y in 0 until h) {
            val jitter = if ((y / 18) % 7 == 0) shift * 2 else 0
            val scan = if (y % 4 == 0) 0.88f else 1f
            val row = y * w
            for (x in 0 until w) {
                val xr = (x + shift + jitter).coerceIn(0, w - 1)
                val xg = (x + jitter).coerceIn(0, w - 1)
                val xb = (x - shift + jitter).coerceIn(0, w - 1)
                val r = (((sPx[row + xr] ushr 16) and 0xFF) * scan).toInt()
                val g = (((sPx[row + xg] ushr 8) and 0xFF) * scan).toInt()
                val b = ((sPx[row + xb] and 0xFF) * scan).toInt()
                dPx[row + x] = Color.rgb(r, g, b)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun applySplitShot(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val mid = w / 2
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if (abs(x - mid) <= 2) {
                    px[row + x] = Color.WHITE
                } else {
                    val c = px[row + x]
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF
                    px[row + x] = if (x < mid) {
                        Color.rgb((r * 1.12f).toInt().coerceAtMost(255), (g * 1.02f).toInt().coerceAtMost(255), (b * 0.84f).toInt())
                    } else {
                        Color.rgb((r * 0.86f).toInt(), (g * 1.02f).toInt().coerceAtMost(255), (b * 1.16f).toInt().coerceAtMost(255))
                    }
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyAnamorphic(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val targetH = (w / 2.39f).toInt().coerceAtMost(h)
        val barH = ((h - targetH) / 2f).coerceAtLeast(h * 0.08f)
        // Subtle horizontal cyan anamorphic streak flare across center highlights
        val flarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.5f, w.toFloat(), h * 0.5f,
                intArrayOf(Color.TRANSPARENT, Color.argb(46, 80, 190, 255), Color.TRANSPARENT),
                floatArrayOf(0.05f, 0.5f, 0.95f),
                Shader.TileMode.CLAMP
            )
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawRect(0f, h * 0.44f, w.toFloat(), h * 0.56f, flarePaint)
        val barPaint = Paint().apply { color = Color.BLACK }
        canvas.drawRect(0f, 0f, w.toFloat(), barH, barPaint)
        canvas.drawRect(0f, h - barH, w.toFloat(), h.toFloat(), barPaint)
        return out
    }

    private fun applyXPanCrop(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val targetH = (w * 24f / 65f).toInt().coerceIn(h / 4, h)
        val top = ((h - targetH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(src, 0, top, w, targetH)
    }

    private fun applyVhs(src: Bitmap): Bitmap {
        return applyTintAndScan(src, r = 1.07f, g = 0.95f, b = 1.06f, scanAlpha = 36, grain = 18)
    }

    private fun applyMiniDv(src: Bitmap): Bitmap {
        return applyTintAndScan(src, r = 0.95f, g = 1.02f, b = 1.09f, scanAlpha = 22, grain = 12)
    }

    private fun applySuper8(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val tinted = applyTintAndScan(src, r = 1.14f, g = 1.03f, b = 0.84f, scanAlpha = 0, grain = 20)
        val canvas = Canvas(tinted)
        val border = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addRect(0f, 0f, w.toFloat(), h.toFloat(), Path.Direction.CW)
            addRoundRect(
                RectF(w * 0.035f, h * 0.035f, w * 0.965f, h * 0.965f),
                min(w, h) * 0.09f, min(w, h) * 0.09f, Path.Direction.CW
            )
        }
        canvas.drawPath(border, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 14, 12) })
        return tinted
    }

    private fun applyDisposable(src: Bitmap): Bitmap {
        val out = applyTintAndScan(src, r = 1.06f, g = 1.08f, b = 0.90f, scanAlpha = 0, grain = 20)
        val canvas = Canvas(out)
        val leak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, out.width * 0.36f, 0f,
                Color.argb(68, 255, 118, 42), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), leak)
        return out
    }

    private fun applyDreamscape(src: Bitmap): Bitmap {
        val glow = applyHighlightGlow(src)
        return applyTintAndScan(glow, r = 1.06f, g = 0.99f, b = 1.09f, scanAlpha = 0, grain = 6).also {
            if (glow !== src && !glow.isRecycled) glow.recycle()
        }
    }

    private fun applyPolaroidTone(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (18f + ((c ushr 16) and 0xFF) * 0.92f).toInt().coerceIn(0, 255)
            val g = (15f + ((c ushr 8) and 0xFF) * 0.90f).toInt().coerceIn(0, 255)
            val b = (11f + (c and 0xFF) * 0.85f).toInt().coerceIn(0, 255)
            px[i] = Color.rgb(r, g, b)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyStarTrail(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val l = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
            val boost = if (l > 0.72f) 1.38f else 0.78f
            px[i] = Color.rgb(
                (r * boost).toInt().coerceIn(0, 255),
                (g * boost).toInt().coerceIn(0, 255),
                (b * boost * 1.12f).toInt().coerceIn(0, 255)
            )
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyCrispPunch(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val c = px[i]
            val r = (((((c ushr 16) and 0xFF) - 128) * 1.14f) + 128).toInt().coerceIn(0, 255)
            val g = (((((c ushr 8) and 0xFF) - 128) * 1.14f) + 128).toInt().coerceIn(0, 255)
            val b = ((((c and 0xFF) - 128) * 1.14f) + 128).toInt().coerceIn(0, 255)
            px[i] = Color.rgb(r, g, b)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyMotionBlur(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val shift = (w * 0.012f).coerceAtLeast(3f)
        canvas.drawBitmap(src, 0f, 0f, null)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 58 }
        for (k in -3..3) {
            if (k != 0) canvas.drawBitmap(src, k * shift, 0f, p)
        }
        return out
    }

    private fun applyBandFocus(src: Bitmap, saturate: Boolean): Bitmap {
        val w = src.width
        val h = src.height
        val small = Bitmap.createScaledBitmap(src, (w / 10).coerceAtLeast(16), (h / 10).coerceAtLeast(16), true)
        val blurred = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()
        val out = blurred.copy(Bitmap.Config.ARGB_8888, true)
        blurred.recycle()
        val canvas = Canvas(out)
        val sharpCopy = src.copy(Bitmap.Config.ARGB_8888, true)
        val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0.14f, 0.36f, 0.64f, 0.86f),
                Shader.TileMode.CLAMP
            )
        }
        val sharpCanvas = Canvas(sharpCopy)
        sharpCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), mask)
        canvas.drawBitmap(sharpCopy, 0f, 0f, null)
        sharpCopy.recycle()
        return if (saturate) {
            val boosted = applyTintAndScan(out, r = 1.12f, g = 1.09f, b = 1.08f, scanAlpha = 0, grain = 0)
            out.recycle()
            boosted
        } else out
    }

    private fun applyRadialBokeh(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val small = Bitmap.createScaledBitmap(src, (w / 9).coerceAtLeast(16), (h / 9).coerceAtLeast(16), true)
        val blurred = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()
        val out = blurred.copy(Bitmap.Config.ARGB_8888, true)
        blurred.recycle()
        val sharpCopy = src.copy(Bitmap.Config.ARGB_8888, true)
        val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = RadialGradient(
                w * 0.5f, h * 0.45f, min(w, h) * 0.56f,
                intArrayOf(Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        Canvas(sharpCopy).drawRect(0f, 0f, w.toFloat(), h.toFloat(), mask)
        Canvas(out).drawBitmap(sharpCopy, 0f, 0f, null)
        sharpCopy.recycle()
        return out
    }

    private fun applyHighlightGlow(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val small = Bitmap.createScaledBitmap(src, (w / 8).coerceAtLeast(16), (h / 8).coerceAtLeast(16), true)
        val halo = Bitmap.createScaledBitmap(small, w, h, true)
        small.recycle()
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = 110
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        Canvas(out).drawBitmap(halo, 0f, 0f, p)
        halo.recycle()
        return out
    }

    private fun applyTintAndScan(
        src: Bitmap,
        r: Float,
        g: Float,
        b: Float,
        scanAlpha: Int,
        grain: Int
    ): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        var seed = 1337
        for (y in 0 until h) {
            val scanDrop = if (scanAlpha > 0 && y % 4 == 0) scanAlpha else 0
            val row = y * w
            for (x in 0 until w) {
                val c = px[row + x]
                seed = seed * 1103515245 + 12345
                val n = if (grain > 0) (((seed ushr 16) and 0xFF) - 128) * grain / 128 else 0
                val nr = (((c ushr 16) and 0xFF) * r + n - scanDrop).toInt().coerceIn(0, 255)
                val ng = (((c ushr 8) and 0xFF) * g + n - scanDrop).toInt().coerceIn(0, 255)
                val nb = ((c and 0xFF) * b + n - scanDrop).toInt().coerceIn(0, 255)
                px[row + x] = Color.rgb(nr, ng, nb)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }
}
