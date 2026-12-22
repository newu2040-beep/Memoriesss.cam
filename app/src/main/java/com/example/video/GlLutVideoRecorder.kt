package com.example.video

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.util.Log
import android.view.Surface
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max

/**
 * Hardware-accelerated MP4 video recorder that attaches directly to `LutCameraGLView`'s
 * OpenGL ES context via `EGL14` shared window surface (`EGL_RECORDABLE_ANDROID`).
 *
 * Every recorded video frame is graded live on the GPU with:
 *   - true lossless 3D LUT (`sampler3D`),
 *   - temperature, tint, exposure, brightness, contrast, saturation, vibrance,
 *   - highlights/shadows, vignette, live analog grain, soft glow,
 *   - exact cinema aspect-ratio dimensions,
 *   - custom bitrate (H.264 / HEVC), and
 *   - high-quality synchronized stereo AAC-LC audio (up to 48 kHz / 320 kbps).
 */
class GlLutVideoRecorder(
    val outputFile: File,
    val width: Int,
    val height: Int,
    val fps: Int,
    val bitrateBps: Int,
    val codecOption: VideoCodecOption,
    val audioEnabled: Boolean,
    val audioSampleRate: Int,
    val audioStereo: Boolean,
    val audioBitrateBps: Int,
    private val onAudioPeak: (Float) -> Unit = {},
    private val onDurationMs: (Long) -> Unit = {},
    private val onVideoFps: (Float) -> Unit = {}
) {
    private val tag = "GlLutVideoRecorder"

    private var videoEncoder: MediaCodec? = null
    private var audioEncoder: MediaCodec? = null
    private var audioRecord: AudioRecord? = null
    private var inputSurface: Surface? = null
    private var muxer: MediaMuxer? = null

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglEncoderSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var savedDrawSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var savedReadSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var savedContext: EGLContext = EGL14.EGL_NO_CONTEXT

    private val muxerLock = Any()
    private var videoTrackIndex = -1
    private var audioTrackIndex = -1
    private var muxerStarted = false
    private val expectedTracks = AtomicInteger(0)

    private val isRecording = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val startNs = AtomicLong(-1L)
    private val pausedAccumNs = AtomicLong(0L)
    private val pauseEnteredNs = AtomicLong(-1L)
    private val lastReportedMs = AtomicLong(0L)

    private var audioThread: Thread? = null
    private var videoDrainThread: Thread? = null
    private val videoFrameCount = AtomicLong(0L)
    private val lastPtsNs = AtomicLong(-1L)
    private val fpsWindowStartNs = AtomicLong(0L)
    private val fpsWindowFrames = AtomicInteger(0)
    private var actualAudioActive = false

    val isActive: Boolean get() = isRecording.get()
    val paused: Boolean get() = isPaused.get()

    @SuppressLint("MissingPermission")
    fun prepare(): Boolean {
        return try {
            outputFile.parentFile?.mkdirs()
            if (outputFile.exists()) outputFile.delete()

            val mime = codecOption.mimeType
            val vFormat = MediaFormat.createVideoFormat(mime, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(MediaFormat.KEY_BITRATE_MODE, MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR)
                setInteger(MediaFormat.KEY_PRIORITY, 0) // Realtime priority
                setInteger(MediaFormat.KEY_OPERATING_RATE, fps)
                codecOption.profile?.let { setInteger(MediaFormat.KEY_PROFILE, it) }
            }
            val vCodec = MediaCodec.createEncoderByType(mime)
            try {
                vCodec.configure(vFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            } catch (_: Throwable) {
                val fallbackFormat = MediaFormat.createVideoFormat(mime, width, height).apply {
                    setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                    setInteger(MediaFormat.KEY_BIT_RATE, bitrateBps)
                    setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                    setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                }
                vCodec.reset()
                vCodec.configure(fallbackFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            inputSurface = vCodec.createInputSurface()
            vCodec.start()
            videoEncoder = vCodec

            // High-quality AAC-LC Audio setup (gracefully skips if permission missing or unavailable)
            actualAudioActive = if (audioEnabled) prepareAudio() else false
            expectedTracks.set(if (actualAudioActive) 2 else 1)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            isRecording.set(true)
            isPaused.set(false)
            startNs.set(-1L)
            pausedAccumNs.set(0L)
            pauseEnteredNs.set(-1L)
            lastPtsNs.set(-1L)
            fpsWindowStartNs.set(0L)
            fpsWindowFrames.set(0)

            videoDrainThread = Thread({ drainVideoLoop() }, "MemoriesssVideoDrain").apply { start() }
            if (actualAudioActive) {
                audioThread = Thread({ recordAndDrainAudioLoop() }, "MemoriesssAudioEnc").apply { start() }
            }
            true
        } catch (t: Throwable) {
            Log.e(tag, "Failed to prepare GlLutVideoRecorder", t)
            releaseImmediate()
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun prepareAudio(): Boolean {
        return try {
            val chMask = if (audioStereo) AudioFormat.CHANNEL_IN_STEREO else AudioFormat.CHANNEL_IN_MONO
            val chCount = if (audioStereo) 2 else 1
            val minBuf = AudioRecord.getMinBufferSize(audioSampleRate, chMask, AudioFormat.ENCODING_PCM_16BIT)
            if (minBuf <= 0) return false
            val bufSize = max(minBuf * 2, 16_384)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.CAMCORDER,
                    audioSampleRate,
                    chMask,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSize
                )
            }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
                ?: AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    audioSampleRate,
                    chMask,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufSize
                )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return false
            }

            val aFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                audioSampleRate,
                chCount
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, audioBitrateBps)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, bufSize)
            }
            val aCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            aCodec.configure(aFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            aCodec.start()
            recorder.startRecording()

            audioRecord = recorder
            audioEncoder = aCodec
            true
        } catch (t: Throwable) {
            Log.w(tag, "Audio capture unavailable, recording video silently", t)
            runCatching { audioRecord?.release() }
            runCatching { audioEncoder?.release() }
            audioRecord = null
            audioEncoder = null
            false
        }
    }

    /**
     * Called on the GL thread right after drawing the viewfinder frame.
     * Switches to the encoder's EGL surface, lets [drawFrame] render the exact GPU shader,
     * stamps the presentation time, swaps, and restores the display surface.
     */
    fun onGlDrawFrame(frameTimeNs: Long, drawFrame: (targetW: Int, targetH: Int) -> Unit) {
        if (!isRecording.get() || isPaused.get()) return
        val surf = inputSurface ?: return
        val curCtx = EGL14.eglGetCurrentContext()
        val curDisplay = EGL14.eglGetCurrentDisplay()
        if (curCtx == EGL14.EGL_NO_CONTEXT || curDisplay == EGL14.EGL_NO_DISPLAY) return

        // Lazily attach EGLSurface for the encoder inside the active GL thread
        if (eglEncoderSurface == EGL14.EGL_NO_SURFACE) {
            val cfgAttribs = intArrayOf(
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                0x3142, 1, // EGL_RECORDABLE_ANDROID
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(curDisplay, cfgAttribs, 0, configs, 0, 1, numConfigs, 0) || numConfigs[0] == null) {
                return
            }
            val surfAttribs = intArrayOf(EGL14.EGL_NONE)
            eglDisplay = curDisplay
            eglEncoderSurface = EGL14.eglCreateWindowSurface(curDisplay, configs[0], surf, surfAttribs, 0)
            if (eglEncoderSurface == EGL14.EGL_NO_SURFACE) return
        }

        if (startNs.get() < 0L) {
            startNs.compareAndSet(-1L, frameTimeNs)
        }
        val rawPtsNs = (frameTimeNs - startNs.get() - pausedAccumNs.get()).coerceAtLeast(0L)
        val prevPts = lastPtsNs.get()
        val ptsNs = if (prevPts >= 0L && rawPtsNs <= prevPts) prevPts + 1_000_000L else rawPtsNs
        lastPtsNs.set(ptsNs)

        savedDrawSurface = EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW)
        savedReadSurface = EGL14.eglGetCurrentSurface(EGL14.EGL_READ)
        savedContext = curCtx

        if (EGL14.eglMakeCurrent(eglDisplay, eglEncoderSurface, eglEncoderSurface, savedContext)) {
            drawFrame(width, height)
            EGLExt.eglPresentationTimeANDROID(eglDisplay, eglEncoderSurface, ptsNs)
            EGL14.eglSwapBuffers(eglDisplay, eglEncoderSurface)
            videoFrameCount.incrementAndGet()
            val ms = ptsNs / 1_000_000L
            if (ms - lastReportedMs.get() >= 120L) {
                lastReportedMs.set(ms)
                onDurationMs(ms)
            }
            val nowNs = System.nanoTime()
            val winStart = fpsWindowStartNs.get()
            if (winStart == 0L) {
                fpsWindowStartNs.set(nowNs)
                fpsWindowFrames.set(1)
            } else {
                val count = fpsWindowFrames.incrementAndGet()
                val elapsedNs = nowNs - winStart
                if (elapsedNs >= 350_000_000L) {
                    val encFps = (count * 1_000_000_000.0 / elapsedNs).toFloat().coerceIn(0f, 240f)
                    fpsWindowStartNs.set(nowNs)
                    fpsWindowFrames.set(0)
                    onVideoFps(encFps)
                }
            }
            EGL14.eglMakeCurrent(eglDisplay, savedDrawSurface, savedReadSurface, savedContext)
        }
    }

    fun setPaused(pause: Boolean) {
        val prev = isPaused.getAndSet(pause)
        if (pause && !prev) {
            pauseEnteredNs.set(System.nanoTime())
        } else if (!pause && prev) {
            val entered = pauseEnteredNs.getAndSet(-1L)
            if (entered > 0L) {
                pausedAccumNs.addAndGet((System.nanoTime() - entered).coerceAtLeast(0L))
            }
        }
    }

    /**
     * Must be called on the GL thread when detaching to destroy the encoder EGLSurface safely.
     */
    fun releaseGlSurface() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglEncoderSurface != EGL14.EGL_NO_SURFACE) {
            runCatching { EGL14.eglDestroySurface(eglDisplay, eglEncoderSurface) }
        }
        eglEncoderSurface = EGL14.EGL_NO_SURFACE
    }

    /**
     * Signals EOS, flushes video + audio encoders, finishes MP4 muxing, and returns true if valid.
     */
    fun stopAndFinalize(): Boolean {
        if (!isRecording.getAndSet(false)) return false
        isPaused.set(false)
        runCatching { videoEncoder?.signalEndOfInputStream() }
        runCatching { audioThread?.join(2500L) }
        runCatching { videoDrainThread?.join(3000L) }

        val finalizedOk = synchronized(muxerLock) {
            var ok = false
            try {
                if (muxerStarted) {
                    muxer?.stop()
                    ok = outputFile.exists() && outputFile.length() > 1024L && videoFrameCount.get() > 0L
                }
            } catch (t: Throwable) {
                Log.e(tag, "Muxer stop error", t)
            } finally {
                runCatching { muxer?.release() }
                muxer = null
                muxerStarted = false
            }
            ok
        }
        releaseCodecs()
        onAudioPeak(0f)
        onVideoFps(0f)
        return finalizedOk
    }

    fun releaseImmediate() {
        isRecording.set(false)
        isPaused.set(false)
        runCatching { audioThread?.interrupt() }
        runCatching { videoDrainThread?.interrupt() }
        releaseCodecs()
        synchronized(muxerLock) {
            runCatching { muxer?.release() }
            muxer = null
            muxerStarted = false
        }
    }

    private fun releaseCodecs() {
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        audioRecord = null
        runCatching { audioEncoder?.stop() }
        runCatching { audioEncoder?.release() }
        audioEncoder = null
        runCatching { videoEncoder?.stop() }
        runCatching { videoEncoder?.release() }
        videoEncoder = null
        runCatching { inputSurface?.release() }
        inputSurface = null
    }

    private fun drainVideoLoop() {
        val codec = videoEncoder ?: return
        val bufInfo = MediaCodec.BufferInfo()
        var eosSeen = false
        while (!eosSeen) {
            val outIdx = runCatching { codec.dequeueOutputBuffer(bufInfo, 10_000L) }.getOrDefault(-1)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!isRecording.get()) {
                        // Give encoder a few extra passes to emit EOS
                        if (bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) eosSeen = true
                    }
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    addTrackAndMaybeStart(isVideo = true, format = codec.outputFormat)
                }
                outIdx >= 0 -> {
                    val encoded = codec.getOutputBuffer(outIdx)
                    if (encoded != null && (bufInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufInfo.size > 0) {
                        writeSample(isVideo = true, encoded = encoded, info = bufInfo)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        eosSeen = true
                    }
                }
            }
        }
    }

    private fun recordAndDrainAudioLoop() {
        val rec = audioRecord ?: return
        val codec = audioEncoder ?: return
        val bufInfo = MediaCodec.BufferInfo()
        val chCount = if (audioStereo) 2 else 1
        val pcmChunk = ByteArray(4096 * chCount)
        var totalSamplesWritten = 0L
        var sentEos = false
        var sawOutEos = false

        while (!sawOutEos) {
            if (!sentEos && isRecording.get()) {
                val readBytes = rec.read(pcmChunk, 0, pcmChunk.size)
                if (readBytes > 0 && !isPaused.get()) {
                    // Compute live peak meter level (16-bit signed LE)
                    var peak = 0
                    var i = 0
                    while (i + 1 < readBytes) {
                        val s = ((pcmChunk[i + 1].toInt() shl 8) or (pcmChunk[i].toInt() and 0xFF)).toShort().toInt()
                        val a = abs(s)
                        if (a > peak) peak = a
                        i += 2
                    }
                    onAudioPeak((peak / 32767f).coerceIn(0f, 1f))

                    val inIdx = runCatching { codec.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        inBuf?.clear()
                        inBuf?.put(pcmChunk, 0, readBytes)
                        val ptsUs = (totalSamplesWritten * 1_000_000L) / audioSampleRate
                        codec.queueInputBuffer(inIdx, 0, readBytes, ptsUs, 0)
                        totalSamplesWritten += readBytes / (2L * chCount)
                    }
                } else if (isPaused.get()) {
                    onAudioPeak(0f)
                }
            } else if (!sentEos) {
                val inIdx = runCatching { codec.dequeueInputBuffer(10_000L) }.getOrDefault(-1)
                if (inIdx >= 0) {
                    val ptsUs = (totalSamplesWritten * 1_000_000L) / audioSampleRate
                    codec.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    sentEos = true
                }
            }

            // Drain encoded AAC packets
            while (true) {
                val outIdx = runCatching { codec.dequeueOutputBuffer(bufInfo, 5_000L) }.getOrDefault(-1)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        addTrackAndMaybeStart(isVideo = false, format = codec.outputFormat)
                    }
                    outIdx >= 0 -> {
                        val encoded = codec.getOutputBuffer(outIdx)
                        if (encoded != null && (bufInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufInfo.size > 0) {
                            writeSample(isVideo = false, encoded = encoded, info = bufInfo)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutEos = true
                            break
                        }
                    }
                }
            }
        }
    }

    private fun addTrackAndMaybeStart(isVideo: Boolean, format: MediaFormat) {
        synchronized(muxerLock) {
            val m = muxer ?: return
            if (muxerStarted) return
            val idx = m.addTrack(format)
            if (isVideo) videoTrackIndex = idx else audioTrackIndex = idx
            val readyTracks = (if (videoTrackIndex >= 0) 1 else 0) + (if (audioTrackIndex >= 0) 1 else 0)
            if (readyTracks >= expectedTracks.get()) {
                m.start()
                muxerStarted = true
            }
        }
    }

    private fun writeSample(isVideo: Boolean, encoded: ByteBuffer, info: MediaCodec.BufferInfo) {
        synchronized(muxerLock) {
            val m = muxer ?: return
            if (!muxerStarted) return
            val trackIdx = if (isVideo) videoTrackIndex else audioTrackIndex
            if (trackIdx < 0) return
            encoded.position(info.offset)
            encoded.limit(info.offset + info.size)
            runCatching { m.writeSampleData(trackIdx, encoded, info) }
        }
    }
}
