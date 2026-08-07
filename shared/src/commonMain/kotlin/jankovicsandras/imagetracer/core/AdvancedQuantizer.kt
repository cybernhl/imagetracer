package jankovicsandras.imagetracer.core

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.math.*
import kotlin.random.Random

object AdvancedQuantizer {

    fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val ii = if (options.useOctree) {
            octreeQuantization(imgd, options)
        } else {
            Quantizer.colorQuantization(imgd, null, options)
        }

        if (options.useCIELAB) {
            refineWithLab(imgd, ii)
        }

        if (imgd.width > 500) {
            softMedianFilter(ii)
        }

        return ii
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

    private fun refineWithLab(imgd: ImageData, ii: IndexedImage) {
        val palette = ii.palette
        val labPalette = Array(palette.size) { i ->
            ColorUtils.rgbToLab(palette[i][0] + 128, palette[i][1] + 128, palette[i][2] + 128)
        }

        for (j in 0 until imgd.height) {
            for (i in 0 until imgd.width) {
                val idx = (j * imgd.width + i) * 4
                val r = imgd.data[idx].toInt() + 128
                val g = imgd.data[idx + 1].toInt() + 128
                val b = imgd.data[idx + 2].toInt() + 128
                val pixelLab = ColorUtils.rgbToLab(r, g, b)

                var minDist = Double.MAX_VALUE
                var bestIdx = 0
                for (k in labPalette.indices) {
                    val dist = ColorUtils.colorDistanceLab(pixelLab, labPalette[k])
                    if (dist < minDist) {
                        minDist = dist
                        bestIdx = k
                    }
                }
                ii.array[j + 1][i + 1] = bestIdx
            }
        }
    }

    private fun octreeQuantization(imgd: ImageData, options: TracingOptions): IndexedImage {
        val maxColors = options.numberofcolors
        val root = OctreeNode()
        for (i in 0 until imgd.data.size step 4) {
            root.insert(imgd.data[i].toInt() + 128, imgd.data[i+1].toInt() + 128, imgd.data[i+2].toInt() + 128)
        }
        val leaves = mutableListOf<OctreeNode>()
        root.getLeaves(leaves)
        leaves.sortByDescending { it.pixelCount }
        val finalLeaves = if (leaves.size > maxColors) leaves.take(maxColors) else leaves
        val palette = Array(finalLeaves.size) { i ->
            val node = finalLeaves[i]
            val r = (node.sumR / node.pixelCount).toInt()
            val g = (node.sumG / node.pixelCount).toInt()
            val b = (node.sumB / node.pixelCount).toInt()
            byteArrayOf((r - 128).toByte(), (g - 128).toByte(), (b - 128).toByte(), 127)
        }
        val arr = Array(imgd.height + 2) { IntArray(imgd.width + 2) { -1 } }
        for (j in 0 until imgd.height) {
            for (i in 0 until imgd.width) {
                val idx = (j * imgd.width + i) * 4
                val r = imgd.data[idx].toInt() + 128
                val g = imgd.data[idx+1].toInt() + 128
                val b = imgd.data[idx+2].toInt() + 128
                var minDist = Int.MAX_VALUE
                var bestIdx = 0
                for (k in palette.indices) {
                    val pr = palette[k][0].toInt() + 128
                    val pg = palette[k][1].toInt() + 128
                    val pb = palette[k][2].toInt() + 128
                    val dist = (r-pr)*(r-pr) + (g-pg)*(g-pg) + (b-pb)*(b-pb)
                    if (dist < minDist) { minDist = dist; bestIdx = k }
                }
                arr[j+1][i+1] = bestIdx
            }
        }
        return IndexedImage(imgd.width, imgd.height, arr, palette)
    }

    private class OctreeNode {
        var pixelCount = 0L
        var sumR = 0L; var sumG = 0L; var sumB = 0L
        var children = arrayOfNulls<OctreeNode>(8)
        var isLeaf = false
        fun insert(r: Int, g: Int, b: Int, depth: Int = 0) {
            if (depth == 8) { isLeaf = true; pixelCount++; sumR += r; sumG += g; sumB += b; return }
            val id = (((r shr (7 - depth)) and 1) shl 2) or (((g shr (7 - depth)) and 1) shl 1) or ((b shr (7 - depth)) and 1)
            if (children[id] == null) children[id] = OctreeNode()
            children[id]!!.insert(r, g, b, depth + 1)
        }
        fun getLeaves(leaves: MutableList<OctreeNode>) {
            if (isLeaf) leaves.add(this) else for (child in children) child?.getLeaves(leaves)
        }
    }
}
