package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.core.ColorUtils
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * 在 CIELAB 感知空間做 K-Means：距離與平均都以人眼感知為準，
 * 色彩還原通常優於 RGB K-Means。種子來自 Median-Cut（決定性），
 * 因此不需要隨機、結果可重現。alpha 以獨立平均處理。
 *
 * 也作為 hybrid 精修步驟：其他策略選出的 palette 可再跑幾輪
 * [refinePalette] 降低感知誤差。
 */
object LabKMeansQuantizer : ColorQuantizer {

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val k = options.numberofcolors.coerceAtLeast(1)
        val seed = MedianCutQuantizer.palette(imgd, k)
        val refined = refinePalette(imgd, seed, options.colorquantcycles.coerceAtLeast(3))
        return PaletteAssigner.assignNearestLab(imgd, refined)
    }

    /** 對既有 palette 做 LAB K-Means 精修，回傳新 palette。 */
    fun refinePalette(
        imgd: ImageData,
        seedPalette: Array<ByteArray>,
        cycles: Int
    ): Array<ByteArray> {
        if (seedPalette.isEmpty()) return seedPalette
        val distinct = PaletteAssigner.distinctColors(imgd)
        // centroid: L, a, b, alpha
        val centroids = Array(seedPalette.size) { i ->
            val c = PaletteAssigner.decode(seedPalette[i])
            val lab = ColorUtils.rgbToLab(c[0], c[1], c[2])
            doubleArrayOf(lab[0], lab[1], lab[2], c[3].toDouble())
        }
        val labs = distinct.map { ColorUtils.rgbToLab(it.r, it.g, it.b) }

        repeat(cycles.coerceAtLeast(1)) {
            val sums = Array(centroids.size) { DoubleArray(5) } // L,a,b,alpha,count
            for (idx in distinct.indices) {
                val lab = labs[idx]
                val color = distinct[idx]
                var best = 0
                var bestDist = Double.MAX_VALUE
                for (k in centroids.indices) {
                    val dl = lab[0] - centroids[k][0]
                    val da = lab[1] - centroids[k][1]
                    val db = lab[2] - centroids[k][2]
                    val dAlpha = color.a - centroids[k][3]
                    val dist = dl * dl + da * da + db * db + dAlpha * dAlpha * 0.5
                    if (dist < bestDist) {
                        bestDist = dist
                        best = k
                    }
                }
                val w = color.count.toDouble()
                sums[best][0] += lab[0] * w
                sums[best][1] += lab[1] * w
                sums[best][2] += lab[2] * w
                sums[best][3] += color.a * w
                sums[best][4] += w
            }
            for (k in centroids.indices) {
                if (sums[k][4] > 0) {
                    centroids[k][0] = sums[k][0] / sums[k][4]
                    centroids[k][1] = sums[k][1] / sums[k][4]
                    centroids[k][2] = sums[k][2] / sums[k][4]
                    centroids[k][3] = sums[k][3] / sums[k][4]
                }
            }
        }

        return Array(centroids.size) { k ->
            val rgb = ColorUtils.labToRgb(centroids[k][0], centroids[k][1], centroids[k][2])
            PaletteAssigner.encode(
                rgb[0], rgb[1], rgb[2],
                centroids[k][3].toInt().coerceIn(0, 255)
            )
        }
    }
}
