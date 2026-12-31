package com.example.cam.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.Matrix
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.cam.data.model.BeautySettings
import com.example.cam.engine.BeautyGlShader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

/**
 * Hardware-accelerated 30–60 fps GPU beauty camera preview backed by a TextureView +
 * dedicated EGL14 / OpenGL ES 2.0 render thread consuming CameraX frames directly via
 * SurfaceTexture (GL_TEXTURE_EXTERNAL_OES).
 *
 * Uses a 3-pass quarter-area RGBA FBO blur + single-OES-fetch composite so even budget
 * 32-bit (`armeabi-v7a`) and mid-range 64-bit (`arm64-v8a`) phones stay silky smooth.
 * Frame updates are coalesced with [AtomicBoolean] so queued frames never pile up.
 */
@Composable
fun BeautyCameraPreview(
    beauty: BeautySettings,
    isComparingOriginal: Boolean,
    onSurfaceProviderReady: (Preview.SurfaceProvider) -> Unit,
    onFrameGeometryChanged: (viewWidth: Int, viewHeight: Int) -> Unit,
    isPaused: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val controller = remember { BeautyGlTextureController(onSurfaceProviderReady, onFrameGeometryChanged) }

    LaunchedEffect(beauty, isComparingOriginal) {
        controller.updateBeauty(beauty, isComparingOriginal)
    }

    LaunchedEffect(isPaused) {
        controller.setPaused(isPaused)
    }

    DisposableEffect(controller) {
        onDispose {
            controller.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = true
                surfaceTextureListener = controller.createListener(ctx)
            }
        },
        modifier = modifier,
    )
}

