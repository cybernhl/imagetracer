package jankovicsandras.imagetracer.core

import jankovicsandras.imagetracer.models.*
import kotlin.math.*

object VectorizingEngine {

    fun layering(ii: IndexedImage): Array<Array<IntArray>> {
        val aw = ii.array[0].size
        val ah = ii.array.size
        val layers = Array(ii.palette.size) { Array(ah) { IntArray(aw) } }

        for (j in 1 until ah - 1) {
            for (i in 1 until aw - 1) {
                val valColor = ii.array[j][i]
                if (valColor == -1) continue
                
                val n1 = if (ii.array[j - 1][i - 1] == valColor) 1 else 0
                val n2 = if (ii.array[j - 1][i] == valColor) 1 else 0
                val n3 = if (ii.array[j - 1][i + 1] == valColor) 1 else 0
                val n4 = if (ii.array[j][i - 1] == valColor) 1 else 0
                val n5 = if (ii.array[j][i + 1] == valColor) 1 else 0
                val n6 = if (ii.array[j + 1][i - 1] == valColor) 1 else 0
                val n7 = if (ii.array[j + 1][i] == valColor) 1 else 0
                val n8 = if (ii.array[j + 1][i + 1] == valColor) 1 else 0

                layers[valColor][j + 1][i + 1] = 1 + (n5 * 2) + (n8 * 4) + (n7 * 8)
                if (n4 == 0) { layers[valColor][j + 1][i] = 0 + 2 + (n7 * 4) + (n6 * 8) }
                if (n2 == 0) { layers[valColor][j][i + 1] = 0 + (n3 * 2) + (n5 * 4) + 8 }
                if (n1 == 0) { layers[valColor][j][i] = 0 + (n2 * 2) + 4 + (n4 * 8) }
            }
        }
        return layers
    }

