package com.example.data.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.example.data.model.ExifMetadata
import com.example.data.model.ExportFormat
import com.example.data.model.ExportQuality
import com.example.data.model.SocialPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DeviceStorageSnapshot(
    val deviceTotalBytes: Long = 0L,
    val deviceAvailableBytes: Long = 0L,
    val deviceUsedBytes: Long = 0L,
    val appPhotosBytes: Long = 0L,
    val appVideosBytes: Long = 0L,
    val appExtrasBytes: Long = 0L,
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val measuredAtMs: Long = System.currentTimeMillis()
) {
    val appTotalBytes: Long
        get() = appPhotosBytes + appVideosBytes + appExtrasBytes

    val deviceUsedFraction: Float
        get() = if (deviceTotalBytes > 0L) (deviceUsedBytes.toFloat() / deviceTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val appShareOfDeviceFraction: Float
        get() = if (deviceTotalBytes > 0L) (appTotalBytes.toFloat() / deviceTotalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

fun formatStorageSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    if (safe < 1024L) return "$safe B"
    val kb = safe / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

/**
 * Pure Kotlin Android Motion Photo (GCamera:MotionPhoto v1) XMP + MP4 trailer builder.
 */
object MotionPhotoXmpHelper {
    private const val XAP_HEADER = "http://ns.adobe.com/xap/1.0/\u0000"

    fun buildMotionPhotoXmp(mp4ByteSize: Long, presentationTimestampUs: Long = 0L): String = """
        <?xpacket begin="" id="W5M0MpCehiHzreSzNTczkc9d"?>
        <x:xmpmeta xmlns:x="adobe:ns:meta/">
         <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
          <rdf:Description rdf:about=""
           xmlns:GCamera="http://ns.google.com/photos/1.0/camera/"
           xmlns:Container="http://ns.google.com/photos/1.0/container/"
           xmlns:Item="http://ns.google.com/photos/1.0/container/item/"
           GCamera:MotionPhoto="1"
           GCamera:MotionPhotoVersion="1"
           GCamera:MotionPhotoPresentationTimestampUs="$presentationTimestampUs">
           <Container:Directory>
            <rdf:Seq>
             <rdf:li rdf:parseType="Resource">
              <Container:Item
               Item:Mime="image/jpeg"
               Item:Semantic="Primary"
               Item:Length="0"
               Item:Padding="0"/>
             </rdf:li>
             <rdf:li rdf:parseType="Resource">
              <Container:Item
               Item:Mime="video/mp4"
               Item:Semantic="MotionPhoto"
               Item:Length="$mp4ByteSize"
               Item:Padding="0"/>
             </rdf:li>
            </rdf:Seq>
           </Container:Directory>
          </rdf:Description>
         </rdf:RDF>
        </x:xmpmeta>
        <?xpacket end="w"?>
    """.trimIndent()

    fun injectXmpAndAppendMp4(
        jpegBytes: ByteArray,
        mp4Bytes: ByteArray,
        presentationTimestampUs: Long = 0L
    ): ByteArray {
        if (jpegBytes.size < 4 || jpegBytes[0] != 0xFF.toByte() || jpegBytes[1] != 0xD8.toByte()) {
            return jpegBytes + mp4Bytes
        }
        val xmpPayload = (XAP_HEADER + buildMotionPhotoXmp(mp4Bytes.size.toLong(), presentationTimestampUs))
            .toByteArray(Charsets.UTF_8)
        val segmentLen = xmpPayload.size + 2
        if (segmentLen > 65_535) return jpegBytes + mp4Bytes

        val out = java.io.ByteArrayOutputStream(jpegBytes.size + segmentLen + 2 + mp4Bytes.size)
        // SOI
        out.write(jpegBytes, 0, 2)
        // APP1 XMP marker
        out.write(0xFF)
        out.write(0xE1)
        out.write((segmentLen ushr 8) and 0xFF)
        out.write(segmentLen and 0xFF)
        out.write(xmpPayload)
        // Rest of JPEG + appended MP4
        out.write(jpegBytes, 2, jpegBytes.size - 2)
        out.write(mp4Bytes)
        return out.toByteArray()
    }
}

class MediaStorageManager(private val context: Context) {

    private val memoriesDir: File
        get() = File(context.filesDir, "memories").apply { if (!exists()) mkdirs() }

    private val videosDir: File
        get() = File(context.filesDir, "videos").apply { if (!exists()) mkdirs() }

    private val stickersDir: File
        get() = File(context.filesDir, "stickers").apply { if (!exists()) mkdirs() }

    private val exportsCacheDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    fun createCaptureOutputFile(prefix: String = "orig"): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(memoriesDir, "${prefix}_${stamp}_${UUID.randomUUID().toString().take(6)}.jpg")
    }

    fun createVideoOutputFile(prefix: String = "cinema"): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(videosDir, "${prefix}_${stamp}_${UUID.randomUUID().toString().take(6)}.mp4")
    }

    suspend fun importCustomStickerFromUri(uri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val outFile = File(stickersDir, "sticker_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png")
            val bmp = decodeSampledAndOriented(uri, maxDimension = 512) ?: return@withContext null
            val argb = if (bmp.config != Bitmap.Config.ARGB_8888) {
                bmp.copy(Bitmap.Config.ARGB_8888, false).also { bmp.recycle() }
            } else {
                bmp
            }
            FileOutputStream(outFile).use { fos ->
                argb.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            argb.recycle()
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun copyUriToPrivateStorage(uri: Uri, prefix: String = "import"): File? = withContext(Dispatchers.IO) {
        try {
            val outFile = createCaptureOutputFile(prefix)
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bmp = decodeSampledAndOriented(uri, maxDimension = 4096)
                if (bmp != null) {
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 97, fos)
                    }
                    bmp.recycle()
                } else {
                    FileOutputStream(outFile).use { fos -> input.copyTo(fos) }
                }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile else null
        } catch (_: Exception) {
            null
        }
    }

    private fun compressFormatFor(format: ExportFormat): Bitmap.CompressFormat = when (format) {
        ExportFormat.JPEG, ExportFormat.JPEG_MAX -> Bitmap.CompressFormat.JPEG
        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
        ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        ExportFormat.WEBP_LOSSLESS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSLESS
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    private fun compressQualityFor(format: ExportFormat, quality: ExportQuality): Int =
        format.forcedQuality ?: quality.jpegQuality

    suspend fun cropForDigitalZoom(
        sourcePath: String,
        extraZoom: Float,
        ultraSteady: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        if (extraZoom <= 1.03f && !ultraSteady) return@withContext false
        try {
            val file = File(sourcePath)
            if (!file.exists()) return@withContext false
            val full = loadBitmap(sourcePath, maxDimension = 3840) ?: return@withContext false
            val clamped = extraZoom.coerceIn(1f, 100f)
            val cropW = (full.width / clamped).toInt().coerceAtLeast(64)
            val cropH = (full.height / clamped).toInt().coerceAtLeast(64)
            val left = ((full.width - cropW) / 2).coerceAtLeast(0)
            val top = ((full.height - cropH) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(full, left, top, cropW, cropH)
            val targetW = minOf(full.width, 2400).coerceAtLeast(cropped.width)
            val targetH = ((targetW.toFloat() * cropH) / cropW).toInt().coerceAtLeast(64)

            // Multi-step progressive upscale keeps extreme 5x–100x zoom details smooth without blocky ringing
            var working = cropped
            if (working.width < targetW) {
                while (working.width * 2 < targetW) {
                    val nw = working.width * 2
                    val nh = (working.height * 2).coerceAtLeast(64)
                    val step = Bitmap.createScaledBitmap(working, nw, nh, true)
                    if (working !== full) working.recycle()
                    working = step
                }
                val finalScaled = Bitmap.createScaledBitmap(working, targetW, targetH, true)
                if (working !== full && working !== finalScaled) working.recycle()
                working = finalScaled
            }

            // Ultra Steady (5x–100x) crisp detail recovery pass
            val finalBmp = if (ultraSteady || clamped >= 4.5f) {
                val boost = if (ultraSteady) 0.72f else 0.45f
                com.example.processing.ImageProcessor.enhanceUltraZoomCapture(working, boost).also {
                    if (it !== working && working !== full) working.recycle()
                }
            } else {
                working
            }

            FileOutputStream(file).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 96, fos)
            }
            if (finalBmp !== full) finalBmp.recycle()
            full.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun applyNightEnhancement(sourcePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(sourcePath)
            if (!file.exists()) return@withContext false
            val full = loadBitmap(sourcePath, maxDimension = 3072) ?: return@withContext false
            val enhanced = com.example.processing.ImageProcessor.enhanceNightMode(full)
            FileOutputStream(file).use { fos ->
                enhanced.compress(Bitmap.CompressFormat.JPEG, 96, fos)
            }
            if (enhanced !== full) enhanced.recycle()
            full.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Merges a rapid burst of Night Mode frames into a single cleaner, brighter low-light exposure.
     */
    suspend fun enhanceNightModeStack(framePaths: List<String>, targetPath: String): Boolean = withContext(Dispatchers.IO) {
        if (framePaths.isEmpty()) return@withContext false
        if (framePaths.size == 1) return@withContext applyNightEnhancement(targetPath)
        val loaded = ArrayList<Bitmap>(framePaths.size)
        return@withContext try {
            for (p in framePaths.take(4)) {
                loadBitmap(p, maxDimension = 2560)?.let { loaded.add(it) }
            }
            if (loaded.isEmpty()) return@withContext applyNightEnhancement(targetPath)
            val stacked = com.example.processing.ImageProcessor.mergeNightModeStack(loaded)
            FileOutputStream(File(targetPath)).use { fos ->
                stacked.compress(Bitmap.CompressFormat.JPEG, 97, fos)
            }
            stacked.recycle()
            true
        } catch (_: Throwable) {
            applyNightEnhancement(targetPath)
        } finally {
            loaded.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    suspend fun stitchPanorama(framePaths: List<String>): File? = withContext(Dispatchers.IO) {
        if (framePaths.isEmpty()) return@withContext null
        try {
            val loaded = framePaths.take(6).mapNotNull { loadBitmap(it, maxDimension = 1280) }
            if (loaded.isEmpty()) return@withContext null
            if (loaded.size == 1) {
                val singleFile = saveBitmapPrivate(loaded.first(), ExportQuality.LOSSLESS, prefix = "pano", format = ExportFormat.JPEG)
                loaded.first().recycle()
                return@withContext singleFile
            }
            val targetH = loaded.minOf { it.height }.coerceIn(480, 1280)
            val normalized = loaded.map { bmp ->
                if (bmp.height == targetH) bmp
                else {
                    val nw = ((bmp.width.toFloat() / bmp.height) * targetH).toInt().coerceAtLeast(160)
                    Bitmap.createScaledBitmap(bmp, nw, targetH, true).also { bmp.recycle() }
                }
            }
            val overlapFrac = 0.20f
            val totalW = normalized.foldIndexed(0) { idx, acc, bmp ->
                if (idx == 0) bmp.width else acc + (bmp.width * (1f - overlapFrac)).toInt().coerceAtLeast(64)
            }.coerceAtMost(7200)

            val pano = Bitmap.createBitmap(totalW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(pano)
            var cursorX = 0f

            normalized.forEachIndexed { idx, frame ->
                if (idx == 0) {
                    canvas.drawBitmap(frame, 0f, 0f, null)
                    cursorX = frame.width.toFloat()
                } else {
                    val overlapW = (frame.width * overlapFrac).coerceAtLeast(24f)
                    val startX = (cursorX - overlapW).coerceAtLeast(0f)
                    // Build horizontal feathered copy over the left overlap zone
                    val feathered = Bitmap.createBitmap(frame.width, frame.height, Bitmap.Config.ARGB_8888)
                    val fc = android.graphics.Canvas(feathered)
                    fc.drawBitmap(frame, 0f, 0f, null)
                    val maskPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN)
                        shader = android.graphics.LinearGradient(
                            0f, 0f, overlapW, 0f,
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.BLACK,
                            android.graphics.Shader.TileMode.CLAMP
                        )
                    }
                    fc.drawRect(0f, 0f, overlapW, frame.height.toFloat(), maskPaint)
                    canvas.drawBitmap(feathered, startX, 0f, null)
                    feathered.recycle()
                    cursorX = startX + frame.width
                }
                frame.recycle()
            }

            val outFile = saveBitmapPrivate(pano, ExportQuality.LOSSLESS, prefix = "pano", format = ExportFormat.JPEG)
            pano.recycle()
            outFile
        } catch (_: Exception) {
            null
        }
    }

    suspend fun cropToAspectRatio(sourcePath: String, targetRatio: Float): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(sourcePath)
            if (!file.exists()) return@withContext false
            val full = loadBitmap(sourcePath, maxDimension = 6144) ?: return@withContext false
            val curRatio = full.width.toFloat() / full.height.toFloat()
            val clampedTarget = targetRatio.coerceIn(0.42f, 2.38f)
            if (kotlin.math.abs(curRatio - clampedTarget) < 0.02f) {
                full.recycle()
                return@withContext false
            }
            val cropW: Int
            val cropH: Int
            if (curRatio > clampedTarget) {
                cropH = full.height
                cropW = (cropH * clampedTarget).toInt().coerceIn(100, full.width)
            } else {
                cropW = full.width
                cropH = (cropW / clampedTarget).toInt().coerceIn(100, full.height)
            }
            val left = ((full.width - cropW) / 2).coerceAtLeast(0)
            val top = ((full.height - cropH) / 2).coerceAtLeast(0)
            val cropped = Bitmap.createBitmap(full, left, top, cropW, cropH)
            FileOutputStream(file).use { fos ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 96, fos)
            }
            if (cropped !== full) cropped.recycle()
            full.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Scales captured image to match the user's chosen camera megapixel budget (e.g. 5 MP, 12 MP, 48 MP, or custom).
     */
    suspend fun applyTargetMegapixels(sourcePath: String, targetMp: Float): Boolean = withContext(Dispatchers.IO) {
        if (targetMp <= 0.5f) return@withContext false
        try {
            val file = File(sourcePath)
            if (!file.exists()) return@withContext false
            val full = loadBitmap(sourcePath, maxDimension = 6144) ?: return@withContext false
            val targetPixels = targetMp.coerceIn(1.5f, 64f) * 1_000_000f
            val ratio = full.width.toFloat() / full.height.toFloat().coerceAtLeast(1f)
            var targetW = kotlin.math.sqrt(targetPixels * ratio).toInt().coerceAtLeast(320)
            var targetH = (targetW / ratio).toInt().coerceAtLeast(320)
            // Keep peak dimension within safe Android bitmap limits
            val maxEdge = 6144
            if (maxOf(targetW, targetH) > maxEdge) {
                val scale = maxEdge.toFloat() / maxOf(targetW, targetH)
                targetW = (targetW * scale).toInt().coerceAtLeast(320)
                targetH = (targetH * scale).toInt().coerceAtLeast(320)
            }
            if (kotlin.math.abs(targetW - full.width) < 32) {
                full.recycle()
                return@withContext false
            }
            val scaled = Bitmap.createScaledBitmap(full, targetW, targetH, true)
            FileOutputStream(file).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 96, fos)
            }
            if (scaled !== full) scaled.recycle()
            full.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun saveBitmapPrivate(
        bitmap: Bitmap,
        quality: ExportQuality = ExportQuality.HIGH,
        prefix: String = "edit",
        format: ExportFormat = if (quality == ExportQuality.LOSSLESS) ExportFormat.PNG else ExportFormat.JPEG
    ): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val baseId = "${prefix}_${stamp}_${UUID.randomUUID().toString().take(6)}"
        val targetFile = File(memoriesDir, "$baseId.${format.ext}")
        val compressFmt = compressFormatFor(format)
        val q = compressQualityFor(format, quality)
        val ok = runCatching {
            FileOutputStream(targetFile).use { fos ->
                val compressed = bitmap.compress(compressFmt, q, fos)
                fos.flush()
                compressed
            }
        }.getOrDefault(false)

        if (!ok || !targetFile.exists() || targetFile.length() == 0L) {
            // Safe fallback (e.g. if WEBP_LOSSLESS isn't supported on a device encoder)
            runCatching { targetFile.delete() }
            val fallbackExt = if (format == ExportFormat.PNG || format == ExportFormat.WEBP_LOSSLESS) "png" else "jpg"
            val fallbackFmt = if (fallbackExt == "png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val fallbackFile = File(memoriesDir, "$baseId.$fallbackExt")
            FileOutputStream(fallbackFile).use { fos ->
                bitmap.compress(fallbackFmt, if (fallbackExt == "png") 100 else 96, fos)
                fos.flush()
            }
            return@withContext fallbackFile
        }
        targetFile
    }

    /**
     * Loads a bitmap with automatic OOM step-down so high-resolution 4K/5K exports never fail silently.
     */
    suspend fun loadBitmapSafeForExport(path: String, desiredMaxDim: Int): Bitmap? = withContext(Dispatchers.IO) {
        val candidates = listOf(desiredMaxDim.coerceIn(1024, 5120), 3840, 3072, 2400, 1800)
            .distinct()
            .filter { it <= desiredMaxDim.coerceAtLeast(1800) }
        for (dim in candidates) {
            try {
                val bmp = loadBitmap(path, maxDimension = dim)
                if (bmp != null) return@withContext bmp
            } catch (_: OutOfMemoryError) {
                System.gc()
            }
        }
        loadBitmap(path, maxDimension = 1600)
    }

    suspend fun loadBitmap(path: String, maxDimension: Int = 1600): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeFile(path, opts) ?: return@withContext null
            applyExifOrientation(raw, path)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeSampledAndOriented(uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val orientation = try {
                context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }
            rotateForExif(raw, orientation)
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, path: String): Bitmap {
        return try {
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            rotateForExif(bitmap, orientation)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun rotateForExif(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        while (largest / sample > maxDim * 1.4f) {
            sample *= 2
        }
        return sample
    }

    suspend fun exportToMediaStore(
        sourcePath: String,
        displayName: String,
        quality: ExportQuality = ExportQuality.HIGH,
        format: ExportFormat = if (quality == ExportQuality.LOSSLESS) ExportFormat.PNG else ExportFormat.JPEG,
        maxDimension: Int = quality.maxDimension
    ): Uri? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var insertedUri: Uri? = null
        try {
            val file = File(sourcePath)
            if (!file.exists() || file.length() == 0L) return@withContext null
            val stamp = SimpleDateFormat("HHmmss", Locale.US).format(Date())
            val safeBase = displayName.replace(Regex("[^a-zA-Z0-9_]"), "_").take(36)
            var activeFormat = format
            val safeName = "Memoriesss_${safeBase}_${stamp}.${activeFormat.ext}"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, activeFormat.mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Memoriesss")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            insertedUri = uri

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourcePath, bounds)
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            val needsResize = largest > maxDimension && maxDimension > 0
            val sourceMatchesExt = sourcePath.endsWith(".${activeFormat.ext}", ignoreCase = true)

            val wrote = resolver.openOutputStream(uri)?.use { out ->
                // Copy directly only when extension matches, no resize needed, and encoder quality is default JPEG
                if (sourceMatchesExt && !needsResize && activeFormat.forcedQuality == null && quality == ExportQuality.HIGH) {
                    file.inputStream().use { input -> input.copyTo(out) }
                    out.flush()
                    true
                } else {
                    val bmp = loadBitmapSafeForExport(sourcePath, if (needsResize) maxDimension else maxOf(largest, 2400).coerceAtMost(5120))
                    if (bmp != null) {
                        val finalBmp = if (needsResize && maxOf(bmp.width, bmp.height) > maxDimension) {
                            val ratio = maxDimension.toFloat() / maxOf(bmp.width, bmp.height)
                            val nw = (bmp.width * ratio).toInt().coerceAtLeast(1)
                            val nh = (bmp.height * ratio).toInt().coerceAtLeast(1)
                            Bitmap.createScaledBitmap(bmp, nw, nh, true).also {
                                if (it !== bmp) bmp.recycle()
                            }
                        } else bmp
                        val compressFmt = compressFormatFor(activeFormat)
                        val q = compressQualityFor(activeFormat, quality)
                        var ok = finalBmp.compress(compressFmt, q, out)
                        if (!ok) {
                            val fallbackFmt = if (activeFormat == ExportFormat.PNG || activeFormat == ExportFormat.WEBP_LOSSLESS) {
                                activeFormat = ExportFormat.PNG
                                Bitmap.CompressFormat.PNG
                            } else {
                                activeFormat = ExportFormat.JPEG_MAX
                                Bitmap.CompressFormat.JPEG
                            }
                            ok = finalBmp.compress(fallbackFmt, 100, out)
                        }
                        out.flush()
                        finalBmp.recycle()
                        ok
                    } else {
                        file.inputStream().use { input -> input.copyTo(out) }
                        out.flush()
                        true
                    }
                }
            } ?: false

            if (!wrote) {
                resolver.delete(uri, null, null)
                return@withContext null
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                values.put(MediaStore.Images.Media.MIME_TYPE, activeFormat.mime)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Throwable) {
            insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }

    /**
     * Exports an already-rendered Bitmap (e.g. Editing Breakdown Card or HQ render) directly to Gallery.
     */
    suspend fun exportBitmapToGallery(
        bitmap: Bitmap,
        displayName: String,
        format: ExportFormat = ExportFormat.PNG,
        quality: ExportQuality = ExportQuality.LOSSLESS
    ): Uri? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var insertedUri: Uri? = null
        try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeBase = displayName.replace(Regex("[^a-zA-Z0-9_]"), "_").take(36)
            val safeName = "Memoriesss_${safeBase}_$stamp.${format.ext}"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Memoriesss")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            insertedUri = uri
            val ok = resolver.openOutputStream(uri)?.use { out ->
                val res = bitmap.compress(compressFormatFor(format), compressQualityFor(format, quality), out)
                out.flush()
                res
            } ?: false
            if (!ok) {
                resolver.delete(uri, null, null)
                return@withContext null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Throwable) {
            insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }

    /**
     * Exports a MotionCore live photograph to Pictures/Memoriesss as a genuine Android Motion Photo
     * (graded hero JPEG with embedded Google Camera GCamera:MotionPhoto XMP + appended H.264 MP4 micro-video),
     * preserving the exact MotionCore animation in native Gallery / Google Photos.
     */
    suspend fun exportMotionPhotoToGallery(
        heroBitmap: Bitmap,
        motionBitmaps: List<Bitmap>,
        displayName: String,
        quality: ExportQuality = ExportQuality.HIGH
    ): Uri? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var insertedUri: Uri? = null
        val tempMp4 = File(exportsCacheDir, "motion_tmp_${UUID.randomUUID().toString().take(8)}.mp4")
        try {
            val jpegBytes = java.io.ByteArrayOutputStream().use { baos ->
                heroBitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality.coerceIn(88, 100), baos)
                baos.toByteArray()
            }
            val loopFrames = if (motionBitmaps.size >= 2) {
                motionBitmaps + motionBitmaps.drop(1).dropLast(1).reversed()
            } else {
                motionBitmaps
            }
            val mp4Ok = loopFrames.size >= 2 && encodeBitmapsToMp4File(loopFrames, tempMp4, fps = 10, frameHoldMs = 190L)
            val finalBytes = if (mp4Ok && tempMp4.exists() && tempMp4.length() > 1024L) {
                MotionPhotoXmpHelper.injectXmpAndAppendMp4(jpegBytes, tempMp4.readBytes())
            } else {
                jpegBytes
            }

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safeBase = displayName.replace(Regex("[^a-zA-Z0-9_]"), "_").take(32)
            val safeName = "MVIMG_${safeBase}_$stamp.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Memoriesss")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            insertedUri = uri
            val wrote = resolver.openOutputStream(uri)?.use { out ->
                out.write(finalBytes)
                out.flush()
                true
            } ?: false
            if (!wrote) {
                resolver.delete(uri, null, null)
                return@withContext null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Throwable) {
            insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        } finally {
            runCatching { if (tempMp4.exists()) tempMp4.delete() }
        }
    }

    /**
     * Exports a MotionCore burst sequence as a smooth standalone MP4 clip in Movies/Memoriesss.
     */
    suspend fun exportMotionVideoClipToGallery(
        motionBitmaps: List<Bitmap>,
        displayName: String
    ): Uri? = withContext(Dispatchers.IO) {
        if (motionBitmaps.size < 2) return@withContext null
        val tempMp4 = File(exportsCacheDir, "motion_clip_${UUID.randomUUID().toString().take(8)}.mp4")
        return@withContext try {
            val sequence = motionBitmaps + motionBitmaps.drop(1).dropLast(1).reversed() + motionBitmaps
            if (!encodeBitmapsToMp4File(sequence, tempMp4, fps = 10, frameHoldMs = 190L)) {
                return@withContext null
            }
            exportVideoToGallery(tempMp4.absolutePath, "Memoriesss_Motion_${displayName}.mp4")
        } finally {
            runCatching { if (tempMp4.exists()) tempMp4.delete() }
        }
    }

    private fun encodeBitmapsToMp4File(
        frames: List<Bitmap>,
        outputFile: File,
        fps: Int = 10,
        frameHoldMs: Long = 190L
    ): Boolean {
        if (frames.isEmpty()) return false
        var codec: android.media.MediaCodec? = null
        var muxer: android.media.MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        return try {
            if (outputFile.exists()) outputFile.delete()
            val ref = frames.first()
            val maxEdge = 1080f
            val scale = (maxEdge / maxOf(ref.width, ref.height).coerceAtLeast(1)).coerceAtMost(1f)
            val encW = (((ref.width * scale).toInt() + 8) / 16 * 16).coerceIn(256, 1088)
            val encH = (((ref.height * scale).toInt() + 8) / 16 * 16).coerceIn(256, 1088)

            val format = android.media.MediaFormat.createVideoFormat(
                android.media.MediaFormat.MIMETYPE_VIDEO_AVC, encW, encH
            ).apply {
                setInteger(
                    android.media.MediaFormat.KEY_COLOR_FORMAT,
                    android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(android.media.MediaFormat.KEY_BIT_RATE, 6_000_000)
                setInteger(android.media.MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(android.media.MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec = android.media.MediaCodec.createEncoderByType(android.media.MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = android.media.MediaMuxer(
                outputFile.absolutePath,
                android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            )
            var trackIndex = -1
            var muxerStarted = false
            val bufInfo = android.media.MediaCodec.BufferInfo()

            fun drain(endOfStream: Boolean) {
                if (endOfStream) runCatching { codec.signalEndOfInputStream() }
                var loops = 0
                while (loops < 240) {
                    loops++
                    val outIdx = codec.dequeueOutputBuffer(bufInfo, if (endOfStream) 10_000L else 0L)
                    when {
                        outIdx == android.media.MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIdx == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(codec.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && muxerStarted && (bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufInfo.size > 0) {
                                encoded.position(bufInfo.offset)
                                encoded.limit(bufInfo.offset + bufInfo.size)
                                muxer.writeSampleData(trackIndex, encoded, bufInfo)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufInfo.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val holdUs = (frameHoldMs * 1000L).coerceAtLeast(80_000L)
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
            var frameStep = 0L
            for (bmp in frames) {
                // Draw each frame across 2 encoder ticks so players hold the cadence cleanly
                repeat(2) {
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        canvas.drawColor(android.graphics.Color.BLACK)
                        val dst = android.graphics.Rect(0, 0, encW, encH)
                        canvas.drawBitmap(bmp, null, dst, paint)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drain(endOfStream = false)
                    Thread.sleep((frameHoldMs / 4L).coerceIn(15L, 45L))
                    frameStep += holdUs / 2L
                }
            }
            drain(endOfStream = true)
            if (muxerStarted) muxer.stop()
            outputFile.exists() && outputFile.length() > 1024L
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { inputSurface?.release() }
            runCatching { muxer?.release() }
        }
    }

    fun readExifMetadata(path: String): ExifMetadata {
        val file = File(path)
        if (!file.exists()) return ExifMetadata()
        return try {
            val exif = ExifInterface(path)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val model = exif.getAttribute(ExifInterface.TAG_MODEL) ?: Build.MODEL
            val fNum = exif.getAttribute(ExifInterface.TAG_F_NUMBER)
            val exposure = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
            val iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
            val focal = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)
            val date = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                ?: SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(file.lastModified()))
            val sizeKb = file.length() / 1024f
            val sizeLabel = if (sizeKb > 1024f) String.format(Locale.US, "%.2f MB", sizeKb / 1024f)
            else String.format(Locale.US, "%.0f KB", sizeKb)

            val shutter = exposure?.toDoubleOrNull()?.let { sec ->
                if (sec < 1.0 && sec > 0.0) "1/${(1.0 / sec).toInt()}s" else String.format(Locale.US, "%.1fs", sec)
            } ?: "Auto"

            val focalStr = focal?.let {
                if (it.contains("/")) {
                    val parts = it.split("/")
                    val num = parts[0].toDoubleOrNull() ?: 0.0
                    val den = parts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
                    if (den > 0) "${(num / den).toInt()}mm" else "28mm"
                } else "${it}mm"
            } ?: "28mm"

            ExifMetadata(
                cameraModel = model,
                aperture = if (fNum != null) "f/$fNum" else "f/1.8",
                shutterSpeed = shutter,
                iso = if (iso != null) "ISO $iso" else "ISO Auto",
                focalLength = focalStr,
                dimensions = "${bounds.outWidth} × ${bounds.outHeight}",
                dateTaken = date,
                fileSize = sizeLabel
            )
        } catch (_: Exception) {
            ExifMetadata()
        }
    }

    fun getShareableUri(path: String): Uri? {
        return try {
            val source = File(path)
            if (!source.exists()) return null
            val target = if (
                source.parentFile?.absolutePath == memoriesDir.absolutePath ||
                source.parentFile?.absolutePath == videosDir.absolutePath
            ) {
                source
            } else {
                File(exportsCacheDir, source.name).also { source.copyTo(it, overwrite = true) }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        } catch (_: Exception) {
            null
        }
    }

    private fun mimeForPath(path: String): String = when {
        path.endsWith(".mp4", true) -> "video/mp4"
        path.endsWith(".png", true) -> "image/png"
        path.endsWith(".webp", true) -> "image/webp"
        else -> "image/jpeg"
    }

    suspend fun extractVideoThumbnail(videoFile: File): File? = withContext(Dispatchers.IO) {
        if (!videoFile.exists() || videoFile.length() == 0L) return@withContext null
        val retriever = android.media.MediaMetadataRetriever()
        return@withContext try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return@withContext null
            val thumbFile = createCaptureOutputFile("vthumb")
            FileOutputStream(thumbFile).use { fos ->
                frame.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            frame.recycle()
            if (thumbFile.exists() && thumbFile.length() > 0L) thumbFile else null
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun readVideoDurationMs(videoPath: String): Long = withContext(Dispatchers.IO) {
        val file = File(videoPath)
        if (!file.exists()) return@withContext 0L
        val retriever = android.media.MediaMetadataRetriever()
        return@withContext try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun exportVideoToGallery(videoPath: String, displayName: String): Uri? = withContext(Dispatchers.IO) {
        val source = File(videoPath)
        if (!source.exists() || source.length() == 0L) return@withContext null
        val resolver = context.contentResolver
        val safeName = if (displayName.endsWith(".mp4", true)) displayName else "$displayName.mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, safeName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Memoriesss")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        var inserted: Uri? = null
        return@withContext try {
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
            inserted = uri
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { inp -> inp.copyTo(out) }
            } ?: run {
                resolver.delete(uri, null, null)
                return@withContext null
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        } catch (_: Throwable) {
            inserted?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }

    fun shareVideo(videoPath: String, title: String = "Memoriesss Video") {
        val uri = getShareableUri(videoPath) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (title.isNotBlank()) putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share video")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun sharePhoto(path: String, caption: String = "") {
        val uri = getShareableUri(path) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeForPath(path)
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share memory")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Launches a direct share intent to the requested social media app,
     * falling back gracefully to the system share sheet if unavailable.
     */
    fun shareToSocial(path: String, caption: String, platform: SocialPlatform): Boolean {
        val uri = getShareableUri(path) ?: return false
        val pkg = platform.packageName
        if (pkg == null) {
            sharePhoto(path, caption)
            return true
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeForPath(path)
            setPackage(pkg)
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            sharePhoto(path, caption)
            false
        }
    }

    fun shareMultiplePhotos(paths: List<String>) {
        val uris = ArrayList(paths.mapNotNull { getShareableUri(it) })
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            sharePhoto(paths.first())
            return
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share ${uris.size} memories")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun deletePrivateFiles(paths: List<String>) {
        val memRoot = memoriesDir.canonicalPath
        val vidRoot = videosDir.canonicalPath
        paths.forEach { path ->
            runCatching {
                val f = File(path)
                val canon = f.canonicalPath
                if (f.exists() && (canon.startsWith(memRoot) || canon.startsWith(vidRoot))) {
                    f.delete()
                }
            }
        }
    }

    fun clearExportCache(): Long {
        var freed = 0L
        runCatching {
            exportsCacheDir.listFiles()?.forEach { f ->
                if (f.isFile) {
                    val len = f.length()
                    if (f.delete()) freed += len
                }
            }
        }
        return freed
    }

    fun measureStorageSnapshot(
        photoRecordCount: Int = 0,
        videoRecordCount: Int = 0
    ): DeviceStorageSnapshot {
        var totalBytes = 0L
        var availableBytes = 0L
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            totalBytes = stat.totalBytes.coerceAtLeast(1L)
            availableBytes = stat.availableBytes.coerceIn(0L, totalBytes)
        }
        val usedBytes = (totalBytes - availableBytes).coerceAtLeast(0L)

        fun scanDir(dir: File): Pair<Long, Int> {
            var bytes = 0L
            var count = 0
            dir.walkTopDown().forEach { f ->
                if (f.isFile) {
                    bytes += f.length().coerceAtLeast(0L)
                    count++
                }
            }
            return bytes to count
        }

        val (photoBytes, photoFilesCount) = scanDir(memoriesDir)
        val (videoBytes, videoFilesCount) = scanDir(videosDir)
        val (stickerBytes, _) = scanDir(stickersDir)
        val (cacheBytes, _) = scanDir(exportsCacheDir)

        return DeviceStorageSnapshot(
            deviceTotalBytes = totalBytes,
            deviceAvailableBytes = availableBytes,
            deviceUsedBytes = usedBytes,
            appPhotosBytes = photoBytes,
            appVideosBytes = videoBytes,
            appExtrasBytes = stickerBytes + cacheBytes,
            photoCount = maxOf(photoRecordCount, if (photoRecordCount > 0) photoRecordCount else photoFilesCount),
            videoCount = maxOf(videoRecordCount, videoFilesCount),
            measuredAtMs = System.currentTimeMillis()
        )
    }
}
