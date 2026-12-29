package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * 量化分派與共用後處理。策略選擇規則：
 * 1. [TracingOptions.quantization] 明確指定非 KMEANS 時以它為準。
 * 2. 否則舊開關 [TracingOptions.useOctree] = true 時用 OCTREE（相容舊版）。
 * 3. 否則 KMEANS（原 imagetracerjava 行為）。
 *
 * 後處理（依序）：`refineWithKMeans` 的 OKLab 精修、舊開關
 * `useCIELAB` 的 LAB 重新指派、`dithering` 的誤差擴散指派、
 * 大圖的 soft median filter（去孤立噪點，沿用舊行為）。
 */
object QuantizationEngine {

    fun effectiveAlgorithm(options: TracingOptions): QuantizationAlgorithm = when {
        options.quantization != QuantizationAlgorithm.KMEANS -> options.quantization
        options.useOctree -> QuantizationAlgorithm.OCTREE
        else -> QuantizationAlgorithm.KMEANS
    }

    fun quantizerFor(algorithm: QuantizationAlgorithm): ColorQuantizer = when (algorithm) {
        QuantizationAlgorithm.KMEANS -> KMeansQuantizer
        QuantizationAlgorithm.KMEANS_LAB -> LabKMeansQuantizer
        QuantizationAlgorithm.KMEANS_OKLAB -> OklabKMeansQuantizer
        QuantizationAlgorithm.MEDIAN_CUT -> MedianCutQuantizer
        QuantizationAlgorithm.OCTREE -> OctreeQuantizer
        QuantizationAlgorithm.WU -> WuQuantizer
        QuantizationAlgorithm.POPULARITY -> PopularityQuantizer
        QuantizationAlgorithm.NEUQUANT -> NeuQuantQuantizer
    }

    fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val algorithm = effectiveAlgorithm(options)
        var result = quantizerFor(algorithm).quantize(imgd, options)

        if (options.refineWithKMeans && algorithm != QuantizationAlgorithm.KMEANS_OKLAB) {
            // OKLab Lloyd relaxation 精修（取代舊 CIELAB 精修，感知更均勻）
            val refined = OklabKMeansQuantizer.refinePalette(
                imgd, result.palette, options.colorquantcycles.coerceAtLeast(3)
            )
            result = PaletteAssigner.assignNearestOklab(imgd, refined)
        } else if (options.useCIELAB && algorithm != QuantizationAlgorithm.KMEANS_LAB) {
            result = PaletteAssigner.assignNearestLab(imgd, result.palette)
        }

        if (options.dithering) {
            result = PaletteAssigner.assignDithered(imgd, result.palette)
        }

        if (options.despeckle > 1) {
            Despeckle.clean(result, options.despeckle)
        }

        if (imgd.width > 500) {
            softMedianFilter(result)
        }
        return result
    }

    private fun softMedianFilter(ii: IndexedImage) {
        val w = ii.width
        val h = ii.height
        val arr = ii.array
        val nextArr = Array(h + 2) { r -> arr[r].copyOf() }
        for (j in 1..h) {
            for (i in 1..w) {
                val window = mutableListOf<Int>()
                for (nj in -1..1) {
                    for (ni in -1..1) {
                        val color = arr[j + nj][i + ni]
                        if (color != -1) window.add(color)
                    }
                }
                val counts = window.groupingBy { it }.eachCount()
                val majority = counts.maxByOrNull { it.value }
                if (majority != null && majority.value >= 7) {
                    nextArr[j][i] = majority.key
                }
            }
        }
        for (r in 0 until h + 2) {
            for (c in 0 until w + 2) {
                arr[r][c] = nextArr[r][c]
            }
        }
    }
}
