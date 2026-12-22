package com.example.processing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.model.FilmFilterSpec
import com.example.data.model.PhotoAdjustments
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class LutExportFormat(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    CUBE("cube", ".CUBE (3D LUT)", "cube", "text/plain", "Premiere · DaVinci · CapCut · VN"),
    THREEDL("3dl", ".3DL (12-bit)", "3dl", "text/plain", "Autodesk · Flame · Resolve"),
    HALD_PNG("hald", "Hald CLUT .PNG", "png", "image/png", "Darktable · RawTherapee · Mobile"),
    JSON("json", ".JSON Recipe", "json", "application/json", "Memoriesss Full Matrix & FX")
}

data class ImportedLutPreset(
    val name: String,
    val formatLabel: String,
    val colorMatrix: FloatArray,
    val adjustments: PhotoAdjustments
)

object LutAndBreakdownEngine {

    /**
     * Generates a complete copyable filter code / recipe string containing the exact
     * Memoriesss recipe JSON, 4x5 color matrix, and CSS/GLSL snippet for further editing.
     */
    fun buildCopyableFilterCode(
        spec: FilmFilterSpec,
        adj: PhotoAdjustments? = null,
        customName: String? = null
    ): String {
        val m = if (adj != null) ImageProcessor.buildCombinedColorMatrix(adj).array else spec.colorMatrix
        val title = customName?.takeIf { it.isNotBlank() } ?: spec.name
        val matrixJson = JSONArray().apply {
            m.forEach { put((it * 10000f).roundToInt() / 10000.0) }
        }
        val recipe = JSONObject().apply {
            put("app", "Memoriesss V8.9ULTRAELITE")
            put("name", title)
            put("id", spec.id)
            put("stock", spec.stockLabel)
            put("category", spec.category.label)
            put("colorMatrix4x5", matrixJson)
            put("fade", spec.fade)
            put("grain", spec.grain)
            put("vignette", spec.vignette)
            put("softGlow", spec.softGlow)
            put("lightLeak", spec.lightLeak)
            put("clarityBoost", spec.clarityBoost)
            put("vibranceBoost", spec.vibranceBoost)
            put("splitWarmthBoost", spec.splitWarmthBoost)
            put("splitCoolBoost", spec.splitCoolBoost)
            put("crushedBlacks", spec.crushedBlacks)
            put("skinSafe", spec.skinSafe)
            if (adj != null) {
                put("adjustments", JSONObject(adj.toJson()))
            }
        }
        val mFmt = m.joinToString(", ") { String.format(Locale.US, "%.4f", it) }
        val rDiag = String.format(Locale.US, "%.3f", m[0])
        val gDiag = String.format(Locale.US, "%.3f", m[6])
        val bDiag = String.format(Locale.US, "%.3f", m[12])
        val approxContrast = ((m[0] + m[6] + m[12]) / 3f).coerceIn(0.4f, 2.2f)
        val approxBright = (1f + ((m[4] + m[9] + m[14]) / 3f) / 255f).coerceIn(0.4f, 2.0f)

        return buildString {
            appendLine("// Memoriesss Filter Recipe: $title (${spec.stockLabel})")
            appendLine(recipe.toString(2))
            appendLine()
            appendLine("// Android ColorMatrix(floatArrayOf(...))")
            appendLine("floatArrayOf($mFmt)")
            appendLine()
            appendLine("// CSS Approximation")
            appendLine(
                String.format(
                    Locale.US,
                    "filter: contrast(%.2f) brightness(%.2f) saturate(%.2f);",
                    approxContrast,
                    approxBright,
                    (1f + (adj?.saturation ?: 0f)).coerceIn(0f, 2f)
                )
            )
            appendLine("// RGB Gain: R=$rDiag  G=$gDiag  B=$bDiag")
        }
    }

