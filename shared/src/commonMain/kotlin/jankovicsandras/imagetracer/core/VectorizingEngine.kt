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

    fun tracePath(path: List<Point>, options: TracingOptions): List<Segment> {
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
        return smp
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
