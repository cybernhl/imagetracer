package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.core.ColorUtils
import jankovicsandras.imagetracer.core.VectorizingEngine
import jankovicsandras.imagetracer.core.quantize.QuantizationEngine
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.Point
import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.Segment
import jankovicsandras.imagetracer.models.SegmentType
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets
import jankovicsandras.imagetracer.output.SVGGenerator
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 2026 品質升級：OKLab、despeckle、opticurve、corner、fidelity、SVG 瘦身。 */
class Quality2026Test {

    private fun image(w: Int, h: Int, pixel: (Int, Int) -> Triple<Int, Int, Int>): ImageData {
        val data = ByteArray(w * h * 4)
        for (y in 0 until h) for (x in 0 until w) {
            val (r, g, b) = pixel(x, y)
            val i = (y * w + x) * 4
            data[i] = (r - 128).toByte()
            data[i + 1] = (g - 128).toByte()
            data[i + 2] = (b - 128).toByte()
            data[i + 3] = 127
        }
        return ImageData(w, h, data)
    }

    private fun gradient(): ImageData = image(64, 64) { x, y ->
        Triple(x * 4, y * 4, (x + y) * 2)
    }

    @Test
    fun oklabRoundTrip() {
        for ((r, g, b) in listOf(
            Triple(255, 0, 0), Triple(0, 128, 255),
            Triple(30, 200, 90), Triple(128, 128, 128), Triple(0, 0, 0)
        )) {
            val lab = ColorUtils.rgbToOklab(r, g, b)
            val back = ColorUtils.oklabToRgb(lab[0], lab[1], lab[2])
            assertTrue(abs(back[0] - r) <= 1, "r $r -> ${back[0]}")
            assertTrue(abs(back[1] - g) <= 1, "g $g -> ${back[1]}")
            assertTrue(abs(back[2] - b) <= 1, "b $b -> ${back[2]}")
        }
        // 白 L=1、黑 L=0
        assertTrue(abs(ColorUtils.rgbToOklab(255, 255, 255)[0] - 1.0) < 0.01)
        assertTrue(abs(ColorUtils.rgbToOklab(0, 0, 0)[0]) < 0.01)
    }

    @Test
    fun oklabStrategyProducesSvgAndIsDeterministic() {
        val imgd = gradient()
        val options = TracingOptions(
            quantization = QuantizationAlgorithm.KMEANS_OKLAB, numberofcolors = 8
        )
        val first = QuantizationEngine.quantize(imgd, options)
        val second = QuantizationEngine.quantize(imgd, options)
        assertEquals(first.palette.map { it.toList() }, second.palette.map { it.toList() })
        assertTrue(ImageTracer.process(imgd, options).contains("<path"))
        assertEquals(
            QuantizationAlgorithm.KMEANS_OKLAB,
            QuantizationAlgorithm.fromName("oklab")
        )
    }

    @Test
    fun despeckleRemovesIsolatedPixels() {
        // 藍底 + 3 顆孤立紅像素 + 一塊 6x6 綠
        val imgd = image(32, 32) { x, y ->
            when {
                (x == 5 && y == 5) || (x == 20 && y == 8) || (x == 12 && y == 25) ->
                    Triple(255, 0, 0)
                x in 20..25 && y in 20..25 -> Triple(0, 200, 0)
                else -> Triple(0, 0, 200)
            }
        }
        val base = TracingOptions(
            quantization = QuantizationAlgorithm.MEDIAN_CUT, numberofcolors = 4
        )
        val dirty = QuantizationEngine.quantize(imgd, base)
        val clean = QuantizationEngine.quantize(imgd, base.copy(despeckle = 4))
        fun redPixels(ii: jankovicsandras.imagetracer.models.IndexedImage): Int {
            val redIdx = ii.palette.indices.firstOrNull { k ->
                ii.palette[k][0].toInt() + 128 > 200 && ii.palette[k][2].toInt() + 128 < 80
            } ?: return 0
            var n = 0
            for (y in 1..32) for (x in 1..32) if (ii.array[y][x] == redIdx) n++
            return n
        }
        assertEquals(3, redPixels(dirty))
        assertEquals(0, redPixels(clean), "despeckle should reassign isolated pixels")
    }

    @Test
    fun opticurveMergesShallowQuadratics() {
        val a = Segment(
            SegmentType.QUADRATIC, Point(0.0, 0.0), Point(10.0, 1.0), Point(5.0, 0.0)
        )
        val b = Segment(
            SegmentType.QUADRATIC, Point(10.0, 1.0), Point(20.0, 0.0), Point(15.0, 0.0)
        )
        val merged = VectorizingEngine.optimizeCurves(
            listOf(a, b), TracingOptions(qtres = 1.0f)
        )
        assertEquals(1, merged.size)
        val kept = VectorizingEngine.optimizeCurves(
            listOf(a, b), TracingOptions(qtres = 0.0001f)
        )
        assertEquals(2, kept.size)
        // 角點不跨越合併
        val cornerB = b.copy(isCorner = true)
        assertEquals(
            2,
            VectorizingEngine.optimizeCurves(listOf(a, cornerB), TracingOptions(qtres = 1.0f)).size
        )
    }

    @Test
    fun cornerDetectionPreservesSquareCorners() {
        // 白底黑方塊
        val imgd = image(24, 24) { x, y ->
            if (x in 6..17 && y in 6..17) Triple(0, 0, 0) else Triple(255, 255, 255)
        }
        val traced = ImageTracer.imageToTracedata(imgd, TracingPresets.sharp())
        val segments = traced.layers.flatten().flatten()
        assertTrue(segments.any { it.isCorner }, "expected corner segments")
        val svg = ImageTracer.process(imgd, TracingPresets.sharp())
        assertTrue(svg.contains("<path"))
        // smallIcon preset 也開啟 corner
        assertTrue(TracingPresets.smallIcon().cornerDetection)
    }

    @Test
    fun fidelityWuRefineBeatsKMeans() {
        val imgd = gradient()
        val kmeans = ImageTracer.imageToTracedata(
            imgd, TracingOptions(quantization = QuantizationAlgorithm.KMEANS, numberofcolors = 8)
        )
        val wu = ImageTracer.imageToTracedata(
            imgd, TracingOptions(
                quantization = QuantizationAlgorithm.WU,
                numberofcolors = 8,
                refineWithKMeans = true
            )
        )
        val dK = ImageTracer.fidelity(imgd, kmeans)
        val dW = ImageTracer.fidelity(imgd, wu)
        assertTrue(dW < dK, "Wu+OKLab refine dE $dW should beat KMeans $dK")
        // 兩色圖量化到兩色 = 近乎無損
        val two = image(16, 16) { x, _ -> if (x < 8) Triple(255, 0, 0) else Triple(0, 0, 255) }
        val traced = ImageTracer.imageToTracedata(
            two, TracingOptions(
                quantization = QuantizationAlgorithm.MEDIAN_CUT, numberofcolors = 2
            )
        )
        assertTrue(ImageTracer.fidelity(two, traced) < 0.001)
    }

    @Test
    fun svgNumberFormattingIsSlim() {
        assertEquals("1", SVGGenerator.num(1.0))
        assertEquals("0", SVGGenerator.num(0.0))
        assertEquals("7.3", SVGGenerator.num(7.30))
        assertEquals("120", SVGGenerator.num(120.0))
        val svg = ImageTracer.process(gradient(), TracingOptions(numberofcolors = 4))
        assertTrue(!svg.contains(".0 "), "trailing .0 should be stripped: $svg")
    }
}
