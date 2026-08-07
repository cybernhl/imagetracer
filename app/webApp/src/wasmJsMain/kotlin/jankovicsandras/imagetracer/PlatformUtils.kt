package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import org.w3c.dom.HTMLImageElement
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.CanvasRenderingContext2D
import kotlinx.browser.document
import org.khronos.webgl.Uint8ClampedArray
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
actual fun extractImageData(img: HTMLImageElement): ImageData {
    val canvas = document.createElement("canvas") as HTMLCanvasElement
    canvas.width = img.width
    canvas.height = img.height
    val ctx = canvas.getContext("2d") as CanvasRenderingContext2D
    ctx.drawImage(img, 0.0, 0.0)
    
    val domImageData = ctx.getImageData(0.0, 0.0, img.width.toDouble(), img.height.toDouble())
    val srcData = domImageData.data
    val size = srcData.length
    
    val result = ByteArray(size)
    var i = 0
    while (i < size) {
        val v = getUint8(srcData, i)
        result[i] = (v - 128).toByte()
        i++
    }
    
    return ImageData(img.width, img.height, result)
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(arr, i) => arr[i]")
private external fun getUint8(arr: Uint8ClampedArray, i: Int): Int
