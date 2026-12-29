package jankovicsandras.imagetracer.output

import jankovicsandras.imagetracer.models.*
import kotlin.math.*

object SVGGenerator {

    fun getSvgString(ii: IndexedImage, options: TracingOptions): String {
        val w = (ii.width * options.scale).toInt()
        val h = (ii.height * options.scale).toInt()
        
        val viewboxorviewport = if (options.viewbox) "viewBox=\"0 0 $w $h\" " else "width=\"$w\" height=\"$h\" "
        val svgstr = StringBuilder("<svg $viewboxorviewport" + "version=\"1.1\" xmlns=\"http://www.w3.org/2000/svg\" ")
        if (options.desc) {
            svgstr.append("desc=\"Created with ImageTracer.kt (quantization: ${options.quantization.name})\" ")
        }
        svgstr.append(">")

        val colorGroups = mutableMapOf<Int, MutableList<List<Segment>>>()
        val colorFirstZ = mutableMapOf<Int, Double>()

        for (k in ii.layers.indices) {
            for (pcnt in ii.layers[k].indices) {
                val path = ii.layers[k][pcnt]
                if (path.isEmpty()) continue
                
                if (!colorGroups.containsKey(k)) {
                    colorGroups[k] = mutableListOf()
                    val firstPoint = path[0].p1
                    colorFirstZ[k] = (firstPoint.y * w) + firstPoint.x
                }
                colorGroups[k]!!.add(path)
            }
        }

        val sortedColors = colorGroups.keys.sortedBy { colorFirstZ[it] ?: 0.0 }

        for (colorIdx in sortedColors) {
            val paths = colorGroups[colorIdx]!!
            val colorStr = toSvgColorStr(ii.palette[colorIdx], options)
            
            svgstr.append("<path ${colorStr}d=\"")
            
            for (path in paths) {
                val first = path[0].p1
                if (options.roundcoords == -1) {
                    svgstr.append("M ${num(first.x * options.scale)} ${num(first.y * options.scale)} ")
                } else {
                    svgstr.append("M ${f(first.x, options)} ${f(first.y, options)} ")
                }
                for (seg in path) {
                    if (options.roundcoords == -1) {
                        renderPathSegmentUnrounded(svgstr, seg, options)
                    } else {
                        renderPathSegmentRounded(svgstr, seg, options)
                    }
                }
                svgstr.append("Z ")
            }
            
            svgstr.append("\" fill-rule=\"evenodd\" />")
        }

        svgstr.append("</svg>")
        return svgstr.toString()
    }

    private fun renderPathSegmentUnrounded(sb: StringBuilder, seg: Segment, options: TracingOptions) {
        val s = options.scale
        when (seg.type) {
            SegmentType.LINE -> sb.append("L ${num(seg.p2.x * s)} ${num(seg.p2.y * s)} ")
            SegmentType.QUADRATIC -> sb.append("Q ${num(seg.p3.x * s)} ${num(seg.p3.y * s)} ${num(seg.p2.x * s)} ${num(seg.p2.y * s)} ")
            SegmentType.CUBIC -> sb.append("C ${num(seg.p3.x * s)} ${num(seg.p3.y * s)} ${num(seg.p4.x * s)} ${num(seg.p4.y * s)} ${num(seg.p2.x * s)} ${num(seg.p2.y * s)} ")
        }
    }

    private fun renderPathSegmentRounded(sb: StringBuilder, seg: Segment, options: TracingOptions) {
        when (seg.type) {
            SegmentType.LINE -> sb.append("L ${f(seg.p2.x, options)} ${f(seg.p2.y, options)} ")
            SegmentType.QUADRATIC -> sb.append("Q ${f(seg.p3.x, options)} ${f(seg.p3.y, options)} ${f(seg.p2.x, options)} ${f(seg.p2.y, options)} ")
            SegmentType.CUBIC -> sb.append("C ${f(seg.p3.x, options)} ${f(seg.p3.y, options)} ${f(seg.p4.x, options)} ${f(seg.p4.y, options)} ${f(seg.p2.x, options)} ${f(seg.p2.y, options)} ")
        }
    }

    private fun f(v: Double, opt: TracingOptions): String {
        val scaled = v * opt.scale
        val p = 10.0.pow(opt.roundcoords.toDouble())
        return num(floor(scaled * p + 0.5) / p)
    }

    /**
     * 跨平台一致的瘦身數字格式：去尾零與多餘小數點
     * （JVM 的 "1.0" 與 JS 的 "1" 統一成 "1"），輸出更小且決定性。
     */
    internal fun num(v: Double): String {
        if (v == 0.0) return "0"
        val s = v.toString()
        if (!s.contains('.') || s.contains('E') || s.contains('e')) return s
        return s.trimEnd('0').trimEnd('.')
    }

    private fun toSvgColorStr(c: ByteArray, options: TracingOptions): String {
        val r = c[0].toInt() + 128
        val g = c[1].toInt() + 128
        val b = c[2].toInt() + 128
        val a = (c[3].toInt() + 128) / 255.0
        val color = "rgb($r,$g,$b)"
        
        val strokeWidth = if (options.gapFilling) {
            maxOf(options.strokewidth, 0.5f)
        } else {
            options.strokewidth
        }
        val stroke = if (options.gapFilling) {
            "stroke=\"$color\" stroke-width=\"${num(strokeWidth.toDouble())}\" stroke-linejoin=\"round\" stroke-linecap=\"round\" "
        } else {
            "stroke=\"$color\" stroke-width=\"${num(strokeWidth.toDouble())}\" "
        }
        
        return "fill=\"$color\" $stroke opacity=\"${num(a)}\" "
    }
}