    /**
     * Evaluates a 4x5 Android ColorMatrix + optional tone effects on an RGB triple [0..1].
     */
    private fun evalColor(
        m: FloatArray,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments?,
        rIn: Float,
        gIn: Float,
        bIn: Float
    ): FloatArray {
        val r0 = rIn * 255f
        val g0 = gIn * 255f
        val b0 = bIn * 255f
        var r = (m[0] * r0 + m[1] * g0 + m[2] * b0 + m[4]) / 255f
        var g = (m[5] * r0 + m[6] * g0 + m[7] * b0 + m[9]) / 255f
        var b = (m[10] * r0 + m[11] * g0 + m[12] * b0 + m[14]) / 255f

        val crushed = (spec.crushedBlacks * (adj?.filterIntensity ?: 1f)).coerceIn(0f, 1f)
        val warm = ((adj?.splitWarmth ?: 0f) + spec.splitWarmthBoost * (adj?.filterIntensity ?: 1f)).coerceIn(0f, 1f)
        val cool = ((adj?.splitCool ?: 0f) + spec.splitCoolBoost * (adj?.filterIntensity ?: 1f)).coerceIn(0f, 1f)
        val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0f, 1f)

        if (crushed > 0.01f && lum < 0.35f) {
            val factor = 1f - crushed * ((0.35f - lum) / 0.35f) * 0.45f
            r *= factor; g *= factor; b *= factor
        }
        if (warm > 0.01f) {
            val w = lum * warm * 0.08f
            r += w * 1.1f; g += w * 0.45f; b -= w * 0.7f
        }
        if (cool > 0.01f) {
            val c = (1f - lum) * cool * 0.08f
            r -= c * 0.6f; g += c * 0.15f; b += c * 1.1f
        }
        return floatArrayOf(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f))
    }

    fun exportLutBytes(
        format: LutExportFormat,
        title: String,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments? = null
    ): ByteArray {
        val m = if (adj != null) ImageProcessor.buildCombinedColorMatrix(adj).array else spec.colorMatrix
        return when (format) {
            LutExportFormat.CUBE -> buildCubeLut(title, m, spec, adj, size = 17).toByteArray(Charsets.UTF_8)
            LutExportFormat.THREEDL -> build3dlLut(title, m, spec, adj, size = 17).toByteArray(Charsets.UTF_8)
            LutExportFormat.JSON -> buildCopyableFilterCode(spec, adj, title).substringAfter("\n").substringBefore("\n\n// Android").toByteArray(Charsets.UTF_8)
            LutExportFormat.HALD_PNG -> {
                val bmp = buildHaldClutBitmap(m, spec, adj, level = 4)
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                bmp.recycle()
                out.toByteArray()
            }
        }
    }

    private fun buildCubeLut(
        title: String,
        m: FloatArray,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments?,
        size: Int = 17
    ): String = buildString {
        appendLine("# Generated by Memoriesss V8.9ULTRAELITE")
        appendLine("TITLE \"${title.replace("\"", "")}\"")
        appendLine("LUT_3D_SIZE $size")
        appendLine("DOMAIN_MIN 0.0 0.0 0.0")
        appendLine("DOMAIN_MAX 1.0 1.0 1.0")
        val denom = (size - 1).toFloat()
        for (b in 0 until size) {
            for (g in 0 until size) {
                for (r in 0 until size) {
                    val out = evalColor(m, spec, adj, r / denom, g / denom, b / denom)
                    append(String.format(Locale.US, "%.6f %.6f %.6f\n", out[0], out[1], out[2]))
                }
            }
        }
    }

    private fun build3dlLut(
        title: String,
        m: FloatArray,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments?,
        size: Int = 17
    ): String = buildString {
        appendLine("# Memoriesss V8.9ULTRAELITE 3DL - $title")
        val step = (1023f / (size - 1)).roundToInt()
        for (i in 0 until size) {
            if (i > 0) append(' ')
            append((i * step).coerceAtMost(1023))
        }
        appendLine()
        val denom = (size - 1).toFloat()
        for (r in 0 until size) {
            for (g in 0 until size) {
                for (b in 0 until size) {
                    val out = evalColor(m, spec, adj, r / denom, g / denom, b / denom)
                    val ri = (out[0] * 4095f).roundToInt().coerceIn(0, 4095)
                    val gi = (out[1] * 4095f).roundToInt().coerceIn(0, 4095)
                    val bi = (out[2] * 4095f).roundToInt().coerceIn(0, 4095)
                    append("$ri $gi $bi\n")
                }
            }
        }
    }

    /**
     * Generates a Hald CLUT Level 4 (16x16x16 => 64x64px) or Level 8 PNG image.
     * Level 4 = 4*4 = 16^3 -> 64x64? Actually Hald level L has side L^3:
     * L=4 => 64x64 (16^3 = 4096 pixels). L=6 => 216x216 (36^3). Let's use L=6 (216x216) for crisp smoothness!
     */
    private fun buildHaldClutBitmap(
        m: FloatArray,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments?,
        level: Int = 4
    ): Bitmap {
        val effLevel = level.coerceIn(4, 8)
        val cubeSize = effLevel * effLevel
        val width = cubeSize * effLevel
        val height = width
        val pixels = IntArray(width * height)
        val denom = (cubeSize - 1).toFloat()
        var idx = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val r = (idx % cubeSize) / denom
                val g = ((idx / cubeSize) % cubeSize) / denom
                val b = (idx / (cubeSize * cubeSize)) / denom
                val out = evalColor(m, spec, adj, r, g, b)
                val ri = (out[0] * 255f).roundToInt().coerceIn(0, 255)
                val gi = (out[1] * 255f).roundToInt().coerceIn(0, 255)
                val bi = (out[2] * 255f).roundToInt().coerceIn(0, 255)
                pixels[idx] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
                idx++
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    }

    /**
     * Parses any imported LUT file (.cube, .3dl, .json recipe) into a usable Memoriesss preset.
     */
    fun parseTextLut(fileName: String, content: String): ImportedLutPreset? {
        val cleanName = fileName
            .substringBeforeLast('.')
            .replace(Regex("[_\\-]+"), " ")
            .trim()
            .ifBlank { "Imported LUT" }
            .take(28)
        val lower = fileName.lowercase(Locale.US)

        return when {
            lower.endsWith(".json") || content.trimStart().startsWith("{") -> parseJsonLut(cleanName, content)
            lower.endsWith(".3dl") -> parse3dlLut(cleanName, content)
            else -> parseCubeLut(cleanName, content)
        }
    }

    /**
     * Parses a Hald CLUT PNG image into a fitted 4x5 color matrix preset.
     */
    fun parseHaldClutBitmap(fileName: String, bmp: Bitmap): ImportedLutPreset? {
        val cleanName = fileName
            .substringBeforeLast('.')
            .replace(Regex("[_\\-]+"), " ")
            .trim()
            .ifBlank { "Imported CLUT" }
            .take(28)
        if (bmp.width < 64 || bmp.height < 64) return null
        val totalPixels = bmp.width * bmp.height
        val cubeSize = kotlin.math.cbrt(totalPixels.toDouble()).roundToInt()
        if (cubeSize < 4 || cubeSize * cubeSize * cubeSize != totalPixels) {
            return null
        }
        val pixels = IntArray(totalPixels)
        bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        val denom = (cubeSize - 1).toFloat()
        val samples = ArrayList<FloatArray>(512)
        val stride = max(1, cubeSize / 8)
        for (bi in 0 until cubeSize step stride) {
            for (gi in 0 until cubeSize step stride) {
                for (ri in 0 until cubeSize step stride) {
                    val idx = ri + gi * cubeSize + bi * cubeSize * cubeSize
                    if (idx in pixels.indices) {
                        val p = pixels[idx]
                        samples.add(
                            floatArrayOf(
                                ri / denom, gi / denom, bi / denom,
                                ((p ushr 16) and 0xFF) / 255f,
                                ((p ushr 8) and 0xFF) / 255f,
                                (p and 0xFF) / 255f
                            )
                        )
                    }
                }
            }
        }
        if (samples.size < 8) return null
        val matrix = fitColorMatrixFromSamples(samples)
        return ImportedLutPreset(
            name = cleanName,
            formatLabel = "HALD ${cubeSize}³",
            colorMatrix = matrix,
            adjustments = matrixToAdjustments(matrix)
        )
    }

    private fun parseJsonLut(fallbackName: String, content: String): ImportedLutPreset? {
        return try {
            val obj = JSONObject(content)
            val name = obj.optString("name", fallbackName).ifBlank { fallbackName }.take(28)
            val adjObj = obj.optJSONObject("adjustments")
            val adj = if (adjObj != null) {
                PhotoAdjustments.fromJson(adjObj.toString())
            } else {
                PhotoAdjustments(
                    filterId = obj.optString("id", "original").takeIf { FilmFilters.all.any { f -> f.id == it } } ?: "original",
                    fade = obj.optDouble("fade", 0.0).toFloat(),
                    grain = obj.optDouble("grain", 0.0).toFloat(),
                    vignette = obj.optDouble("vignette", 0.0).toFloat()
                )
            }
            val arr = obj.optJSONArray("colorMatrix4x5")
            val matrix = if (arr != null && arr.length() == 20) {
                FloatArray(20) { i -> arr.optDouble(i, if (i % 6 == 0) 1.0 else 0.0).toFloat() }
            } else {
                ImageProcessor.buildCombinedColorMatrix(adj).array.copyOf()
            }
            ImportedLutPreset(name = name, formatLabel = "JSON LUT", colorMatrix = matrix, adjustments = adj)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCubeLut(fallbackName: String, content: String): ImportedLutPreset? {
        var title = fallbackName
        var size = 0
        val triplets = ArrayList<FloatArray>()
        content.lineSequence().forEach { raw ->
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            when {
                line.startsWith("TITLE", ignoreCase = true) -> {
                    title = line.substringAfter(" ").trim().trim('"').ifBlank { fallbackName }.take(28)
                }
                line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                    size = line.substringAfter(" ").trim().toIntOrNull() ?: 0
                }
                line.startsWith("DOMAIN_", ignoreCase = true) ||
                    line.startsWith("LUT_1D_", ignoreCase = true) -> Unit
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
        if (size < 2) {
            val guess = kotlin.math.cbrt(triplets.size.toDouble()).roundToInt()
            if (guess >= 2 && guess * guess * guess == triplets.size) size = guess
        }
        if (size < 2 || triplets.size < size * size * size) return null
        val denom = (size - 1).toFloat()
        val samples = ArrayList<FloatArray>(512)
        val stride = max(1, size / 7)
        for (bi in 0 until size step stride) {
            for (gi in 0 until size step stride) {
                for (ri in 0 until size step stride) {
                    val idx = ri + gi * size + bi * size * size
                    val out = triplets[idx]
                    samples.add(floatArrayOf(ri / denom, gi / denom, bi / denom, out[0], out[1], out[2]))
                }
            }
        }
        val matrix = fitColorMatrixFromSamples(samples)
        return ImportedLutPreset(
            name = title,
            formatLabel = "CUBE ${size}³",
            colorMatrix = matrix,
            adjustments = matrixToAdjustments(matrix)
        )
    }

    private fun parse3dlLut(fallbackName: String, content: String): ImportedLutPreset? {
        val triplets = ArrayList<FloatArray>()
        var maxVal = 0f
        content.lineSequence().forEach { raw ->
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) return@forEach
            val parts = line.split(Regex("\\s+"))
            // Skip shaper header row (typically > 3 ints)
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
        val size = kotlin.math.cbrt(triplets.size.toDouble()).roundToInt()
        if (size < 2 || size * size * size != triplets.size) return null
        val norm = if (maxVal > 1024f) 4095f else if (maxVal > 256f) 1023f else if (maxVal > 1.5f) 255f else 1f
        val denom = (size - 1).toFloat()
        val samples = ArrayList<FloatArray>(512)
        val stride = max(1, size / 7)
        for (ri in 0 until size step stride) {
            for (gi in 0 until size step stride) {
                for (bi in 0 until size step stride) {
                    val idx = bi + gi * size + ri * size * size
                    val out = triplets[idx]
                    samples.add(
                        floatArrayOf(
                            ri / denom, gi / denom, bi / denom,
                            (out[0] / norm).coerceIn(0f, 1f),
                            (out[1] / norm).coerceIn(0f, 1f),
                            (out[2] / norm).coerceIn(0f, 1f)
                        )
                    )
                }
            }
        }
        val matrix = fitColorMatrixFromSamples(samples)
        return ImportedLutPreset(
            name = fallbackName,
            formatLabel = "3DL ${size}³",
            colorMatrix = matrix,
            adjustments = matrixToAdjustments(matrix)
        )
    }

    /**
     * Fits a 4x5 Android ColorMatrix from [r,g,b,outR,outG,outB] samples via 4x4 normal equations.
     */
    private fun fitColorMatrixFromSamples(samples: List<FloatArray>): FloatArray {
        val xtx = Array(4) { DoubleArray(4) }
        val xty = Array(3) { DoubleArray(4) }
        for (s in samples) {
            val x = doubleArrayOf(s[0].toDouble(), s[1].toDouble(), s[2].toDouble(), 1.0)
            for (i in 0 until 4) {
                for (j in 0 until 4) xtx[i][j] += x[i] * x[j]
                xty[0][i] += x[i] * s[3]
                xty[1][i] += x[i] * s[4]
                xty[2][i] += x[i] * s[5]
            }
        }
        // Small ridge regularization prevents singular matrix on monochrome LUTs
        for (i in 0 until 4) xtx[i][i] += 1e-4

        val matrix = FloatArray(20)
        for (ch in 0 until 3) {
            val coeffs = solve4x4(xtx, xty[ch])
            matrix[ch * 5 + 0] = coeffs[0].toFloat()
            matrix[ch * 5 + 1] = coeffs[1].toFloat()
            matrix[ch * 5 + 2] = coeffs[2].toFloat()
            matrix[ch * 5 + 3] = 0f
            matrix[ch * 5 + 4] = (coeffs[3] * 255.0).toFloat()
        }
        matrix[18] = 1f
        return matrix
    }

    private fun solve4x4(aIn: Array<DoubleArray>, bIn: DoubleArray): DoubleArray {
        val a = Array(4) { i -> aIn[i].copyOf() }
        val b = bIn.copyOf()
        for (i in 0 until 4) {
            var pivot = i
            for (r in i + 1 until 4) {
                if (abs(a[r][i]) > abs(a[pivot][i])) pivot = r
            }
            if (pivot != i) {
                val tmp = a[i]; a[i] = a[pivot]; a[pivot] = tmp
                val tb = b[i]; b[i] = b[pivot]; b[pivot] = tb
            }
            val diag = a[i][i].takeIf { abs(it) > 1e-9 } ?: 1e-9
            for (r in i + 1 until 4) {
                val factor = a[r][i] / diag
                for (c in i until 4) a[r][c] -= factor * a[i][c]
                b[r] -= factor * b[i]
            }
        }
        val x = DoubleArray(4)
        for (i in 3 downTo 0) {
            var sum = b[i]
            for (c in i + 1 until 4) sum -= a[i][c] * x[c]
            x[i] = sum / (a[i][i].takeIf { abs(it) > 1e-9 } ?: 1e-9)
        }
        return x
    }

    /**
     * Converts a fitted 4x5 color matrix into approximate PhotoAdjustments sliders so imported
     * LUTs immediately show meaningful previews and remain editable in Studio & Presets.
     */
    fun matrixToAdjustments(m: FloatArray): PhotoAdjustments {
        val avgGain = ((m[0] + m[6] + m[12]) / 3f).coerceIn(0.4f, 1.9f)
        val contrast = ((avgGain - 1f) / 0.65f).coerceIn(-0.85f, 0.9f)
        val avgOff = (m[4] + m[9] + m[14]) / 3f
        val brightness = ((avgOff - (-0.5f * avgGain + 0.5f) * 255f) / 70f).coerceIn(-0.75f, 0.75f)
        val temp = (((m[0] - m[12]) * 1.4f) + (m[4] - m[14]) / 60f).coerceIn(-0.8f, 0.8f)
        val tint = (((m[4] + m[14]) * 0.5f - m[9]) / 45f).coerceIn(-0.6f, 0.6f)
        val rEnergy = abs(m[0] - m[1]) + abs(m[0] - m[2])
        val isMono = rEnergy < 0.25f && abs(m[0] - m[5]) < 0.08f && abs(m[5] - m[10]) < 0.08f
        val sat = if (isMono) -0.98f else ((avgGain - 1f) * 0.35f).coerceIn(-0.6f, 0.7f)
        val fade = ((min(min(m[4], m[9]), m[14])) / 110f).coerceIn(0f, 0.55f)
        return PhotoAdjustments(
            filterId = "original",
            filterIntensity = 1f,
            brightness = brightness,
            contrast = contrast,
            saturation = sat,
            temperature = temp,
            tint = tint,
            fade = fade
        )
    }

    /**
     * Renders a crisp, publication-ready vertical Editing Breakdown Card (1440×2160)
     * featuring the hero photo, live RGB+Luma histogram, dominant swatches, tone curve,
     * parameter bars, and LUT matrix readout.
     */
    fun renderEditingBreakdownCard(
        heroBitmap: Bitmap,
        title: String,
        spec: FilmFilterSpec,
        adj: PhotoAdjustments,
        exifSummary: String = "",
        dateLabel: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    ): Bitmap {
        val W = 1440
        val H = 2160
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Editorial darkroom paper background gradient
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                intArrayOf(Color.parseColor("#111312"), Color.parseColor("#171A18"), Color.parseColor("#0F1110")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bgPaint)

        val mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val monoReg = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val accent = Color.parseColor("#C6E87F")
        val textMain = Color.parseColor("#F4F5EF")
        val textMuted = Color.parseColor("#9DA49A")
        val cardBg = Color.parseColor("#1E221F")
        val cardStroke = Color.parseColor("#303632")

        val pTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMain; typeface = sansBold; textSize = 54f }
        val pSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; typeface = monoReg; textSize = 24f }
        val pBadge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; typeface = mono; textSize = 24f }
        val pLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; typeface = mono; textSize = 21f }
        val pVal = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMain; typeface = mono; textSize = 21f }
        val pCard = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        val pStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardStroke; style = Paint.Style.STROKE; strokeWidth = 2.5f
        }

        val pad = 64f

        // Header
        canvas.drawText("MEMORIESSS · ELITELISCS BREAKDOWN", pad, 88f, pBadge)
        canvas.drawText(title.take(26), pad, 152f, pTitle)
        canvas.drawText("${spec.stockLabel}  ·  ${spec.category.label.uppercase()}  ·  $dateLabel", pad, 194f, pSub)

        // Hero photo card
        val heroRect = RectF(pad, 232f, W - pad, 1080f)
        val heroBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A0B0A") }
        canvas.drawRoundRect(heroRect, 34f, 34f, heroBg)
        val imgRatio = heroBitmap.width.toFloat() / heroBitmap.height.toFloat().coerceAtLeast(1f)
        val boxRatio = heroRect.width() / heroRect.height()
        val drawRect = if (imgRatio > boxRatio) {
            val h = heroRect.width() / imgRatio
            val top = heroRect.centerY() - h / 2f
            RectF(heroRect.left + 12f, top + 12f, heroRect.right - 12f, top + h - 12f)
        } else {
            val w = heroRect.height() * imgRatio
            val left = heroRect.centerX() - w / 2f
            RectF(left + 12f, heroRect.top + 12f, left + w - 12f, heroRect.bottom - 12f)
        }
        val clipPath = Path().apply { addRoundRect(drawRect, 24f, 24f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawBitmap(heroBitmap, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        canvas.drawRoundRect(heroRect, 34f, 34f, pStroke)

        // Compute Histogram & Dominant Swatches from sampled bitmap
        val histR = IntArray(48); val histG = IntArray(48); val histB = IntArray(48)
        val small = Bitmap.createScaledBitmap(heroBitmap, 96, 96, true)
        val px = IntArray(96 * 96)
        small.getPixels(px, 0, 96, 0, 0, 96, 96)
        small.recycle()
        val buckets = IntArray(64)
        val bucketR = LongArray(64); val bucketG = LongArray(64); val bucketB = LongArray(64)
        for (c in px) {
            val rr = (c ushr 16) and 0xFF
            val gg = (c ushr 8) and 0xFF
            val bb = c and 0xFF
            histR[(rr * 47) / 255]++
            histG[(gg * 47) / 255]++
            histB[(bb * 47) / 255]++
            val key = ((rr shr 6) shl 4) or ((gg shr 6) shl 2) or (bb shr 6)
            buckets[key]++
            bucketR[key] += rr; bucketG[key] += gg; bucketB[key] += bb
        }
        val topColors = (0 until 64)
            .filter { buckets[it] > 0 }
            .sortedByDescending { buckets[it] }
            .take(6)
            .map { k ->
                Color.rgb((bucketR[k] / buckets[k]).toInt(), (bucketG[k] / buckets[k]).toInt(), (bucketB[k] / buckets[k]).toInt())
            }

        // Row 1: Histogram Card + Tone Curve Card
        val histRect = RectF(pad, 1118f, 840f, 1386f)
        canvas.drawRoundRect(histRect, 26f, 26f, pCard)
        canvas.drawRoundRect(histRect, 26f, 26f, pStroke)
        canvas.drawText("RGB HISTOGRAM", histRect.left + 26f, histRect.top + 42f, pLabel)
        val maxBin = max(1, max(histR.maxOrNull() ?: 1, max(histG.maxOrNull() ?: 1, histB.maxOrNull() ?: 1))).toFloat()
        fun drawHistCurve(bins: IntArray, col: Int) {
            val path = Path()
            val x0 = histRect.left + 26f
            val y0 = histRect.bottom - 26f
            val cw = histRect.width() - 52f
            val ch = histRect.height() - 88f
            path.moveTo(x0, y0)
            for (i in bins.indices) {
                val tx = x0 + (i.toFloat() / (bins.size - 1)) * cw
                val ty = y0 - (bins[i] / maxBin).coerceIn(0f, 1f) * ch
                path.lineTo(tx, ty)
            }
            path.lineTo(x0 + cw, y0)
            path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; alpha = 95 })
            val stroke = Path()
            for (i in bins.indices) {
                val tx = x0 + (i.toFloat() / (bins.size - 1)) * cw
                val ty = y0 - (bins[i] / maxBin).coerceIn(0f, 1f) * ch
                if (i == 0) stroke.moveTo(tx, ty) else stroke.lineTo(tx, ty)
            }
            canvas.drawPath(stroke, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col; style = Paint.Style.STROKE; strokeWidth = 3f })
        }
        drawHistCurve(histR, Color.parseColor("#FF7A6B"))
        drawHistCurve(histG, Color.parseColor("#7BE38B"))
        drawHistCurve(histB, Color.parseColor("#6BB8FF"))

        val curveRect = RectF(870f, 1118f, W - pad, 1386f)
        canvas.drawRoundRect(curveRect, 26f, 26f, pCard)
        canvas.drawRoundRect(curveRect, 26f, 26f, pStroke)
        canvas.drawText("TONE CURVE", curveRect.left + 26f, curveRect.top + 42f, pLabel)
        val cx0 = curveRect.left + 32f; val cy0 = curveRect.bottom - 30f
        val cw = curveRect.width() - 64f; val ch = curveRect.height() - 94f
        canvas.drawLine(cx0, cy0, cx0 + cw, cy0 - ch, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardStroke; strokeWidth = 2.5f })
        val pts = floatArrayOf(
            adj.curveBlacks.coerceIn(0f, 1f),
            adj.curveShadows.coerceIn(0f, 1f),
            adj.curveMidtones.coerceIn(0f, 1f),
            adj.curveHighlights.coerceIn(0f, 1f),
            adj.curveWhites.coerceIn(0f, 1f)
        )
        val cPath = Path()
        pts.forEachIndexed { idx, v ->
            val px1 = cx0 + (idx / 4f) * cw
            val py1 = cy0 - v * ch
            if (idx == 0) cPath.moveTo(px1, py1) else cPath.lineTo(px1, py1)
        }
        canvas.drawPath(cPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; style = Paint.Style.STROKE; strokeWidth = 5f })
        pts.forEachIndexed { idx, v ->
            canvas.drawCircle(cx0 + (idx / 4f) * cw, cy0 - v * ch, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        }

        // Row 2: Dominant Palette Swatches
        val palY = 1422f
        canvas.drawText("COLOR PALETTE", pad, palY + 20f, pLabel)
        val swGap = 20f
        val swW = ((W - pad * 2f) - swGap * 5f) / 6f
        topColors.forEachIndexed { idx, col ->
            val l = pad + idx * (swW + swGap)
            val r = RectF(l, palY + 34f, l + swW, palY + 122f)
            canvas.drawRoundRect(r, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
            canvas.drawRoundRect(r, 18f, 18f, pStroke)
            val hex = String.format(Locale.US, "#%06X", col and 0xFFFFFF)
            canvas.drawText(hex, l + 12f, palY + 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; typeface = monoReg; textSize = 18f })
        }

        // Row 3: Parameter Bars Card
        val paramsRect = RectF(pad, 1602f, W - pad, 1938f)
        canvas.drawRoundRect(paramsRect, 26f, 26f, pCard)
        canvas.drawRoundRect(paramsRect, 26f, 26f, pStroke)
        canvas.drawText("EDITING RECIPE & OPTICAL PARAMETERS", paramsRect.left + 28f, paramsRect.top + 42f, pLabel)
        val rows = listOf(
            Triple("EXPOSURE", adj.exposure, "${if (adj.exposure >= 0) "+" else ""}${(adj.exposure * 100).roundToInt()}"),
            Triple("CONTRAST", adj.contrast, "${(adj.contrast * 100).roundToInt()}"),
            Triple("BRIGHTNESS", adj.brightness, "${(adj.brightness * 100).roundToInt()}"),
            Triple("SATURATION", adj.saturation, "${(adj.saturation * 100).roundToInt()}"),
            Triple("TEMP / WB", adj.temperature, "${(adj.temperature * 100).roundToInt()}"),
            Triple("FADE", (adj.fade + spec.fade).coerceIn(0f, 1f) * 2f - 1f, "${((adj.fade + spec.fade).coerceIn(0f, 1f) * 100).roundToInt()}%"),
            Triple("GRAIN", (adj.grain + spec.grain).coerceIn(0f, 1f) * 2f - 1f, "${((adj.grain + spec.grain).coerceIn(0f, 1f) * 100).roundToInt()}%"),
            Triple("VIGNETTE", (adj.vignette + spec.vignette).coerceIn(0f, 1f) * 2f - 1f, "${((adj.vignette + spec.vignette).coerceIn(0f, 1f) * 100).roundToInt()}%"),
            Triple("CLARITY", (adj.clarity + spec.clarityBoost).coerceIn(0f, 1f) * 2f - 1f, "${((adj.clarity + spec.clarityBoost).coerceIn(0f, 1f) * 100).roundToInt()}%"),
            Triple("HALATION", adj.halation.coerceIn(0f, 1f) * 2f - 1f, "${(adj.halation * 100).roundToInt()}%")
        )
        val colW = (paramsRect.width() - 92f) / 2f
        rows.forEachIndexed { idx, (lbl, norm, valStr) ->
            val col = idx / 5
            val row = idx % 5
            val x = paramsRect.left + 28f + col * (colW + 36f)
            val y = paramsRect.top + 86f + row * 48f
            canvas.drawText(lbl, x, y, pLabel)
            canvas.drawText(valStr, x + colW - pVal.measureText(valStr), y, pVal)
            val barTop = y + 10f
            val track = RectF(x, barTop, x + colW, barTop + 10f)
            canvas.drawRoundRect(track, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2B302D") })
            val frac = ((norm + 1f) / 2f).coerceIn(0.05f, 1f)
            val fill = RectF(x, barTop, x + colW * frac, barTop + 10f)
            canvas.drawRoundRect(fill, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        }

        // Footer: Compact Matrix + EXIF
        val m = ImageProcessor.buildCombinedColorMatrix(adj).array
        val matLine = "4×5 MATRIX: " + (0 until 15).step(5).joinToString("  |  ") { row ->
            (0..2).joinToString(" ") { c -> String.format(Locale.US, "%.2f", m[row + c]) }
        }
        canvas.drawText(matLine, pad, 2002f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; typeface = monoReg; textSize = 19f })
        canvas.drawText(
            if (exifSummary.isNotBlank()) "EXIF: $exifSummary  ·  FILTER ID: ${spec.id}" else "FILTER ID: ${spec.id}  ·  ${spec.stockLabel}",
            pad, 2042f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = textMuted; typeface = monoReg; textSize = 20f }
        )
        canvas.drawText("MADE WITH LOVE BY RAHUL SHAH · MEMORIESSS V8.9ULTRAELITE", pad, 2096f, pBadge)

        return out
    }
}
