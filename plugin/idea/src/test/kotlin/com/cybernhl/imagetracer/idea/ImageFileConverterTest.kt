package com.cybernhl.imagetracer.idea

import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.output.OutputFormat
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.assertEquals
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

    @Test
    fun convertFileMultiFormatWithNamingAndKeepSvg() {
        val dir = Files.createTempDirectory("imagetracer-test").toFile()
        val input = File(dir, "my-icon.png")
        val image = BufferedImage(24, 24, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.color = Color(20, 80, 200)
        g.fillRect(0, 0, 24, 24)
        g.color = Color(250, 210, 30)
        g.fillOval(4, 4, 16, 16)
        g.dispose()
        ImageIO.write(image, "png", input)

        val outDir = File(dir, "out")
        val outputs = ImageFileConverter.convertFile(
            input,
            TracingOptions(numberofcolors = 4),
            setOf(OutputFormat.VECTOR_DRAWABLE, OutputFormat.IMAGE_VECTOR),
            outDir = outDir,
            keepSvg = true,
            packageName = "com.example.icons"
        )
        assertEquals(
            listOf("MyIcon.kt", "my_icon.svg", "my_icon.xml"),
            outputs.map { it.name }.sorted()
        )
        assertTrue(outputs.all { it.exists() && it.length() > 0 })
        assertTrue(File(outDir, "MyIcon.kt").readText().contains("public val MyIcon"))
    }
}
