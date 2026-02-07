import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun ARSurface(
    onSurfaceReady: (android.view.Surface) -> Unit
) {
    // AndroidView lets us use legacy Views in Compose
    AndroidView(
        factory = { context ->
            SurfaceView(context).apply {
                // Determine the z-order (so it sits below/above other compose elements)
                // setZOrderOnTop(true) // Uncomment if you want it ON TOP of everything

                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        // The Native Window is ready!
                        onSurfaceReady(holder.surface)
                    }

                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
                        // Optional: Pass new width/height to C++ to resize buffer
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        // Optional: Tell C++ to release the window
                    }
                })
            }
        },
        modifier = Modifier.fillMaxSize() // Fill the screen
    )
}