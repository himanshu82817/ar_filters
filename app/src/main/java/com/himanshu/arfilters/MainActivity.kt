package com.himanshu.arfilters

import CameraScreen
import ARSurface
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.himanshu.arfilters.ui.theme.ARFiltersTheme
import com.himanshu.arengine.EngineLib


//camera dependencies
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import androidx.camera.core.Preview as CameraPreview


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                ARSurface(
                    onSurfaceReady = { surface ->
                        // Pass surface to C++
                        EngineLib().setSurface(surface)

                        // Start CameraX (ensure permissions are granted first!)
//                        CameraScreen(onPermissionGranted = {
                            startCamera() // Only start when safe
//                        })
                    }
                )
                Text(
                    text = "AR Overlay Active",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

        }
    }

    private fun startCamera() {

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            // 1. Preview (Optional, to see what you're doing)
            val preview = CameraPreview.Builder().build()
            // preview.setSurfaceProvider(viewBinding.viewFinder.surfaceProvider)

            // 2. The AR Analyzer
            val imageAnalysis = ImageAnalysis.Builder()
                // AR needs low latency; drop older frames if the CPU is busy
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                // ASK FOR RGBA! This simplifies C++ work massively.
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            // 3. Set the Analyzer
            imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor()) { imageProxy ->
                processImage(imageProxy)
            }

            // 4. Bind to Lifecycle
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalysis
                )
            } catch (exc: Exception) {
                Log.e("AR", "Use case binding failed", exc)
            }
        }, ContextCompat.getMainExecutor(this))
    }
}

fun processImage(image: ImageProxy) {
    // 1. Get the RGBA plane (Index 0 for RGBA_8888)
    val plane = image.planes[0]
    val buffer = plane.buffer // This is a java.nio.ByteBuffer

    // 2. Pass it to C++
    // We pass the width, height, and the row stride (padding)
    EngineLib().processFrame(
        buffer,
        image.width,
        image.height,
        plane.rowStride
    )

    // 3. IMPORTANT: You MUST close the image, or the camera will stop producing frames!
    image.close()
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ARFiltersTheme {
        Greeting("Android")
    }
}