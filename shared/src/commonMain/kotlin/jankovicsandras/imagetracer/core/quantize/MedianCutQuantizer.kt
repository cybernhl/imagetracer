package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * Median-Cut（Heckbert 1982），miguelemosreverte fork 匯入的
 * Adam Doppelt `Quantize.java` 同屬此系（本實作為自行撰寫）。
 *
 * 以「像素數 × 色域體積」挑選下一個要切的 box（modified median-cut
 * 式優先序），兼顧大色塊與小面積但色差大的 accent 色；切點為
 * 加權中位數。完全決定性、快速，飽和度保留優於 K-Means 平均。
 */
object MedianCutQuantizer : ColorQuantizer {

    private class Box(val colors: List<PaletteAssigner.ColorCount>) {
        val population: Long = colors.sumOf { it.count }
        val rMin = colors.minOf { it.r }
        val rMax = colors.maxOf { it.r }
        val gMin = colors.minOf { it.g }
        val gMax = colors.maxOf { it.g }
        val bMin = colors.minOf { it.b }
        val bMax = colors.maxOf { it.b }
        val volume: Long =
            (rMax - rMin + 1).toLong() * (gMax - gMin + 1) * (bMax - bMin + 1)
        val splittable: Boolean get() = colors.size > 1

        fun average(): ByteArray {
            var sr = 0L
            var sg = 0L
            var sb = 0L
            var sa = 0L
            for (c in colors) {
                sr += c.r * c.count
                sg += c.g * c.count
                sb += c.b * c.count
                sa += c.a * c.count
            }
            val n = population.coerceAtLeast(1)
            return PaletteAssigner.encode(
                (sr / n).toInt(), (sg / n).toInt(), (sb / n).toInt(), (sa / n).toInt()
            )
        }

        fun split(): Pair<Box, Box> {
            val rRange = rMax - rMin
            val gRange = gMax - gMin
            val bRange = bMax - bMin
            val sorted = when {
                rRange >= gRange && rRange >= bRange -> colors.sortedBy { it.r }
                gRange >= bRange -> colors.sortedBy { it.g }
                else -> colors.sortedBy { it.b }
            }
            val half = population / 2
            var acc = 0L
            var cut = 1
            for (i in sorted.indices) {
                acc += sorted[i].count
                if (acc >= half) {
                    cut = (i + 1).coerceIn(1, sorted.size - 1)
                    break
                }
            }
            return Box(sorted.subList(0, cut)) to Box(sorted.subList(cut, sorted.size))
        }
    }

    /** 只算 palette（供其他策略當種子用）。 */
    fun palette(imgd: ImageData, numberOfColors: Int): Array<ByteArray> {
        val distinct = PaletteAssigner.distinctColors(imgd)
        if (distinct.size <= numberOfColors) {
            return distinct
                .sortedByDescending { it.count }
                .map { PaletteAssigner.encode(it.r, it.g, it.b, it.a) }
                .toTypedArray()
        }
        val boxes = mutableListOf(Box(distinct))
        while (boxes.size < numberOfColors) {
            val candidate = boxes
                .filter { it.splittable }
                .maxByOrNull { it.population * it.volume }
                ?: break
            boxes.remove(candidate)
            val (a, b) = candidate.split()
            boxes.add(a)
            boxes.add(b)
        }
        return boxes
            .sortedByDescending { it.population }
            .map { it.average() }
            .toTypedArray()
    }

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val palette = palette(imgd, options.numberofcolors.coerceAtLeast(1))
        return PaletteAssigner.assignNearestRgb(imgd, palette)
    }
}
