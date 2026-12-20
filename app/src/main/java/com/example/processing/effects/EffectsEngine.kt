package com.example.processing.effects

import android.graphics.Bitmap
import com.example.data.model.EffectBlendMode
import com.example.data.model.EffectCategory
import com.example.data.model.EffectStackItem
import com.example.data.model.EffectType

/**
 * Unified non-destructive effect stacking pipeline for Memoriesss v3.0 Aestheticplay.
 * Runs cleanly on both low-res real-time previews and full-resolution exports with OOM safety.
 */
object EffectsEngine {

    /**
     * Applies every enabled effect in [stack] sequentially in pipeline order.
     * Always returns a fresh mutable bitmap when any effect runs; returns [source] untouched
     * when the stack has no active effects.
     */
    fun applyStack(
        source: Bitmap,
        stack: List<EffectStackItem>
    ): Bitmap {
        val active = stack.filter { it.enabled && it.intensity > 0.005f && it.type != null }
        if (active.isEmpty()) return source

        var current = source
        active.forEach { item ->
            val next = try {
                applySingle(current, item)
            } catch (_: OutOfMemoryError) {
                System.gc()
                current
            } catch (_: Exception) {
                current
            }
            if (next !== current && current !== source && !current.isRecycled) {
                current.recycle()
            }
            current = next
        }
        return current
    }

    /**
     * Renders one [EffectStackItem] onto [src] and blends back by [item.intensity].
     */
    fun applySingle(src: Bitmap, item: EffectStackItem): Bitmap {
        val type = item.type ?: return src
        val intensity = item.intensity.coerceIn(0f, 1f)
        if (intensity <= 0.005f) return EffectsCommon.copyMutable(src)

        val effected = when (type.category) {
            EffectCategory.DREAMY -> DreamyEffectsRenderer.render(src, item, type)
            EffectCategory.OPTICAL -> OpticalEffectsRenderer.render(src, item, type)
            EffectCategory.MOTION_BLUR -> MotionBlurEffectsRenderer.render(src, item, type)
            EffectCategory.LIGHT -> LightEffectsRenderer.render(src, item, type)
            EffectCategory.FILM_VINTAGE -> FilmVintageEffectsRenderer.render(src, item, type)
            EffectCategory.CREATIVE_GLITCH -> CreativeGlitchEffectsRenderer.render(src, item, type)
            EffectCategory.COLOR_MOOD -> ColorMoodEffectsRenderer.render(src, item, type)
        }

        if (intensity >= 0.995f) return effected
        val blended = EffectsCommon.blendBitmaps(src, effected, EffectBlendMode.NORMAL, intensity)
        if (effected !== src && effected !== blended && !effected.isRecycled) {
            effected.recycle()
        }
        return blended
    }

    /**
     * Fast live thumbnail renderer used by the Effects Studio browser cards.
     */
    fun renderThumbnail(tinySample: Bitmap, type: EffectType): Bitmap {
        val previewItem = EffectStackItem.fromType(type)
        return try {
            applySingle(tinySample, previewItem)
        } catch (_: Exception) {
            EffectsCommon.copyMutable(tinySample)
        }
    }
}
