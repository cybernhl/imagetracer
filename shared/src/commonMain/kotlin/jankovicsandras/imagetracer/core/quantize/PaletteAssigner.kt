package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.core.ColorUtils
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage

/**
 * palette 與像素指派的共用工具。
 *
 * 編碼約定（沿用 imagetracerjava）：[ImageData.data] 與 palette 的每個
 * channel 都以 `unsigned - 128` 存入 signed byte；讀取時 `+128` 還原
 * 0..255。本檔案是唯一應該碰這個編碼的地方。
 */
internal object PaletteAssigner {

    fun channel(imgd: ImageData, pixelIndex: Int, offset: Int): Int =
        imgd.data[pixelIndex * 4 + offset].toInt() + 128

    fun encode(r: Int, g: Int, b: Int, a: Int): ByteArray = byteArrayOf(
        (r.coerceIn(0, 255) - 128).toByte(),
        (g.coerceIn(0, 255) - 128).toByte(),
        (b.coerceIn(0, 255) - 128).toByte(),
        (a.coerceIn(0, 255) - 128).toByte()
    )

    fun decode(paletteColor: ByteArray): IntArray = intArrayOf(
        paletteColor[0].toInt() + 128,
        paletteColor[1].toInt() + 128,
        paletteColor[2].toInt() + 128,
        paletteColor[3].toInt() + 128
    )

    /** 一種實際出現的顏色與其像素數。 */
    class ColorCount(val r: Int, val g: Int, val b: Int, val a: Int, var count: Long)

    /** 統計所有實際出現的顏色（exact histogram）。 */
    fun distinctColors(imgd: ImageData): List<ColorCount> {
        val map = HashMap<Int, ColorCount>()
        val pixels = imgd.width * imgd.height
        for (i in 0 until pixels) {
            val r = channel(imgd, i, 0)
            val g = channel(imgd, i, 1)
            val b = channel(imgd, i, 2)
            val a = channel(imgd, i, 3)
            val key = (a shl 24) or (r shl 16) or (g shl 8) or b
            val existing = map[key]
            if (existing == null) map[key] = ColorCount(r, g, b, a, 1L) else existing.count++
        }
        return map.values.toList()
    }

    fun emptyIndex(imgd: ImageData): Array<IntArray> =
        Array(imgd.height + 2) { IntArray(imgd.width + 2) { -1 } }

    /** 以 RGB 距離（alpha 加權）把每個像素指派到最近的 palette 色。 */
    fun assignNearestRgb(imgd: ImageData, palette: Array<ByteArray>): IndexedImage {
        val decoded = Array(palette.size) { decode(palette[it]) }
        val arr = emptyIndex(imgd)
        for (y in 0 until imgd.height) {
            for (x in 0 until imgd.width) {
                val i = y * imgd.width + x
                val r = channel(imgd, i, 0)
                val g = channel(imgd, i, 1)
                val b = channel(imgd, i, 2)
                val a = channel(imgd, i, 3)
                var best = 0
                var bestDist = Int.MAX_VALUE
                for (k in decoded.indices) {
                    val dr = r - decoded[k][0]
                    val dg = g - decoded[k][1]
                    val db = b - decoded[k][2]
                    val da = a - decoded[k][3]
                    val dist = dr * dr + dg * dg + db * db + da * da * 2
                    if (dist < bestDist) {
                        bestDist = dist
                        best = k
                    }
                }
                arr[y + 1][x + 1] = best
            }
        }
        return IndexedImage(imgd.width, imgd.height, arr, palette)
    }

    /** 以 CIELAB 距離指派（感知較均勻，alpha 另計）。 */
    fun assignNearestLab(imgd: ImageData, palette: Array<ByteArray>): IndexedImage {
        val decoded = Array(palette.size) { decode(palette[it]) }
        val labPalette = Array(palette.size) {
            ColorUtils.rgbToLab(decoded[it][0], decoded[it][1], decoded[it][2])
        }
        val arr = emptyIndex(imgd)
        for (y in 0 until imgd.height) {
            for (x in 0 until imgd.width) {
                val i = y * imgd.width + x
                val lab = ColorUtils.rgbToLab(
                    channel(imgd, i, 0), channel(imgd, i, 1), channel(imgd, i, 2)
                )
                val a = channel(imgd, i, 3)
                var best = 0
                var bestDist = Double.MAX_VALUE
                for (k in labPalette.indices) {
                    val dl = lab[0] - labPalette[k][0]
                    val da2 = lab[1] - labPalette[k][1]
                    val db2 = lab[2] - labPalette[k][2]
                    val dAlpha = (a - decoded[k][3]).toDouble()
                    val dist = dl * dl + da2 * da2 + db2 * db2 + dAlpha * dAlpha * 0.5
                    if (dist < bestDist) {
                        bestDist = dist
                        best = k
                    }
                }
                arr[y + 1][x + 1] = best
            }
        }
        return IndexedImage(imgd.width, imgd.height, arr, palette)
    }

