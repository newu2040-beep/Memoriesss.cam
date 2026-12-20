package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType

/**
 * Genuine skin-tone safe color grading renderers for all 12 Color & Mood Effects.
 */
object ColorMoodEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.PASTEL_FADE -> applyGrade(
            src = src,
            exposure = 0.08f,
            contrast = 0.88f,
            saturation = 0.62f + item.param("saturation") * 0.42f,
            fade = item.param("fade") * 38f,
            warmR = (item.param("warmth") - 0.45f) * 28f,
            warmB = (0.55f - item.param("warmth")) * 24f,
            shadowTint = Color.rgb(32, 26, 38),
            hiTint = Color.rgb(255, 244, 232),
            tintAmount = 0.16f
        )
        EffectType.CINEMATIC_TEAL_ORANGE -> applyGrade(
            src = src,
            exposure = 0f,
            contrast = 0.94f + item.param("contrast") * 0.36f,
            saturation = 1.08f,
            fade = 6f,
            warmR = 0f,
            warmB = 0f,
            shadowTint = Color.rgb(18, 92, 108),
            hiTint = Color.rgb(255, 162, 74),
            tintAmount = 0.16f + (item.param("teal") + item.param("orange")) * 0.14f,
            skinSafe = true
        )
        EffectType.WARM_VINTAGE -> applyGrade(
            src = src,
            exposure = 0.03f,
            contrast = 0.96f,
            saturation = 0.90f,
            fade = item.param("fade") * 34f,
            warmR = item.param("temperature") * 36f,
            warmG = (item.param("tint") - 0.5f) * -18f,
            warmB = -item.param("temperature") * 26f,
            shadowTint = Color.rgb(42, 28, 16),
            hiTint = Color.rgb(255, 224, 168),
            tintAmount = 0.18f
        )
        EffectType.COOL_BLUE -> applyGrade(
            src = src,
            exposure = 0.0f,
            contrast = 0.92f + item.param("contrast") * 0.28f,
            saturation = 0.92f,
            fade = item.param("shadows") * 26f,
            warmR = -item.param("coolness") * 28f,
            warmB = item.param("coolness") * 36f,
            shadowTint = Color.rgb(18, 42, 78),
            hiTint = Color.rgb(218, 238, 255),
            tintAmount = 0.20f
        )
        EffectType.ROSE_PINK -> applyGrade(
            src = src,
            exposure = (item.param("brightness") - 0.45f) * 0.26f,
            contrast = 0.96f,
            saturation = 0.96f,
            fade = item.param("fade") * 28f,
            warmR = item.param("blush") * 28f,
            warmG = -item.param("blush") * 12f,
            warmB = item.param("blush") * 16f,
            shadowTint = Color.rgb(48, 24, 38),
            hiTint = Color.rgb(255, 206, 222),
            tintAmount = 0.20f,
            skinSafe = true
        )
        EffectType.MOODY_DARK -> applyGrade(
            src = src,
            exposure = -0.06f - item.param("exposure") * 0.24f,
            contrast = 1.0f + item.param("contrast") * 0.36f,
            saturation = 0.56f + item.param("saturation") * 0.52f,
            fade = 10f,
            warmR = -6f,
            warmB = 8f,
            shadowTint = Color.rgb(16, 22, 28),
            hiTint = Color.rgb(228, 218, 204),
            tintAmount = 0.14f
        )
        EffectType.GOLDEN_FILM -> applyGrade(
            src = src,
            exposure = 0.04f,
            contrast = 1.06f,
            saturation = 0.85f + item.param("vibrance") * 0.42f,
            fade = 12f,
            warmR = item.param("gold") * 34f,
            warmG = item.param("gold") * 18f,
            warmB = -item.param("gold") * 28f,
            shadowTint = Color.rgb(38, 26, 12),
            hiTint = Color.rgb(255, 222, 124),
            tintAmount = 0.16f + item.param("highlights") * 0.12f,
            skinSafe = true
        )
        EffectType.FADED_MEMORIES -> applyGrade(
            src = src,
            exposure = 0.05f,
            contrast = 0.84f,
            saturation = 0.45f + item.param("saturation") * 0.42f,
            fade = 14f + item.param("fade") * 44f,
            warmR = (item.param("warmth") - 0.35f) * 26f,
            warmB = (0.65f - item.param("warmth")) * 18f,
            shadowTint = Color.rgb(44, 38, 34),
            hiTint = Color.rgb(245, 236, 216),
            tintAmount = 0.16f
        )
        EffectType.DREAMY_LAVENDER -> applyGrade(
            src = src,
            exposure = (item.param("brightness") - 0.45f) * 0.24f,
            contrast = 0.92f,
            saturation = 0.94f,
            fade = item.param("fade") * 30f,
            warmR = item.param("lavender") * 18f,
            warmG = -item.param("lavender") * 10f,
            warmB = item.param("lavender") * 32f,
            shadowTint = Color.rgb(46, 30, 68),
            hiTint = Color.rgb(232, 212, 255),
            tintAmount = 0.22f
        )
        EffectType.MUTED_GREEN -> applyGrade(
            src = src,
            exposure = -0.02f,
            contrast = 0.94f + item.param("contrast") * 0.22f,
            saturation = 0.72f,
            fade = item.param("fade") * 30f,
            warmR = -item.param("sage") * 18f,
            warmG = item.param("sage") * 20f,
            warmB = -item.param("sage") * 6f,
            shadowTint = Color.rgb(20, 38, 28),
            hiTint = Color.rgb(220, 236, 216),
            tintAmount = 0.20f
        )
        EffectType.MONOCHROME_MOOD -> renderMonochromeMood(src, item)
        EffectType.DUOTONE_MOOD -> CreativeGlitchEffectsRenderer.applyDuotone(
            src = src,
            lightColor = item.colorHex.toInt(),
            darkColor = item.secondaryColorHex.toInt(),
            contrast = 1.05f,
            midpoint = item.param("balance"),
            strength = item.param("saturation").coerceIn(0.2f, 1f)
        )
        else -> EffectsCommon.copyMutable(src)
    }

    private fun renderMonochromeMood(src: Bitmap, item: EffectStackItem): Bitmap {
        val tone = item.intParam("tone") // 0 Pure, 1 Warm Silver, 2 Cool Selenium, 3 Sepia
        val contrast = 0.78f + item.param("contrast") * 0.72f
        val hiAdj = (item.param("highlights") - 0.5f) * 38f
        val shAdj = (item.param("shadows") - 0.5f) * 42f

        val (tr, tg, tb) = when (tone) {
            1 -> Triple(1.06f, 1.02f, 0.95f)
            2 -> Triple(0.93f, 0.98f, 1.08f)
            3 -> Triple(1.14f, 0.98f, 0.78f)
            else -> Triple(1f, 1f, 1f)
        }
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            var lum = 0.299f * ((p ushr 16) and 0xFF) +
                0.587f * ((p ushr 8) and 0xFF) +
                0.114f * (p and 0xFF)
            val norm = lum / 255f
            lum += shAdj * (1f - norm) + hiAdj * norm
            lum = (lum - 128f) * contrast + 128f
            px[i] = (a shl 24) or
                (EffectsCommon.clamp255(lum * tr) shl 16) or
                (EffectsCommon.clamp255(lum * tg) shl 8) or
                EffectsCommon.clamp255(lum * tb)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun applyGrade(
        src: Bitmap,
        exposure: Float,
        contrast: Float,
        saturation: Float,
        fade: Float,
        warmR: Float,
        warmG: Float = 0f,
        warmB: Float,
        shadowTint: Int,
        hiTint: Int,
        tintAmount: Float,
        skinSafe: Boolean = false
    ): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val expMul = Math.pow(2.0, exposure.toDouble()).toFloat()
        val sr = Color.red(shadowTint).toFloat()
        val sg = Color.green(shadowTint).toFloat()
        val sb = Color.blue(shadowTint).toFloat()
        val hr = Color.red(hiTint).toFloat()
        val hg = Color.green(hiTint).toFloat()
        val hb = Color.blue(hiTint).toFloat()

        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            var r = ((p ushr 16) and 0xFF) * expMul
            var g = ((p ushr 8) and 0xFF) * expMul
            var b = (p and 0xFF) * expMul

            val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 255f)
            val lNorm = lum / 255f

            // Gentle skin-tone preservation reduces extreme shift on warm midtones
            val isSkin = skinSafe && r > g && g > b && (r - b) > 18f && lNorm in 0.25f..0.85f
            val tintFactor = if (isSkin) tintAmount * 0.42f else tintAmount

            r = lum + (r - lum) * saturation
            g = lum + (g - lum) * saturation
            b = lum + (b - lum) * saturation

            r = (r - 128f) * contrast + 128f + warmR + fade * (1f - lNorm * 0.5f)
            g = (g - 128f) * contrast + 128f + warmG + fade * (1f - lNorm * 0.5f)
            b = (b - 128f) * contrast + 128f + warmB + fade * (1f - lNorm * 0.5f)

            val shW = (1f - lNorm) * tintFactor
            val hiW = lNorm * tintFactor
            r = r * (1f - shW - hiW) + sr * shW + hr * hiW
            g = g * (1f - shW - hiW) + sg * shW + hg * hiW
            b = b * (1f - shW - hiW) + sb * shW + hb * hiW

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
