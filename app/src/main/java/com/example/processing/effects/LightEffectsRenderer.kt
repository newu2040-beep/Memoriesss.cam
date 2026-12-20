package com.example.processing.effects

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Genuine light-compositing renderers for all 10 Light Effects.
 */
object LightEffectsRenderer {

    fun render(src: Bitmap, item: EffectStackItem, type: EffectType): Bitmap = when (type) {
        EffectType.LENS_FLARE -> renderLensFlare(src, item)
        EffectType.SUN_FLARE -> renderSunFlare(src, item)
        EffectType.LIGHT_LEAKS -> renderLightLeaks(src, item)
        EffectType.PRISM_LIGHT -> renderPrismLight(src, item)
        EffectType.FLASH_BLOOM -> renderFlashBloom(src, item)
        EffectType.GLOW_TRAILS -> renderGlowTrails(src, item)
        EffectType.SUN_RAYS -> renderSunRays(src, item)
        EffectType.RAINBOW_GLARE -> renderRainbowGlare(src, item)
        EffectType.GOLDEN_HOUR -> renderGoldenHour(src, item)
        EffectType.LIGHT_STREAKS -> renderLightStreaks(src, item)
        else -> EffectsCommon.copyMutable(src)
    }

    private fun renderLensFlare(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)
        val minDim = min(w, h).toFloat()

