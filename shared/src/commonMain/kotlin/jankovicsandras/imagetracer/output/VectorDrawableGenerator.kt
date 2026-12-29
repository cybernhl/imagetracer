package jankovicsandras.imagetracer.output

import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.Segment
import jankovicsandras.imagetracer.models.SegmentType
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

/**
 * Android VectorDrawable 直接輸出（不經 SVG 中間格式）。
 *
 * 為什麼不把 SVG 再轉 VD：Android Studio 預覽寬容、aapt2 嚴格，
 * 第三方 svg2vector 產出常有重複屬性、rgb() 顏色、style/filter/
 * use 等 VectorDrawable 不支援的東西，預覽可過、編譯失敗。
 * 我們手上有 segments，直接產 aapt2-safe 的 VD：
 * - 顏色只用 #AARRGGBB hex
 * - fill-rule 轉 android:fillType="evenOdd"（API 24+）
 * - 無 desc、無重複屬性、數字 plain（去尾零）
 */
object VectorDrawableGenerator {

    fun getVectorDrawableString(ii: IndexedImage, options: TracingOptions): String {
        val w = max(1, (ii.width * options.scale).toInt())
        val h = max(1, (ii.height * options.scale).toInt())
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
        sb.append("<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n")
        sb.append("    android:width=\"${w}dp\"\n")
        sb.append("    android:height=\"${h}dp\"\n")
        sb.append("    android:viewportWidth=\"${SVGGenerator.num(w.toDouble())}\"\n")
        sb.append("    android:viewportHeight=\"${SVGGenerator.num(h.toDouble())}\">\n")

        // 與 SVG 相同：依顏色分組、依首次出現位置排序保留圖層順序
        val colorGroups = mutableMapOf<Int, MutableList<List<Segment>>>()
        val colorFirstZ = mutableMapOf<Int, Double>()
        for (k in ii.layers.indices) {
            for (path in ii.layers[k]) {
                if (path.isEmpty()) continue
                if (!colorGroups.containsKey(k)) {
                    colorGroups[k] = mutableListOf()
                    val first = path[0].p1
                    colorFirstZ[k] = first.y * w + first.x
                }
                colorGroups[k]!!.add(path)
            }
        }

        for (colorIdx in colorGroups.keys.sortedBy { colorFirstZ[it] ?: 0.0 }) {
            val hex = hexColor(ii.palette[colorIdx])
            sb.append("    <path\n")
            sb.append("        android:fillColor=\"$hex\"\n")
            sb.append("        android:fillType=\"evenOdd\"\n")
            if (options.strokewidth > 0f || options.gapFilling) {
                val strokeWidth = if (options.gapFilling) {
                    max(options.strokewidth, 0.5f)
                } else {
                    options.strokewidth
                }
                sb.append("        android:strokeColor=\"$hex\"\n")
                sb.append(
                    "        android:strokeWidth=\"" +
                        SVGGenerator.num(strokeWidth.toDouble()) + "\"\n"
                )
                if (options.gapFilling) {
                    sb.append("        android:strokeLineJoin=\"round\"\n")
                    sb.append("        android:strokeLineCap=\"round\"\n")
                }
            }
            sb.append("        android:pathData=\"")
            for (path in colorGroups[colorIdx]!!) {
                val first = path[0].p1
                sb.append("M${coord(first.x, options)},${coord(first.y, options)}")
                for (seg in path) {
                    when (seg.type) {
                        SegmentType.LINE ->
                            sb.append("L${coord(seg.p2.x, options)},${coord(seg.p2.y, options)}")
                        SegmentType.QUADRATIC ->
                            sb.append(
                                "Q${coord(seg.p3.x, options)},${coord(seg.p3.y, options)} " +
                                    "${coord(seg.p2.x, options)},${coord(seg.p2.y, options)}"
                            )
                        SegmentType.CUBIC ->
                            sb.append(
                                "C${coord(seg.p3.x, options)},${coord(seg.p3.y, options)} " +
                                    "${coord(seg.p4.x, options)},${coord(seg.p4.y, options)} " +
                                    "${coord(seg.p2.x, options)},${coord(seg.p2.y, options)}"
                            )
                    }
                }
                sb.append("Z")
            }
            sb.append("\" />\n")
        }
        sb.append("</vector>\n")
        return sb.toString()
    }

    /** palette byte（unsigned-128 編碼）-> #AARRGGBB */
    private fun hexColor(c: ByteArray): String {
        fun hex(v: Int): String = v.toString(16).uppercase().padStart(2, '0')
        val r = c[0].toInt() + 128
        val g = c[1].toInt() + 128
        val b = c[2].toInt() + 128
        val a = c[3].toInt() + 128
        return "#${hex(a)}${hex(r)}${hex(g)}${hex(b)}"
    }

    private fun coord(v: Double, options: TracingOptions): String {
        val scaled = v * options.scale
        if (options.roundcoords == -1) return SVGGenerator.num(scaled)
        val p = 10.0.pow(options.roundcoords.toDouble())
        return SVGGenerator.num(floor(scaled * p + 0.5) / p)
    }
}
