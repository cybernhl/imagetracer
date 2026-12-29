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
                svgstr.append("M ${first.x * options.scale} ${first.y * options.scale} ")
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
            SegmentType.LINE -> sb.append("L ${seg.p2.x * s} ${seg.p2.y * s} ")
            SegmentType.QUADRATIC -> sb.append("Q ${seg.p3.x * s} ${seg.p3.y * s} ${seg.p2.x * s} ${seg.p2.y * s} ")
            SegmentType.CUBIC -> sb.append("C ${seg.p3.x * s} ${seg.p3.y * s} ${seg.p4.x * s} ${seg.p4.y * s} ${seg.p2.x * s} ${seg.p2.y * s} ")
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
        return (floor(scaled * p + 0.5) / p).toString()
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
            "stroke=\"$color\" stroke-width=\"$strokeWidth\" stroke-linejoin=\"round\" stroke-linecap=\"round\" "
        } else {
            "stroke=\"$color\" stroke-width=\"$strokeWidth\" "
        }
        
        return "fill=\"$color\" $stroke opacity=\"$a\" "
    }
}
