package jankovicsandras.imagetracer.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder
import jankovicsandras.imagetracer.byteTrans
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.toImageData
import kotlinx.cinterop.*
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import platform.CoreGraphics.*
import platform.Foundation.*
import platform.UIKit.*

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

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ImageDisplay(imageData: ImageData, modifier: Modifier) {
    if (imageData.width <= 0 || imageData.height <= 0) return

    val imageBitmap = remember(imageData) {
        val width = imageData.width
        val height = imageData.height
        val data = imageData.data
        
        val rawData = ByteArray(width * height * 4)
        for (i in 0 until (width * height)) {
            val offset = i * 4
            rawData[offset] = byteTrans(data[offset])
            rawData[offset + 1] = byteTrans(data[offset + 1])
            rawData[offset + 2] = byteTrans(data[offset + 2])
            rawData[offset + 3] = byteTrans(data[offset + 3])
        }

        val skiaBitmap = Bitmap()
        skiaBitmap.allocPixels(ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.UNPREMUL))
        skiaBitmap.installPixels(rawData)
        skiaBitmap.asComposeImageBitmap()
    }

    Image(
        bitmap = imageBitmap,
        contentDescription = "Original Image",
        modifier = modifier
    )
}

@Composable
actual fun CommonBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No-op
}

actual fun getDefaultOutputPath(): String {
    val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
    return paths.first() as String
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun saveSvgToFile(svgString: String, folderPath: String, fileName: String): Result<String> {
    return try {
        val path = "$folderPath/$fileName"
        val nsString = NSString.create(string = svgString)
        nsString.writeToFile(path, true, NSUTF8StringEncoding, null)
        Result.success(path)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun decodeImageData(bytes: ByteArray): ImageData {
    val nsData = bytes.usePinned { 
        NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong())
    }
    val uiImage = UIImage.imageWithData(nsData) ?: return ImageData(0, 0, ByteArray(0))
    return uiImage.toImageData()
}
