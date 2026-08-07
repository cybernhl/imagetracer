package jankovicsandras.imagetracer.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toComposeImageBitmap
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder
import jankovicsandras.imagetracer.byteTrans
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.toImageData
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import java.io.File

@Composable
actual fun SvgDisplay(svgString: String) {
    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(svgString.encodeToByteArray())
            .decoderFactory(SvgDecoder.Factory())
            .build(),
        contentDescription = "Traced SVG",
        modifier = Modifier,
    )
}

@Composable
actual fun ImageDisplay(imageData: ImageData, modifier: Modifier) {
    val imageBitmap = remember(imageData) {
        val width = imageData.width
        val height = imageData.height
        val buffer = IntArray(width * height)
        for (i in 0 until (width * height)) {
            val offset = i * 4
            val r = byteTrans(imageData.data[offset]).toInt() and 0xFF
            val g = byteTrans(imageData.data[offset + 1]).toInt() and 0xFF
            val b = byteTrans(imageData.data[offset + 2]).toInt() and 0xFF
            val a = byteTrans(imageData.data[offset + 3]).toInt() and 0xFF
            buffer[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        val bitmap = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        bitmap.setRGB(0, 0, width, height, buffer, 0, width)
        bitmap.toComposeImageBitmap()
    }
    Image(
        bitmap = imageBitmap,
        contentDescription = "Original Image",
        modifier = modifier,
    )
}

@Composable
actual fun CommonBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No-op for JVM/Desktop
}

actual fun getDefaultOutputPath(): String {
    return System.getProperty("user.home") + File.separator + "Documents" + File.separator + "ImageTracer"
}

actual fun saveSvgToFile(svgString: String, folderPath: String, fileName: String): Result<String> {
    return try {
        val folder = File(folderPath)
        if (!folder.exists()) folder.mkdirs()
        val file = File(folder, fileName)
        file.writeText(svgString)
        Result.success(file.absolutePath)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

actual fun decodeImageData(bytes: ByteArray): ImageData {
    val image = ImageIO.read(ByteArrayInputStream(bytes))
    return image.toImageData()
}
