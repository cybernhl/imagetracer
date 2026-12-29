package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * Popularity（Boyle & Lippman）：5-bit/channel histogram 取最熱門的
 * bucket，以 bucket 內實際平均色為 palette。最快、保留原色，
 * 適合平坦色塊（Logo、UI 截圖）；漸層照片會遺失稀有色。
 */
object PopularityQuantizer : ColorQuantizer {

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val k = options.numberofcolors.coerceAtLeast(1)
        // bucket key: r5 g5 b5 a2（alpha 粗分，避免透明/不透明混平均）
        class Bucket {
            var count = 0L
            var sr = 0L
            var sg = 0L
            var sb = 0L
            var sa = 0L
        }
        val buckets = HashMap<Int, Bucket>()
        val pixels = imgd.width * imgd.height
        for (i in 0 until pixels) {
            val r = PaletteAssigner.channel(imgd, i, 0)
            val g = PaletteAssigner.channel(imgd, i, 1)
            val b = PaletteAssigner.channel(imgd, i, 2)
            val a = PaletteAssigner.channel(imgd, i, 3)
            val key = ((r shr 3) shl 12) or ((g shr 3) shl 7) or ((b shr 3) shl 2) or (a shr 6)
            val bucket = buckets.getOrPut(key) { Bucket() }
            bucket.count++
            bucket.sr += r
            bucket.sg += g
            bucket.sb += b
            bucket.sa += a
        }
        val palette = buckets.values
            .sortedByDescending { it.count }
            .take(k)
            .map {
                PaletteAssigner.encode(
                    (it.sr / it.count).toInt(),
                    (it.sg / it.count).toInt(),
                    (it.sb / it.count).toInt(),
                    (it.sa / it.count).toInt()
                )
            }
            .toTypedArray()
        return PaletteAssigner.assignNearestRgb(imgd, palette)
    }
}
