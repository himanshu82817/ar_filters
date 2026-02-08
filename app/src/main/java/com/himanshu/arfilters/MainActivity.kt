package com.himanshu.arfilters
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.himanshu.arfilters.ui.theme.ARFiltersTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ARFiltersTheme {
                // 1. Manage Camera Permission State
                var hasPermission by remember { mutableStateOf(false) }

                // 2. Create the Permission Launcher
                val launcher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { granted -> hasPermission = granted }
                )

                // 3. Check/Request Permission on Start
                LaunchedEffect(Unit) {
                    val permissionStatus = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.CAMERA
                    )

                    if (permissionStatus == PackageManager.PERMISSION_GRANTED) {
                        hasPermission = true
                    } else {
                        launcher.launch(Manifest.permission.CAMERA)
                    }
                }

                // 4. The UI Layout
                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasPermission) {
                        // SUCCESS: Only load ARScreen (Our OpenGL Renderer)
                        ARScreen()
                    } else {
                        // Fallback text if permission is denied
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Camera permission is required to run AR Engine.")
                        }
                    }

                    // UI Overlays (Text, Buttons, etc.) go here
                    Text(
                        text = "AR Overlay Active",
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 48.dp) // Add padding for status bar
                    )
                }
            }
        }
    }
}