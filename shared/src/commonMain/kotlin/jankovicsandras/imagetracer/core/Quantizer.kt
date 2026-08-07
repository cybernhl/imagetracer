package jankovicsandras.imagetracer.core

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.random.Random

object Quantizer {

    fun colorQuantization(imgd: ImageData, paletteIn: Array<ByteArray>?, options: TracingOptions): IndexedImage {
        val numberofcolors = options.numberofcolors
        val minratio = options.mincolorratio
        val cycles = options.colorquantcycles
        
        val arr = Array(imgd.height + 2) { IntArray(imgd.width + 2) { -1 } }

        var palette = paletteIn
        if (palette == null) {
            palette = if (options.colorsampling != 0) {
                samplePalette(numberofcolors, imgd)
            } else {
                generatePalette(numberofcolors)
            }
        }

        val paletteacc = Array(palette.size) { LongArray(5) }

        for (cnt in 0 until cycles) {
            if (cnt > 0) {
                for (k in palette.indices) {
                    if (paletteacc[k][4] > 0) {
                        palette[k][0] = (-128 + (paletteacc[k][0] / paletteacc[k][4])).toByte()
                        palette[k][1] = (-128 + (paletteacc[k][1] / paletteacc[k][4])).toByte()
                        palette[k][2] = (-128 + (paletteacc[k][2] / paletteacc[k][4])).toByte()
                        palette[k][3] = (-128 + (paletteacc[k][3] / paletteacc[k][4])).toByte()
                    }
                    val ratio = paletteacc[k][4].toDouble() / (imgd.width * imgd.height).toDouble()

                    if (ratio < minratio && cnt < cycles - 1) {
                        palette[k][0] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                        palette[k][1] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                        palette[k][2] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                        palette[k][3] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                    }
                }
            }

            for (i in palette.indices) {
                for (m in 0 until 5) paletteacc[i][m] = 0
            }

            for (j in 0 until imgd.height) {
                for (i in 0 until imgd.width) {
                    val idx = (j * imgd.width + i) * 4

                    var cdl = 256 + 256 + 256 + 256
                    var ci = 0
                    for (k in palette.indices) {
                        val c1 = abs(palette[k][0] - imgd.data[idx])
                        val c2 = abs(palette[k][1] - imgd.data[idx + 1])
                        val c3 = abs(palette[k][2] - imgd.data[idx + 2])
                        val c4 = abs(palette[k][3] - imgd.data[idx + 3])
                        val cd = c1 + c2 + c3 + (c4 * 4)

                        if (cd < cdl) {
                            cdl = cd
                            ci = k
                        }
                    }

                    paletteacc[ci][0] += (128 + imgd.data[idx]).toLong()
                    paletteacc[ci][1] += (128 + imgd.data[idx + 1]).toLong()
                    paletteacc[ci][2] += (128 + imgd.data[idx + 2]).toLong()
                    paletteacc[ci][3] += (128 + imgd.data[idx + 3]).toLong()
                    paletteacc[ci][4]++

                    arr[j + 1][i + 1] = ci
                }
            }
        }

        return IndexedImage(imgd.width, imgd.height, arr, palette)
    }

    private fun generatePalette(numberofcolors: Int): Array<ByteArray> {
        val palette = Array(numberofcolors) { ByteArray(4) }
        if (numberofcolors < 8) {
            val graystep = 255.0 / (numberofcolors - 1)
            for (i in 0 until numberofcolors) {
                val gray = round(i * graystep).toInt()
                palette[i][0] = (-128 + gray).toByte()
                palette[i][1] = (-128 + gray).toByte()
                palette[i][2] = (-128 + gray).toByte()
                palette[i][3] = 127
            }
        } else {
            val colorqnum = floor(numberofcolors.toDouble().pow(1.0 / 3.0)).toInt()
            val colorstep = floor(255.0 / (colorqnum - 1)).toInt()
            var ccnt = 0
            for (rcnt in 0 until colorqnum) {
                for (gcnt in 0 until colorqnum) {
                    for (bcnt in 0 until colorqnum) {
                        palette[ccnt][0] = (-128 + (rcnt * colorstep)).toByte()
                        palette[ccnt][1] = (-128 + (gcnt * colorstep)).toByte()
                        palette[ccnt][2] = (-128 + (bcnt * colorstep)).toByte()
                        palette[ccnt][3] = 127
                        ccnt++
                    }
                }
            }
            for (rcnt in ccnt until numberofcolors) {
                palette[rcnt][0] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                palette[rcnt][1] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                palette[rcnt][2] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
                palette[rcnt][3] = (-128 + floor(Random.nextDouble() * 255)).toInt().toByte()
            }
        }
        return palette
    }

    private fun samplePalette(numberofcolors: Int, imgd: ImageData): Array<ByteArray> {
        val palette = Array(numberofcolors) { ByteArray(4) }
        for (i in 0 until numberofcolors) {
            val idx = floor(Random.nextDouble() * (imgd.data.size / 4)).toInt() * 4
            palette[i][0] = imgd.data[idx]
            palette[i][1] = imgd.data[idx + 1]
            palette[i][2] = imgd.data[idx + 2]
            palette[i][3] = imgd.data[idx + 3]
        }
        return palette
    }
}
