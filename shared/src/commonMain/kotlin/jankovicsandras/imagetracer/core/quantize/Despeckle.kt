package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.IndexedImage

/**
 * 區域清理（despeckle，VTracer/Potrace 的 speckle removal）：
 * 量化後把像素數小於門檻的同色連通區域，改派給其邊界外
 * 出現最多的鄰居色。孤立噪點與碎色塊會製造大量短路徑，
 * 清掉後節點數與檔案大小明顯下降，視覺影響極小。
 */
internal object Despeckle {

    fun clean(ii: IndexedImage, minArea: Int) {
        if (minArea <= 1) return
        // 兩輪：第一輪清掉後可能暴露新的小區域
        repeat(2) { if (!cleanOnce(ii, minArea)) return }
    }

    /** 回傳是否有任何區域被改派。 */
    private fun cleanOnce(ii: IndexedImage, minArea: Int): Boolean {
        val w = ii.width
        val h = ii.height
        val arr = ii.array
        val visited = Array(h + 2) { BooleanArray(w + 2) }
        var changed = false
        val stack = ArrayDeque<Int>()
        val region = mutableListOf<Int>()

        for (sy in 1..h) {
            for (sx in 1..w) {
                if (visited[sy][sx]) continue
                val color = arr[sy][sx]
                if (color < 0) {
                    visited[sy][sx] = true
                    continue
                }
                region.clear()
                stack.clear()
                stack.addLast(sy * (w + 2) + sx)
                visited[sy][sx] = true
                val neighborCounts = HashMap<Int, Int>()
                while (stack.isNotEmpty()) {
                    val pos = stack.removeLast()
                    val y = pos / (w + 2)
                    val x = pos % (w + 2)
                    region.add(pos)
                    for ((ny, nx) in arrayOf(y - 1 to x, y + 1 to x, y to x - 1, y to x + 1)) {
                        if (ny !in 1..h || nx !in 1..w) continue
                        val nColor = arr[ny][nx]
                        if (nColor == color) {
                            if (!visited[ny][nx]) {
                                visited[ny][nx] = true
                                stack.addLast(ny * (w + 2) + nx)
                            }
                        } else if (nColor >= 0) {
                            neighborCounts[nColor] = (neighborCounts[nColor] ?: 0) + 1
                        }
                    }
                }
                if (region.size < minArea && neighborCounts.isNotEmpty()) {
                    val replacement = neighborCounts.maxByOrNull { it.value }!!.key
                    for (pos in region) {
                        arr[pos / (w + 2)][pos % (w + 2)] = replacement
                    }
                    changed = true
                }
            }
        }
        return changed
    }
}
