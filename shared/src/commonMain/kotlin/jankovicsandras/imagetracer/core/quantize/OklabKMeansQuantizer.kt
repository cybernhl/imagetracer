package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.core.ColorUtils
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * 在 OKLab 感知空間做 K-Means（Lloyd relaxation）。
 * OKLab（Ottosson 2020）比 CIELAB 更均勻，尤其藍/紫色相不漂移，
 * 是現代色彩管線（CSS Color 4、VTracer 等）的預設感知空間。
 * 種子來自 Median-Cut（決定性），alpha 獨立平均。
 *
 * 也作為 hybrid 精修：其他策略的 palette 可再跑 [refinePalette]
 * 降低平均 OKLab ΔE。
 */
object OklabKMeansQuantizer : ColorQuantizer {

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val k = options.numberofcolors.coerceAtLeast(1)
        val seed = MedianCutQuantizer.palette(imgd, k)
        val refined = refinePalette(imgd, seed, options.colorquantcycles.coerceAtLeast(3))
        return PaletteAssigner.assignNearestOklab(imgd, refined)
    }

    /** 對既有 palette 做 OKLab Lloyd relaxation，回傳新 palette。 */
    fun refinePalette(
        imgd: ImageData,
        seedPalette: Array<ByteArray>,
        cycles: Int
    ): Array<ByteArray> {
        if (seedPalette.isEmpty()) return seedPalette
        val distinct = PaletteAssigner.distinctColors(imgd)
        val centroids = Array(seedPalette.size) { i ->
            val c = PaletteAssigner.decode(seedPalette[i])
            val lab = ColorUtils.rgbToOklab(c[0], c[1], c[2])
            doubleArrayOf(lab[0], lab[1], lab[2], c[3].toDouble())
        }
        val labs = distinct.map { ColorUtils.rgbToOklab(it.r, it.g, it.b) }

        repeat(cycles.coerceAtLeast(1)) {
            val sums = Array(centroids.size) { DoubleArray(5) }
            for (idx in distinct.indices) {
                val lab = labs[idx]
                val color = distinct[idx]
                var best = 0
                var bestDist = Double.MAX_VALUE
                for (k in centroids.indices) {
                    val dl = lab[0] - centroids[k][0]
                    val da = lab[1] - centroids[k][1]
                    val db = lab[2] - centroids[k][2]
                    val dAlpha = (color.a - centroids[k][3]) / 255.0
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
            val rgb = ColorUtils.oklabToRgb(centroids[k][0], centroids[k][1], centroids[k][2])
            PaletteAssigner.encode(
                rgb[0], rgb[1], rgb[2],
                centroids[k][3].toInt().coerceIn(0, 255)
            )
        }
    }
}