        val sx = item.param("posX") * w
        val sy = item.param("posY") * h
        val size = 0.55f + item.param("size") * 1.1f
        val rotRad = item.param("rotation") * PI.toFloat() * 2f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)
        val tint = item.colorHex.toInt()
        val tr = Color.red(tint); val tg = Color.green(tint); val tb = Color.blue(tint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val coreR = minDim * 0.28f * size
        paint.shader = RadialGradient(
            sx, sy, coreR,
            intArrayOf(
                Color.argb((250 * opacity).roundToInt(), 255, 255, 255),
                Color.argb((190 * opacity).roundToInt(), tr, tg, tb),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.24f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(sx, sy, coreR, paint)

        // Ghost optical elements along axis through center
        val cx = w * 0.5f; val cy = h * 0.5f
        val vx = cx - sx; val vy = cy - sy
        val offsets = floatArrayOf(0.42f, 0.85f, 1.32f, 1.72f, -0.35f)
        val radii = floatArrayOf(0.06f, 0.11f, 0.05f, 0.14f, 0.045f)
        val ghostColors = intArrayOf(
            Color.rgb(tr, tg, tb),
            Color.rgb(120, 225, 255),
            Color.rgb(255, 165, 200),
            Color.rgb(175, 255, 195),
            tint
        )
        for (i in offsets.indices) {
            val gx = sx + vx * offsets[i]
            val gy = sy + vy * offsets[i]
            val gr = minDim * radii[i] * size
            val gc = ghostColors[i]
            val ga = ((90 - i * 10).coerceAtLeast(35) * opacity).roundToInt()
            paint.shader = RadialGradient(
                gx, gy, gr,
                intArrayOf(
                    Color.argb(ga / 3, Color.red(gc), Color.green(gc), Color.blue(gc)),
                    Color.argb(ga, Color.red(gc), Color.green(gc), Color.blue(gc)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(gx, gy, gr, paint)
        }

        // Thin horizontal rotated flare spike
        paint.shader = LinearGradient(
            sx - cos(rotRad) * coreR * 1.9f, sy - sin(rotRad) * coreR * 1.9f,
            sx + cos(rotRad) * coreR * 1.9f, sy + sin(rotRad) * coreR * 1.9f,
            intArrayOf(Color.TRANSPARENT, Color.argb((175 * opacity).roundToInt(), 255, 248, 225), Color.TRANSPARENT),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.strokeWidth = max(2f, minDim * 0.01f * size)
        canvas.drawLine(
            sx - cos(rotRad) * coreR * 1.9f, sy - sin(rotRad) * coreR * 1.9f,
            sx + cos(rotRad) * coreR * 1.9f, sy + sin(rotRad) * coreR * 1.9f,
            paint
        )

        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, opacity)
        overlay.recycle()
        return out
    }

    private fun renderSunFlare(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)
        val minDim = min(w, h).toFloat()

        val sx = item.param("posX") * w
        val sy = item.param("posY") * h
        val size = 0.55f + item.param("size") * 1.25f
        val rays = item.param("rays")
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)
        val tint = item.colorHex.toInt()
        val tr = Color.red(tint); val tg = Color.green(tint); val tb = Color.blue(tint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val glowR = max(w, h) * 0.62f * size
        paint.shader = RadialGradient(
            sx, sy, glowR,
            intArrayOf(
                Color.argb((255 * opacity).roundToInt(), 255, 252, 238),
                Color.argb((205 * opacity).roundToInt(), tr, tg, tb),
                Color.argb((75 * opacity).roundToInt(), tr, (tg * 0.7f).roundToInt(), (tb * 0.4f).roundToInt()),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.22f, 0.56f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        val spikeCount = 12
        paint.shader = null
        canvas.save()
        canvas.translate(sx, sy)
        for (i in 0 until spikeCount) {
            canvas.rotate(360f / spikeCount)
            val len = minDim * (0.28f + (i % 2) * 0.22f) * size
            paint.shader = LinearGradient(
                0f, 0f, len, 0f,
                Color.argb(((85 + rays * 130) * opacity).roundToInt(), 255, 240, 200),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            paint.strokeWidth = max(2f, minDim * (0.012f + (1f - rays) * 0.028f) * size)
            canvas.drawLine(0f, 0f, len, 0f, paint)
        }
        canvas.restore()

        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, opacity)
        overlay.recycle()
        return out
    }

    private fun renderLightLeaks(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val tintIndex = item.intParam("tint") // Orange, Red, Pink, Yellow, Purple, Blue
        val (c1, c2) = when (tintIndex) {
            0 -> Color.rgb(255, 130, 35) to Color.rgb(255, 205, 90)
            1 -> Color.rgb(255, 42, 42) to Color.rgb(255, 120, 75)
            2 -> Color.rgb(255, 90, 175) to Color.rgb(255, 175, 220)
            3 -> Color.rgb(255, 220, 60) to Color.rgb(255, 245, 170)
            4 -> Color.rgb(170, 75, 255) to Color.rgb(245, 130, 255)
            else -> Color.rgb(65, 165, 255) to Color.rgb(130, 235, 255)
        }
        val px = item.param("posX") * w
        val py = item.param("posY") * h
        val size = 0.4f + item.param("size") * 0.9f
        val rotDeg = item.param("rotation") * 360f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.save()
        canvas.rotate(rotDeg, px, py)
        val r = max(w, h) * 0.65f * size
        paint.shader = RadialGradient(
            px, py, r,
            intArrayOf(
                Color.argb((235 * opacity).roundToInt(), Color.red(c2), Color.green(c2), Color.blue(c2)),
                Color.argb((185 * opacity).roundToInt(), Color.red(c1), Color.green(c1), Color.blue(c1)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawOval(px - r * 0.68f, py - r, px + r * 0.68f, py + r, paint)
        canvas.restore()

        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, opacity)
        overlay.recycle()
        return out
    }

    private fun renderPrismLight(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val px = item.param("posX") * w
        val py = item.param("posY") * h
        val size = 0.35f + item.param("size") * 0.95f
        val rotDeg = (item.param("rotation") - 0.5f) * 180f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)
        val band = max(w, h) * 0.45f * size

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                px - band, py, px + band, py,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((165 * opacity).roundToInt(), 255, 70, 110),
                    Color.argb((185 * opacity).roundToInt(), 255, 225, 85),
                    Color.argb((170 * opacity).roundToInt(), 75, 235, 200),
                    Color.argb((165 * opacity).roundToInt(), 110, 130, 255),
                    Color.argb((140 * opacity).roundToInt(), 220, 95, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.16f, 0.34f, 0.52f, 0.7f, 0.86f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.rotate(rotDeg, px, py)
        canvas.drawRect(-w.toFloat(), -h.toFloat(), w * 2f, h * 2f, paint)
        canvas.restore()

        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, opacity)
        overlay.recycle()
        return out
    }

    private fun renderFlashBloom(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val fx = item.param("posX") * w
        val fy = item.param("posY") * h
        val size = 0.45f + item.param("size") * 0.95f
        val falloff = item.param("falloff")
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)
        val tint = item.colorHex.toInt()
        val r = max(w, h) * 0.78f * size

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                fx, fy, r,
                intArrayOf(
                    Color.argb((230 * opacity).roundToInt(), Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.argb(((150 * (1f - falloff * 0.5f)) * opacity).roundToInt(), Color.red(tint), Color.green(tint), Color.blue(tint)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.38f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, opacity)
        overlay.recycle()
        return out
    }

    private fun renderGlowTrails(src: Bitmap, item: EffectStackItem): Bitmap {
        val angleRad = item.param("angle") * PI.toFloat() * 2f
        val len = max(6f, item.param("length") * min(src.width, src.height) * 0.14f)
        val threshold = 0.35f + item.param("threshold") * 0.58f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)

        val hi = EffectsCommon.extractHighlights(
            src = src,
            threshold = threshold,
            softness = 0.25f,
            tintColor = item.colorHex.toInt(),
            tintStrength = 0.65f,
            boost = 1.2f
        )
        val w = src.width; val h = src.height
        val trail = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(trail)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val steps = 8
        for (i in 1..steps) {
            val f = i.toFloat() / steps
            paint.alpha = ((1f - f * 0.72f) * 160f).roundToInt().coerceIn(10, 180)
            canvas.drawBitmap(hi, cos(angleRad) * len * f, sin(angleRad) * len * f, paint)
        }
        hi.recycle()

        val blurred = EffectsCommon.fastGaussianBlur(trail, max(2, (min(w, h) * 0.012f).roundToInt()), passes = 1)
        trail.recycle()
        val out = EffectsCommon.blendBitmaps(src, blurred, item.blendMode, opacity * 0.85f)
        blurred.recycle()
        return out
    }

    private fun renderSunRays(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val ox = item.param("posX") * w
        val oy = item.param("posY") * h
        val count = (6 + (item.param("count") * 14f).roundToInt()).coerceIn(6, 20)
        val spread = 0.5f + item.param("size") * 0.9f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)
        val tint = item.colorHex.toInt()
        val tr = Color.red(tint); val tg = Color.green(tint); val tb = Color.blue(tint)

        val maxR = max(w, h) * 1.45f * spread
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val colors = IntArray(count * 2 + 1)
        for (i in colors.indices) {
            colors[i] = if (i % 2 == 0) Color.argb((140 * opacity).roundToInt(), tr, tg, tb) else Color.TRANSPARENT
        }
        paint.shader = SweepGradient(ox, oy, colors, null)
        canvas.drawCircle(ox, oy, maxR, paint)

        val soft = EffectsCommon.fastGaussianBlur(overlay, max(3, (min(w, h) * 0.025f).roundToInt()), passes = 1)
        overlay.recycle()
        val out = EffectsCommon.blendBitmaps(src, soft, item.blendMode, opacity)
        soft.recycle()
        return out
    }

    private fun renderRainbowGlare(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val cx = item.param("posX") * w
        val cy = item.param("posY") * h
        val size = 0.4f + item.param("size") * 0.85f
        val rotDeg = item.param("rotation") * 360f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)
        val r = max(w, h) * 0.65f * size

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb((130 * opacity).roundToInt(), 255, 80, 120),
                    Color.argb((145 * opacity).roundToInt(), 255, 225, 90),
                    Color.argb((130 * opacity).roundToInt(), 90, 235, 190),
                    Color.argb((130 * opacity).roundToInt(), 110, 155, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.32f, 0.48f, 0.60f, 0.72f, 0.84f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.rotate(rotDeg, cx, cy)
        canvas.drawCircle(cx, cy, r, paint)
        canvas.restore()

        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, opacity)
        overlay.recycle()
        return out
    }

    private fun renderGoldenHour(src: Bitmap, item: EffectStackItem): Bitmap {
        val w = src.width
        val h = src.height
        val overlay = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(overlay)

        val sx = item.param("posX") * w
        val sy = item.param("posY") * h
        val warmth = item.param("warmth")
        val size = 0.55f + item.param("size") * 0.85f
        val tint = item.colorHex.toInt()
        val tr = Color.red(tint); val tg = Color.green(tint); val tb = Color.blue(tint)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sx, sy, max(w, h) * 1.15f * size,
                intArrayOf(
                    Color.argb((220 * warmth).roundToInt().coerceIn(0, 235), 255, 220, 130),
                    Color.argb((175 * warmth).roundToInt().coerceIn(0, 210), tr, tg, tb),
                    Color.argb((60 * warmth).roundToInt().coerceIn(0, 110), 185, 85, 35)
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        val out = EffectsCommon.blendBitmaps(src, overlay, item.blendMode, 0.45f + warmth * 0.42f)
        overlay.recycle()
        return out
    }

    private fun renderLightStreaks(src: Bitmap, item: EffectStackItem): Bitmap {
        val dir = item.intParam("direction") // 0 Horizontal, 1 Vertical, 2 Diag /, 3 Diag \
        val len = max(8f, item.param("length") * min(src.width, src.height) * 0.22f)
        val threshold = 0.45f + item.param("threshold") * 0.48f
        val opacity = item.param("opacity").coerceIn(0.1f, 1f)

        val hi = EffectsCommon.extractHighlights(
            src = src,
            threshold = threshold,
            softness = 0.20f,
            tintColor = item.colorHex.toInt(),
            tintStrength = 0.72f,
            boost = 1.35f
        )
        val (dx, dy) = when (dir) {
            0 -> len to 0f
            1 -> 0f to len
            2 -> len * 0.707f to -len * 0.707f
            else -> len * 0.707f to len * 0.707f
        }
        val w = src.width; val h = src.height
        val streak = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(streak)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val samples = 9
        val half = (samples - 1) * 0.5f
        for (i in 0 until samples) {
            val t = (i - half) / half
            val falloff = 1f - kotlin.math.abs(t) * 0.65f
            paint.alpha = (falloff * 145f).roundToInt().coerceIn(20, 180)
            canvas.drawBitmap(hi, dx * t, dy * t, paint)
        }
        hi.recycle()

        val out = EffectsCommon.blendBitmaps(src, streak, item.blendMode, opacity)
        streak.recycle()
        return out
    }
}
