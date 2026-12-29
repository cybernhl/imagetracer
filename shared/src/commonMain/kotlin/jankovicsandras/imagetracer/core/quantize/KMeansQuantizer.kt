package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.random.Random

/**
 * 原 imagetracerjava 的 K-Means 量化（RGB，Manhattan 距離、alpha 加權）。
 * 與舊版差異：隨機來源改為 [TracingOptions.randomSeed] 播種，
 * 同輸入同參數得到同輸出（舊版每次結果不同）。
 */
object KMeansQuantizer : ColorQuantizer {

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage =
        colorQuantization(imgd, null, options)

    fun colorQuantization(
        imgd: ImageData,
        paletteIn: Array<ByteArray>?,
        options: TracingOptions
    ): IndexedImage {
        val random = Random(options.randomSeed)
        val numberOfColors = options.numberofcolors.coerceAtLeast(1)
        val minRatio = options.mincolorratio
        val cycles = options.colorquantcycles.coerceAtLeast(1)
        val arr = PaletteAssigner.emptyIndex(imgd)

        var palette = paletteIn
        if (palette == null) {
            palette = if (options.colorsampling != 0) {
                samplePalette(numberOfColors, imgd, random)
            } else {
                generatePalette(numberOfColors, random)
            }
        }

        val paletteAcc = Array(palette.size) { LongArray(5) }

        for (cnt in 0 until cycles) {
            if (cnt > 0) {
                for (k in palette.indices) {
                    if (paletteAcc[k][4] > 0) {
                        palette[k][0] = (-128 + (paletteAcc[k][0] / paletteAcc[k][4])).toByte()
                        palette[k][1] = (-128 + (paletteAcc[k][1] / paletteAcc[k][4])).toByte()
                        palette[k][2] = (-128 + (paletteAcc[k][2] / paletteAcc[k][4])).toByte()
                        palette[k][3] = (-128 + (paletteAcc[k][3] / paletteAcc[k][4])).toByte()
                    }
                    val ratio = paletteAcc[k][4].toDouble() /
                        (imgd.width * imgd.height).toDouble()
                    if (ratio < minRatio && cnt < cycles - 1) {
                        palette[k][0] = (-128 + floor(random.nextDouble() * 255)).toInt().toByte()
                        palette[k][1] = (-128 + floor(random.nextDouble() * 255)).toInt().toByte()
                        palette[k][2] = (-128 + floor(random.nextDouble() * 255)).toInt().toByte()
                        palette[k][3] = (-128 + floor(random.nextDouble() * 255)).toInt().toByte()
                    }
                }
            }

            for (i in palette.indices) {
                for (m in 0 until 5) paletteAcc[i][m] = 0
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
                    paletteAcc[ci][0] += (128 + imgd.data[idx]).toLong()
                    paletteAcc[ci][1] += (128 + imgd.data[idx + 1]).toLong()
                    paletteAcc[ci][2] += (128 + imgd.data[idx + 2]).toLong()
                    paletteAcc[ci][3] += (128 + imgd.data[idx + 3]).toLong()
                    paletteAcc[ci][4]++
                    arr[j + 1][i + 1] = ci
                }
            }
        }

        return IndexedImage(imgd.width, imgd.height, arr, palette)
    }

    private fun generatePalette(numberOfColors: Int, random: Random): Array<ByteArray> {
        val palette = Array(numberOfColors) { ByteArray(4) }
        if (numberOfColors < 8) {
            val grayStep = 255.0 / (numberOfColors - 1).coerceAtLeast(1)
            for (i in 0 until numberOfColors) {
                val gray = round(i * grayStep).toInt()
                palette[i] = PaletteAssigner.encode(gray, gray, gray, 255)
            }
        } else {
            val colorQNum = floor(numberOfColors.toDouble().pow(1.0 / 3.0)).toInt()
                .coerceAtLeast(2)
            val colorStep = floor(255.0 / (colorQNum - 1)).toInt()
            var ccnt = 0
            for (rcnt in 0 until colorQNum) {
                for (gcnt in 0 until colorQNum) {
                    for (bcnt in 0 until colorQNum) {
                        if (ccnt >= numberOfColors) break
                        palette[ccnt] = PaletteAssigner.encode(
                            rcnt * colorStep, gcnt * colorStep, bcnt * colorStep, 255
                        )
                        ccnt++
                    }
                }
            }
            for (rcnt in ccnt until numberOfColors) {
                palette[rcnt] = PaletteAssigner.encode(
                    floor(random.nextDouble() * 255).toInt(),
                    floor(random.nextDouble() * 255).toInt(),
                    floor(random.nextDouble() * 255).toInt(),
                    floor(random.nextDouble() * 255).toInt()
                )
            }
        }
        return palette
    }

    /**
     * 決定性種子：以實際出現顏色中像素數最多的前 N 色為初始 palette
     * （相當於 imagetracerjs 1.2 的 colorsampling=2 deterministic）。
     * 舊版隨機抽像素在少色圖上常抽到同色，palette 收斂不到原色。
     */
    private fun samplePalette(
        numberOfColors: Int,
        imgd: ImageData,
        random: Random
    ): Array<ByteArray> {
        val distinct = PaletteAssigner.distinctColors(imgd)
            .sortedByDescending { it.count }
        val palette = Array(numberOfColors) { ByteArray(4) }
        for (i in 0 until numberOfColors) {
            if (i < distinct.size) {
                val c = distinct[i]
                palette[i] = PaletteAssigner.encode(c.r, c.g, c.b, c.a)
            } else {
                palette[i] = PaletteAssigner.encode(
                    floor(random.nextDouble() * 255).toInt(),
                    floor(random.nextDouble() * 255).toInt(),
                    floor(random.nextDouble() * 255).toInt(),
                    255
                )
            }
        }
        return palette
    }
}
