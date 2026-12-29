package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * Xiaolin Wu 的 variance-minimizing 量化（1991，ImageMagick 預設系）。
 *
 * 在 32³ histogram 上用 3D prefix-sum moments（count、Σr/g/b/a、
 * Σ(r²+g²+b²)）O(1) 算任意 box 的變異數，每次切分選「變異數下降
 * 最大」的軸與切點。品質通常優於 median-cut，且完全決定性。
 * 本實作為依論文方法自行撰寫。
 */
object WuQuantizer : ColorQuantizer {

    private const val BINS = 32
    private const val SIDE = BINS + 1

    private class Moments {
        val count = LongArray(SIDE * SIDE * SIDE)
        val sumR = LongArray(SIDE * SIDE * SIDE)
        val sumG = LongArray(SIDE * SIDE * SIDE)
        val sumB = LongArray(SIDE * SIDE * SIDE)
        val sumA = LongArray(SIDE * SIDE * SIDE)
        val sumSq = LongArray(SIDE * SIDE * SIDE)

        private fun idx(r: Int, g: Int, b: Int) = (r * SIDE + g) * SIDE + b

        fun add(r: Int, g: Int, b: Int, a: Int) {
            val i = idx((r shr 3) + 1, (g shr 3) + 1, (b shr 3) + 1)
            count[i]++
            sumR[i] += r
            sumG[i] += g
            sumB[i] += b
            sumA[i] += a
            sumSq[i] += (r * r + g * g + b * b).toLong()
        }

        fun buildPrefix() {
            for (r in 1..BINS) {
                for (g in 1..BINS) {
                    var runCount = 0L
                    var runR = 0L
                    var runG = 0L
                    var runB = 0L
                    var runA = 0L
                    var runSq = 0L
                    for (b in 1..BINS) {
                        val i = idx(r, g, b)
                        val above = idx(r, g - 1, b)
                        runCount += count[i]
                        runR += sumR[i]
                        runG += sumG[i]
                        runB += sumB[i]
                        runA += sumA[i]
                        runSq += sumSq[i]
                        count[i] = count[above] + runCount
                        sumR[i] = sumR[above] + runR
                        sumG[i] = sumG[above] + runG
                        sumB[i] = sumB[above] + runB
                        sumA[i] = sumA[above] + runA
                        sumSq[i] = sumSq[above] + runSq
                    }
                }
            }
            // 再沿 r 方向累加（g、b 方向已在上面完成）
            for (r in 2..BINS) {
                for (g in 1..BINS) {
                    for (b in 1..BINS) {
                        val i = idx(r, g, b)
                        val prev = idx(r - 1, g, b)
                        count[i] += count[prev]
                        sumR[i] += sumR[prev]
                        sumG[i] += sumG[prev]
                        sumB[i] += sumB[prev]
                        sumA[i] += sumA[prev]
                        sumSq[i] += sumSq[prev]
                    }
                }
            }
        }

        private fun volume(arr: LongArray, box: Box): Long {
            fun at(r: Int, g: Int, b: Int) = arr[idx(r, g, b)]
            val r0 = box.r0
            val r1 = box.r1
            val g0 = box.g0
            val g1 = box.g1
            val b0 = box.b0
            val b1 = box.b1
            return at(r1, g1, b1) - at(r1, g1, b0) - at(r1, g0, b1) + at(r1, g0, b0) -
                at(r0, g1, b1) + at(r0, g1, b0) + at(r0, g0, b1) - at(r0, g0, b0)
        }

        fun count(box: Box) = volume(count, box)
        fun sumR(box: Box) = volume(sumR, box)
        fun sumG(box: Box) = volume(sumG, box)
        fun sumB(box: Box) = volume(sumB, box)
        fun sumA(box: Box) = volume(sumA, box)

        fun variance(box: Box): Double {
            val n = count(box)
            if (n == 0L) return 0.0
            val sr = sumR(box).toDouble()
            val sg = sumG(box).toDouble()
            val sb = sumB(box).toDouble()
            val sq = volume(sumSq, box).toDouble()
            return sq - (sr * sr + sg * sg + sb * sb) / n
        }
    }

    /** histogram 座標的 box，[r0,r1) × [g0,g1) × [b0,b1)。 */
    private data class Box(
        val r0: Int, val r1: Int,
        val g0: Int, val g1: Int,
        val b0: Int, val b1: Int
    )

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val k = options.numberofcolors.coerceAtLeast(1)
        val moments = Moments()
        val pixels = imgd.width * imgd.height
        for (i in 0 until pixels) {
            moments.add(
                PaletteAssigner.channel(imgd, i, 0),
                PaletteAssigner.channel(imgd, i, 1),
                PaletteAssigner.channel(imgd, i, 2),
                PaletteAssigner.channel(imgd, i, 3)
            )
        }
        moments.buildPrefix()

        val boxes = mutableListOf(Box(0, BINS, 0, BINS, 0, BINS))
        while (boxes.size < k) {
            var bestBox: Box? = null
            var bestA: Box? = null
            var bestB: Box? = null
            var bestGain = 0.0
            for (box in boxes) {
                if (moments.count(box) <= 1) continue
                val baseVariance = moments.variance(box)
                if (baseVariance <= 0.0) continue
                // 三軸逐一切點試切
                for (cut in box.r0 + 1 until box.r1) {
                    val a = box.copy(r1 = cut)
                    val b = box.copy(r0 = cut)
                    if (moments.count(a) == 0L || moments.count(b) == 0L) continue
                    val gain = baseVariance - moments.variance(a) - moments.variance(b)
                    if (gain > bestGain) {
                        bestGain = gain
                        bestBox = box
                        bestA = a
                        bestB = b
                    }
                }
                for (cut in box.g0 + 1 until box.g1) {
                    val a = box.copy(g1 = cut)
                    val b = box.copy(g0 = cut)
                    if (moments.count(a) == 0L || moments.count(b) == 0L) continue
                    val gain = baseVariance - moments.variance(a) - moments.variance(b)
                    if (gain > bestGain) {
                        bestGain = gain
                        bestBox = box
                        bestA = a
                        bestB = b
                    }
                }
                for (cut in box.b0 + 1 until box.b1) {
                    val a = box.copy(b1 = cut)
                    val b = box.copy(b0 = cut)
                    if (moments.count(a) == 0L || moments.count(b) == 0L) continue
                    val gain = baseVariance - moments.variance(a) - moments.variance(b)
                    if (gain > bestGain) {
                        bestGain = gain
                        bestBox = box
                        bestA = a
                        bestB = b
                    }
                }
            }
            if (bestBox == null || bestA == null || bestB == null) break
            boxes.remove(bestBox)
            boxes.add(bestA)
            boxes.add(bestB)
        }

        val palette = boxes
            .filter { moments.count(it) > 0 }
            .sortedByDescending { moments.count(it) }
            .map { box ->
                val n = moments.count(box)
                PaletteAssigner.encode(
                    (moments.sumR(box) / n).toInt(),
                    (moments.sumG(box) / n).toInt(),
                    (moments.sumB(box) / n).toInt(),
                    (moments.sumA(box) / n).toInt()
                )
            }
            .toTypedArray()
        return PaletteAssigner.assignNearestRgb(imgd, palette)
    }
}