    private val pathscan_dir_lookup = byteArrayOf(0, 0, 3, 0, 1, 0, 3, 0, 0, 3, 3, 1, 0, 3, 0, 0)
    private val pathscan_holepath_lookup = booleanArrayOf(false, false, false, false, false, false, false, true, false, false, false, true, false, true, true, false)
    private val pathscan_combined_lookup = arrayOf(
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(0, 1, 0, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 2, -1, 0)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 1, 0, -1), byteArrayOf(0, 0, 1, 0)),
        arrayOf(byteArrayOf(0, 0, 1, 0), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 2, -1, 0), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 0, 1, 0), byteArrayOf(0, 3, 0, 1), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(13, 3, 0, 1), byteArrayOf(13, 2, -1, 0), byteArrayOf(7, 1, 0, -1), byteArrayOf(7, 0, 1, 0)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 1, 0, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 3, 0, 1)),
        arrayOf(byteArrayOf(0, 3, 0, 1), byteArrayOf(0, 2, -1, 0), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(0, 3, 0, 1), byteArrayOf(0, 2, -1, 0), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 1, 0, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 3, 0, 1)),
        arrayOf(byteArrayOf(11, 1, 0, -1), byteArrayOf(14, 0, 1, 0), byteArrayOf(14, 3, 0, 1), byteArrayOf(11, 2, -1, 0)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 0, 1, 0), byteArrayOf(0, 3, 0, 1), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(0, 0, 1, 0), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 2, -1, 0), byteArrayOf(-1, -1, -1, -1)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 1, 0, -1), byteArrayOf(0, 0, 1, 0)),
        arrayOf(byteArrayOf(0, 1, 0, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(0, 2, -1, 0)),
        arrayOf(byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1), byteArrayOf(-1, -1, -1, -1))
    )

    fun pathscan(arr: Array<IntArray>, pathomit: Float): List<List<Point>> {
        val paths = mutableListOf<List<Point>>()
        val w = arr[0].size; val h = arr.size
        for (j in 0 until h) {
            for (i in 0 until w) {
                if (arr[j][i] != 0 && arr[j][i] != 15) {
                    var px = i; var py = j
                    val thisPath = mutableListOf<Point>()
                    var dir = pathscan_dir_lookup[arr[py][px]].toInt()
                    val holepath = pathscan_holepath_lookup[arr[py][px]]

                    while (true) {
                        thisPath.add(Point(px - 1.0, py - 1.0, arr[py][px]))
                        val lookuprow = pathscan_combined_lookup[arr[py][px]][dir]
                        
                        arr[py][px] = lookuprow[0].toInt()
                        dir = lookuprow[1].toInt()
                        px += lookuprow[2].toInt()
                        py += lookuprow[3].toInt()
                        
                        if (px - 1 == thisPath[0].x.toInt() && py - 1 == thisPath[0].y.toInt()) break
                    }
                    
                    // 優化版核心：如果是優化模式，我們必須保留 holepath，因為我們將使用 evenodd 複合路徑
                    // 為了不影響基礎版，這裡我們暫時保留所有 path，由 SVGGenerator 決定是否處理
                    if (thisPath.size >= pathomit) {
                        paths.add(thisPath)
                    }
                }
            }
        }
        return paths
    }

    fun internodes(paths: List<List<Point>>): List<List<Point>> {
        val ins = mutableListOf<List<Point>>()
        for (path in paths) {
            val thisInp = mutableListOf<Point>()
            val palen = path.size
            for (pcnt in 0 until palen) {
                val pp1 = path[pcnt]
                val pp2 = path[(pcnt + 1) % palen]
                val pp3 = path[(pcnt + 2) % palen]
                
                val tpX = (pp1.x + pp2.x) / 2.0
                val tpY = (pp1.y + pp2.y) / 2.0
                val npX = (pp2.x + pp3.x) / 2.0
                val npY = (pp2.y + pp3.y) / 2.0
                
                var t = 0.0
                if (tpX < npX) {
                    t = if (tpY < npY) 1.0 else if (tpY > npY) 7.0 else 0.0
                } else if (tpX > npX) {
                    t = if (tpY < npY) 3.0 else if (tpY > npY) 5.0 else 4.0
                } else {
                    t = if (tpY < npY) 2.0 else if (tpY > npY) 6.0 else 8.0
                }
                thisInp.add(Point(tpX, tpY, t.toInt()))
            }
            ins.add(thisInp)
        }
        return ins
    }

    /**
     * 銳角偵測：internode 方向變化 >= 約 70 度（cos < 0.35）的位置
     * 視為角點。回傳角點在 path 中的 index。
     */
    fun cornerIndices(path: List<Point>): List<Int> {
        val n = path.size
        if (n < 4) return emptyList()
        val corners = mutableListOf<Int>()
        // internode 是邊中點，90 度角會被拆成兩次 45 度；用 lag=2 的
        // 窗口方向比較，階梯對角邊（窗口方向仍是對角）不會誤判。
        val lag = if (n > 8) 2 else 1
        for (i in 0 until n) {
            val prev = path[(i - lag + n) % n]
            val curr = path[i]
            val next = path[(i + lag) % n]
            val v1x = curr.x - prev.x; val v1y = curr.y - prev.y
            val v2x = next.x - curr.x; val v2y = next.y - curr.y
            val len1 = sqrt(v1x * v1x + v1y * v1y)
            val len2 = sqrt(v2x * v2x + v2y * v2y)
            if (len1 < 1e-9 || len2 < 1e-9) continue
            val cos = (v1x * v2x + v1y * v2y) / (len1 * len2)
            if (cos < 0.35) corners.add(i)
        }
        return corners
    }

    fun tracePath(path: List<Point>, options: TracingOptions): List<Segment> {
        if (options.cornerDetection) {
            val corners = cornerIndices(path)
            if (corners.isNotEmpty()) {
                // 旋轉 path 使其從角點開始，逐段擬合：角點強制分段，
                // 不被 quadratic 平滑掉（Potrace 的 corner threshold 做法）。
                val start = corners[0]
                val rotated = path.drop(start) + path.take(start)
                val rotatedCorners = corners.map { (it - start + path.size) % path.size }.sorted()
                val segments = mutableListOf<Segment>()
                for (ci in rotatedCorners.indices) {
                    val segStart = rotatedCorners[ci]
                    val segEnd = if (ci + 1 < rotatedCorners.size) rotatedCorners[ci + 1] else 0
                    val fitted = fitseq(rotated, options, segStart, segEnd)
                    if (fitted.isNotEmpty()) {
                        segments.add(fitted[0].copy(isCorner = true))
                        segments.addAll(fitted.drop(1))
                    }
                }
                return if (options.optimizeCurves) optimizeCurves(segments, options) else segments
            }
        }
        val smp = mutableListOf<Segment>()
        var pcnt = 0
        val pathlength = path.size
        while (pcnt < pathlength) {
            val segtype1 = path[pcnt].t
            var segtype2 = -1
            var seqend = pcnt + 1
            while (((path[seqend % pathlength].t == segtype1) || (path[seqend % pathlength].t == segtype2) || (segtype2 == -1)) && (seqend < pathlength - 1)) {
                if ((path[seqend % pathlength].t != segtype1) && (segtype2 == -1)) { segtype2 = path[seqend % pathlength].t }
                seqend++
            }
            if (seqend == pathlength - 1) { seqend = 0 }
            
            smp.addAll(fitseq(path, options, pcnt, seqend))
            
            if (seqend > 0) { pcnt = seqend } else { pcnt = pathlength }
        }
        return if (options.optimizeCurves) optimizeCurves(smp, options) else smp
    }

    /**
     * opticurve（Potrace 技法）：相鄰 quadratic segment 若能以單一
     * quadratic 取代且取樣誤差（距離平方）仍在 qtres 內就合併，
     * 減少節點數。角點（isCorner）不跨越合併。
     */
    fun optimizeCurves(segments: List<Segment>, options: TracingOptions): List<Segment> {
        if (segments.size < 2) return segments
        var current = segments
        var merged = true
        while (merged) {
            merged = false
            val out = mutableListOf<Segment>()
            var i = 0
            while (i < current.size) {
                if (i + 1 < current.size) {
                    val combined = tryMergeQuadratics(current[i], current[i + 1], options)
                    if (combined != null) {
                        out.add(combined)
                        i += 2
                        merged = true
                        continue
                    }
                }
                out.add(current[i])
                i++
            }
            current = out
        }
        return current
    }

    private fun tryMergeQuadratics(a: Segment, b: Segment, options: TracingOptions): Segment? {
        if (a.type != SegmentType.QUADRATIC || b.type != SegmentType.QUADRATIC) return null
        if (b.isCorner) return null
        val joint = a.p2
        if (abs(joint.x - b.p1.x) > 1e-9 || abs(joint.y - b.p1.y) > 1e-9) return null
        // 控制點使合併曲線在 t=0.5 通過 joint
        val cp = Point(
            2 * joint.x - 0.5 * (a.p1.x + b.p2.x),
            2 * joint.y - 0.5 * (a.p1.y + b.p2.y)
        )
        val mergedSeg = Segment(SegmentType.QUADRATIC, a.p1, b.p2, cp, isCorner = a.isCorner)
        // 取樣原兩段的點，量測到合併曲線的最小距離平方
        val samples = 16
        for (seg in listOf(a, b)) {
            for (s in 0..samples) {
                val pt = quadPoint(seg, s.toDouble() / samples)
                var best = Double.MAX_VALUE
                for (m in 0..32) {
                    val mp = quadPoint(mergedSeg, m / 32.0)
                    val dx = pt.x - mp.x; val dy = pt.y - mp.y
                    val d2 = dx * dx + dy * dy
                    if (d2 < best) best = d2
                }
                if (best > options.qtres) return null
            }
        }
        return mergedSeg
    }

    private fun quadPoint(seg: Segment, t: Double): Point {
        val u = 1 - t
        return Point(
            u * u * seg.p1.x + 2 * u * t * seg.p3.x + t * t * seg.p2.x,
            u * u * seg.p1.y + 2 * u * t * seg.p3.y + t * t * seg.p2.y
        )
    }

    private fun fitseq(path: List<Point>, options: TracingOptions, seqstart: Int, seqend: Int): List<Segment> {
        val segment = mutableListOf<Segment>()
        val pathlength = path.size
        if (seqend < 0) return segment

        var errorpoint = seqstart
        var curvepass = true
        var errorval = 0.0
        var tl = (seqend - seqstart).toDouble()
        if (tl < 0) { tl += pathlength }
        if (tl == 0.0) { tl = pathlength.toDouble() } // seqstart==seqend: 整圈
        
        val vx = (path[seqend % pathlength].x - path[seqstart].x) / tl
        val vy = (path[seqend % pathlength].y - path[seqstart].y) / tl

        var pcnt = (seqstart + 1) % pathlength
        while (pcnt != seqend) {
            var pl = (pcnt - seqstart).toDouble()
            if (pl < 0) { pl += pathlength }
            val px = path[seqstart].x + (vx * pl)
            val py = path[seqstart].y + (vy * pl)
            val dist2 = (path[pcnt].x - px) * (path[pcnt].x - px) + (path[pcnt].y - py) * (path[pcnt].y - py)
            if (dist2 > options.ltres) { curvepass = false }
            if (dist2 > errorval) { errorpoint = pcnt; errorval = dist2 }
            pcnt = (pcnt + 1) % pathlength
        }

        if (curvepass) {
            segment.add(Segment(SegmentType.LINE, path[seqstart], path[seqend % pathlength]))
            return segment
        }

        val fitpoint = errorpoint
        curvepass = true
        errorval = 0.0
        var t = (fitpoint - seqstart) / tl
        if (t < 0) t += 1.0 
        var t1 = (1.0 - t) * (1.0 - t)
        var t2 = 2.0 * (1.0 - t) * t
        var t3 = t * t
        val cpx = ((t1 * path[seqstart].x + t3 * path[seqend % pathlength].x) - path[fitpoint].x) / -t2
        val cpy = ((t1 * path[seqstart].y + t3 * path[seqend % pathlength].y) - path[fitpoint].y) / -t2

        pcnt = (seqstart + 1) % pathlength
        while (pcnt != seqend) {
            t = (pcnt - seqstart) / tl
            if (t < 0) t += 1.0
            t1 = (1.0 - t) * (1.0 - t)
            t2 = 2.0 * (1.0 - t) * t
            t3 = t * t
            val px = t1 * path[seqstart].x + t2 * cpx + t3 * path[seqend % pathlength].x
            val py = t1 * path[seqstart].y + t2 * cpy + t3 * path[seqend % pathlength].y
            val dist2 = (path[pcnt].x - px) * (path[pcnt].x - px) + (path[pcnt].y - py) * (path[pcnt].y - py)
            if (dist2 > options.qtres) { curvepass = false }
            if (dist2 > errorval) { errorpoint = pcnt; errorval = dist2 }
            pcnt = (pcnt + 1) % pathlength
        }

        if (curvepass) {
            if (options.useCubic && tl > 8) {
                val p0 = path[seqstart]
                val p2 = path[seqend % pathlength]
                val cp1x = p0.x + (2.0/3.0) * (cpx - p0.x)
                val cp1y = p0.y + (2.0/3.0) * (cpy - p0.y)
                val cp2x = p2.x + (2.0/3.0) * (cpx - p2.x)
                val cp2y = p2.y + (2.0/3.0) * (cpy - p2.y)
                segment.add(Segment(SegmentType.CUBIC, p0, p2, Point(cp1x, cp1y), Point(cp2x, cp2y)))
            } else {
                segment.add(Segment(SegmentType.QUADRATIC, path[seqstart], path[seqend % pathlength], Point(cpx, cpy)))
            }
            return segment
        }

        val splitpoint = (fitpoint + errorpoint) / 2
        segment.addAll(fitseq(path, options, seqstart, splitpoint))
        segment.addAll(fitseq(path, options, splitpoint, seqend))
        return segment
    }
}
