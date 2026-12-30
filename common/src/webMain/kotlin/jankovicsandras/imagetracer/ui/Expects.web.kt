package jankovicsandras.imagetracer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import jankovicsandras.imagetracer.models.ImageData
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.HTMLCanvasElement
import org.khronos.webgl.Uint8ClampedArray
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder

@Composable
actual fun SvgDisplay(svgString: String) {
    val dataUrl = remember(svgString) {
        try {
            val encoded = window.btoa(svgString)
            "data:image/svg+xml;base64,$encoded"
        } catch (e: Exception) {
            ""
        }
    }
    
    if (dataUrl.isNotEmpty()) {
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current)
                .data(dataUrl)
                .decoderFactory(SvgDecoder.Factory())
                .build(),
            contentDescription = "Traced SVG",
            modifier = Modifier
        )
    }
}

@Composable
@kotlin.js.ExperimentalWasmJsInterop
actual fun ImageDisplay(imageData: ImageData, modifier: Modifier) {
    val dataUrl = remember(imageData) {
        if (imageData.width <= 0 || imageData.height <= 0) return@remember null
        
        try {
            val canvas = document.createElement("canvas") as HTMLCanvasElement
            canvas.width = imageData.width
            canvas.height = imageData.height
            val ctx = canvas.getContext("2d") as CanvasRenderingContext2D
            
            val jsData = ctx.createImageData(imageData.width.toDouble(), imageData.height.toDouble())
            val buffer = jsData.data
            
            // Cross-platform helper to fill the buffer
            fillBuffer(imageData.data, buffer)
            
            ctx.putImageData(jsData, 0.0, 0.0)
            canvas.toDataURL("image/png")
        } catch (e: Exception) {
            null
        }
    }

    if (dataUrl != null) {
        AsyncImage(
            model = dataUrl,
            contentDescription = "Original Image",
            modifier = modifier
        )
    } else {
        androidx.compose.material3.Text("Image: ${imageData.width}x${imageData.height}")
    }
}

internal expect fun fillBuffer(rawData: ByteArray, buffer: Uint8ClampedArray)

@Composable
actual fun CommonBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No-op for Web
}

actual fun getDefaultOutputPath(): String {
    return "Downloads"
}

actual fun saveTextFile(content: String, folderPath: String, fileName: String): Result<String> {
    return try {
        val mime = when {
            fileName.endsWith(".svg") -> "image/svg+xml"
            fileName.endsWith(".xml") -> "application/xml"
            else -> "text/plain"
        }
        val encodedData = window.btoa(content)
        val dataUrl = "data:$mime;base64,$encodedData"
        val link = document.createElement("a") as HTMLAnchorElement
        link.href = dataUrl
        link.download = fileName
        link.click()
        Result.success("Download triggered")
    } catch (e: Exception) {
        Result.failure(e)
    }
}

actual fun decodeImageData(bytes: ByteArray): ImageData {
    return ImageData(0, 0, ByteArray(0))
}
