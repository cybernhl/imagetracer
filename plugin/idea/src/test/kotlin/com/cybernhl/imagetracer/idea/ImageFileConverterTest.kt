package com.cybernhl.imagetracer.idea

import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ImageFileConverterTest {

    @Test
    fun supportedExtensions() {
        assertTrue(ImageFileConverter.isSupported("icon.PNG"))
        assertTrue(ImageFileConverter.isSupported("photo.jpg"))
        assertFalse(ImageFileConverter.isSupported("icon.svg"))
        assertFalse(ImageFileConverter.isSupported("README.md"))
    }

    @Test
    fun convertProducesSvg() {
        val image = BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.color = Color(20, 80, 200)
        g.fillRect(0, 0, 32, 32)
        g.color = Color(250, 210, 30)
        g.fillOval(6, 6, 20, 20)
        g.dispose()

        val svg = ImageFileConverter.convert(
            image,
            TracingOptions(
                quantization = QuantizationAlgorithm.MEDIAN_CUT,
                numberofcolors = 4
            )
        )
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("<path"))
    }
}