    /** 以 OKLab 距離（ΔE）指派，alpha 另計。 */
    fun assignNearestOklab(imgd: ImageData, palette: Array<ByteArray>): IndexedImage {
        val decoded = Array(palette.size) { decode(palette[it]) }
        val oklabPalette = Array(palette.size) {
            ColorUtils.rgbToOklab(decoded[it][0], decoded[it][1], decoded[it][2])
        }
        val arr = emptyIndex(imgd)
        for (y in 0 until imgd.height) {
            for (x in 0 until imgd.width) {
                val i = y * imgd.width + x
                val lab = ColorUtils.rgbToOklab(
                    channel(imgd, i, 0), channel(imgd, i, 1), channel(imgd, i, 2)
                )
                val a = channel(imgd, i, 3)
                var best = 0
                var bestDist = Double.MAX_VALUE
                for (k in oklabPalette.indices) {
                    val dl = lab[0] - oklabPalette[k][0]
                    val da = lab[1] - oklabPalette[k][1]
                    val db = lab[2] - oklabPalette[k][2]
                    val dAlpha = (a - decoded[k][3]) / 255.0
                    val dist = dl * dl + da * da + db * db + dAlpha * dAlpha * 0.5
                    if (dist < bestDist) {
                        bestDist = dist
                        best = k
                    }
                }
                arr[y + 1][x + 1] = best
            }
        }
        return IndexedImage(imgd.width, imgd.height, arr, palette)
    }

    /**
     * Floyd–Steinberg error diffusion 指派。漸層較平滑，但會製造大量
     * 孤立像素、讓後續路徑掃描產生碎路徑；預設關閉，適合照片預覽，
     * 不適合 Logo 向量化。
     */
    fun assignDithered(imgd: ImageData, palette: Array<ByteArray>): IndexedImage {
        val w = imgd.width
        val h = imgd.height
        val decoded = Array(palette.size) { decode(palette[it]) }
        // 工作緩衝：每像素 RGB float（alpha 不 dither）
        val work = FloatArray(w * h * 3)
        for (i in 0 until w * h) {
            work[i * 3] = channel(imgd, i, 0).toFloat()
            work[i * 3 + 1] = channel(imgd, i, 1).toFloat()
            work[i * 3 + 2] = channel(imgd, i, 2).toFloat()
        }
        val arr = emptyIndex(imgd)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val r = work[i * 3]
                val g = work[i * 3 + 1]
                val b = work[i * 3 + 2]
                var best = 0
                var bestDist = Float.MAX_VALUE
                for (k in decoded.indices) {
                    val dr = r - decoded[k][0]
                    val dg = g - decoded[k][1]
                    val db = b - decoded[k][2]
                    val dist = dr * dr + dg * dg + db * db
                    if (dist < bestDist) {
                        bestDist = dist
                        best = k
                    }
                }
                arr[y + 1][x + 1] = best
                val er = r - decoded[best][0]
                val eg = g - decoded[best][1]
                val eb = b - decoded[best][2]
                // 右 7/16、左下 3/16、下 5/16、右下 1/16
                diffuse(work, w, h, x + 1, y, er, eg, eb, 7f / 16f)
                diffuse(work, w, h, x - 1, y + 1, er, eg, eb, 3f / 16f)
                diffuse(work, w, h, x, y + 1, er, eg, eb, 5f / 16f)
                diffuse(work, w, h, x + 1, y + 1, er, eg, eb, 1f / 16f)
            }
        }
        return IndexedImage(w, h, arr, palette)
    }

    private fun diffuse(
        work: FloatArray, w: Int, h: Int, x: Int, y: Int,
        er: Float, eg: Float, eb: Float, factor: Float
    ) {
        if (x !in 0 until w || y !in 0 until h) return
        val i = (y * w + x) * 3
        work[i] += er * factor
        work[i + 1] += eg * factor
        work[i + 2] += eb * factor
    }
}
