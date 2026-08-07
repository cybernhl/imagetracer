package jankovicsandras.imagetracer

import android.graphics.Bitmap
import jankovicsandras.imagetracer.models.ImageData

fun Bitmap.toImageData(): ImageData {
    val width = this.width
    val height = this.height
    val pixels = IntArray(width * height)
    this.getPixels(pixels, 0, width, 0, 0, width, height)
    
    val data = ByteArray(width * height * 4)
    for (i in pixels.indices) {
        val rgba = pixels[i]
        val a = (rgba shr 24) and 0xFF
        val r = (rgba shr 16) and 0xFF
        val g = (rgba shr 8) and 0xFF
        val b = rgba and 0xFF
        
        val offset = i * 4
        data[offset] = byteTrans(r.toByte())
        data[offset + 1] = byteTrans(g.toByte())
        data[offset + 2] = byteTrans(b.toByte())
        data[offset + 3] = byteTrans(a.toByte())
    }
    return ImageData(width, height, data)
}
