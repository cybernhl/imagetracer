package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.CanvasRenderingContext2D
import kotlinx.browser.document
import org.khronos.webgl.Uint8ClampedArray
import org.khronos.webgl.get

actual fun extractImageData(img: HTMLImageElement): ImageData {
    val canvas = document.createElement("canvas") as HTMLCanvasElement
    canvas.width = img.width
    canvas.height = img.height
    val ctx = canvas.getContext("2d") as CanvasRenderingContext2D
    ctx.drawImage(img, 0.0, 0.0)
    val domImageData = ctx.getImageData(0.0, 0.0, img.width.toDouble(), img.height.toDouble())
    val data: Uint8ClampedArray = domImageData.data
    val buffer = ByteArray(data.length)
    
    for (i in 0 until data.length) {
        buffer[i] = (data[i].toInt() - 128).toByte()
    }
    return ImageData(img.width, img.height, buffer)
}
