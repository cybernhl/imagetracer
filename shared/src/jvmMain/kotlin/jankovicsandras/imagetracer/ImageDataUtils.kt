package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import java.awt.image.BufferedImage

fun BufferedImage.toImageData(): ImageData {
    val width = this.width
    val height = this.height
    val data = ByteArray(width * height * 4)
    for (y in 0 until height) {
        for (x in 0 until width) {
            val rgba = this.getRGB(x, y)
            val a = (rgba shr 24) and 0xFF
            val r = (rgba shr 16) and 0xFF
            val g = (rgba shr 8) and 0xFF
            val b = rgba and 0xFF
            val offset = (y * width + x) * 4
            data[offset] = byteTrans(r.toByte())
            data[offset + 1] = byteTrans(g.toByte())
            data[offset + 2] = byteTrans(b.toByte())
            data[offset + 3] = byteTrans(a.toByte())
        }
    }
    return ImageData(width, height, data)
}
