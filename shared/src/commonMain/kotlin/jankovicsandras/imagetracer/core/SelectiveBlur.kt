package jankovicsandras.imagetracer.core

import jankovicsandras.imagetracer.models.ImageData
import kotlin.math.*

object SelectiveBlur {

    fun blur(imgd: ImageData, radius: Float, delta: Float): ImageData {
        val width = imgd.width
        val height = imgd.height
        val newData = ByteArray(imgd.data.size)
        val r = radius.toInt()
        val d = delta.toInt()

        for (j in 0 until height) {
            for (i in 0 until width) {
                var rAcc = 0L; var gAcc = 0L; var bAcc = 0L; var aAcc = 0L
                var count = 0
                val centerIdx = (j * width + i) * 4
                val cr = imgd.data[centerIdx].toInt() + 128
                val cg = imgd.data[centerIdx+1].toInt() + 128
                val cb = imgd.data[centerIdx+2].toInt() + 128

                for (k in -r..r) {
                    for (l in -r..r) {
                        val py = j + k
                        val px = i + l
                        if (py in 0 until height && px in 0 until width) {
                            val idx = (py * width + px) * 4
                            val pr = imgd.data[idx].toInt() + 128
                            val pg = imgd.data[idx+1].toInt() + 128
                            val pb = imgd.data[idx+2].toInt() + 128
                            
                            if (abs(cr - pr) < d && abs(cg - pg) < d && abs(cb - pb) < d) {
                                rAcc += pr; gAcc += pg; bAcc += pb
                                aAcc += imgd.data[idx+3].toInt() + 128
                                count++
                            }
                        }
                    }
                }
                
                val outIdx = (j * width + i) * 4
                newData[outIdx] = ((rAcc / count) - 128).toByte()
                newData[outIdx+1] = ((gAcc / count) - 128).toByte()
                newData[outIdx+2] = ((bAcc / count) - 128).toByte()
                newData[outIdx+3] = ((aAcc / count) - 128).toByte()
            }
        }
        return ImageData(width, height, newData)
    }
}
