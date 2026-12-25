package com.example.media

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import androidx.media3.common.GlObjectsProvider
import androidx.media3.common.GlTextureInfo
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.DefaultGlObjectsProvider

/**
 * Direct SDR-safe [GlObjectsProvider] that allocates standard RGBA_8888 EGL contexts,
 * window surfaces, and 1x1 Pbuffer placeholder surfaces directly via [EGL14] without
 * probing `EGL_PROTECTED_CONTENT_EXT` (`0x32C0`) or 10-bit HDR attributes that trigger
 * `EGL_BAD_ATTRIBUTE` (`0x3004`) on emulated or constrained GPU drivers.
 */
@UnstableApi
class SafeSdrGlObjectsProvider : GlObjectsProvider {

    private val fboDelegate = DefaultGlObjectsProvider()
    private val createdContexts = ArrayList<EGLContext>()
    private val createdSurfaces = ArrayList<EGLSurface>()
    @Volatile
    private var activeRenderableTypeBit: Int = EGL14.EGL_OPENGL_ES2_BIT

    private fun chooseSdrConfig(
        eglDisplay: EGLDisplay,
        surfaceTypeBits: Int,
        renderableTypeBits: Int = activeRenderableTypeBit
    ): EGLConfig {
        val attribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, renderableTypeBits,
            EGL14.EGL_SURFACE_TYPE, surfaceTypeBits,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 0,
            EGL14.EGL_STENCIL_SIZE, 0,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        val ok = EGL14.eglChooseConfig(eglDisplay, attribs, 0, configs, 0, 1, numConfigs, 0)
        val primary = configs[0]
        if (ok && numConfigs[0] > 0 && primary != null) {
            return primary
        }
        // Fallback to ES2 renderable bit if driver lacks ES3_BIT_KHR
        if (renderableTypeBits != EGL14.EGL_OPENGL_ES2_BIT) {
            drainEglErrors()
            val es2Attribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, surfaceTypeBits,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 0,
                EGL14.EGL_STENCIL_SIZE, 0,
                EGL14.EGL_NONE
            )
            val okEs2 = EGL14.eglChooseConfig(eglDisplay, es2Attribs, 0, configs, 0, 1, numConfigs, 0)
            val es2Cfg = configs[0]
            if (okEs2 && numConfigs[0] > 0 && es2Cfg != null) {
                return es2Cfg
            }
        }
        // Minimal fallback if driver rejects combined surfaceTypeBits
        val fallbackAttribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE
        )
        val okFallback = EGL14.eglChooseConfig(eglDisplay, fallbackAttribs, 0, configs, 0, 1, numConfigs, 0)
        val fallback = configs[0]
        if (okFallback && numConfigs[0] > 0 && fallback != null) {
            return fallback
        }
        throw GlUtil.GlException("Unable to choose SDR RGBA8888 EGLConfig")
    }

    override fun createEglContext(
        eglDisplay: EGLDisplay,
        openGlVersion: Int,
        configAttributes: IntArray
    ): EGLContext {
        drainEglErrors()
        val requestedVersion = openGlVersion.coerceIn(2, 3)
        val eglEs3Bit = 0x0040 // EGLExt.EGL_OPENGL_ES3_BIT_KHR
        val preferredBit = if (requestedVersion >= 3) eglEs3Bit else EGL14.EGL_OPENGL_ES2_BIT
        activeRenderableTypeBit = preferredBit
        val config = chooseSdrConfig(
            eglDisplay,
            EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
            preferredBit
        )

        var context = EGL14.eglCreateContext(
            eglDisplay,
            config,
            EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, requestedVersion, EGL14.EGL_NONE),
            0
        )
        if ((context == null || context == EGL14.EGL_NO_CONTEXT) && requestedVersion > 2) {
            drainEglErrors()
            activeRenderableTypeBit = EGL14.EGL_OPENGL_ES2_BIT
            val es2Config = chooseSdrConfig(
                eglDisplay,
                EGL14.EGL_WINDOW_BIT or EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_OPENGL_ES2_BIT
            )
            context = EGL14.eglCreateContext(
                eglDisplay,
                es2Config,
                EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE),
                0
            )
        }
        drainEglErrors()
        if (context == null || context == EGL14.EGL_NO_CONTEXT) {
            throw GlUtil.GlException("Unable to create SDR EGLContext (GLES $requestedVersion)")
        }
        synchronized(createdContexts) {
            createdContexts.add(context)
        }
        return context
    }

    override fun createEglSurface(
        eglDisplay: EGLDisplay,
        surface: Any,
        colorTransfer: Int,
        isEncoderInputSurface: Boolean
    ): EGLSurface {
        drainEglErrors()
        val config = chooseSdrConfig(eglDisplay, EGL14.EGL_WINDOW_BIT, activeRenderableTypeBit)
        val eglSurface = EGL14.eglCreateWindowSurface(
            eglDisplay,
            config,
            surface,
            intArrayOf(EGL14.EGL_NONE),
            0
        )
        drainEglErrors()
        if (eglSurface == null || eglSurface == EGL14.EGL_NO_SURFACE) {
            throw GlUtil.GlException("Unable to create SDR EGL window surface")
        }
        synchronized(createdSurfaces) {
            createdSurfaces.add(eglSurface)
        }
        return eglSurface
    }

    override fun createFocusedPlaceholderEglSurface(
        eglContext: EGLContext,
        eglDisplay: EGLDisplay
    ): EGLSurface {
        drainEglErrors()
        val config = chooseSdrConfig(eglDisplay, EGL14.EGL_PBUFFER_BIT, activeRenderableTypeBit)
        val pbuffer = EGL14.eglCreatePbufferSurface(
            eglDisplay,
            config,
            intArrayOf(
                EGL14.EGL_WIDTH, 1,
                EGL14.EGL_HEIGHT, 1,
                EGL14.EGL_NONE
            ),
            0
        )
        drainEglErrors()
        if (pbuffer == null || pbuffer == EGL14.EGL_NO_SURFACE) {
            throw GlUtil.GlException("Unable to create 1x1 SDR Pbuffer surface")
        }
        EGL14.eglMakeCurrent(eglDisplay, pbuffer, pbuffer, eglContext)
        drainEglErrors()
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        GLES20.glViewport(0, 0, 1, 1)
        synchronized(createdSurfaces) {
            createdSurfaces.add(pbuffer)
        }
        return pbuffer
    }

    override fun createBuffersForTexture(texId: Int, width: Int, height: Int): GlTextureInfo {
        return fboDelegate.createBuffersForTexture(texId, width, height)
    }

    override fun release(eglDisplay: EGLDisplay) {
        drainEglErrors()
        runCatching {
            EGL14.eglMakeCurrent(
                eglDisplay,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
        }
        synchronized(createdSurfaces) {
            createdSurfaces.forEach { surface ->
                runCatching {
                    if (surface != EGL14.EGL_NO_SURFACE) {
                        EGL14.eglDestroySurface(eglDisplay, surface)
                    }
                }
            }
            createdSurfaces.clear()
        }
        synchronized(createdContexts) {
            createdContexts.forEach { ctx ->
                runCatching {
                    if (ctx != EGL14.EGL_NO_CONTEXT) {
                        EGL14.eglDestroyContext(eglDisplay, ctx)
                    }
                }
            }
            createdContexts.clear()
        }
        runCatching { fboDelegate.release(eglDisplay) }
        drainEglErrors()
    }

    private fun drainEglErrors() {
        var guard = 0
        while (guard++ < 8 && EGL14.eglGetError() != EGL14.EGL_SUCCESS) {
            // Clear benign driver/emulator EGL error flags (e.g. EGL_BAD_ATTRIBUTE on 0x32C0)
        }
    }
}

/**
 * Safely deletes a Media3 [GlProgram] without throwing if the EGL context was already
 * lost or torn down during surface switches or emulator suspend.
 */
@UnstableApi
internal fun GlProgram.deleteSafely() {
    runCatching { delete() }
    var guard = 0
    while (guard++ < 8 && GLES20.glGetError() != GLES20.GL_NO_ERROR) {
        // Drain any pending GL error flags
    }
}
