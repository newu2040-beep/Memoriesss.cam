package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.model.EffectBlendMode
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Genuine analog texture, grading & overlay renderers for all 12 Film & Vintage Effects.
 */
object FilmVintageEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.FILM_GRAIN_35MM -> renderFilmGrain35mm(src, item)
        EffectType.KODAK_FILM -> renderKodakFilm(src, item)
        EffectType.FUJI_FILM -> renderFujiFilm(src, item)
        EffectType.DISPOSABLE_CAMERA -> renderDisposableCamera(src, item)
        EffectType.VHS_CAMCORDER -> renderVhsCamcorder(src, item)
        EffectType.FILM_BURN -> renderFilmBurn(src, item)
        EffectType.FILM_DUST -> renderFilmDust(src, item)
        EffectType.FILM_SCRATCHES -> renderFilmScratches(src, item)
        EffectType.VINTAGE_DATE_STAMP -> renderVintageDateStamp(src, item)
        EffectType.ANALOG_COLOR_FADE -> renderAnalogColorFade(src, item)
        EffectType.RETRO_FLASH -> renderRetroFlash(src, item)
        EffectType.OLD_CAMERA_VIGNETTE -> renderOldCameraVignette(src, item)
        else -> EffectsCommon.copyMutable(src)
    }

    private fun applyGrainPixels(
        src: Bitmap,
        amount: Float,
        sizeFactor: Float,
        colorNoise: Boolean,
        seed: Int
    ): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val cell = max(1, (1f + sizeFactor * 2.2f).roundToInt())
        val gw = (w + cell - 1) / cell
        val gh = (h + cell - 1) / cell
        val rng = Random(seed)
        val strength = amount * 54f
        val lumNoise = FloatArray(gw * gh) { (rng.nextFloat() - 0.5f) * 2f }
        val rNoise = if (colorNoise) FloatArray(gw * gh) { (rng.nextFloat() - 0.5f) * 1.4f } else null
        val bNoise = if (colorNoise) FloatArray(gw * gh) { (rng.nextFloat() - 0.5f) * 1.4f } else null

        for (y in 0 until h) {
            val gy = (y / cell).coerceAtMost(gh - 1)
            for (x in 0 until w) {
                val gx = (x / cell).coerceAtMost(gw - 1)
                val gIdx = gy * gw + gx
                val idx = y * w + x
                val p = px[idx]
                val a = (p ushr 24) and 0xFF
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val lum = EffectsCommon.luminance(r, g, b)
                // Film grain peaks in midtones and eases in deep shadows/highlights
                val weight = (1f - kotlin.math.abs(lum - 0.45f) * 1.15f).coerceIn(0.35f, 1f)
                val n = lumNoise[gIdx] * strength * weight
                val nr = r + n + (rNoise?.get(gIdx)?.times(strength * 0.45f) ?: 0f)
                val ng = g + n
                val nb = b + n + (bNoise?.get(gIdx)?.times(strength * 0.45f) ?: 0f)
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

    private fun renderFilmGrain35mm(src: Bitmap, item: EffectStackItem): Bitmap =
        applyGrainPixels(
            src = src,
            amount = 0.25f + item.param("roughness") * 0.75f,
            sizeFactor = item.param("size"),
            colorNoise = item.boolParam("colorNoise"),
            seed = item.uid.hashCode()
        )

    private fun renderKodakFilm(src: Bitmap, item: EffectStackItem): Bitmap {
        val warmth = item.param("warmth")
        val grain = item.param("grain")
        val fade = item.param("fade")
        val graded = gradeFilmCurve(
            src = src,
            rGain = 1f + warmth * 0.14f,
            gGain = 1f + warmth * 0.04f,
            bGain = 1f - warmth * 0.11f,
            shadowLift = fade * 28f,
            contrast = 1.09f,
            sat = 1.12f,
            shadowTint = Color.rgb(34, 24, 16)
        )
        if (grain <= 0.05f) return graded
        val out = applyGrainPixels(graded, grain * 0.65f, 0.35f, false, 200)
        graded.recycle()
        return out
    }

    private fun renderFujiFilm(src: Bitmap, item: EffectStackItem): Bitmap {
        val greens = item.param("greens")
        val grain = item.param("grain")
        val fade = item.param("fade")
        val graded = gradeFilmCurve(
            src = src,
            rGain = 0.96f,
            gGain = 1f + greens * 0.10f,
            bGain = 1f + greens * 0.08f,
            shadowLift = fade * 26f,
            contrast = 1.04f,
            sat = 1.05f,
            shadowTint = Color.rgb(16, 36, 32)
        )
        if (grain <= 0.05f) return graded
        val out = applyGrainPixels(graded, grain * 0.55f, 0.25f, false, 400)
        graded.recycle()
        return out
    }

    private fun renderDisposableCamera(src: Bitmap, item: EffectStackItem): Bitmap {
        val flash = item.param("flash")
        val cast = item.param("cast")
        val grain = item.param("grain")
        val vignette = item.param("vignette")
        val stamp = item.boolParam("dateStamp")

        val base = gradeFilmCurve(
            src = src,
            rGain = 1.04f + flash * 0.08f,
            gGain = 1.03f + cast * 0.11f,
            bGain = 0.94f - cast * 0.08f,
            shadowLift = 16f + flash * 14f,
            contrast = 1.18f,
            sat = 1.08f,
            shadowTint = Color.rgb(22, 34, 18)
        )
        val grained = if (grain > 0.04f) {
            val g = applyGrainPixels(base, grain * 0.72f, 0.48f, true, 800)
            base.recycle()
            g
        } else base

        val canvas = Canvas(grained)
        val w = grained.width.toFloat()
        val h = grained.height.toFloat()
        if (vignette > 0.04f) {
            val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f, h * 0.5f, max(w, h) * 0.72f,
                    intArrayOf(Color.TRANSPARENT, Color.argb((vignette * 190f).roundToInt(), 10, 12, 8)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, vp)
        }
        if (stamp) {
            drawLedDateStamp(canvas, w, h, corner = 0, size = 0.44f, glow = 0.72f, color = Color.rgb(255, 118, 38))
        }
        return grained
    }

    private fun renderVhsCamcorder(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val scan = item.param("scanlines")
        val bleed = item.param("bleed")
        val tracking = item.param("tracking")
        val noise = item.param("noise")
        val stamp = item.boolParam("timestamp")

        val sPx = IntArray(w * h)
        val dPx = IntArray(w * h)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        val rng = Random(1994)
        val bleedShift = max(1, (bleed * w * 0.012f).roundToInt())

        for (y in 0 until h) {
            val lineJitter = if (tracking > 0.05f && (y % 47 < 3 || rng.nextFloat() < tracking * 0.025f)) {
                ((rng.nextFloat() - 0.5f) * tracking * w * 0.04f).roundToInt()
            } else 0
            val scanMul = if (y % 3 == 0) 1f - scan * 0.34f else 1f
            for (x in 0 until w) {
                val sx = (x + lineJitter).coerceIn(0, w - 1)
                val rx = (sx + bleedShift).coerceIn(0, w - 1)
                val bx = (sx - bleedShift).coerceIn(0, w - 1)
                val r = ((sPx[y * w + rx] ushr 16) and 0xFF)
                val g = ((sPx[y * w + sx] ushr 8) and 0xFF)
                val b = (sPx[y * w + bx] and 0xFF)
                val n = if (noise > 0.04f) (rng.nextFloat() - 0.5f) * noise * 42f else 0f
                dPx[y * w + x] = (0xFF shl 24) or
                    (EffectsCommon.clamp255((r + n) * scanMul) shl 16) or
                    (EffectsCommon.clamp255((g + n) * scanMul) shl 8) or
                    EffectsCommon.clamp255((b + n) * scanMul)
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dPx, 0, w, 0, 0, w, h)

        if (stamp) {
            val canvas = Canvas(out)
            val textSize = max(12f, min(w, h) * 0.042f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.MONOSPACE
                this.textSize = textSize
                setShadowLayer(textSize * 0.25f, 2f, 2f, Color.argb(180, 0, 0, 0))
            }
            val dateText = "PLAY ▶  " + SimpleDateFormat("MMM dd yyyy", Locale.US).format(Date()).uppercase(Locale.US)
            canvas.drawText(dateText, w * 0.05f, h * 0.09f, paint)
        }
        return out
    }

    private fun renderFilmBurn(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)
        val edge = item.intParam("edge") // 0 Left, 1 Right, 2 Top, 3 Bottom, 4 Corner
        val spread = 0.28f + item.param("spread") * 0.65f
        val heat = item.param("heat")
        val col = item.colorHex.toInt()
        val cr = Color.red(col); val cg = Color.green(col); val cb = Color.blue(col)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx: Float; val cy: Float
        when (edge) {
            0 -> { cx = -w * 0.05f; cy = h * 0.48f }
            1 -> { cx = w * 1.05f; cy = h * 0.52f }
            2 -> { cx = w * 0.45f; cy = -h * 0.05f }
            3 -> { cx = w * 0.55f; cy = h * 1.05f }
            else -> { cx = w * 0.02f; cy = h * 0.06f }
        }
        val radius = max(w, h) * spread
        paint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(
                Color.argb(245, 255, 235, 165),
                Color.argb((220 * heat).roundToInt().coerceIn(80, 240), cr, cg, cb),
                Color.argb((125 * heat).roundToInt().coerceIn(20, 160), 195, 24, 10),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.30f, 0.68f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, 0.78f + heat * 0.2f)
        overlay.recycle()
        return out
    }

    private fun renderFilmDust(src: Bitmap, item: EffectStackItem): Bitmap {
        val out = EffectsCommon.copyMutable(src)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val minDim = min(w, h)
        val density = (25 + item.param("density") * 110f).roundToInt()
        val sizeScale = 0.6f + item.param("size") * 1.5f
        val white = item.boolParam("whiteDust")
        val rng = Random(item.uid.hashCode() + 77)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        for (i in 0 until density) {
            val px = rng.nextFloat() * w
            val py = rng.nextFloat() * h
            val alpha = (95 + rng.nextInt(145))
            paint.color = if (white) Color.argb(alpha, 248, 244, 232) else Color.argb(alpha, 24, 20, 16)
            if (i % 6 == 0) {
                // Organic curved lint hair
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(1f, minDim * 0.0018f * sizeScale)
                val dx = (rng.nextFloat() - 0.5f) * minDim * 0.035f
                val dy = (rng.nextFloat() - 0.5f) * minDim * 0.035f
                canvas.drawLine(px, py, px + dx, py + dy, paint)
            } else {
                paint.style = Paint.Style.FILL
                val r = max(0.8f, minDim * (0.001f + rng.nextFloat() * 0.003f) * sizeScale)
                canvas.drawCircle(px, py, r, paint)
            }
        }
        return out
    }

    private fun renderFilmScratches(src: Bitmap, item: EffectStackItem): Bitmap {
        val out = EffectsCommon.copyMutable(src)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val count = (4 + item.param("count") * 16f).roundToInt()
        val opacity = item.param("opacity").coerceIn(0.15f, 1f)
        val dark = item.boolParam("darkLines")
        val rng = Random(item.uid.hashCode() + 123)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, w * 0.0016f)
        }
        for (i in 0 until count) {
            val x = rng.nextFloat() * w
            val yStart = rng.nextFloat() * h * 0.45f
            val yEnd = (yStart + h * (0.35f + rng.nextFloat() * 0.65f)).coerceAtMost(h)
            val drift = (rng.nextFloat() - 0.5f) * w * 0.012f
            val alpha = (opacity * (75 + rng.nextInt(130))).roundToInt().coerceIn(0, 220)
            paint.color = if (dark) Color.argb(alpha, 25, 22, 18) else Color.argb(alpha, 245, 240, 225)
            canvas.drawLine(x, yStart, x + drift, yEnd, paint)
        }
        return out
    }

    private fun renderVintageDateStamp(src: Bitmap, item: EffectStackItem): Bitmap {
        val out = EffectsCommon.copyMutable(src)
        val canvas = Canvas(out)
        drawLedDateStamp(
            canvas = canvas,
            w = out.width.toFloat(),
            h = out.height.toFloat(),
            corner = item.intParam("corner"),
            size = item.param("size"),
            glow = item.param("glow"),
            color = item.colorHex.toInt()
        )
        return out
    }

    private fun drawLedDateStamp(
        canvas: Canvas,
        w: Float,
        h: Float,
        corner: Int,
        size: Float,
        glow: Float,
        color: Int
    ) {
        val text = SimpleDateFormat("''yy MM dd", Locale.US).format(Date())
        val textSize = max(14f, min(w, h) * (0.028f + size * 0.032f))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            this.textSize = textSize
            letterSpacing = 0.08f
            setShadowLayer(textSize * (0.15f + glow * 0.45f), 0f, 0f, color)
        }
        val tw = paint.measureText(text)
        val padX = w * 0.055f
        val padY = h * 0.06f
        val x = if (corner == 1 || corner == 3) padX else w - padX - tw
        val y = if (corner == 2 || corner == 3) padY + textSize else h - padY
        canvas.drawText(text, x, y, paint)
    }

    private fun renderAnalogColorFade(src: Bitmap, item: EffectStackItem): Bitmap {
        val lift = item.param("blacks") * 48f
        val roll = item.param("whites") * 34f
        val age = item.param("age")
        return gradeFilmCurve(
            src = src,
            rGain = 1f + age * 0.08f,
            gGain = 1f + age * 0.02f,
            bGain = 1f - age * 0.06f,
            shadowLift = lift,
            contrast = 0.90f - roll * 0.004f,
            sat = 0.88f - age * 0.14f,
            shadowTint = Color.rgb(34, 28, 36)
        )
    }

    private fun renderRetroFlash(src: Bitmap, item: EffectStackItem): Bitmap {
        val punch = item.param("punch")
        val falloff = item.param("falloff")
        val warmth = item.param("warmth")
        val w = src.width
        val h = src.height

        val base = gradeFilmCurve(
            src = src,
            rGain = 1.06f + warmth * 0.12f,
            gGain = 1.03f + warmth * 0.04f,
            bGain = 0.98f - warmth * 0.06f,
            shadowLift = 8f,
            contrast = 1.12f + punch * 0.24f,
            sat = 1.05f,
            shadowTint = Color.rgb(12, 10, 14)
        )
        val canvas = Canvas(base)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.45f, max(w, h) * 0.72f,
                intArrayOf(
                    Color.argb((punch * 95f).roundToInt(), 255, 250, 236),
                    Color.TRANSPARENT,
                    Color.argb((falloff * 180f).roundToInt(), 10, 8, 12)
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return base
    }

    private fun renderOldCameraVignette(src: Bitmap, item: EffectStackItem): Bitmap {
        val out = EffectsCommon.copyMutable(src)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val inner = (0.20f + item.param("radius") * 0.52f).coerceIn(0.15f, 0.80f)
        val softness = (0.14f + item.param("softness") * 0.52f).coerceIn(0.10f, 0.75f)
        val col = item.colorHex.toInt()
        val cr = Color.red(col); val cg = Color.green(col); val cb = Color.blue(col)
        val maxR = max(w, h) * (0.62f + item.param("roundness") * 0.24f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.5f, maxR,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(120, cr, cg, cb),
                    Color.argb(235, cr, cg, cb)
                ),
                floatArrayOf(inner, (inner + softness * 0.55f).coerceAtMost(0.95f), 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
        return out
    }

    private fun gradeFilmCurve(
        src: Bitmap,
        rGain: Float,
        gGain: Float,
        bGain: Float,
        shadowLift: Float,
        contrast: Float,
        sat: Float,
        shadowTint: Int
    ): Bitmap {
        val w = src.width
        val h = src.height
        val n = w * h
        val px = IntArray(n)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val str = Color.red(shadowTint) / 255f
        val stg = Color.green(shadowTint) / 255f
        val stb = Color.blue(shadowTint) / 255f

        for (i in 0 until n) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            var r = ((p ushr 16) and 0xFF).toFloat()
            var g = ((p ushr 8) and 0xFF).toFloat()
            var b = (p and 0xFF).toFloat()

            val l = 0.299f * r + 0.587f * g + 0.114f * b
            r = l + (r - l) * sat
            g = l + (g - l) * sat
            b = l + (b - l) * sat

            r = (r - 128f) * contrast + 128f
            g = (g - 128f) * contrast + 128f
            b = (b - 128f) * contrast + 128f

            r = r * rGain + shadowLift + str * (255f - l) * 0.12f
            g = g * gGain + shadowLift + stg * (255f - l) * 0.12f
            b = b * bGain + shadowLift + stb * (255f - l) * 0.12f

            px[i] = (a shl 24) or
                (EffectsCommon.clamp255(r) shl 16) or
                (EffectsCommon.clamp255(g) shl 8) or
                EffectsCommon.clamp255(b)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }
}