private class BeautyGlTextureController(
    private val onSurfaceProviderReady: (Preview.SurfaceProvider) -> Unit,
    private val onFrameGeometryChanged: (viewWidth: Int, viewHeight: Int) -> Unit,
) {
    @Volatile
    private var currentBeauty: BeautySettings = BeautySettings()

    @Volatile
    private var comparingOriginal: Boolean = false

    @Volatile
    private var released = false

    @Volatile
    private var paused = false

    private val framePending = AtomicBoolean(false)
    private val redrawPending = AtomicBoolean(false)

    private var renderThread: HandlerThread? = null
    private var renderHandler: Handler? = null

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE

    private var oesTextureId = 0
    private var cameraSurfaceTexture: SurfaceTexture? = null
    private var cameraSurface: Surface? = null
    private var pendingSurfaceRequest: SurfaceRequest? = null

    // Multi-pass FBO ping-pong pair (tiny RGBA textures for ultra-fast blur)
    private var fboWidth = 0
    private var fboHeight = 0
    private val fboIds = IntArray(2)
    private val fboTexIds = IntArray(2)
    private var fboReady = false

    // Shader programs
    private var downscaleProg = 0
    private var blurProg = 0
    private var compositeProg = 0

    // Downscale uniforms/attribs
    private var dsPosLoc = -1
    private var dsTexLoc = -1
    private var dsSTMatrixLoc = -1
    private var dsCropScaleLoc = -1
    private var dsOesTexLoc = -1

    // Blur uniforms/attribs
    private var blPosLoc = -1
    private var blTexLoc = -1
    private var blInputTexLoc = -1
    private var blTexelStepLoc = -1

    // Composite uniforms/attribs
    private var coPosLoc = -1
    private var coTexLoc = -1
    private var coSTMatrixLoc = -1
    private var coCropScaleLoc = -1
    private var coOesTexLoc = -1
    private var coBlurTexLoc = -1
    private var coEnabledLoc = -1
    private var coHasBlurLoc = -1
    private var coSmoothLoc = -1
    private var coBrightenLoc = -1
    private var coWarmthLoc = -1
    private var coDeShineLoc = -1
    private var coClarityLoc = -1
    private var coTemperatureLoc = -1

    private var viewWidth = 1
    private var viewHeight = 1
    private var bufferWidth = 960
    private var bufferHeight = 720
    private var rotationDegrees = 90
    private var hasCameraTransform = true
    private var isMirroring = false
    private var providerDispatched = false

    private val stMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val extraMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val combinedMatrix = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
    private val vertexBuffer: FloatBuffer = createFloatBuffer(QUAD_VERTICES)
    private val texCoordBuffer: FloatBuffer = createFloatBuffer(QUAD_TEX_COORDS)

    fun setPaused(value: Boolean) {
        val wasPaused = paused
        paused = value
        if (wasPaused && !value) {
            renderHandler?.post {
                if (!released && !paused && eglSurface != EGL14.EGL_NO_SURFACE) {
                    drawFrame(updateTex = true)
                }
            }
        }
    }

    fun updateBeauty(beauty: BeautySettings, isComparing: Boolean) {
        currentBeauty = beauty
        comparingOriginal = isComparing
        if (paused) return
        // Coalesce rapid slider drags into a single redraw so rendering stays responsive
        if (redrawPending.compareAndSet(false, true)) {
            renderHandler?.post {
                redrawPending.set(false)
                if (!released && !paused && eglSurface != EGL14.EGL_NO_SURFACE) {
                    drawFrame(updateTex = false)
                }
            }
        }
    }

    fun createListener(context: Context): TextureView.SurfaceTextureListener {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        return object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(
                surface: SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                viewWidth = width.coerceAtLeast(1)
                viewHeight = height.coerceAtLeast(1)
                onFrameGeometryChanged(viewWidth, viewHeight)
                startGlThread(surface, mainExecutor)
            }

            override fun onSurfaceTextureSizeChanged(
                surface: SurfaceTexture,
                width: Int,
                height: Int,
            ) {
                viewWidth = width.coerceAtLeast(1)
                viewHeight = height.coerceAtLeast(1)
                onFrameGeometryChanged(viewWidth, viewHeight)
                renderHandler?.post {
                    if (!released && eglSurface != EGL14.EGL_NO_SURFACE) {
                        ensureBlurFbos()
                        drawFrame(updateTex = false)
                    }
                }
            }

            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                stopGlThread()
                return true
            }

            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
    }

    fun release() {
        released = true
        stopGlThread()
    }

    private fun startGlThread(outputSurfaceTexture: SurfaceTexture, mainExecutor: java.util.concurrent.Executor) {
        stopGlThread()
        released = false
        framePending.set(false)
        redrawPending.set(false)

        val thread = HandlerThread("KopnusposBeautyGL").apply { start() }
        val handler = Handler(thread.looper)
        renderThread = thread
        renderHandler = handler

        handler.post {
            if (released) return@post
            if (!initEgl(outputSurfaceTexture)) return@post
            if (!initShaders()) return@post
            oesTextureId = createExternalTexture()
            ensureBlurFbos()

            val camTex = SurfaceTexture(oesTextureId).apply {
                setDefaultBufferSize(bufferWidth, bufferHeight)
                setOnFrameAvailableListener({
                    if (paused) return@setOnFrameAvailableListener
                    // Drop duplicate wakeups while previous frame is still executing
                    if (framePending.compareAndSet(false, true)) {
                        renderHandler?.post {
                            framePending.set(false)
                            if (!released && !paused && eglSurface != EGL14.EGL_NO_SURFACE) {
                                drawFrame(updateTex = true)
                            }
                        }
                    }
                }, handler)
            }
            cameraSurfaceTexture = camTex
            cameraSurface = Surface(camTex)

            pendingSurfaceRequest?.let { req ->
                pendingSurfaceRequest = null
                attachSurfaceRequest(req, mainExecutor)
            }

            if (!providerDispatched) {
                providerDispatched = true
                val provider = Preview.SurfaceProvider { request ->
                    mainExecutor.execute {
                        val h = renderHandler
                        if (h == null || released) {
                            request.willNotProvideSurface()
                            return@execute
                        }
                        h.post {
                            if (cameraSurface == null || released) {
                                pendingSurfaceRequest = request
                            } else {
                                attachSurfaceRequest(request, mainExecutor)
                            }
                        }
                    }
                }
                mainExecutor.execute {
                    onSurfaceProviderReady(provider)
                }
            }
        }
    }

    private fun attachSurfaceRequest(
        request: SurfaceRequest,
        mainExecutor: java.util.concurrent.Executor,
    ) {
        val surface = cameraSurface
        val camTex = cameraSurfaceTexture
        if (surface == null || camTex == null || released) {
            request.willNotProvideSurface()
            return
        }

        val res = request.resolution
        bufferWidth = res.width.coerceAtLeast(1)
        bufferHeight = res.height.coerceAtLeast(1)
        camTex.setDefaultBufferSize(bufferWidth, bufferHeight)

        request.setTransformationInfoListener(mainExecutor) { info ->
            rotationDegrees = info.rotationDegrees
            hasCameraTransform = info.hasCameraTransform()
            isMirroring = info.isMirroring
        }

        request.provideSurface(surface, mainExecutor) {
            // Surface released during GL thread teardown
        }
    }

    private fun initEgl(outputSurfaceTexture: SurfaceTexture): Boolean {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (eglDisplay == EGL14.EGL_NO_DISPLAY) return false

        val versions = IntArray(2)
        if (!EGL14.eglInitialize(eglDisplay, versions, 0, versions, 1)) return false

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        if (!EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, 1, numConfigs, 0)) {
            return false
        }
        val config = configs[0] ?: return false

        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
        if (eglContext == EGL14.EGL_NO_CONTEXT) return false

        val surfAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config, outputSurfaceTexture, surfAttribs, 0)
        if (eglSurface == EGL14.EGL_NO_SURFACE) return false

        if (!EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) return false
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_BLEND)
        return true
    }

    private fun initShaders(): Boolean {
        downscaleProg = linkProgram(BeautyGlShader.OES_VERTEX_SHADER, BeautyGlShader.DOWNSCALE_OES_FRAGMENT)
        blurProg = linkProgram(BeautyGlShader.QUAD_VERTEX_SHADER, BeautyGlShader.SEPARABLE_BLUR_FRAGMENT)
        compositeProg = linkProgram(BeautyGlShader.OES_VERTEX_SHADER, BeautyGlShader.COMPOSITE_FRAGMENT)
        if (downscaleProg == 0 || blurProg == 0 || compositeProg == 0) return false

        dsPosLoc = GLES20.glGetAttribLocation(downscaleProg, "aPosition")
        dsTexLoc = GLES20.glGetAttribLocation(downscaleProg, "aTexCoord")
        dsSTMatrixLoc = GLES20.glGetUniformLocation(downscaleProg, "uSTMatrix")
        dsCropScaleLoc = GLES20.glGetUniformLocation(downscaleProg, "uCropScale")
        dsOesTexLoc = GLES20.glGetUniformLocation(downscaleProg, "uOesTexture")

        blPosLoc = GLES20.glGetAttribLocation(blurProg, "aPosition")
        blTexLoc = GLES20.glGetAttribLocation(blurProg, "aTexCoord")
        blInputTexLoc = GLES20.glGetUniformLocation(blurProg, "uInputTexture")
        blTexelStepLoc = GLES20.glGetUniformLocation(blurProg, "uTexelStep")

        coPosLoc = GLES20.glGetAttribLocation(compositeProg, "aPosition")
        coTexLoc = GLES20.glGetAttribLocation(compositeProg, "aTexCoord")
        coSTMatrixLoc = GLES20.glGetUniformLocation(compositeProg, "uSTMatrix")
        coCropScaleLoc = GLES20.glGetUniformLocation(compositeProg, "uCropScale")
        coOesTexLoc = GLES20.glGetUniformLocation(compositeProg, "uOesTexture")
        coBlurTexLoc = GLES20.glGetUniformLocation(compositeProg, "uBlurTexture")
        coEnabledLoc = GLES20.glGetUniformLocation(compositeProg, "uEnabled")
        coHasBlurLoc = GLES20.glGetUniformLocation(compositeProg, "uHasBlur")
        coSmoothLoc = GLES20.glGetUniformLocation(compositeProg, "uSmooth")
        coBrightenLoc = GLES20.glGetUniformLocation(compositeProg, "uBrighten")
        coWarmthLoc = GLES20.glGetUniformLocation(compositeProg, "uWarmth")
        coDeShineLoc = GLES20.glGetUniformLocation(compositeProg, "uDeShine")
        coClarityLoc = GLES20.glGetUniformLocation(compositeProg, "uClarity")
        coTemperatureLoc = GLES20.glGetUniformLocation(compositeProg, "uTemperature")
        return true
    }

    /** Allocates compact ping-pong RGBA FBOs (~240 px short edge) for fast wide-radius smoothing. */
    private fun ensureBlurFbos() {
        val aspect = viewWidth.toFloat() / max(viewHeight, 1).toFloat()
        val targetW: Int
        val targetH: Int
        if (viewWidth <= viewHeight) {
            targetW = BLUR_SHORT_EDGE_PX
            targetH = (BLUR_SHORT_EDGE_PX / aspect.coerceAtLeast(0.4f)).toInt().coerceIn(120, 480)
        } else {
            targetH = BLUR_SHORT_EDGE_PX
            targetW = (BLUR_SHORT_EDGE_PX * aspect.coerceAtMost(2.5f)).toInt().coerceIn(120, 480)
        }
        if (fboReady && targetW == fboWidth && targetH == fboHeight) return

        deleteBlurFbos()
        fboWidth = targetW
        fboHeight = targetH

        GLES20.glGenFramebuffers(2, fboIds, 0)
        GLES20.glGenTextures(2, fboTexIds, 0)

        var ok = true
        for (i in 0..1) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexIds[i])
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                fboWidth,
                fboHeight,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                null,
            )
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboIds[i])
            GLES20.glFramebufferTexture2D(
                GLES20.GL_FRAMEBUFFER,
                GLES20.GL_COLOR_ATTACHMENT0,
                GLES20.GL_TEXTURE_2D,
                fboTexIds[i],
                0,
            )
            if (GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER) != GLES20.GL_FRAMEBUFFER_COMPLETE) {
                ok = false
            }
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        fboReady = ok
    }

    private fun deleteBlurFbos() {
        if (fboTexIds[0] != 0 || fboTexIds[1] != 0) {
            GLES20.glDeleteTextures(2, fboTexIds, 0)
            fboTexIds[0] = 0
            fboTexIds[1] = 0
        }
        if (fboIds[0] != 0 || fboIds[1] != 0) {
            GLES20.glDeleteFramebuffers(2, fboIds, 0)
            fboIds[0] = 0
            fboIds[1] = 0
        }
        fboReady = false
    }

    private fun drawFrame(updateTex: Boolean) {
        val camTex = cameraSurfaceTexture ?: return
        if (compositeProg == 0 || eglSurface == EGL14.EGL_NO_SURFACE) return

        if (updateTex) {
            runCatching {
                camTex.updateTexImage()
                camTex.getTransformMatrix(stMatrix)
            }.onFailure { return }
        }

        // Compute center-crop scale in oriented display coordinate space
        val orientedW = if (rotationDegrees % 180 != 0) bufferHeight else bufferWidth
        val orientedH = if (rotationDegrees % 180 != 0) bufferWidth else bufferHeight
        val bufAspect = orientedW.toFloat() / max(orientedH, 1).toFloat()
        val viewAspect = viewWidth.toFloat() / max(viewHeight, 1).toFloat()
        val cropX: Float
        val cropY: Float
        if (viewAspect > bufAspect) {
            cropX = 1f
            cropY = bufAspect / viewAspect
        } else {
            cropX = viewAspect / bufAspect
            cropY = 1f
        }

        val texMatrixToUse = if (hasCameraTransform) {
            stMatrix
        } else {
            Matrix.setIdentityM(extraMatrix, 0)
            Matrix.translateM(extraMatrix, 0, 0.5f, 0.5f, 0f)
            if (isMirroring) Matrix.scaleM(extraMatrix, 0, -1f, 1f, 1f)
            if (rotationDegrees != 0) Matrix.rotateM(extraMatrix, 0, rotationDegrees.toFloat(), 0f, 0f, 1f)
            Matrix.translateM(extraMatrix, 0, -0.5f, -0.5f, 0f)
            Matrix.multiplyMM(combinedMatrix, 0, stMatrix, 0, extraMatrix, 0)
            combinedMatrix
        }

        val beauty = currentBeauty
        val enabled = beauty.isEnabled && !comparingOriginal
        val needsBlur = enabled && fboReady && (beauty.smoothLevel > 0.01f || beauty.clarityLevel > 0.01f)

        if (needsBlur) {
            // Pass 0: Downsample upright OES camera frame into tiny RGBA FBO 0
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboIds[0])
            GLES20.glViewport(0, 0, fboWidth, fboHeight)
            GLES20.glUseProgram(downscaleProg)
            GLES20.glUniformMatrix4fv(dsSTMatrixLoc, 1, false, texMatrixToUse, 0)
            GLES20.glUniform2f(dsCropScaleLoc, cropX, cropY)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
            GLES20.glUniform1i(dsOesTexLoc, 0)
            drawQuad(dsPosLoc, dsTexLoc)

            // Blur radius scales smoothly with smooth slider (still only 5 taps per axis!)
            val stepScale = 1.15f + beauty.smoothLevel.coerceIn(0f, 1f) * 1.55f

            // Pass 1: Horizontal 5-tap bilinear Gaussian blur (FBO 0 -> FBO 1)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboIds[1])
            GLES20.glUseProgram(blurProg)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexIds[0])
            GLES20.glUniform1i(blInputTexLoc, 0)
            GLES20.glUniform2f(blTexelStepLoc, stepScale / fboWidth.toFloat(), 0f)
            drawQuad(blPosLoc, blTexLoc)

            // Pass 2: Vertical 5-tap bilinear Gaussian blur (FBO 1 -> FBO 0)
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboIds[0])
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexIds[1])
            GLES20.glUniform2f(blTexelStepLoc, 0f, stepScale / fboHeight.toFloat())
            drawQuad(blPosLoc, blTexLoc)
        }

        // Pass 3: Full-screen BeautyPlus composite (1 OES fetch + 1 cached RGBA fetch)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        GLES20.glUseProgram(compositeProg)

        GLES20.glUniformMatrix4fv(coSTMatrixLoc, 1, false, texMatrixToUse, 0)
        GLES20.glUniform2f(coCropScaleLoc, cropX, cropY)
        GLES20.glUniform1f(coEnabledLoc, if (enabled) 1f else 0f)
        GLES20.glUniform1f(coHasBlurLoc, if (needsBlur) 1f else 0f)
        GLES20.glUniform1f(coSmoothLoc, beauty.smoothLevel.coerceIn(0f, 1f))
        GLES20.glUniform1f(coBrightenLoc, beauty.brightenLevel.coerceIn(0f, 1f))
        GLES20.glUniform1f(coWarmthLoc, beauty.warmthLevel.coerceIn(0f, 1f))
        GLES20.glUniform1f(coDeShineLoc, beauty.deShineLevel.coerceIn(0f, 1f))
        GLES20.glUniform1f(coClarityLoc, beauty.clarityLevel.coerceIn(0f, 1f))
        GLES20.glUniform1f(coTemperatureLoc, beauty.temperature.coerceIn(-1f, 1f))

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glUniform1i(coOesTexLoc, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (needsBlur) fboTexIds[0] else 0)
        GLES20.glUniform1i(coBlurTexLoc, 1)

        drawQuad(coPosLoc, coTexLoc)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)

        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    private fun drawQuad(posLoc: Int, texLoc: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

        texCoordBuffer.position(0)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 0, texCoordBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
    }

    private fun stopGlThread() {
        val handler = renderHandler
        val thread = renderThread
        renderHandler = null
        renderThread = null
        providerDispatched = false
        framePending.set(false)
        redrawPending.set(false)

        if (handler != null && thread != null) {
            handler.post {
                releaseGlResources()
                thread.quitSafely()
            }
            runCatching { thread.join(600L) }
        }
    }

    private fun releaseGlResources() {
        cameraSurface?.release()
        cameraSurface = null
        cameraSurfaceTexture?.setOnFrameAvailableListener(null)
        cameraSurfaceTexture?.release()
        cameraSurfaceTexture = null

        deleteBlurFbos()

        if (oesTextureId != 0) {
            GLES20.glDeleteTextures(1, intArrayOf(oesTextureId), 0)
            oesTextureId = 0
        }
        if (downscaleProg != 0) {
            GLES20.glDeleteProgram(downscaleProg)
            downscaleProg = 0
        }
        if (blurProg != 0) {
            GLES20.glDeleteProgram(blurProg)
            blurProg = 0
        }
        if (compositeProg != 0) {
            GLES20.glDeleteProgram(compositeProg)
            compositeProg = 0
        }
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (eglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(eglDisplay, eglSurface)
                eglSurface = EGL14.EGL_NO_SURFACE
            }
            if (eglContext != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(eglDisplay, eglContext)
                eglContext = EGL14.EGL_NO_CONTEXT
            }
            EGL14.eglTerminate(eglDisplay)
            eglDisplay = EGL14.EGL_NO_DISPLAY
        }
    }

    private fun createExternalTexture(): Int {
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        val id = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, id)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)
        return id
    }

    private fun linkProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        if (vs == 0 || fs == 0) {
            if (vs != 0) GLES20.glDeleteShader(vs)
            if (fs != 0) GLES20.glDeleteShader(fs)
            return 0
        }
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            android.util.Log.e("BeautyGL", "Program link failed: ${GLES20.glGetProgramInfoLog(prog)}")
            GLES20.glDeleteProgram(prog)
            return 0
        }
        return prog
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            android.util.Log.e("BeautyGL", "Shader compile failed ($type): ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    private fun createFloatBuffer(values: FloatArray): FloatBuffer {
        return ByteBuffer.allocateDirect(values.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(values)
                position(0)
            }
    }

    companion object {
        // Compact blur resolution keeps GPU time fast while smoothing skin cleanly
        private const val BLUR_SHORT_EDGE_PX = 240

        private val QUAD_VERTICES = floatArrayOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f,
        )

        private val QUAD_TEX_COORDS = floatArrayOf(
            0f, 0f,
            1f, 0f,
            0f, 1f,
            1f, 1f,
        )
    }
}
