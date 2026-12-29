package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.core.quantize.QuantizationEngine
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuantizationTest {

    /** 32x32：四個色塊 + 漸層帶，channel 以 unsigned-128 編碼。 */
    private fun synthetic(): ImageData {
        val w = 32
        val h = 32
        val data = ByteArray(w * h * 4)
        fun set(x: Int, y: Int, r: Int, g: Int, b: Int) {
            val i = (y * w + x) * 4
            data[i] = (r - 128).toByte()
            data[i + 1] = (g - 128).toByte()
            data[i + 2] = (b - 128).toByte()
            data[i + 3] = 127
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                when {
                    y >= 24 -> set(x, y, x * 8, 255 - x * 8, 128) // 漸層
                    x < 16 && y < 16 -> set(x, y, 200, 30, 30)
                    x >= 16 && y < 16 -> set(x, y, 30, 200, 30)
                    x < 16 -> set(x, y, 30, 30, 200)
                    else -> set(x, y, 240, 220, 40)
                }
            }
        }
        return ImageData(w, h, data)
    }

    @Test
    fun allAlgorithmsRespectPaletteSizeAndAssignEveryPixel() {
        val imgd = synthetic()
        for (algorithm in QuantizationAlgorithm.entries) {
            val options = TracingOptions(quantization = algorithm, numberofcolors = 8)
            val result = QuantizationEngine.quantize(imgd, options)
            assertTrue(
                result.palette.size in 1..8,
                "$algorithm palette size ${result.palette.size}"
            )
            for (y in 1..imgd.height) {
                for (x in 1..imgd.width) {
                    val idx = result.array[y][x]
                    assertTrue(
                        idx in result.palette.indices,
                        "$algorithm unassigned pixel at $x,$y: $idx"
                    )
                }
            }
        }
    }

    @Test
    fun deterministicAlgorithmsAreReproducible() {
        val imgd = synthetic()
        for (algorithm in QuantizationAlgorithm.entries) {
            val options = TracingOptions(quantization = algorithm, numberofcolors = 8)
            val first = QuantizationEngine.quantize(imgd, options)
            val second = QuantizationEngine.quantize(imgd, options)
            assertEquals(
                first.palette.map { it.toList() },
                second.palette.map { it.toList() },
                "$algorithm palette not deterministic"
            )
        }
    }

    @Test
    fun exactColorsArePreservedWhenPaletteIsLargeEnough() {
        // 4 色圖、palette 4：median-cut / popularity / wu 應還原原色
        val w = 16
        val h = 16
        val data = ByteArray(w * h * 4)
        val colors = listOf(
            Triple(255, 0, 0), Triple(0, 255, 0),
            Triple(0, 0, 255), Triple(255, 255, 255)
        )
        for (y in 0 until h) {
            for (x in 0 until w) {
                val (r, g, b) = colors[(y / 8) * 2 + (x / 8)]
                val i = (y * w + x) * 4
                data[i] = (r - 128).toByte()
                data[i + 1] = (g - 128).toByte()
                data[i + 2] = (b - 128).toByte()
                data[i + 3] = 127
            }
        }
        val imgd = ImageData(w, h, data)
        for (algorithm in listOf(
            QuantizationAlgorithm.MEDIAN_CUT,
            QuantizationAlgorithm.POPULARITY,
            QuantizationAlgorithm.WU,
            QuantizationAlgorithm.OCTREE
        )) {
            val result = QuantizationEngine.quantize(
                imgd, TracingOptions(quantization = algorithm, numberofcolors = 4)
            )
            val paletteRgb = result.palette.map {
                Triple(it[0].toInt() + 128, it[1].toInt() + 128, it[2].toInt() + 128)
            }.toSet()
            assertEquals(colors.toSet(), paletteRgb, "$algorithm palette")
        }
    }

    @Test
    fun refineAndDitheringProduceValidIndex() {
        val imgd = synthetic()
        val options = TracingOptions(
            quantization = QuantizationAlgorithm.WU,
            numberofcolors = 8,
            refineWithKMeans = true,
            dithering = true
        )
        val result = QuantizationEngine.quantize(imgd, options)
        assertTrue(result.palette.isNotEmpty())
        val svg = ImageTracer.process(imgd, options.copy(pathomit = 2))
        assertTrue(svg.contains("<path"))
    }

    @Test
    fun algorithmNameParsing() {
        assertEquals(
            QuantizationAlgorithm.MEDIAN_CUT,
            QuantizationAlgorithm.fromName("median-cut")
        )
        assertEquals(QuantizationAlgorithm.WU, QuantizationAlgorithm.fromName("wu"))
        assertEquals(null, QuantizationAlgorithm.fromName("nope"))
    }
}
