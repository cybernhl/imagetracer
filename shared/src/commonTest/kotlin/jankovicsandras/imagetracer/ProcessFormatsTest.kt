package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.output.OutputFormat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 一次描邊多格式輸出 + 保留中繼 SVG（Desktop UI 輸出設置的核心）。 */
class ProcessFormatsTest {

    private fun image(): ImageData {
        val w = 8; val h = 8
        val data = ByteArray(w * h * 4)
        for (y in 0 until h) for (x in 0 until w) {
            val i = (y * w + x) * 4
            val fg = x in 2..5 && y in 2..5
            data[i] = ((if (fg) 255 else 0) - 128).toByte()
            data[i + 1] = ((if (fg) 200 else 0) - 128).toByte()
            data[i + 2] = (0 - 128).toByte()
            data[i + 3] = (255 - 128).toByte()
        }
        return ImageData(w, h, data)
    }

    @Test
    fun allFormatsWithIntermediateSvg() {
        val out = ImageTracer.processFormats(
            image(), TracingOptions(),
            setOf(OutputFormat.VECTOR_DRAWABLE, OutputFormat.IMAGE_VECTOR),
            keepIntermediateSvg = true, name = "MyIcon"
        )
        assertEquals(
            setOf(OutputFormat.SVG, OutputFormat.VECTOR_DRAWABLE, OutputFormat.IMAGE_VECTOR),
            out.keys
        )
        assertTrue(out.getValue(OutputFormat.SVG).contains("<svg"))
        assertTrue(out.getValue(OutputFormat.VECTOR_DRAWABLE).contains("<vector"))
        assertTrue(out.getValue(OutputFormat.IMAGE_VECTOR).contains("MyIcon"))
    }

    @Test
    fun noIntermediateSvgWhenDisabled() {
        val out = ImageTracer.processFormats(
            image(), TracingOptions(),
            setOf(OutputFormat.VECTOR_DRAWABLE),
            keepIntermediateSvg = false
        )
        assertEquals(setOf(OutputFormat.VECTOR_DRAWABLE), out.keys)
    }
}
