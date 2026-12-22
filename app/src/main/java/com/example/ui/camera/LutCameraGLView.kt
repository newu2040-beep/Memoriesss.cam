package com.example.ui.camera

import android.app.ActivityManager
import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.util.Log
import android.view.Surface
import androidx.camera.core.MeteringPointFactory
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.SurfaceRequest
import androidx.core.content.ContextCompat
import com.example.processing.RealTimeLut3D
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Genuine hardware-accelerated real-time 3D LUT camera viewfinder.
 *
 * Uses OpenGL ES 3.0 `sampler3D` (`GL_TEXTURE_3D` with hardware trilinear `GL_LINEAR` filtering)
 * directly on the CameraX `SurfaceTexture` external OES stream — ZERO CPU readback and ZERO fake
 * 4×5 ColorMatrix approximation. Automatically falls back to an OpenGL ES 2.0 2D-atlas shader with
 * manual trilinear interpolation on legacy devices lacking ES 3.0.
 *
 * Works on API 24+ (Android 7 through Android 17).
 */
class LutCameraGLView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : GLSurfaceView(context, attrs) {

    private val supportsEs3: Boolean = run {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        (am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x30000
    }

    private val rendererImpl = LutGLRenderer(supportsEs3)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeSurfaceRequest: SurfaceRequest? = null
    @Volatile
    private var activeSurface: Surface? = null

    /**
     * When true (legacy), detaching from window releases GL resources.
     * CameraScreen sets this to false when moving one persistent LutCameraGLView across camera shells
     * and calls [releaseResources] explicitly on tab disposal.
     */
    var autoReleaseOnDetach: Boolean = true
    var onGlError: ((String) -> Unit)? = null
    var onFirstFrameRendered: (() -> Unit)? = null
    var onSurfaceRecreated: (() -> Unit)? = null
    var onMeasuredFps: ((Float) -> Unit)? = null

    val isUsingHardware3DLut: Boolean get() = supportsEs3

    fun resetFpsCounter() {
        rendererImpl.resetFpsCounter()
    }

    init {
        setEGLContextClientVersion(if (supportsEs3) 3 else 2)
        setEGLConfigChooser(8, 8, 8, 8, 0, 0)
        preserveEGLContextOnPause = true
        setRenderer(rendererImpl)
        renderMode = RENDERMODE_WHEN_DIRTY

        rendererImpl.onFrameAvailableCallback = {
            requestRender()
        }
        rendererImpl.onFirstFrameCallback = {
            mainHandler.post { onFirstFrameRendered?.invoke() }
        }
        rendererImpl.onGlErrorCallback = { reason ->
            mainHandler.post { onGlError?.invoke(reason) }
        }
        rendererImpl.onSurfaceTextureReady = { st, isRecreation ->
            mainHandler.post {
                if (activeSurfaceRequest != null) {
                    attachPendingRequest(st)
                } else if (isRecreation) {
                    onSurfaceRecreated?.invoke()
                }
            }
        }
        rendererImpl.onMeasuredFpsCallback = { fps ->
            mainHandler.post { onMeasuredFps?.invoke(fps) }
        }
    }

    /**
     * CameraX [Preview.SurfaceProvider] wired straight into this GPU shader's external OES texture.
     */
    val surfaceProvider: Preview.SurfaceProvider = Preview.SurfaceProvider { request ->
        mainHandler.post {
            val previous = activeSurfaceRequest
            if (previous != null && previous !== request) {
                runCatching { previous.willNotProvideSurface() }
            }
            activeSurfaceRequest = request
            request.addRequestCancellationListener(ContextCompat.getMainExecutor(context)) {
                if (activeSurfaceRequest === request) {
                    activeSurfaceRequest = null
                }
            }
            val st = rendererImpl.surfaceTexture
            if (st != null) {
                attachPendingRequest(st)
            } else {
                // Force GL context creation/render pass so SurfaceTexture initializes right away
                requestRender()
            }
        }
    }

    private fun attachPendingRequest(st: SurfaceTexture) {
        val request = activeSurfaceRequest ?: return
        activeSurfaceRequest = null
        val res = request.resolution
        runCatching {
            st.setDefaultBufferSize(res.width, res.height)
            rendererImpl.setBufferSize(res.width, res.height)
            requestRender()

            activeSurface?.release()
            val surface = Surface(st)
            activeSurface = surface

            request.provideSurface(surface, ContextCompat.getMainExecutor(context)) {
                if (activeSurface === surface) {
                    activeSurface = null
                }
                runCatching { surface.release() }
            }
        }.onFailure { err ->
            runCatching { request.willNotProvideSurface() }
            onGlError?.invoke(err.message ?: "Failed to attach GL surface")
        }
    }

    fun getMeteringPointFactory(): MeteringPointFactory =
        SurfaceOrientedMeteringPointFactory(
            width.coerceAtLeast(1).toFloat(),
            height.coerceAtLeast(1).toFloat()
        )

    /**
     * Uploads a true [RealTimeLut3D] cube straight onto the GPU texture on the GL thread.
     */
    fun setLut3D(lut: RealTimeLut3D?) {
        val uploadLut = lut ?: RealTimeLut3D.identity(17)
        queueEvent {
            rendererImpl.uploadLut(uploadLut)
            requestRender()
        }
    }

    /**
     * Updates live single-pass shader parameters (intensity, exposure, brightness, temp, split compare)
     * plus full color-grading controls shared between photo preview and real-time video recording.
     */
    fun setShaderParams(
        lutIntensity: Float,
        exposureBias: Float,
        brightnessBias: Float,
        tempDelta: Float,
        splitCompare: Float,
        contrast: Float = 0f,
        saturation: Float = 0f,
        vibrance: Float = 0f,
        tintDelta: Float = 0f,
        highlights: Float = 0f,
        shadows: Float = 0f,
        vignette: Float = 0f,
        grain: Float = 0f,
        glow: Float = 0f,
        modeFx: Int = 0
    ) {
        val nextLut = lutIntensity.coerceIn(0f, 1f)
        val nextExp = exposureBias.coerceIn(-1f, 1f)
        val nextBri = brightnessBias.coerceIn(-1f, 1f)
        val nextTemp = tempDelta.coerceIn(-1f, 1f)
        val nextSplit = splitCompare.coerceIn(0f, 1f)
        val nextCon = contrast.coerceIn(-1f, 1f)
        val nextSat = saturation.coerceIn(-1f, 1f)
        val nextVib = vibrance.coerceIn(-1f, 1f)
        val nextTint = tintDelta.coerceIn(-1f, 1f)
        val nextHi = highlights.coerceIn(-1f, 1f)
        val nextSh = shadows.coerceIn(-1f, 1f)
        val nextVig = vignette.coerceIn(0f, 1f)
        val nextGrain = grain.coerceIn(0f, 1f)
        val nextGlow = glow.coerceIn(0f, 1f)
        val nextModeFx = modeFx.coerceIn(0, 27)
        val changed =
            rendererImpl.lutIntensity != nextLut ||
            rendererImpl.exposureBias != nextExp ||
            rendererImpl.brightnessBias != nextBri ||
            rendererImpl.tempDelta != nextTemp ||
            rendererImpl.splitCompare != nextSplit ||
            rendererImpl.contrast != nextCon ||
            rendererImpl.saturation != nextSat ||
            rendererImpl.vibrance != nextVib ||
            rendererImpl.tintDelta != nextTint ||
            rendererImpl.highlights != nextHi ||
            rendererImpl.shadows != nextSh ||
            rendererImpl.vignette != nextVig ||
            rendererImpl.grain != nextGrain ||
            rendererImpl.glow != nextGlow ||
            rendererImpl.modeFx != nextModeFx
        if (!changed) return
        rendererImpl.lutIntensity = nextLut
        rendererImpl.exposureBias = nextExp
        rendererImpl.brightnessBias = nextBri
        rendererImpl.tempDelta = nextTemp
        rendererImpl.splitCompare = nextSplit
        rendererImpl.contrast = nextCon
        rendererImpl.saturation = nextSat
        rendererImpl.vibrance = nextVib
        rendererImpl.tintDelta = nextTint
        rendererImpl.highlights = nextHi
        rendererImpl.shadows = nextSh
        rendererImpl.vignette = nextVig
        rendererImpl.grain = nextGrain
        rendererImpl.glow = nextGlow
        rendererImpl.modeFx = nextModeFx
        requestRender()
    }

    /**
     * Attaches a [com.example.video.GlLutVideoRecorder] so every GPU-rendered frame (with live
     * 3D LUT + color grading + grain + glow) is encoded directly into an H.264/HEVC MP4 file.
     */
    fun attachVideoRecorder(recorder: com.example.video.GlLutVideoRecorder) {
        queueEvent {
            rendererImpl.videoRecorder = recorder
            requestRender()
        }
    }

    /**
     * Detaches the active video recorder and tears down its shared EGL surface on the GL thread.
     */
    fun detachVideoRecorder() {
        val current = rendererImpl.videoRecorder
        rendererImpl.videoRecorder = null
        if (current != null) {
            queueEvent {
                current.releaseGlSurface()
            }
        }
    }

    fun releaseResources() {
        mainHandler.post {
            activeSurface?.release()
            activeSurface = null
            activeSurfaceRequest?.let { req -> runCatching { req.willNotProvideSurface() } }
            activeSurfaceRequest = null
        }
        queueEvent {
            rendererImpl.videoRecorder?.releaseGlSurface()
            rendererImpl.videoRecorder = null
            rendererImpl.releaseGl()
        }
    }

    override fun onDetachedFromWindow() {
        if (autoReleaseOnDetach) {
            releaseResources()
        }
        super.onDetachedFromWindow()
    }
}

internal object CameraPreviewAspectMath {
    /**
     * Computes clip-space NDC scale factors `(scaleX, scaleY) >= 1.0` so the camera texture
     * center-fills [viewW]×[viewH] with zero geometric stretching across any viewport ratio (1:1, 3:4, 9:16, etc.)
     * and any sensor rotation encoded in [texMatrix].
     */
    fun computeClipFillScale(
        viewW: Int,
        viewH: Int,
        bufW: Int,
        bufH: Int,
        texMatrix: FloatArray
    ): Pair<Float, Float> {
        val vw = viewW.coerceAtLeast(1).toFloat()
        val vh = viewH.coerceAtLeast(1).toFloat()
        val bw = bufW.coerceAtLeast(1).toFloat()
        val bh = bufH.coerceAtLeast(1).toFloat()
        val matrixSwapsAxes = texMatrix.size >= 6 &&
            (kotlin.math.abs(texMatrix[0]) + kotlin.math.abs(texMatrix[5])) <
            (kotlin.math.abs(texMatrix[1]) + kotlin.math.abs(texMatrix[4]))
        val orientedBufAspect = if (matrixSwapsAxes) bh / bw else bw / bh
        val viewAspect = vw / vh
        return if (viewAspect > orientedBufAspect) {
            1f to (viewAspect / orientedBufAspect).coerceIn(1f, 4f)
        } else {
            (orientedBufAspect / viewAspect).coerceIn(1f, 4f) to 1f
        }
    }
}

private class LutGLRenderer(
    private val useEs3: Boolean
) : GLSurfaceView.Renderer, SurfaceTexture.OnFrameAvailableListener {

    @Volatile var lutIntensity: Float = 1f
    @Volatile var exposureBias: Float = 0f
    @Volatile var brightnessBias: Float = 0f
    @Volatile var tempDelta: Float = 0f
    @Volatile var splitCompare: Float = 0f
    @Volatile var contrast: Float = 0f
    @Volatile var saturation: Float = 0f
    @Volatile var vibrance: Float = 0f
    @Volatile var tintDelta: Float = 0f
    @Volatile var highlights: Float = 0f
    @Volatile var shadows: Float = 0f
    @Volatile var vignette: Float = 0f
    @Volatile var grain: Float = 0f
    @Volatile var glow: Float = 0f
    @Volatile var modeFx: Int = 0

    @Volatile var videoRecorder: com.example.video.GlLutVideoRecorder? = null

    var onFrameAvailableCallback: (() -> Unit)? = null
    var onSurfaceTextureReady: ((SurfaceTexture, Boolean) -> Unit)? = null
    var onFirstFrameCallback: (() -> Unit)? = null
    var onGlErrorCallback: ((String) -> Unit)? = null
    var onMeasuredFpsCallback: ((Float) -> Unit)? = null

    private var fpsWindowStartNs = 0L
    private var fpsWindowFrames = 0

    fun resetFpsCounter() {
        fpsWindowStartNs = 0L
        fpsWindowFrames = 0
    }

    @Volatile var surfaceTexture: SurfaceTexture? = null
        private set
    private var notifiedFirstFrame = false
    private var hasCreatedSurfaceOnce = false

    private val frameAvailable = AtomicBoolean(false)
    private val texMatrix = FloatArray(16)

    private var program = 0
    private var oesTexId = 0
    private var lutTexId = 0
    private var currentLutSize = 17
    private var pendingLut: RealTimeLut3D = RealTimeLut3D.identity(17)
    private var hasPendingLut = true

    private var viewW = 1
    private var viewH = 1
    private var bufW = 1
    private var bufH = 1

    private var aPosLoc = -1
    private var aTexLoc = -1
    private var uTexMatrixLoc = -1
    private var uCameraTexLoc = -1
    private var uLutTexLoc = -1
    private var uLutSizeLoc = -1
    private var uIntensityLoc = -1
    private var uExposureLoc = -1
    private var uBrightnessLoc = -1
    private var uTempLoc = -1
    private var uSplitLoc = -1
    private var uFillScaleLoc = -1
    private var uContrastLoc = -1
    private var uSaturationLoc = -1
    private var uVibranceLoc = -1
    private var uTintLoc = -1
    private var uHighlightsLoc = -1
    private var uShadowsLoc = -1
    private var uVignetteLoc = -1
    private var uGrainLoc = -1
    private var uGlowLoc = -1
    private var uTimeLoc = -1
    private var uModeFxLoc = -1
    private val startNs = System.nanoTime()

    private val quadVertices: FloatBuffer = ByteBuffer
        .allocateDirect(4 * 4 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            // x, y, u, v (triangle strip)
            put(
                floatArrayOf(
                    -1f, -1f, 0f, 0f,
                     1f, -1f, 1f, 0f,
                    -1f,  1f, 0f, 1f,
                     1f,  1f, 1f, 1f
                )
            )
            position(0)
        }

    fun setBufferSize(w: Int, h: Int) {
        bufW = w.coerceAtLeast(1)
        bufH = h.coerceAtLeast(1)
    }

    fun uploadLut(lut: RealTimeLut3D) {
        pendingLut = lut
        hasPendingLut = true
        if (program != 0 && lutTexId != 0) {
            flushLutUpload()
        }
    }

    private var activeUsesEs3: Boolean = useEs3

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val isRecreation = hasCreatedSurfaceOnce
        hasCreatedSurfaceOnce = true
        notifiedFirstFrame = false

        // Release any stale GL objects from an earlier context before allocating fresh ones
        releaseGl()

        GLES20.glClearColor(0f, 0f, 0f, 1f)
        var built = if (useEs3) {
            buildProgram(VERTEX_SHADER_ES3, FRAGMENT_SHADER_ES3)
        } else 0

        if (built != 0) {
            activeUsesEs3 = true
        } else {
            // Automatic fallback to ES 2.0 compatibility shader on strict mobile GL drivers
            built = buildProgram(VERTEX_SHADER_ES2, FRAGMENT_SHADER_ES2)
            activeUsesEs3 = false
        }

        program = built
        if (program == 0) {
            onGlErrorCallback?.invoke("OpenGL shader compilation failed on this GPU")
            return
        }

        aPosLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTexLoc = GLES20.glGetAttribLocation(program, "aTexCoord")
        uTexMatrixLoc = GLES20.glGetUniformLocation(program, "uTexMatrix")
        uCameraTexLoc = GLES20.glGetUniformLocation(program, "uCameraTex")
        uLutTexLoc = GLES20.glGetUniformLocation(program, "uLutTex")
        uLutSizeLoc = GLES20.glGetUniformLocation(program, "uLutSize")
        uIntensityLoc = GLES20.glGetUniformLocation(program, "uLutIntensity")
        uExposureLoc = GLES20.glGetUniformLocation(program, "uExposure")
        uBrightnessLoc = GLES20.glGetUniformLocation(program, "uBrightness")
        uTempLoc = GLES20.glGetUniformLocation(program, "uTempShift")
        uSplitLoc = GLES20.glGetUniformLocation(program, "uSplitCompare")
        uFillScaleLoc = GLES20.glGetUniformLocation(program, "uFillScale")
        uContrastLoc = GLES20.glGetUniformLocation(program, "uContrast")
        uSaturationLoc = GLES20.glGetUniformLocation(program, "uSaturation")
        uVibranceLoc = GLES20.glGetUniformLocation(program, "uVibrance")
        uTintLoc = GLES20.glGetUniformLocation(program, "uTintShift")
        uHighlightsLoc = GLES20.glGetUniformLocation(program, "uHighlights")
        uShadowsLoc = GLES20.glGetUniformLocation(program, "uShadows")
        uVignetteLoc = GLES20.glGetUniformLocation(program, "uVignette")
        uGrainLoc = GLES20.glGetUniformLocation(program, "uGrain")
        uGlowLoc = GLES20.glGetUniformLocation(program, "uGlow")
        uTimeLoc = GLES20.glGetUniformLocation(program, "uTime")
        uModeFxLoc = GLES20.glGetUniformLocation(program, "uModeFx")

        val texIds = IntArray(2)
        GLES20.glGenTextures(2, texIds, 0)
        oesTexId = texIds[0]
        lutTexId = texIds[1]

        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        val st = SurfaceTexture(oesTexId)
        st.setOnFrameAvailableListener(this)
        surfaceTexture = st

        hasPendingLut = true
        flushLutUpload()

        onSurfaceTextureReady?.invoke(st, isRecreation)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewW = width.coerceAtLeast(1)
        viewH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewW, viewH)
        onFrameAvailableCallback?.invoke()
    }

    override fun onFrameAvailable(st: SurfaceTexture?) {
        frameAvailable.set(true)
        onFrameAvailableCallback?.invoke()
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        val st = surfaceTexture ?: return
        if (program == 0) return

        var hasNewFrame = false
        if (frameAvailable.compareAndSet(true, false)) {
            runCatching {
                st.updateTexImage()
                hasNewFrame = true
                if (!notifiedFirstFrame) {
                    notifiedFirstFrame = true
                    onFirstFrameCallback?.invoke()
                }
            }
        }
        runCatching { st.getTransformMatrix(texMatrix) }

        if (hasPendingLut) {
            flushLutUpload()
        }

        if (hasNewFrame) {
            val nowNs = System.nanoTime()
            if (fpsWindowStartNs == 0L) {
                fpsWindowStartNs = nowNs
                fpsWindowFrames = 0
            }
            fpsWindowFrames++
            val elapsedNs = nowNs - fpsWindowStartNs
            if (elapsedNs >= 350_000_000L) {
                val measured = (fpsWindowFrames * 1_000_000_000.0 / elapsedNs).toFloat().coerceIn(0f, 240f)
                fpsWindowStartNs = nowNs
                fpsWindowFrames = 0
                onMeasuredFpsCallback?.invoke(measured)
            }
        }

        val timeSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).toFloat() % 1000f
        drawQuad(viewW, viewH, timeSec, includeSplitCompare = true)

        val recorder = videoRecorder
        if (recorder != null && recorder.isActive && hasNewFrame) {
            val frameTimeNs = st.timestamp.takeIf { it > 0L } ?: System.nanoTime()
            recorder.onGlDrawFrame(frameTimeNs) { tw, th ->
                GLES20.glViewport(0, 0, tw, th)
                GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
                // Always record the full graded image without the split-screen preview wipe
                drawQuad(tw, th, timeSec, includeSplitCompare = false)
            }
            // Restore display viewport after switching back from encoder surface
            GLES20.glViewport(0, 0, viewW, viewH)
        }
    }

    private fun drawQuad(targetW: Int, targetH: Int, timeSec: Float, includeSplitCompare: Boolean) {
        GLES20.glUseProgram(program)

        quadVertices.position(0)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, 16, quadVertices)

        quadVertices.position(2)
        GLES20.glEnableVertexAttribArray(aTexLoc)
        GLES20.glVertexAttribPointer(aTexLoc, 2, GLES20.GL_FLOAT, false, 16, quadVertices)

        GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, texMatrix, 0)

        // Compute distortion-free clip-space center-fill scale using SurfaceTexture orientation matrix
        val (fillScaleX, fillScaleY) = CameraPreviewAspectMath.computeClipFillScale(
            viewW = targetW,
            viewH = targetH,
            bufW = bufW,
            bufH = bufH,
            texMatrix = texMatrix
        )
        GLES20.glUniform2f(uFillScaleLoc, fillScaleX, fillScaleY)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTexId)
        GLES20.glUniform1i(uCameraTexLoc, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        if (activeUsesEs3) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, lutTexId)
        } else {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTexId)
        }
        GLES20.glUniform1i(uLutTexLoc, 1)

        GLES20.glUniform1f(uLutSizeLoc, currentLutSize.toFloat())
        GLES20.glUniform1f(uIntensityLoc, lutIntensity)
        GLES20.glUniform1f(uExposureLoc, exposureBias)
        GLES20.glUniform1f(uBrightnessLoc, brightnessBias)
        GLES20.glUniform1f(uTempLoc, tempDelta)
        GLES20.glUniform1f(uSplitLoc, if (includeSplitCompare) splitCompare else 0f)
        if (uContrastLoc >= 0) GLES20.glUniform1f(uContrastLoc, contrast)
        if (uSaturationLoc >= 0) GLES20.glUniform1f(uSaturationLoc, saturation)
        if (uVibranceLoc >= 0) GLES20.glUniform1f(uVibranceLoc, vibrance)
        if (uTintLoc >= 0) GLES20.glUniform1f(uTintLoc, tintDelta)
        if (uHighlightsLoc >= 0) GLES20.glUniform1f(uHighlightsLoc, highlights)
        if (uShadowsLoc >= 0) GLES20.glUniform1f(uShadowsLoc, shadows)
        if (uVignetteLoc >= 0) GLES20.glUniform1f(uVignetteLoc, vignette)
        if (uGrainLoc >= 0) GLES20.glUniform1f(uGrainLoc, grain)
        if (uGlowLoc >= 0) GLES20.glUniform1f(uGlowLoc, glow)
        if (uTimeLoc >= 0) GLES20.glUniform1f(uTimeLoc, timeSec)
        if (uModeFxLoc >= 0) GLES20.glUniform1f(uModeFxLoc, modeFx.toFloat())

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPosLoc)
        GLES20.glDisableVertexAttribArray(aTexLoc)
    }

    private fun flushLutUpload() {
        val lut = pendingLut
        hasPendingLut = false
        currentLutSize = lut.size

        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        if (activeUsesEs3) {
            val buf = lut.toRgba3DBuffer()
            GLES30.glBindTexture(GLES30.GL_TEXTURE_3D, lutTexId)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_3D, GLES30.GL_TEXTURE_WRAP_R, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexImage3D(
                GLES30.GL_TEXTURE_3D,
                0,
                GLES30.GL_RGBA8,
                lut.size,
                lut.size,
                lut.size,
                0,
                GLES30.GL_RGBA,
                GLES30.GL_UNSIGNED_BYTE,
                buf
            )
        } else {
            val buf = lut.toRgba2DAtlasBuffer()
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTexId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                lut.size * lut.size,
                lut.size,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                buf
            )
        }
    }

    fun releaseGl() {
        surfaceTexture?.release()
        surfaceTexture = null
        if (oesTexId != 0 || lutTexId != 0) {
            GLES20.glDeleteTextures(2, intArrayOf(oesTexId, lutTexId), 0)
            oesTexId = 0
            lutTexId = 0
        }
        if (program != 0) {
            GLES20.glDeleteProgram(program)
            program = 0
        }
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("LutCameraGLView", "Shader link failed: ${GLES20.glGetProgramInfoLog(prog)}")
            GLES20.glDeleteProgram(prog)
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return 0
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val label = if (type == GLES20.GL_VERTEX_SHADER) "vertex" else "fragment"
            Log.e("LutCameraGLView", "$label shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private val VERTEX_SHADER_ES3 = """
            #version 300 es
            in vec4 aPosition;
            in vec2 aTexCoord;
            uniform mat4 uTexMatrix;
            uniform vec2 uFillScale;
            out vec2 vTexCoord;
            out vec2 vScreenUv;
            void main() {
                vec2 ndc = aPosition.xy * uFillScale;
                gl_Position = vec4(ndc, aPosition.z, aPosition.w);
                vScreenUv = ndc * 0.5 + 0.5;
                vTexCoord = (uTexMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
            }
        """.trimIndent()

        private val FRAGMENT_SHADER_ES3 = """
            #version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision mediump float;
            precision mediump sampler3D;

            in vec2 vTexCoord;
            in vec2 vScreenUv;
            uniform samplerExternalOES uCameraTex;
            uniform sampler3D uLutTex;
            uniform float uLutSize;
            uniform float uLutIntensity;
            uniform float uExposure;
            uniform float uBrightness;
            uniform float uTempShift;
            uniform float uSplitCompare;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uVibrance;
            uniform float uTintShift;
            uniform float uHighlights;
            uniform float uShadows;
            uniform float uVignette;
            uniform float uGrain;
            uniform float uGlow;
            uniform float uTime;
            uniform float uModeFx;
            out vec4 fragColor;

            float hash12(vec2 p) {
                vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                p3 += dot(p3, p3.yzx + 33.33);
                return fract((p3.x + p3.y) * p3.z);
            }

            vec3 thermalRamp(float t) {
                vec3 c0 = vec3(0.05, 0.02, 0.25);
                vec3 c1 = vec3(0.45, 0.02, 0.58);
                vec3 c2 = vec3(0.92, 0.18, 0.12);
                vec3 c3 = vec3(1.0, 0.72, 0.05);
                vec3 c4 = vec3(1.0, 0.99, 0.88);
                if (t < 0.25) return mix(c0, c1, t * 4.0);
                if (t < 0.50) return mix(c1, c2, (t - 0.25) * 4.0);
                if (t < 0.75) return mix(c2, c3, (t - 0.50) * 4.0);
                return mix(c3, c4, (t - 0.75) * 4.0);
            }

            void main() {
                vec2 texUv = vTexCoord;
                int fx = int(uModeFx + 0.5);

                // Spatial UV transforms (only active for optical / mirror / distortion modes)
                if (fx > 0) {
                    if (fx == 8) {
                        // Fisheye Studio barrel distortion
                        vec2 dc = vTexCoord - 0.5;
                        float r2 = dot(dc, dc);
                        texUv = clamp(0.5 + dc * (0.76 + 1.45 * r2), 0.0, 1.0);
                    } else if (fx == 12) {
                        // Mirror World horizontal symmetry
                        texUv.x = 0.5 - abs(vTexCoord.x - 0.5);
                    } else if (fx == 19) {
                        // Kaleidoscope 6-fold polar mirror
                        vec2 pc = vTexCoord - 0.5;
                        float ang = atan(pc.y, pc.x);
                        float rad = length(pc);
                        float sector = 3.1415926 / 3.0;
                        ang = abs(mod(ang, sector * 2.0) - sector);
                        texUv = clamp(0.5 + vec2(cos(ang), sin(ang)) * rad, 0.0, 1.0);
                    } else if (fx == 11) {
                        // Glitch Vision scanline jitter
                        float band = floor(vScreenUv.y * 28.0);
                        float j = (hash12(vec2(band, floor(uTime * 8.0))) - 0.5);
                        if (abs(j) > 0.34) texUv.x = clamp(texUv.x + j * 0.08, 0.0, 1.0);
                    }
                }

                vec4 src = texture(uCameraTex, texUv);
                vec3 rgb = src.rgb;

                // Optional split-screen compare: left = raw sensor, right = graded real-time 3D LUT
                if (uSplitCompare > 0.01 && vScreenUv.x < uSplitCompare) {
                    if (abs(vScreenUv.x - uSplitCompare) < 0.004) {
                        fragColor = vec4(1.0, 1.0, 1.0, 0.92);
                    } else {
                        fragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
                    }
                    return;
                }

                // Multi-tap optical sampling modes (0 overhead when fx == 0)
                if (fx == 11) {
                    // Glitch chromatic aberration
                    rgb.r = texture(uCameraTex, clamp(texUv + vec2(0.012, 0.0), 0.0, 1.0)).r;
                    rgb.b = texture(uCameraTex, clamp(texUv - vec2(0.012, 0.0), 0.0, 1.0)).b;
                } else if (fx == 1) {
                    // Double Exposure live dual-ghost hint
                    vec2 gUv = clamp(texUv + vec2(0.025, -0.015), 0.0, 1.0);
                    rgb = mix(rgb, 1.0 - (1.0 - rgb) * (1.0 - texture(uCameraTex, gUv).rgb), 0.55);
                } else if (fx == 14) {
                    // Motion Blur horizontal drag
                    vec3 acc = rgb;
                    acc += texture(uCameraTex, clamp(texUv + vec2(0.010, 0.0), 0.0, 1.0)).rgb;
                    acc += texture(uCameraTex, clamp(texUv - vec2(0.010, 0.0), 0.0, 1.0)).rgb;
                    acc += texture(uCameraTex, clamp(texUv + vec2(0.022, 0.0), 0.0, 1.0)).rgb;
                    acc += texture(uCameraTex, clamp(texUv - vec2(0.022, 0.0), 0.0, 1.0)).rgb;
                    rgb = acc * 0.2;
                } else if (fx == 21 || fx == 7) {
                    // Tilt-Shift / Miniature band focus blur
                    float distBand = abs(vScreenUv.y - 0.5);
                    if (distBand > 0.16) {
                        float stepAmt = (distBand - 0.16) * 0.022;
                        vec3 b = rgb;
                        b += texture(uCameraTex, clamp(texUv + vec2(stepAmt, 0.0), 0.0, 1.0)).rgb;
                        b += texture(uCameraTex, clamp(texUv - vec2(stepAmt, 0.0), 0.0, 1.0)).rgb;
                        b += texture(uCameraTex, clamp(texUv + vec2(0.0, stepAmt), 0.0, 1.0)).rgb;
                        b += texture(uCameraTex, clamp(texUv - vec2(0.0, stepAmt), 0.0, 1.0)).rgb;
                        rgb = b * 0.2;
                    }
                } else if (fx == 22) {
                    // Cinematic Portrait soft radial bokeh
                    float radDist = length((vScreenUv - 0.5) * vec2(1.0, 0.85));
                    if (radDist > 0.26) {
                        float rStep = (radDist - 0.26) * 0.018;
                        vec3 b = rgb;
                        b += texture(uCameraTex, clamp(texUv + vec2(rStep, 0.0), 0.0, 1.0)).rgb;
                        b += texture(uCameraTex, clamp(texUv - vec2(rStep, 0.0), 0.0, 1.0)).rgb;
                        b += texture(uCameraTex, clamp(texUv + vec2(0.0, rStep), 0.0, 1.0)).rgb;
                        b += texture(uCameraTex, clamp(texUv - vec2(0.0, rStep), 0.0, 1.0)).rgb;
                        rgb = b * 0.2;
                    }
                }

                // True hardware trilinear 3D LUT lookup with exact half-texel alignment
                float safeSize = max(uLutSize, 2.0);
                float scale = (safeSize - 1.0) / safeSize;
                float offset = 0.5 / safeSize;
                vec3 lutCoord = clamp(rgb, 0.0, 1.0) * scale + offset;
                vec3 graded = texture(uLutTex, lutCoord).rgb;
                rgb = mix(rgb, graded, clamp(uLutIntensity, 0.0, 1.0));

                // Live exposure, brightness, Kelvin temperature & magenta/green tint
                rgb *= exp2(uExposure * 1.15);
                rgb += vec3(uBrightness * 0.22);
                rgb.r += uTempShift * 0.10;
                rgb.b -= uTempShift * 0.10;
                rgb.g -= uTintShift * 0.08;
                rgb.r += uTintShift * 0.04;
                rgb.b += uTintShift * 0.04;

                // Contrast around mid-gray
                float cFactor = 1.0 + uContrast * 0.65;
                rgb = (rgb - 0.5) * cFactor + 0.5;

                // Highlights & shadows recovery/lift
                float luma = dot(clamp(rgb, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
                float shadowMask = smoothstep(0.55, 0.0, luma);
                float highlightMask = smoothstep(0.45, 1.0, luma);
                rgb += shadowMask * uShadows * 0.28;
                rgb += highlightMask * uHighlights * 0.28;

                // Saturation & skin-friendly vibrance
                luma = dot(clamp(rgb, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
                float maxC = max(rgb.r, max(rgb.g, rgb.b));
                float minC = min(rgb.r, min(rgb.g, rgb.b));
                float satAmount = maxC - minC;
                float vibBoost = uVibrance * (1.0 - satAmount) * 0.85;
                float totalSat = max(0.0, 1.0 + uSaturation * 0.95 + vibBoost);
                rgb = mix(vec3(luma), rgb, totalSat);

                // Subtle dreamy highlight bloom/glow
                if (uGlow > 0.01) {
                    vec3 b1 = texture(uCameraTex, texUv + vec2(0.005, 0.0)).rgb;
                    vec3 b2 = texture(uCameraTex, texUv - vec2(0.005, 0.0)).rgb;
                    vec3 b3 = texture(uCameraTex, texUv + vec2(0.0, 0.005)).rgb;
                    vec3 b4 = texture(uCameraTex, texUv - vec2(0.0, 0.005)).rgb;
                    vec3 bloom = max(vec3(0.0), (b1 + b2 + b3 + b4) * 0.25 - 0.58) * 2.1;
                    rgb += bloom * uGlow * 0.65;
                }

                // Optical lens vignette
                if (uVignette > 0.01) {
                    vec2 d = vScreenUv - 0.5;
                    float vig = smoothstep(0.32, 0.78, length(d));
                    rgb *= 1.0 - vig * uVignette * 0.68;
                }

                // Fine analog film grain
                if (uGrain > 0.01) {
                    float n = hash12(vScreenUv * 720.0 + vec2(uTime * 19.3, uTime * 7.7)) - 0.5;
                    rgb += n * uGrain * 0.11;
                }

                // Creative camera mode finishing look (zero cost when fx == 0)
                if (fx > 0) {
                    float fl = dot(clamp(rgb, 0.0, 1.0), vec3(0.299, 0.587, 0.114));
                    if (fx == 2 || fx == 16) {
                        // Light Painting / Slow Shutter bright trail bloom
                        float boost = smoothstep(0.55, 1.0, fl);
                        rgb += rgb * boost * 0.55;
                        if (fx == 2) rgb *= 0.88;
                    } else if (fx == 3) {
                        // Split Shot warm/cool vertical split with hairline
                        if (vScreenUv.x < 0.5) {
                            rgb = vec3(rgb.r * 1.12 + 0.04, rgb.g * 1.03, rgb.b * 0.86);
                        } else {
                            rgb = vec3(rgb.r * 0.86, rgb.g * 1.02, rgb.b * 1.15 + 0.04);
                        }
                        if (abs(vScreenUv.x - 0.5) < 0.004) rgb = vec3(1.0);
                    } else if (fx == 4) {
                        // Motion Freeze crisp punch
                        rgb = (rgb - 0.5) * 1.24 + 0.5;
                        rgb = mix(vec3(fl), rgb, 1.12);
                    } else if (fx == 5) {
                        // CCD Digital flash glow + slight cool shift
                        rgb = rgb * vec3(0.96, 1.00, 1.07) + vec3(0.02);
                        rgb += max(vec3(0.0), rgb - 0.72) * 0.45;
                    } else if (fx == 6) {
                        // XPan / 360° wide 2.39:1 letterbox
                        if (vScreenUv.y < 0.16 || vScreenUv.y > 0.84) rgb = vec3(0.03);
                    } else if (fx == 7) {
                        // Miniature World toy saturation boost
                        rgb = mix(vec3(fl), rgb, 1.38);
                        rgb = (rgb - 0.5) * 1.12 + 0.5;
                    } else if (fx == 9) {
                        // Dreamscape ethereal pastel glow
                        rgb = rgb * 0.90 + vec3(0.10, 0.08, 0.12);
                        rgb += max(vec3(0.0), rgb - 0.55) * 0.35;
                    } else if (fx == 10) {
                        // Noir stark high-contrast monochrome
                        float mono = smoothstep(0.08, 0.92, fl);
                        mono = clamp((mono - 0.46) * 1.55 + 0.46, 0.0, 1.0);
                        rgb = vec3(mono);
                    } else if (fx == 13) {
                        // Disposable 99 warm edge leak + vignette + grain
                        float leak = smoothstep(0.15, 0.95, 1.0 - vScreenUv.x) * 0.20;
                        rgb = rgb * vec3(1.06, 1.02, 0.88) + vec3(leak, leak * 0.45, 0.0);
                        float vig = smoothstep(0.30, 0.78, length(vScreenUv - 0.5));
                        rgb *= 1.0 - vig * 0.35;
                        rgb += (hash12(vScreenUv * 600.0 + uTime * 9.0) - 0.5) * 0.08;
                    } else if (fx == 15) {
                        // Star Trail deep-sky crush + crisp bright stars
                        float star = smoothstep(0.65, 0.98, fl) * 0.55;
                        rgb = rgb * vec3(0.76, 0.82, 1.06) + vec3(star);
                    } else if (fx == 17) {
                        // Infrared Aerochrome false-color crimson swap
                        float gDom = clamp((rgb.g - rgb.r * 0.6) * 2.1, 0.0, 1.0);
                        vec3 irCol = vec3(
                            clamp(rgb.r * 0.55 + gDom * 0.85, 0.0, 1.0),
                            clamp(rgb.b * 0.45 + fl * 0.25, 0.0, 1.0),
                            clamp(rgb.b * 0.65 + (1.0 - gDom) * 0.22, 0.0, 1.0)
                        );
                        rgb = irCol;
                    } else if (fx == 18) {
                        // Thermal FLIR vision heatmap
                        rgb = thermalRamp(clamp(fl * 1.15, 0.0, 1.0));
                    } else if (fx == 20) {
                        // Anamorphic 2.39:1 matte + cyan flare streak
                        if (vScreenUv.y < 0.16 || vScreenUv.y > 0.84) {
                            rgb = vec3(0.02);
                        } else {
                            float streak = exp(-abs(vScreenUv.y - 0.5) * 42.0) * smoothstep(0.55, 1.0, fl) * 0.45;
                            rgb += vec3(0.18, 0.72, 1.0) * streak;
                            rgb = rgb * vec3(0.95, 1.0, 1.06);
                        }
                    } else if (fx == 23) {
                        // VHS Camcorder scanlines + chroma bleed
                        float scan = 0.90 + 0.10 * sin(vScreenUv.y * 520.0);
                        rgb.r = texture(uCameraTex, clamp(texUv + vec2(0.004, 0.0), 0.0, 1.0)).r;
                        rgb = rgb * scan + vec3(0.03, 0.01, 0.04);
                    } else if (fx == 24) {
                        // Super 8 rounded dark gate + warm grain
                        vec2 edge = abs(vScreenUv - 0.5) * 2.0;
                        float gate = max(edge.x, edge.y);
                        rgb = rgb * vec3(1.10, 1.00, 0.82) + vec3(0.04, 0.02, 0.0);
                        rgb += (hash12(vScreenUv * 540.0 + uTime * 15.0) - 0.5) * 0.10;
                        if (gate > 0.92) rgb *= 0.12;
                    } else if (fx == 25) {
                        // MiniDV interlaced scanlines + cool digital cast
                        float scan = 0.93 + 0.07 * sin(vScreenUv.y * 680.0);
                        rgb = rgb * vec3(0.94, 1.00, 1.08) * scan;
                    } else if (fx == 26) {
                        // Polaroid Instant milky shadow lift + warm highlight rolloff
                        rgb = rgb * 0.88 + vec3(0.10, 0.09, 0.06);
                        rgb = rgb * vec3(1.04, 1.01, 0.94);
                    } else if (fx == 27) {
                        // Night Vision phosphor green + tube vignette + scanlines
                        float nv = clamp(fl * 1.48 + 0.06, 0.0, 1.0);
                        float scan = 0.88 + 0.12 * sin(vScreenUv.y * 540.0);
                        float tube = 1.0 - smoothstep(0.35, 0.72, length(vScreenUv - 0.5));
                        rgb = vec3(nv * 0.14, nv * 1.0, nv * 0.28) * scan * tube;
                        rgb += (hash12(vScreenUv * 720.0 + uTime * 23.0) - 0.5) * 0.07;
                    }
                }

                if (uSplitCompare > 0.01 && abs(vScreenUv.x - uSplitCompare) < 0.004) {
                    rgb = vec3(1.0);
                }

                fragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
            }
        """.trimIndent()

        private val VERTEX_SHADER_ES2 = """
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            uniform mat4 uTexMatrix;
            uniform vec2 uFillScale;
            varying vec2 vTexCoord;
            varying vec2 vScreenUv;
            void main() {
                vec2 ndc = aPosition.xy * uFillScale;
                gl_Position = vec4(ndc, aPosition.z, aPosition.w);
                vScreenUv = ndc * 0.5 + 0.5;
                vTexCoord = (uTexMatrix * vec4(aTexCoord, 0.0, 1.0)).xy;
            }
        """.trimIndent()

        private val FRAGMENT_SHADER_ES2 = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;

            varying vec2 vTexCoord;
            varying vec2 vScreenUv;
            uniform samplerExternalOES uCameraTex;
            uniform sampler2D uLutTex;
            uniform float uLutSize;
            uniform float uLutIntensity;
            uniform float uExposure;
            uniform float uBrightness;
            uniform float uTempShift;
            uniform float uSplitCompare;
            uniform float uContrast;
            uniform float uSaturation;
            uniform float uVibrance;
            uniform float uTintShift;
            uniform float uHighlights;
            uniform float uShadows;
            uniform float uVignette;
            uniform float uGrain;
            uniform float uGlow;
            uniform float uTime;
            uniform float uModeFx;

            vec3 sampleLut2DAtlas(vec3 color) {
                float safeSize = max(uLutSize, 2.0);
                float maxIdx = safeSize - 1.0;
                float blueSlice = clamp(color.b, 0.0, 1.0) * maxIdx;
                float slice0 = floor(blueSlice);
                float slice1 = min(slice0 + 1.0, maxIdx);
                float fracB = blueSlice - slice0;

                float invAtlasW = 1.0 / (safeSize * safeSize);
                float invAtlasH = 1.0 / safeSize;

                float rCoord = (clamp(color.r, 0.0, 1.0) * maxIdx + 0.5);
                float gCoord = (clamp(color.g, 0.0, 1.0) * maxIdx + 0.5) * invAtlasH;

                vec2 uv0 = vec2((slice0 * safeSize + rCoord) * invAtlasW, gCoord);
                vec2 uv1 = vec2((slice1 * safeSize + rCoord) * invAtlasW, gCoord);
                vec3 c0 = texture2D(uLutTex, uv0).rgb;
                vec3 c1 = texture2D(uLutTex, uv1).rgb;
                return mix(c0, c1, fracB);
            }

            float hash12(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
            }

            vec3 thermalRamp(float t) {
                vec3 c0 = vec3(0.05, 0.02, 0.25);
                vec3 c1 = vec3(0.45, 0.02, 0.58);
                vec3 c2 = vec3(0.92, 0.18, 0.12);
                vec3 c3 = vec3(1.0, 0.72, 0.05);
                vec3 c4 = vec3(1.0, 0.99, 0.88);
                if (t < 0.25) return mix(c0, c1, t * 4.0);
                if (t < 0.50) return mix(c1, c2, (t - 0.25) * 4.0);
                if (t < 0.75) return mix(c2, c3, (t - 0.50) * 4.0);
                return mix(c3, c4, (t - 0.75) * 4.0);
            }

            void main() {
                vec2 texUv = vTexCoord;
                int fx = int(uModeFx + 0.5);
                if (fx == 8) {
                    vec2 dc = vTexCoord - 0.5;
                    texUv = clamp(0.5 + dc * (0.76 + 1.45 * dot(dc, dc)), 0.0, 1.0);
                } else if (fx == 12) {
                    texUv.x = 0.5 - abs(vTexCoord.x - 0.5);
                } else if (fx == 19) {
                    vec2 pc = vTexCoord - 0.5;
                    float ang = atan(pc.y, pc.x);
                    float rad = length(pc);
                    float sector = 3.1415926 / 3.0;
                    ang = abs(mod(ang, sector * 2.0) - sector);
                    texUv = clamp(0.5 + vec2(cos(ang), sin(ang)) * rad, 0.0, 1.0);
                }

                vec4 src = texture2D(uCameraTex, texUv);
                vec3 rgb = src.rgb;

                if (uSplitCompare > 0.01 && vScreenUv.x < uSplitCompare) {
                    if (abs(vScreenUv.x - uSplitCompare) < 0.004) {
                        gl_FragColor = vec4(1.0, 1.0, 1.0, 0.92);
                    } else {
                        gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
                    }
                    return;
                }

                if (fx == 11) {
                    rgb.r = texture2D(uCameraTex, clamp(texUv + vec2(0.012, 0.0), 0.0, 1.0)).r;
                    rgb.b = texture2D(uCameraTex, clamp(texUv - vec2(0.012, 0.0), 0.0, 1.0)).b;
                }

                vec3 graded = sampleLut2DAtlas(rgb);
                rgb = mix(rgb, graded, clamp(uLutIntensity, 0.0, 1.0));
                rgb *= pow(2.0, uExposure * 1.15);
                rgb += vec3(uBrightness * 0.22);
                rgb.r += uTempShift * 0.10;
                rgb.b -= uTempShift * 0.10;
                rgb.g -= uTintShift * 0.08;
                rgb.r += uTintShift * 0.04;
                rgb.b += uTintShift * 0.04;

                rgb = (rgb - 0.5) * (1.0 + uContrast * 0.65) + 0.5;
                float luma = dot(clamp(rgb, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
                rgb += smoothstep(0.55, 0.0, luma) * uShadows * 0.28;
                rgb += smoothstep(0.45, 1.0, luma) * uHighlights * 0.28;
                luma = dot(clamp(rgb, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
                float satAmount = max(rgb.r, max(rgb.g, rgb.b)) - min(rgb.r, min(rgb.g, rgb.b));
                float totalSat = max(0.0, 1.0 + uSaturation * 0.95 + uVibrance * (1.0 - satAmount) * 0.85);
                rgb = mix(vec3(luma), rgb, totalSat);

                if (uVignette > 0.01) {
                    float vig = smoothstep(0.32, 0.78, length(vScreenUv - 0.5));
                    rgb *= 1.0 - vig * uVignette * 0.68;
                }
                if (uGrain > 0.01) {
                    rgb += (hash12(vScreenUv * 540.0 + uTime) - 0.5) * uGrain * 0.11;
                }

                if (fx > 0) {
                    float fl = dot(clamp(rgb, 0.0, 1.0), vec3(0.299, 0.587, 0.114));
                    if (fx == 3) {
                        rgb = vScreenUv.x < 0.5 ? rgb * vec3(1.12, 1.03, 0.86) : rgb * vec3(0.86, 1.02, 1.15);
                    } else if (fx == 6 || fx == 20) {
                        if (vScreenUv.y < 0.16 || vScreenUv.y > 0.84) rgb = vec3(0.02);
                    } else if (fx == 10) {
                        rgb = vec3(clamp((fl - 0.46) * 1.55 + 0.46, 0.0, 1.0));
                    } else if (fx == 17) {
                        float gDom = clamp((rgb.g - rgb.r * 0.6) * 2.1, 0.0, 1.0);
                        rgb = vec3(clamp(rgb.r * 0.55 + gDom * 0.85, 0.0, 1.0), rgb.b * 0.5, rgb.b * 0.65);
                    } else if (fx == 18) {
                        rgb = thermalRamp(clamp(fl * 1.15, 0.0, 1.0));
                    } else if (fx == 27) {
                        float nv = clamp(fl * 1.48 + 0.06, 0.0, 1.0);
                        rgb = vec3(nv * 0.14, nv, nv * 0.28);
                    } else if (fx == 23 || fx == 25) {
                        rgb *= (0.91 + 0.09 * sin(vScreenUv.y * 520.0));
                    } else if (fx == 24) {
                        rgb = rgb * vec3(1.10, 1.00, 0.82);
                    } else if (fx == 26) {
                        rgb = rgb * 0.88 + vec3(0.10, 0.09, 0.06);
                    } else if (fx == 13) {
                        rgb = rgb * vec3(1.06, 1.02, 0.88);
                    } else if (fx == 9) {
                        rgb = rgb * 0.90 + vec3(0.10, 0.08, 0.12);
                    }
                }

                if (uSplitCompare > 0.01 && abs(vScreenUv.x - uSplitCompare) < 0.004) {
                    rgb = vec3(1.0);
                }

                gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), 1.0);
            }
        """.trimIndent()
    }
}
