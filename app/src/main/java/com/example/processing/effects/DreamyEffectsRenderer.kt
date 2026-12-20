package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Genuine pixel & canvas renderers for all 9 Dreamy, Glow & Diffusion effects.
 */
object DreamyEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.SOFT_GLOW -> renderSoftGlow(src, item)
        EffectType.DREAMY_BLOOM -> renderDreamyBloom(src, item)
        EffectType.FILM_HALATION -> renderFilmHalation(src, item)
        EffectType.HAZY_DREAM -> renderHazyDream(src, item)
        EffectType.ANGEL_GLOW -> renderAngelGlow(src, item)
        EffectType.SOFT_FOCUS -> renderSoftFocus(src, item)
        EffectType.FAIRY_DUST -> renderFairyDust(src, item)
        EffectType.MIST -> renderMist(src, item)
        EffectType.DREAM_BLUR -> renderDreamBlur(src, item)
        else -> EffectsCommon.copyMutable(src)
    }

    private fun renderSoftGlow(src: Bitmap, item: EffectStackItem): Bitmap {
        val radius = max(3, (item.param("radius") * min(src.width, src.height) * 0.045f).roundToInt())
        val threshold = item.param("threshold") * 0.85f
        val brightness = 0.65f + item.param("brightness") * 0.9f
        val softness = 0.15f + item.param("softness") * 0.85f

        val highlights = EffectsCommon.extractHighlights(
            src = src,
            threshold = threshold,
            softness = softness,
            boost = brightness
        )
        val blurred = EffectsCommon.fastGaussianBlur(highlights, radius, passes = 2)
        highlights.recycle()
        val result = EffectsCommon.blendBitmaps(src, blurred, item.blendMode, 0.72f + item.param("softness") * 0.25f)
        blurred.recycle()
        return result
    }

    private fun renderDreamyBloom(src: Bitmap, item: EffectStackItem): Bitmap {
        val minDim = min(src.width, src.height).toFloat()
        val radius = max(4, (item.param("radius") * minDim * 0.065f).roundToInt())
        val threshold = 0.25f + item.param("threshold") * 0.65f
        val softness = 0.25f + item.param("softness") * 0.75f
        val temp = item.param("temperature") // 0 = cool, 0.5 = neutral, 1 = warm
        val tint = if (temp >= 0.5f) {
            val k = (temp - 0.5f) * 2f
            Color.rgb(255, EffectsCommon.clamp255(255 - k * 28f), EffectsCommon.clamp255(255 - k * 82f))
        } else {
            val k = (0.5f - temp) * 2f
            Color.rgb(EffectsCommon.clamp255(255 - k * 65f), EffectsCommon.clamp255(255 - k * 18f), 255)
        }

        val hi = EffectsCommon.extractHighlights(src, threshold, softness, tint, tintStrength = 0.65f, boost = 0.95f)
        val wideBloom = EffectsCommon.fastGaussianBlur(hi, radius, passes = 2)
        val tightBloom = EffectsCommon.fastGaussianBlur(hi, max(2, radius / 3), passes = 1)
        hi.recycle()

        val pass1 = EffectsCommon.blendBitmaps(src, wideBloom, item.blendMode, 0.68f)
        wideBloom.recycle()
        val pass2 = EffectsCommon.blendBitmaps(pass1, tightBloom, item.blendMode, 0.42f)
        pass1.recycle()
        tightBloom.recycle()
        return pass2
    }

    private fun renderFilmHalation(src: Bitmap, item: EffectStackItem): Bitmap {
        val minDim = min(src.width, src.height).toFloat()
        val radius = max(3, (item.param("radius") * minDim * 0.048f).roundToInt())
        val redStrength = item.param("red")
        val threshold = 0.35f + item.param("threshold") * 0.55f

        val tint = Color.rgb(
            255,
            EffectsCommon.clamp255(95 - redStrength * 52f),
            EffectsCommon.clamp255(42 - redStrength * 32f)
        )
        val hi = EffectsCommon.extractHighlights(
            src = src,
            threshold = threshold,
            softness = 0.32f,
            tintColor = tint,
            tintStrength = 0.95f,
            boost = 0.75f + redStrength * 0.85f
        )
        val bleed = EffectsCommon.fastGaussianBlur(hi, radius, passes = 2)
        val core = EffectsCommon.fastGaussianBlur(hi, max(1, radius / 3), passes = 1)
        hi.recycle()

        val pass1 = EffectsCommon.blendBitmaps(src, bleed, item.blendMode, 0.85f)
        bleed.recycle()
        val out = EffectsCommon.blendBitmaps(pass1, core, item.blendMode, 0.52f)
        pass1.recycle()
        core.recycle()
        return out
    }

    private fun renderHazyDream(src: Bitmap, item: EffectStackItem): Bitmap {
        val fade = item.param("fade")
        val contrast = 0.65f + item.param("contrast") * 0.55f
        val temp = item.param("temperature")
        val softness = item.param("softness")

        val minDim = min(src.width, src.height).toFloat()
        val blurred = EffectsCommon.fastGaussianBlur(src, max(2, (softness * minDim * 0.03f).roundToInt()), passes = 1)
        val w = src.width
        val h = src.height
        val n = w * h
        val sPx = IntArray(n)
        val bPx = IntArray(n)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        blurred.getPixels(bPx, 0, w, 0, 0, w, h)
        blurred.recycle()

        val warmR = (temp - 0.5f) * 32f
        val warmB = (0.5f - temp) * 32f
        val hazeLift = fade * 58f
        val mixBlur = softness * 0.42f

        for (i in 0 until n) {
            val sp = sPx[i]
            val bp = bPx[i]
            val a = (sp ushr 24) and 0xFF
            var r = EffectsCommon.lerp(((sp ushr 16) and 0xFF).toFloat(), ((bp ushr 16) and 0xFF).toFloat(), mixBlur)
            var g = EffectsCommon.lerp(((sp ushr 8) and 0xFF).toFloat(), ((bp ushr 8) and 0xFF).toFloat(), mixBlur)
            var b = EffectsCommon.lerp((sp and 0xFF).toFloat(), (bp and 0xFF).toFloat(), mixBlur)

            r = (r - 128f) * contrast + 128f + hazeLift + warmR
            g = (g - 128f) * contrast + 128f + hazeLift * 0.96f
            b = (b - 128f) * contrast + 128f + hazeLift * 0.92f + warmB

            sPx[i] = (a shl 24) or
                (EffectsCommon.clamp255(r) shl 16) or
                (EffectsCommon.clamp255(g) shl 8) or
                EffectsCommon.clamp255(b)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(sPx, 0, w, 0, 0, w, h)
        return out
    }

    private fun renderAngelGlow(src: Bitmap, item: EffectStackItem): Bitmap {
        val warmth = item.param("warmth")
        val brightness = item.param("brightness")
        val diffusion = item.param("diffusion")
        val softness = item.param("softness")
        val minDim = min(src.width, src.height).toFloat()

        val tint = Color.rgb(
            255,
            EffectsCommon.clamp255(250 - warmth * 18f),
            EffectsCommon.clamp255(255 - warmth * 62f)
        )
        val hi = EffectsCommon.extractHighlights(
            src = src,
            threshold = 0.28f - brightness * 0.14f,
            softness = 0.45f + softness * 0.55f,
            tintColor = tint,
            tintStrength = 0.58f,
            boost = 0.85f + brightness * 0.65f
        )
        val glow = EffectsCommon.fastGaussianBlur(hi, max(4, (diffusion * minDim * 0.055f).roundToInt()), passes = 2)
        hi.recycle()

        val soft = EffectsCommon.fastGaussianBlur(src, max(2, (softness * minDim * 0.018f).roundToInt()), passes = 1)
        val diffused = EffectsCommon.blendBitmaps(src, soft, com.example.data.model.EffectBlendMode.NORMAL, softness * 0.34f)
        soft.recycle()

        val out = EffectsCommon.blendBitmaps(diffused, glow, item.blendMode, 0.52f + diffusion * 0.38f)
        diffused.recycle()
        glow.recycle()
        return out
    }

    private fun renderSoftFocus(src: Bitmap, item: EffectStackItem): Bitmap {
        val softness = item.param("softness")
        val radius = max(2, (item.param("radius") * min(src.width, src.height) * 0.032f).roundToInt())
        val detail = item.param("detail") // higher keeps more center sharpness
        val glow = item.param("glow")

        val blurred = EffectsCommon.fastGaussianBlur(src, radius, passes = 2)
        val base = EffectsCommon.blendBitmaps(
            src,
            blurred,
            com.example.data.model.EffectBlendMode.NORMAL,
            (softness * (1f - detail * 0.55f)).coerceIn(0.15f, 0.90f)
        )
        val out = if (glow > 0.02f) {
            val g = EffectsCommon.blendBitmaps(base, blurred, com.example.data.model.EffectBlendMode.SCREEN, glow * 0.48f)
            base.recycle()
            g
        } else {
            base
        }
        blurred.recycle()
        return out
    }

    private fun renderFairyDust(src: Bitmap, item: EffectStackItem): Bitmap {
        val out = EffectsCommon.copyMutable(src)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val minDim = min(w, h)

        val style = item.intParam("style") // 0 Sparkles, 1 Starbursts, 2 Soft Bokeh, 3 Prism Dust
        val count = (24 + item.param("density") * 120f).roundToInt()
        val sizeScale = 0.45f + item.param("size") * 1.65f
        val baseOpacity = item.param("opacity").coerceIn(0.15f, 1f)
        val rotDeg = item.param("rotation") * 180f
        val spread = 0.35f + item.param("spread") * 0.65f
        val primaryColor = item.colorHex.toInt()
        val prismPalette = intArrayOf(
            Color.rgb(255, 214, 232),
            Color.rgb(255, 240, 178),
            Color.rgb(189, 236, 255),
            Color.rgb(220, 200, 255),
            primaryColor
        )

        val rng = Random(item.uid.hashCode() + style * 31)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = w * 0.5f
        val cy = h * 0.5f

        for (i in 0 until count) {
            val rx = (rng.nextFloat() - 0.5f) * w * spread * 1.15f
            val ry = (rng.nextFloat() - 0.5f) * h * spread * 1.15f
            val px = (cx + rx).coerceIn(0f, w)
            val py = (cy + ry).coerceIn(0f, h)
            val r = (minDim * (0.004f + rng.nextFloat() * 0.016f) * sizeScale).coerceAtLeast(1.5f)
            val alpha = (baseOpacity * (0.35f + rng.nextFloat() * 0.65f) * 255f).roundToInt().coerceIn(0, 255)
            val col = if (style == 3) prismPalette[i % prismPalette.size] else primaryColor

            when (style) {
                0, 3 -> {
                    // Glowing soft core + delicate 4-point sparkle
                    paint.shader = RadialGradient(
                        px, py, r * 2.1f,
                        intArrayOf(
                            Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col)),
                            Color.argb((alpha * 0.35f).roundToInt(), Color.red(col), Color.green(col), Color.blue(col)),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.38f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(px, py, r * 2.1f, paint)
                    paint.shader = null
                    if (i % 3 == 0) {
                        canvas.save()
                        canvas.translate(px, py)
                        canvas.rotate(rotDeg + rng.nextFloat() * 45f)
                        paint.color = Color.argb(alpha, 255, 255, 255)
                        val star = buildStarPath(4, r * 1.8f, r * 0.28f)
                        canvas.drawPath(star, paint)
                        canvas.restore()
                    }
                }
                1 -> {
                    // Crisp 6-point starburst
                    canvas.save()
                    canvas.translate(px, py)
                    canvas.rotate(rotDeg + rng.nextFloat() * 60f)
                    paint.shader = null
                    paint.color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
                    canvas.drawPath(buildStarPath(6, r * 2.2f, r * 0.24f), paint)
                    paint.color = Color.argb(alpha, 255, 255, 255)
                    canvas.drawCircle(0f, 0f, r * 0.32f, paint)
                    canvas.restore()
                }
                else -> {
                    // Soft dreamy bokeh orbs
                    val br = r * 2.6f
                    paint.shader = RadialGradient(
                        px, py, br,
                        intArrayOf(
                            Color.argb((alpha * 0.5f).roundToInt(), Color.red(col), Color.green(col), Color.blue(col)),
                            Color.argb((alpha * 0.72f).roundToInt(), Color.red(col), Color.green(col), Color.blue(col)),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.78f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(px, py, br, paint)
                }
            }
        }
        return out
    }

    private fun buildStarPath(points: Int, outerR: Float, innerR: Float): Path {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val ang = i * PI / points - PI / 2.0
            val rad = if (i % 2 == 0) outerR else innerR
            val x = (cos(ang) * rad).toFloat()
            val y = (sin(ang) * rad).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun renderMist(src: Bitmap, item: EffectStackItem): Bitmap {
        val density = item.param("density")
        val opacity = item.param("opacity")
        val pos = item.param("position")
        val dir = item.intParam("direction") // 0 Bottom Up, 1 Top Down, 2 Left, 3 Right, 4 Center Haze
        val softness = item.param("softness")
        val fogColor = item.colorHex.toInt()
        val fr = Color.red(fogColor)
        val fg = Color.green(fogColor)
        val fb = Color.blue(fogColor)

        val base = if (softness > 0.15f) {
            val softCopy = EffectsCommon.fastGaussianBlur(
                src,
                max(2, (softness * min(src.width, src.height) * 0.022f).roundToInt()),
                passes = 1
            )
            val blended = EffectsCommon.blendBitmaps(
                src,
                softCopy,
                com.example.data.model.EffectBlendMode.NORMAL,
                softness * density * 0.45f
            )
            softCopy.recycle()
            blended
        } else {
            EffectsCommon.copyMutable(src)
        }

        val canvas = Canvas(base)
        val w = base.width.toFloat()
        val h = base.height.toFloat()
        val peakA = (opacity * (0.45f + density * 0.55f) * 235f).roundToInt().coerceIn(0, 235)
        val midA = (peakA * 0.52f).roundToInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = when (dir) {
            0 -> LinearGradient(
                0f, h, 0f, h * (1f - pos).coerceIn(0f, 0.92f),
                intArrayOf(Color.argb(peakA, fr, fg, fb), Color.argb(midA, fr, fg, fb), Color.TRANSPARENT),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            1 -> LinearGradient(
                0f, 0f, 0f, h * pos.coerceIn(0.08f, 1f),
                intArrayOf(Color.argb(peakA, fr, fg, fb), Color.argb(midA, fr, fg, fb), Color.TRANSPARENT),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            2 -> LinearGradient(
                0f, 0f, w * pos.coerceIn(0.08f, 1f), 0f,
                intArrayOf(Color.argb(peakA, fr, fg, fb), Color.argb(midA, fr, fg, fb), Color.TRANSPARENT),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            3 -> LinearGradient(
                w, 0f, w * (1f - pos).coerceIn(0f, 0.92f), 0f,
                intArrayOf(Color.argb(peakA, fr, fg, fb), Color.argb(midA, fr, fg, fb), Color.TRANSPARENT),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            else -> RadialGradient(
                w * 0.5f, h * pos.coerceIn(0.15f, 0.85f), max(w, h) * (0.42f + density * 0.45f),
                intArrayOf(Color.argb(peakA, fr, fg, fb), Color.argb(midA, fr, fg, fb), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, paint)
        return base
    }

    private fun renderDreamBlur(src: Bitmap, item: EffectStackItem): Bitmap {
        val minDim = min(src.width, src.height).toFloat()
        val radius = max(3, (item.param("radius") * minDim * 0.045f).roundToInt())
        val clarity = item.param("clarity")
        val glow = item.param("glow")

        val blurred = EffectsCommon.fastGaussianBlur(src, radius, passes = 2)
        val w = src.width
        val h = src.height
        val n = w * h
        val sPx = IntArray(n)
        val bPx = IntArray(n)
        src.getPixels(sPx, 0, w, 0, 0, w, h)
        blurred.getPixels(bPx, 0, w, 0, 0, w, h)
        blurred.recycle()

        val cx = w * 0.5f
        val cy = h * 0.5f
        val maxDist = max(cx, cy).coerceAtLeast(1f)
        val keepCenter = clarity * 0.72f

        for (y in 0 until h) {
            val dy = (y - cy) / maxDist
            for (x in 0 until w) {
                val dx = (x - cx) / maxDist
                val dist = kotlin.math.sqrt(dx * dx + dy * dy).coerceIn(0f, 1.4f)
                val blurWeight = EffectsCommon.lerp(0.55f - keepCenter * 0.52f, 0.88f, (dist * 0.9f).coerceIn(0f, 1f))
                    .coerceIn(0.08f, 0.94f)
                val idx = y * w + x
                val sp = sPx[idx]
                val bp = bPx[idx]
                val a = (sp ushr 24) and 0xFF
                val sr = (sp ushr 16) and 0xFF
                val sg = (sp ushr 8) and 0xFF
                val sb = sp and 0xFF
                val br = (bp ushr 16) and 0xFF
                val bg = (bp ushr 8) and 0xFF
                val bb = bp and 0xFF
                val r = EffectsCommon.lerp(sr.toFloat(), br.toFloat(), blurWeight) + glow * br * 0.14f
                val g = EffectsCommon.lerp(sg.toFloat(), bg.toFloat(), blurWeight) + glow * bg * 0.14f
                val b = EffectsCommon.lerp(sb.toFloat(), bb.toFloat(), blurWeight) + glow * bb * 0.14f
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
}
