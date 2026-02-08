package com.himanshu.arfilters

import android.graphics.SurfaceTexture
import android.opengl.Matrix
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Surface
import com.himanshu.arengine.EngineLib

class ARRenderer(
    private val onSurfaceTextureReady: (SurfaceTexture) -> Unit
) : SurfaceTexture.OnFrameAvailableListener {

    private var renderThread: HandlerThread? = null
    private var renderHandler: Handler? = null

    // Make surfaceTexture accessible so CameraX can bind to it
    var surfaceTexture: SurfaceTexture? = null
        private set

    private val stMatrix = FloatArray(16)    // Raw Matrix
    private val finalMatrix = FloatArray(16) // Corrected Matrix

    // Screen Size (Display)
    private var mScreenWidth = 0
    private var mScreenHeight = 0

    // Camera Size (Video Feed) - Default to something reasonable, but will be updated!
    private var mCameraWidth = 1280
    private var mCameraHeight = 720

    fun start(surface: Surface, width: Int, height: Int) {
        mScreenWidth = width
        mScreenHeight = height

        if (renderThread != null) return // Already running

        renderThread = HandlerThread("ARRenderThread").apply { start() }
        renderHandler = Handler(renderThread!!.looper)

        renderHandler?.post {
            EngineLib().nativeInit(surface)
            EngineLib().nativeResize(width, height)

            val texId = EngineLib().nativeGetTextureId()

            surfaceTexture = SurfaceTexture(texId).apply {
                // Initial default size, will be updated by CameraX shortly
                setDefaultBufferSize(mCameraWidth, mCameraHeight)
                setOnFrameAvailableListener(this@ARRenderer, renderHandler)
            }

            // Notify UI that we are ready to bind CameraX
            onSurfaceTextureReady(surfaceTexture!!)
        }
    }

    // NEW FUNCTION: Called by CameraX when it picks a resolution
    fun setCameraResolution(width: Int, height: Int) {
        if (mCameraWidth != width || mCameraHeight != height) {
            Log.d("AR_DEBUG", "Camera Resolution Set: ${width}x${height}")
            mCameraWidth = width
            mCameraHeight = height
            // IMPORTANT: This fixes the green lines!
            surfaceTexture?.setDefaultBufferSize(width, height)
        }
    }

    override fun onFrameAvailable(st: SurfaceTexture?) {
        st?.let {
            it.updateTexImage()
            it.getTransformMatrix(stMatrix)
            adjustAspectRatio(stMatrix, finalMatrix)
            EngineLib().nativeDraw(finalMatrix)
        }
    }

    private fun adjustAspectRatio(sourceMatrix: FloatArray, destMatrix: FloatArray) {
        if (mScreenHeight == 0 || mCameraWidth == 0) return

        val screenRatio = mScreenWidth.toFloat() / mScreenHeight.toFloat()

        // Swap W/H because camera sensor is usually rotated 90deg relative to screen
        val videoRatio = mCameraHeight.toFloat() / mCameraWidth.toFloat()

        var scaleX = 1.0f
        var scaleY = 1.0f

        if (screenRatio < videoRatio) {
            // Screen is taller/narrower -> Crop Width
            scaleX = videoRatio / screenRatio
        } else {
            // Screen is wider/shorter -> Crop Height
            scaleY = screenRatio / videoRatio
        }

        System.arraycopy(sourceMatrix, 0, destMatrix, 0, 16)
        Matrix.translateM(destMatrix, 0, 0.5f, 0.5f, 0.0f)
        Matrix.scaleM(destMatrix, 0, 1f / scaleX, 1f / scaleY, 1.0f)
        Matrix.translateM(destMatrix, 0, -0.5f, -0.5f, 0.0f)
    }

    fun release() {
        renderThread?.quitSafely()
        renderThread = null
        surfaceTexture?.release()
    }
}