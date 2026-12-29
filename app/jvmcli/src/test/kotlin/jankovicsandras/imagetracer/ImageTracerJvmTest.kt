package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import kotlin.test.assertTrue

/**
 * 合成圖測試（取代舊版寫死本機路徑的測試，CI 上也要真的跑）。
 */
class ImageTracerJvmTest {

    private fun syntheticImage(): BufferedImage {
        val image = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.color = Color(30, 60, 180)
        g.fillRect(0, 0, 64, 64)
        g.color = Color(240, 200, 40)
        g.fillOval(12, 12, 40, 40)
        g.color = Color(220, 40, 40)
        g.fillRect(28, 28, 10, 10)
        g.dispose()
        return image
    }

    @Test
    fun testAllAlgorithmsProduceSvg() {
        val imageData = syntheticImage().toImageData()
        for (algorithm in QuantizationAlgorithm.entries) {
            val options = TracingOptions(
                quantization = algorithm,
                numberofcolors = 8,
                pathomit = 4
            )
            val svg = ImageTracer.process(imageData, options)
            assertTrue(svg.contains("<svg"), "$algorithm: missing <svg>")
            assertTrue(svg.contains("<path"), "$algorithm: missing <path>")
        }
    }

    @Test
    fun testLegacyOctreeLabOptionsStillWork() {
        val imageData = syntheticImage().toImageData()
        @Suppress("DEPRECATION")
        val options = TracingOptions(
            useOctree = true,
            useCIELAB = true,
            useCubic = true,
            gapFilling = true,
            numberofcolors = 16
        )
        val svg = ImageTracer.process(imageData, options)
        assertTrue(svg.contains("<path"))
    }
}
