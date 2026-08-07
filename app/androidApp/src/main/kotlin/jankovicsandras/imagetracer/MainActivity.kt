package jankovicsandras.imagetracer

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.ui.App
import jankovicsandras.imagetracer.toImageData

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            var selectedImageData by remember { mutableStateOf<ImageData?>(null) }
            val context = LocalContext.current
            
            val launcher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                uri?.let {
                    context.contentResolver.openInputStream(it)?.use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                        selectedImageData = bitmap.toImageData()
                    }
                }
            }

            App(
                onSelectImage = { launcher.launch("image/*") },
                lastSelectedImage = selectedImageData
            )
        }
    }
}
