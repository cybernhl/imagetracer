package jankovicsandras.imagetracer

import org.junit.Test
import java.io.File
import jankovicsandras.imagetracer.models.TracingOptions
import javax.imageio.ImageIO

class ImageTracerJvmTest {

    private val optimizedOptions = TracingOptions(
        useOctree = true,
        useCIELAB = true,
        useCubic = true,
        gapFilling = true,
        numberofcolors = 32, // 對於一般圖片使用較多色彩以保留細節
        ltres = 1.0f,
        qtres = 1.0f,
        pathomit = 8,
        blurradius = 0f
    )

    @Test
    fun testBatchProcessing() {
        val rootPath = "/Users/neo.chang/Documents/AndroidStudioProjects/Imagetracer/imagetracerjava"
        
        // 1. 處理 panda.png
        processSingleFile(File(rootPath, "panda.png"), File(rootPath, "panda_optimized.svg"))

        // 2. 處理 smiley.png
        processSingleFile(File(rootPath, "smiley.png"), File(rootPath, "smiley_optimized.svg"))

        // 3. 處理 testimages 目錄
        val testImagesDir = File(rootPath, "testimages")
        if (testImagesDir.exists() && testImagesDir.isDirectory) {
            testImagesDir.listFiles { file -> file.extension.lowercase() == "png" }?.forEach { pngFile ->
                val outputFile = File(testImagesDir, "${pngFile.nameWithoutExtension}_kotlin.svg")
                processSingleFile(pngFile, outputFile)
            }
        }
    }

    private fun processSingleFile(inputFile: File, outputFile: File) {
        if (!inputFile.exists()) {
            println("File not found: ${inputFile.absolutePath}")
            return
        }
        println("Processing: ${inputFile.name} -> ${outputFile.name}")
        try {
            val bufferedImage = ImageIO.read(inputFile)
            val imageData = bufferedImage.toImageData()
            val svgString = ImageTracer.process(imageData, optimizedOptions)
            outputFile.writeText(svgString)
        } catch (e: Exception) {
            println("Error processing ${inputFile.name}: ${e.message}")
        }
    }

    @Test
    fun testProcessedIconLegacy() {
        // 保留原有的 processed_icon 測試以確保不退化
        val jpgPath = "/Users/neo.chang/Documents/AndroidStudioProjects/Imagetracer/docs/6305045620581929525.jpg"
        val outputSvg = "/Users/neo.chang/Documents/AndroidStudioProjects/Imagetracer/docs/processed_icon.svg"
        val inputFile = File(jpgPath)
        if (inputFile.exists()) {
            val bufferedImage = ImageIO.read(inputFile)
            val imageData = bufferedImage.toImageData()
            val options = TracingOptions(
                useOctree = true, useCIELAB = true, useCubic = true, gapFilling = true,
                numberofcolors = 2, ltres = 1.0f, qtres = 1.0f, pathomit = 128, blurradius = 0f
            )
            File(outputSvg).writeText(ImageTracer.process(imageData, options))
        }
    }
}
