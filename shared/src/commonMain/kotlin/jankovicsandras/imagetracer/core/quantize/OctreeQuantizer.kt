package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * Octree 量化（Gervautz & Purgathofer 1988）。
 *
 * 舊實作只取像素數最多的 k 個葉節點，小面積 accent 色會被丟掉；
 * 本版在候選池（像素數前 4096 葉）上做 greedy farthest-point 選取，
 * 分數 = 像素數權重 × 與已選色之最小距離，兼顧覆蓋與色差。
 */
object OctreeQuantizer : ColorQuantizer {

    private class Node {
        var pixelCount = 0L
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var sumA = 0L
        val children = arrayOfNulls<Node>(8)
        var isLeaf = false

        fun insert(r: Int, g: Int, b: Int, a: Int, depth: Int) {
            if (depth == MAX_DEPTH) {
                isLeaf = true
                pixelCount++
                sumR += r
                sumG += g
                sumB += b
                sumA += a
                return
            }
            val id = (((r shr (7 - depth)) and 1) shl 2) or
                (((g shr (7 - depth)) and 1) shl 1) or
                ((b shr (7 - depth)) and 1)
            val child = children[id] ?: Node().also { children[id] = it }
            child.insert(r, g, b, a, depth + 1)
        }

        fun collectLeaves(out: MutableList<Node>) {
            if (isLeaf) {
                out.add(this)
            } else {
                for (child in children) child?.collectLeaves(out)
            }
        }

        fun average(): IntArray {
            val n = pixelCount.coerceAtLeast(1)
            return intArrayOf(
                (sumR / n).toInt(), (sumG / n).toInt(),
                (sumB / n).toInt(), (sumA / n).toInt()
            )
        }
    }

    private const val MAX_DEPTH = 6
    private const val CANDIDATE_POOL = 4096

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val k = options.numberofcolors.coerceAtLeast(1)
        val root = Node()
        val pixels = imgd.width * imgd.height
        for (i in 0 until pixels) {
            root.insert(
                PaletteAssigner.channel(imgd, i, 0),
                PaletteAssigner.channel(imgd, i, 1),
                PaletteAssigner.channel(imgd, i, 2),
                PaletteAssigner.channel(imgd, i, 3),
                0
            )
        }
        val leaves = mutableListOf<Node>()
        root.collectLeaves(leaves)
        val candidates = leaves
            .sortedByDescending { it.pixelCount }
            .take(CANDIDATE_POOL)
            .map { it.average() to it.pixelCount }

        val selected = mutableListOf<Pair<IntArray, Long>>()
        if (candidates.isNotEmpty()) selected.add(candidates.first())
        while (selected.size < k && selected.size < candidates.size) {
            var best: Pair<IntArray, Long>? = null
            var bestScore = -1.0
            for (candidate in candidates) {
                if (selected.any { it.first.contentEquals(candidate.first) }) continue
                var minDist = Int.MAX_VALUE
                for (chosen in selected) {
                    val dr = candidate.first[0] - chosen.first[0]
                    val dg = candidate.first[1] - chosen.first[1]
                    val db = candidate.first[2] - chosen.first[2]
                    val dist = dr * dr + dg * dg + db * db
                    if (dist < minDist) minDist = dist
                }
                // 像素數取 sqrt 壓縮，避免大色塊完全壓過 accent 色
                val score = kotlin.math.sqrt(candidate.second.toDouble()) * minDist
                if (score > bestScore) {
                    bestScore = score
                    best = candidate
                }
            }
            if (best == null) break
            selected.add(best)
        }

        val palette = selected
            .map { PaletteAssigner.encode(it.first[0], it.first[1], it.first[2], it.first[3]) }
            .toTypedArray()
        return PaletteAssigner.assignNearestRgb(imgd, palette)
    }
}
