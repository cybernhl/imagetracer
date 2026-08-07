package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.TracingOptions
import java.io.File
import javax.imageio.ImageIO
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if (args.isEmpty()) {
        println("Usage: java -jar ImageTracer.jar <input_file> [output_file]")
        exitProcess(1)
    }

    val inputPath = args[0]
    val outputPath = if (args.size > 1) args[1] else "$inputPath.svg"

    val inputFile = File(inputPath)
    if (!inputFile.exists()) {
        println("Error: File $inputPath not found.")
        exitProcess(1)
    }

    try {
        if (inputFile.isDirectory) {
            processDirectory(inputFile)
        } else {
            processFile(inputFile, File(outputPath))
        }
    } catch (e: Exception) {
        println("Error during processing: ${e.message}")
        e.printStackTrace()
    }
}

fun processFile(inputFile: File, outputFile: File) {
    println("Processing ${inputFile.absolutePath} ...")
    val bufferedImage = ImageIO.read(inputFile) ?: throw Exception("Failed to read image")
    val imageData = bufferedImage.toImageData()
    val options = TracingOptions()
    val svgString = ImageTracer.process(imageData, options)
    outputFile.writeText(svgString)
    println("Saved to ${outputFile.absolutePath}")
}

fun processDirectory(dir: File) {
    println("Processing directory ${dir.absolutePath} ...")
    dir.listFiles { _, name -> 
        name.lowercase().endsWith(".png") || 
        name.lowercase().endsWith(".jpg") || 
        name.lowercase().endsWith(".jpeg") 
    }?.forEach { file ->
        val outputFile = File(file.parent, "${file.name}.svg")
        processFile(file, outputFile)
    }
}
