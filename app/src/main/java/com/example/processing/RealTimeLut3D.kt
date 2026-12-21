package com.example.processing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.util.LruCache
import com.example.data.model.FilmFilterSpec
import com.example.data.model.PhotoAdjustments
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.math.cbrt
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Metadata record for a persisted, lossless 3D LUT stored in app-private storage.
 */
data class ImportedLutEntry(
    val id: String,
    val name: String,
    val formatLabel: String,
    val cubeSize: Int,
    val filePath: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * True, lossless 3D LUT cube used by BOTH:
 *  - the real-time OpenGL ES 3.0 GPU camera shader (`GL_TEXTURE_3D` / `sampler3D`), and
 *  - CPU trilinear interpolation for photo capture, Studio editing, and high-res exports.
 *
 * Internal lattice order matches `.cube` standard:
 *   index = (r + g * size + b * size * size) * 3   (R fastest, then G, then B)
 */
class RealTimeLut3D(
    val name: String,
    val formatLabel: String,
    val size: Int,
    /** RGB floats in [0..1], length == size * size * size * 3. */
    val data: FloatArray,
    val domainMin: FloatArray = floatArrayOf(0f, 0f, 0f),
    val domainMax: FloatArray = floatArrayOf(1f, 1f, 1f)
) {
    init {
        require(size in 2..65) { "Unsupported LUT cube size: $size" }
        require(data.size == size * size * size * 3) {
            "Expected ${size * size * size * 3} floats for ${size}³ LUT, got ${data.size}"
        }
    }

    /**
     * Evaluates the exact 3D LUT using trilinear interpolation across the 8 surrounding cube vertices.
     * Supports arbitrary non-linear color grading, split-toning, channel swaps, and curves.
     */
    fun sampleTrilinear(rIn: Float, gIn: Float, bIn: Float, outRgb: FloatArray) {
        val rn = ((rIn - domainMin[0]) / max(1e-5f, domainMax[0] - domainMin[0])).coerceIn(0f, 1f)
        val gn = ((gIn - domainMin[1]) / max(1e-5f, domainMax[1] - domainMin[1])).coerceIn(0f, 1f)
        val bn = ((bIn - domainMin[2]) / max(1e-5f, domainMax[2] - domainMin[2])).coerceIn(0f, 1f)

        val maxIdx = (size - 1).toFloat()
        val rx = rn * maxIdx
        val gx = gn * maxIdx
        val bx = bn * maxIdx

        val r0 = floor(rx).toInt().coerceIn(0, size - 1)
        val g0 = floor(gx).toInt().coerceIn(0, size - 1)
        val b0 = floor(bx).toInt().coerceIn(0, size - 1)
        val r1 = (r0 + 1).coerceAtMost(size - 1)
        val g1 = (g0 + 1).coerceAtMost(size - 1)
        val b1 = (b0 + 1).coerceAtMost(size - 1)

        val dr = rx - r0
        val dg = gx - g0
        val db = bx - b0

        val s = size
        val s2 = size * size
        val i000 = (r0 + g0 * s + b0 * s2) * 3
        val i100 = (r1 + g0 * s + b0 * s2) * 3
        val i010 = (r0 + g1 * s + b0 * s2) * 3
        val i110 = (r1 + g1 * s + b0 * s2) * 3
        val i001 = (r0 + g0 * s + b1 * s2) * 3
        val i101 = (r1 + g0 * s + b1 * s2) * 3
        val i011 = (r0 + g1 * s + b1 * s2) * 3
        val i111 = (r1 + g1 * s + b1 * s2) * 3

        val d = data
        for (c in 0 until 3) {
            val c00 = d[i000 + c] + (d[i100 + c] - d[i000 + c]) * dr
            val c10 = d[i010 + c] + (d[i110 + c] - d[i010 + c]) * dr
            val c01 = d[i001 + c] + (d[i101 + c] - d[i001 + c]) * dr
            val c11 = d[i011 + c] + (d[i111 + c] - d[i011 + c]) * dr
            val c0 = c00 + (c10 - c00) * dg
            val c1 = c01 + (c11 - c01) * dg
            outRgb[c] = (c0 + (c1 - c0) * db).coerceIn(0f, 1f)
        }
    }

    /**
     * Applies this exact 3D LUT to an Android Bitmap via trilinear interpolation.
     * Mutates a copy (returns a new ARGB_8888 Bitmap).
     */
    fun applyToBitmap(src: Bitmap, intensity: Float = 1f): Bitmap {
        val alphaMix = intensity.coerceIn(0f, 1f)
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        if (alphaMix <= 0.001f) {
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            return out
        }

        val inv255 = 1f / 255f
        val tmp = FloatArray(3)
        val invMix = 1f - alphaMix
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = p and 0xFF000000.toInt()
            val rf = ((p ushr 16) and 0xFF) * inv255
            val gf = ((p ushr 8) and 0xFF) * inv255
            val bf = (p and 0xFF) * inv255
            sampleTrilinear(rf, gf, bf, tmp)
            val nr = ((rf * invMix + tmp[0] * alphaMix) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val ng = ((gf * invMix + tmp[1] * alphaMix) * 255f + 0.5f).toInt().coerceIn(0, 255)
            val nb = ((bf * invMix + tmp[2] * alphaMix) * 255f + 0.5f).toInt().coerceIn(0, 255)
            pixels[i] = a or (nr shl 16) or (ng shl 8) or nb
        }
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    /**
     * Packs this cube into a direct RGBA8 ByteBuffer ready for `glTexImage3D(GL_TEXTURE_3D, ...)`.
     * Memory order matches OpenGL (width = R, height = G, depth = B).
     */
    fun toRgba3DBuffer(): ByteBuffer {
        val count = size * size * size
        val buf = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
        val d = data
        var srcIdx = 0
        for (i in 0 until count) {
            buf.put((d[srcIdx] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
            buf.put((d[srcIdx + 1] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
            buf.put((d[srcIdx + 2] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
            buf.put(255.toByte())
            srcIdx += 3
        }
        buf.position(0)
        return buf
    }

    /**
     * Packs this cube into a 2D horizontal strip atlas (`width = size * size, height = size`)
     * for OpenGL ES 2.0 fallback GPUs that lack native `GL_TEXTURE_3D`.
     */
    fun toRgba2DAtlasBuffer(): ByteBuffer {
        val width = size * size
        val height = size
        val buf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        val d = data
        val s = size
        val s2 = size * size
        for (g in 0 until s) {
            for (b in 0 until s) {
                for (r in 0 until s) {
                    val idx = (r + g * s + b * s2) * 3
                    buf.put((d[idx] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
                    buf.put((d[idx + 1] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
                    buf.put((d[idx + 2] * 255f + 0.5f).toInt().coerceIn(0, 255).toByte())
                    buf.put(255.toByte())
                }
            }
        }
        buf.position(0)
        return buf
    }

    /**
     * Saves losslessly in compact binary `.mlut3d` format (~431 KB for a 33³ float LUT).
     */
    fun saveToFile(file: File) {
        file.parentFile?.mkdirs()
        DataOutputStream(BufferedOutputStream(FileOutputStream(file))).use { out ->
            out.writeBytes(FILE_MAGIC)
            out.writeInt(FILE_VERSION)
            out.writeUTF(name)
            out.writeUTF(formatLabel)
            out.writeInt(size)
            for (i in 0..2) out.writeFloat(domainMin[i])
            for (i in 0..2) out.writeFloat(domainMax[i])
            for (v in data) out.writeFloat(v)
            out.flush()
        }
    }

    /**
     * Resamples this LUT cleanly to [targetSize]³ via trilinear interpolation (used only when
     * an imported cube exceeds the GPU hardware 65³ cap).
     */
    fun resample(targetSize: Int): RealTimeLut3D {
        if (targetSize == size) return this
        val out = FloatArray(targetSize * targetSize * targetSize * 3)
        val tmp = FloatArray(3)
        val denom = (targetSize - 1).toFloat()
        var dstIdx = 0
        for (b in 0 until targetSize) {
            val bf = b / denom
            for (g in 0 until targetSize) {
                val gf = g / denom
                for (r in 0 until targetSize) {
                    sampleTrilinear(r / denom, gf, bf, tmp)
                    out[dstIdx++] = tmp[0]
                    out[dstIdx++] = tmp[1]
                    out[dstIdx++] = tmp[2]
                }
            }
        }
        return RealTimeLut3D(
            name = name,
            formatLabel = "$formatLabel (${targetSize}³)",
            size = targetSize,
            data = out,
            domainMin = floatArrayOf(0f, 0f, 0f),
            domainMax = floatArrayOf(1f, 1f, 1f)
        )
    }

    companion object {
        private const val FILE_MAGIC = "MLUT3D01"
        private const val FILE_VERSION = 1

        private val fileCache = object : LruCache<String, RealTimeLut3D>(6) {}

        fun identity(size: Int = 17, name: String = "Identity"): RealTimeLut3D {
            val data = FloatArray(size * size * size * 3)
            val denom = (size - 1).toFloat()
            var idx = 0
            for (b in 0 until size) {
                for (g in 0 until size) {
                    for (r in 0 until size) {
                        data[idx++] = r / denom
                        data[idx++] = g / denom
                        data[idx++] = b / denom
                    }
                }
            }
            return RealTimeLut3D(name = name, formatLabel = "IDENTITY ${size}³", size = size, data = data)
        }

        /**
         * Builds a true 3D LUT cube from any built-in [FilmFilterSpec] + optional [PhotoAdjustments]
         * (including tone curve, split-toning, crushed blacks, and color matrix) so all 100 built-in
         * filters execute on the exact same real-time GPU `sampler3D` shader.
         */
        fun fromFilmFilter(
            spec: FilmFilterSpec,
            adj: PhotoAdjustments? = null,
            size: Int = 17
        ): RealTimeLut3D {
            val baseAdj = adj ?: PhotoAdjustments(filterId = spec.id, filterIntensity = 1f)
            val m = ImageProcessor.buildCombinedColorMatrix(
                baseAdj.copy(
                    exposure = 0f,
                    brightness = 0f,
                    temperature = 0f
                )
            ).array
            val intensity = baseAdj.filterIntensity.coerceIn(0f, 1f)
            val crushed = (spec.crushedBlacks * intensity).coerceIn(0f, 1f)
            val rolloff = (spec.highlightRolloff * intensity).coerceIn(0f, 1f)
            val shadowLift = (spec.shadowToneLift * intensity).coerceIn(0f, 1f)
            val warm = (baseAdj.splitWarmth + spec.splitWarmthBoost * intensity).coerceIn(0f, 1f)
            val cool = (baseAdj.splitCool + spec.splitCoolBoost * intensity).coerceIn(0f, 1f)
            val data = FloatArray(size * size * size * 3)
            val denom = (size - 1).toFloat()
            var idx = 0
            for (bi in 0 until size) {
                val b0 = (bi / denom) * 255f
                for (gi in 0 until size) {
                    val g0 = (gi / denom) * 255f
                    for (ri in 0 until size) {
                        val r0 = (ri / denom) * 255f
                        var r = (m[0] * r0 + m[1] * g0 + m[2] * b0 + m[4]) / 255f
                        var g = (m[5] * r0 + m[6] * g0 + m[7] * b0 + m[9]) / 255f
                        var b = (m[10] * r0 + m[11] * g0 + m[12] * b0 + m[14]) / 255f
                        val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 1f)
                        if (crushed > 0.01f && lum < 0.35f) {
                            val factor = 1f - crushed * ((0.35f - lum) / 0.35f) * 0.45f
                            r *= factor; g *= factor; b *= factor
                        }
                        if (shadowLift > 0.01f && lum < 0.38f) {
                            val lift = ((0.38f - lum) / 0.38f) * shadowLift * 0.09f
                            r += lift; g += lift; b += lift * 1.05f
                        }
                        if (rolloff > 0.01f && lum > 0.65f) {
                            val compress = ((lum - 0.65f) / 0.35f) * rolloff * 0.18f
                            r -= compress * 0.85f; g -= compress; b -= compress * 1.08f
                        }
                        if (warm > 0.01f) {
                            val w = lum * warm * 0.08f
                            r += w * 1.1f; g += w * 0.45f; b -= w * 0.7f
                        }
                        if (cool > 0.01f) {
                            val c = (1f - lum) * cool * 0.08f
                            r -= c * 0.6f; g += c * 0.15f; b += c * 1.1f
                        }
                        data[idx++] = r.coerceIn(0f, 1f)
                        data[idx++] = g.coerceIn(0f, 1f)
                        data[idx++] = b.coerceIn(0f, 1f)
                    }
                }
            }
            return RealTimeLut3D(
                name = spec.name,
                formatLabel = "FILTER ${size}³",
                size = size,
                data = data
            )
        }

        /**
         * Builds a true 3D LUT cube directly from a 4x5 Android [ColorMatrix].
         */
        fun fromColorMatrix(name: String, m: FloatArray, size: Int = 17): RealTimeLut3D {
            val data = FloatArray(size * size * size * 3)
            val denom = (size - 1).toFloat()
            var idx = 0
            for (bi in 0 until size) {
                val b0 = (bi / denom) * 255f
                for (gi in 0 until size) {
                    val g0 = (gi / denom) * 255f
                    for (ri in 0 until size) {
                        val r0 = (ri / denom) * 255f
                        data[idx++] = ((m[0] * r0 + m[1] * g0 + m[2] * b0 + m[4]) / 255f).coerceIn(0f, 1f)
                        data[idx++] = ((m[5] * r0 + m[6] * g0 + m[7] * b0 + m[9]) / 255f).coerceIn(0f, 1f)
                        data[idx++] = ((m[10] * r0 + m[11] * g0 + m[12] * b0 + m[14]) / 255f).coerceIn(0f, 1f)
                    }
                }
            }
            return RealTimeLut3D(name = name, formatLabel = "MATRIX ${size}³", size = size, data = data)
        }

        fun loadFromFile(path: String): RealTimeLut3D? {
            if (path.isBlank()) return null
            fileCache.get(path)?.let { return it }
            val file = File(path)
            if (!file.exists() || file.length() < 32L) return null
            return runCatching {
                DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
                    val magicBytes = ByteArray(8)
                    input.readFully(magicBytes)
                    val magic = String(magicBytes, Charsets.US_ASCII)
                    if (magic != FILE_MAGIC) return null
                    val version = input.readInt()
                    if (version != FILE_VERSION) return null
                    val name = input.readUTF()
                    val formatLabel = input.readUTF()
                    val size = input.readInt()
                    if (size !in 2..65) return null
                    val dMin = FloatArray(3) { input.readFloat() }
                    val dMax = FloatArray(3) { input.readFloat() }
                    val data = FloatArray(size * size * size * 3) { input.readFloat() }
                    RealTimeLut3D(name, formatLabel, size, data, dMin, dMax)
                }
            }.getOrNull()?.also { fileCache.put(path, it) }
        }

        /**
         * Losslessly parses `.cube`, `.3dl`, or `.json` LUT files into an exact [RealTimeLut3D].
         */
        fun parseText(fileName: String, content: String): RealTimeLut3D? {
            val cleanName = fileName
                .substringBeforeLast('.')
                .replace(Regex("[_\\-]+"), " ")
                .trim()
                .ifBlank { "Imported LUT" }
                .take(32)
            val lower = fileName.lowercase(Locale.US)
            return when {
                lower.endsWith(".json") || content.trimStart().startsWith("{") -> {
                    val preset = LutAndBreakdownEngine.parseTextLut(fileName, content) ?: return null
                    fromColorMatrix(preset.name, preset.colorMatrix, size = 17)
                }
                lower.endsWith(".3dl") -> parse3dl(cleanName, content)
                else -> parseCube(cleanName, content)
            }
        }

        /**
         * Parses an exact Adobe/Resolve `.cube` 3D LUT (or expands a 1D `.cube` curve into a 3D LUT).
         */
        fun parseCube(fallbackName: String, content: String): RealTimeLut3D? {
            var title = fallbackName
            var size3d = 0
            var size1d = 0
            val domainMin = floatArrayOf(0f, 0f, 0f)
            val domainMax = floatArrayOf(1f, 1f, 1f)
            val triplets = ArrayList<FloatArray>(35937)

            content.lineSequence().forEach { raw ->
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty()) return@forEach
                val upper = line.uppercase(Locale.US)
                when {
                    upper.startsWith("TITLE") -> {
                        val parsed = line.substringAfter(' ', "").trim().trim('"')
                        if (parsed.isNotBlank()) title = parsed.take(32)
                    }
                    upper.startsWith("LUT_3D_SIZE") -> {
                        size3d = line.substringAfter(' ', "").trim().toIntOrNull() ?: 0
                    }
                    upper.startsWith("LUT_1D_SIZE") -> {
                        size1d = line.substringAfter(' ', "").trim().toIntOrNull() ?: 0
                    }
                    upper.startsWith("DOMAIN_MIN") -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            domainMin[0] = parts[1].toFloatOrNull() ?: 0f
                            domainMin[1] = parts[2].toFloatOrNull() ?: 0f
                            domainMin[2] = parts[3].toFloatOrNull() ?: 0f
                        }
                    }
                    upper.startsWith("DOMAIN_MAX") -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            domainMax[0] = parts[1].toFloatOrNull() ?: 1f
                            domainMax[1] = parts[2].toFloatOrNull() ?: 1f
                            domainMax[2] = parts[3].toFloatOrNull() ?: 1f
                        }
                    }
                    else -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 3) {
                            val r = parts[0].toFloatOrNull()
                            val g = parts[1].toFloatOrNull()
                            val b = parts[2].toFloatOrNull()
                            if (r != null && g != null && b != null) {
                                triplets.add(floatArrayOf(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f)))
                            }
                        }
                    }
                }
            }

            // Support 1D .cube curves by expanding losslessly into a 17³ 3D cube
            if (size3d == 0 && size1d >= 2 && triplets.size >= size1d) {
                val cubeSize = 17
                val data = FloatArray(cubeSize * cubeSize * cubeSize * 3)
                val max1d = (size1d - 1).toFloat()
                val denom = (cubeSize - 1).toFloat()
                fun sample1d(ch: Int, v: Float): Float {
                    val x = (v.coerceIn(0f, 1f)) * max1d
                    val i0 = floor(x).toInt().coerceIn(0, size1d - 1)
                    val i1 = (i0 + 1).coerceAtMost(size1d - 1)
                    val t = x - i0
                    return triplets[i0][ch] + (triplets[i1][ch] - triplets[i0][ch]) * t
                }
                var idx = 0
                for (bi in 0 until cubeSize) {
                    val bo = sample1d(2, bi / denom)
                    for (gi in 0 until cubeSize) {
                        val go = sample1d(1, gi / denom)
                        for (ri in 0 until cubeSize) {
                            data[idx++] = sample1d(0, ri / denom)
                            data[idx++] = go
                            data[idx++] = bo
                        }
                    }
                }
                return RealTimeLut3D(title, "1D CUBE ${size1d}", cubeSize, data, domainMin, domainMax)
            }

            if (size3d < 2) {
                val guess = cbrt(triplets.size.toDouble()).roundToInt()
                if (guess >= 2 && guess * guess * guess == triplets.size) size3d = guess
            }
            val expected = size3d * size3d * size3d
            if (size3d < 2 || triplets.size < expected) return null

            val data = FloatArray(expected * 3)
            var idx = 0
            for (i in 0 until expected) {
                val t = triplets[i]
                data[idx++] = t[0]
                data[idx++] = t[1]
                data[idx++] = t[2]
            }
            val parsed = RealTimeLut3D(title, "CUBE ${size3d}³", size3d, data, domainMin, domainMax)
            return if (size3d > 65) parsed.resample(33) else parsed
        }

        /**
         * Parses an exact Autodesk/Flame `.3dl` 3D LUT, reordering from B-fastest (.3dl) to
         * R-fastest (OpenGL/internal).
         */
        fun parse3dl(fallbackName: String, content: String): RealTimeLut3D? {
            val triplets = ArrayList<FloatArray>(35937)
            var maxVal = 0f
            content.lineSequence().forEach { raw ->
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty()) return@forEach
                val parts = line.split(Regex("\\s+"))
                if (parts.size == 3) {
                    val r = parts[0].toFloatOrNull()
                    val g = parts[1].toFloatOrNull()
                    val b = parts[2].toFloatOrNull()
                    if (r != null && g != null && b != null) {
                        maxVal = max(maxVal, max(r, max(g, b)))
                        triplets.add(floatArrayOf(r, g, b))
                    }
                }
            }
            val size = cbrt(triplets.size.toDouble()).roundToInt()
            if (size < 2 || size * size * size != triplets.size) return null
            val norm = when {
                maxVal > 4096f -> 65535f
                maxVal > 1024f -> 4095f
                maxVal > 256f -> 1023f
                maxVal > 1.5f -> 255f
                else -> 1f
            }
            val data = FloatArray(size * size * size * 3)
            val s2 = size * size
            for (ri in 0 until size) {
                for (gi in 0 until size) {
                    for (bi in 0 until size) {
                        val srcIdx = bi + gi * size + ri * s2
                        val dstIdx = (ri + gi * size + bi * s2) * 3
                        val t = triplets[srcIdx]
                        data[dstIdx] = (t[0] / norm).coerceIn(0f, 1f)
                        data[dstIdx + 1] = (t[1] / norm).coerceIn(0f, 1f)
                        data[dstIdx + 2] = (t[2] / norm).coerceIn(0f, 1f)
                    }
                }
            }
            val parsed = RealTimeLut3D(fallbackName, "3DL ${size}³", size, data)
            return if (size > 65) parsed.resample(33) else parsed
        }

        /**
         * Extracts the exact 3D LUT cube directly from a Hald CLUT PNG image (zero matrix fitting).
         */
        fun parseHaldClutBitmap(fileName: String, bmp: Bitmap): RealTimeLut3D? {
            val cleanName = fileName
                .substringBeforeLast('.')
                .replace(Regex("[_\\-]+"), " ")
                .trim()
                .ifBlank { "Imported CLUT" }
                .take(32)
            val totalPixels = bmp.width * bmp.height
            val cubeSize = cbrt(totalPixels.toDouble()).roundToInt()
            if (cubeSize < 4 || cubeSize * cubeSize * cubeSize != totalPixels) return null

            val pixels = IntArray(totalPixels)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val data = FloatArray(totalPixels * 3)
            val inv255 = 1f / 255f
            var dstIdx = 0
            for (i in 0 until totalPixels) {
                val p = pixels[i]
                data[dstIdx++] = ((p ushr 16) and 0xFF) * inv255
                data[dstIdx++] = ((p ushr 8) and 0xFF) * inv255
                data[dstIdx++] = (p and 0xFF) * inv255
            }
            val parsed = RealTimeLut3D(cleanName, "HALD ${cubeSize}³", cubeSize, data)
            return if (cubeSize > 36) parsed.resample(33) else parsed
        }
    }
}

/**
 * Persists imported lossless `.mlut3d` files and their catalog index in app-private storage.
 */
object LutLibraryStore {
    private const val DIR_NAME = "luts"
    private const val INDEX_FILE = "index.json"

    private fun lutDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }
    private fun indexFile(context: Context): File = File(lutDir(context), INDEX_FILE)

    fun listEntries(context: Context): List<ImportedLutEntry> {
        val file = indexFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = mutableListOf<ImportedLutEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val path = o.optString("filePath", "")
                if (path.isNotBlank() && File(path).exists()) {
                    out.add(
                        ImportedLutEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.optString("name", "Imported LUT"),
                            formatLabel = o.optString("formatLabel", "3D LUT"),
                            cubeSize = o.optInt("cubeSize", 17),
                            filePath = path,
                            createdAtMs = o.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }
            out.sortedByDescending { it.createdAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveLut(context: Context, lut: RealTimeLut3D): ImportedLutEntry {
        val id = "lut_${UUID.randomUUID().toString().take(10)}"
        val file = File(lutDir(context), "$id.mlut3d")
        lut.saveToFile(file)
        val entry = ImportedLutEntry(
            id = id,
            name = lut.name,
            formatLabel = lut.formatLabel,
            cubeSize = lut.size,
            filePath = file.absolutePath,
            createdAtMs = System.currentTimeMillis()
        )
        val updated = listOf(entry) + listEntries(context)
        writeIndex(context, updated)
        return entry
    }

    fun deleteEntry(context: Context, id: String) {
        val current = listEntries(context)
        current.firstOrNull { it.id == id }?.let { entry ->
            runCatching { File(entry.filePath).delete() }
        }
        writeIndex(context, current.filterNot { it.id == id })
    }

    private fun writeIndex(context: Context, entries: List<ImportedLutEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("formatLabel", e.formatLabel)
                put("cubeSize", e.cubeSize)
                put("filePath", e.filePath)
                put("createdAtMs", e.createdAtMs)
            })
        }
        runCatching {
            indexFile(context).writeText(arr.toString(), Charsets.UTF_8)
        }
    }
}
