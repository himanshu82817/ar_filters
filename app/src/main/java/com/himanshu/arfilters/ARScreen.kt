package com.himanshu.arfilters

import android.content.Context
import android.graphics.SurfaceTexture
import android.util.Log
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.camera.core.AspectRatio
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.himanshu.arengine.EngineLib
import java.util.concurrent.Executors

@Composable
fun ARScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Initialize Renderer
    val renderer = remember {
        ARRenderer { surfaceTexture ->
            // This callback is triggered when OpenGL texture is ready.
            // But we will handle the camera start inside the SurfaceProvider logic below
            // to ensure we have the renderer instance available.
        }
    }

    AndroidView(
        factory = { ctx ->
            SurfaceView(ctx).apply {
                setZOrderMediaOverlay(true) // Ensure it sits behind UI
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        // Wait for surfaceChanged to get dimensions
                    }

                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
                        // 1. Initialize OpenGL
                        renderer.start(holder.surface, w, h)

                        // 2. Now start CameraX (pass the renderer!)
                        startCamera(context, lifecycleOwner, renderer)
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        renderer.release()
                    }
                })
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

fun startCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    renderer: ARRenderer // Pass the Renderer instance
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

    cameraProviderFuture.addListener({
        val cameraProvider = cameraProviderFuture.get()

        // 1. Display (Preview)
        val preview = Preview.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_16_9)
            .build()

        preview.setSurfaceProvider { request ->
            // CRITICAL FIX: Get the exact resolution CameraX selected
            val resolution = request.resolution

            // Tell our renderer to resize the texture to match!
            renderer.setCameraResolution(resolution.width, resolution.height)

            // Provide the SurfaceTexture to CameraX
            val surfaceTexture = renderer.surfaceTexture
            if (surfaceTexture != null) {
                val surface = Surface(surfaceTexture)
                request.provideSurface(surface, ContextCompat.getMainExecutor(context)) {
                    // Cleanup if needed
                }
            } else {
                // Should not happen if flow is correct, but safe fallback
                request.willNotProvideSurface()
            }
        }

        // 2. Analysis (Logic) - YUV_420_888 (Grayscale)
        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(android.util.Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
            val yBuffer = imageProxy.planes[0].buffer
            val stride = imageProxy.planes[0].rowStride

            EngineLib().processFrame(
                yBuffer,
                imageProxy.width,
                imageProxy.height,
                stride,
                imageProxy.imageInfo.rotationDegrees
            )
            imageProxy.close()
        }

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
        } catch (exc: Exception) {
            Log.e("AR", "Use case binding failed", exc)
        }

    }, ContextCompat.getMainExecutor(context))
}