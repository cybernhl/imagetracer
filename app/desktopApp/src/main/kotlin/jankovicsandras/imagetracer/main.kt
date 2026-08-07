package jankovicsandras.imagetracer

import androidx.compose.runtime.*
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.ui.App
import jankovicsandras.imagetracer.toImageData
import java.awt.FileDialog
import java.io.File
import javax.imageio.ImageIO

fun main() = application {
    var selectedImageData by remember { mutableStateOf<ImageData?>(null) }
    
    Window(
        onCloseRequest = ::exitApplication,
        title = "ImageTracer Desktop",
    ) {
        val window = this.window
        
        App(
            onSelectImage = {
                val fileDialog = FileDialog(window, "Pick an Image", FileDialog.LOAD)
                fileDialog.isVisible = true
                val directory = fileDialog.directory
                val fileName = fileDialog.file
                if (directory != null && fileName != null) {
                    val file = File(directory, fileName)
                    try {
                        val bufferedImage = ImageIO.read(file)
                        if (bufferedImage != null) {
                            selectedImageData = bufferedImage.toImageData()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            },
            lastSelectedImage = selectedImageData
        )
    }
}
