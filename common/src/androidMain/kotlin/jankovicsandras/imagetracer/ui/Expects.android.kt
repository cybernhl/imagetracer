package jankovicsandras.imagetracer.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.byteTrans
import jankovicsandras.imagetracer.toImageData
import android.graphics.BitmapFactory
import java.io.File

private var appContext: Context? = null

fun initAndroidContext(context: Context) {
    appContext = context.applicationContext
}

@Composable
actual fun SvgDisplay(svgString: String) {
    val context = LocalContext.current
    initAndroidContext(context)
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(svgString.encodeToByteArray())
            .decoderFactory(SvgDecoder.Factory())
            .build(),
        contentDescription = "Traced SVG",
        modifier = Modifier,
    )
}

@Composable
actual fun ImageDisplay(imageData: ImageData, modifier: Modifier) {
    val context = LocalContext.current
    initAndroidContext(context)
    val bitmap = remember(imageData) {
        val width = imageData.width
        val height = imageData.height
        val pixels = IntArray(width * height)
        for (i in 0 until (width * height)) {
            val offset = i * 4
            val r = byteTrans(imageData.data[offset]).toInt() and 0xFF
            val g = byteTrans(imageData.data[offset + 1]).toInt() and 0xFF
            val b = byteTrans(imageData.data[offset + 2]).toInt() and 0xFF
            val a = byteTrans(imageData.data[offset + 3]).toInt() and 0xFF
            pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
        Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Original Image",
        modifier = modifier,
    )
}

@Composable
actual fun CommonBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled, onBack)
}

actual fun getDefaultOutputPath(): String {
    return appContext?.getExternalFilesDir(null)?.absolutePath ?: "/sdcard/Documents/ImageTracer"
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
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    return bitmap.toImageData()
}
