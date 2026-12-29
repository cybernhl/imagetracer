package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets
import jankovicsandras.imagetracer.output.SVGGenerator
import jankovicsandras.imagetracer.output.VectorDrawableGenerator
import java.io.File
import javax.imageio.ImageIO
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val positional = args.filter { !it.startsWith("--") }
    val flags = args.filter { it.startsWith("--") }
    if (positional.isEmpty()) {
        println(
            "Usage: java -jar ImageTracer.jar <input_file|dir> [output_file] " +
                "[--algorithm=kmeans|kmeans_lab|kmeans_oklab|median_cut|octree|wu|popularity|neuquant] " +
                "[--colors=N] [--refine] [--dither] [--seed=N] " +
                "[--preset=default|small-icon|curvy|detailed|sharp|smoothed|posterized] " +
                "[--ltres=F] [--qtres=F] [--pathomit=N] [--scale=F] [--strokewidth=F] " +
                "[--despeckle=N] [--corner-detection] [--no-optimize-curves] " +
                "[--format=svg|vd]"
        )
        exitProcess(1)
    }
    cliOptions = parseOptions(flags)

    val inputPath = positional[0]
    val defaultExt = if (cliFormat == "vd") "xml" else "svg"
    val outputPath = if (positional.size > 1) positional[1] else "$inputPath.$defaultExt"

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
    val traced = ImageTracer.imageToTracedata(imageData, cliOptions)
    val svgString = if (cliFormat == "vd") {
        VectorDrawableGenerator.getVectorDrawableString(traced, cliOptions)
    } else {
        SVGGenerator.getSvgString(traced, cliOptions)
    }
    outputFile.writeText(svgString)
    val deltaE = ImageTracer.fidelity(imageData, traced)
    println("Saved to ${outputFile.absolutePath} (${svgString.length} bytes, mean OKLab dE=${"%.4f".format(deltaE)})")
}

fun processDirectory(dir: File) {
    println("Processing directory ${dir.absolutePath} ...")
    dir.listFiles { _, name -> 
        name.lowercase().endsWith(".png") || 
        name.lowercase().endsWith(".jpg") || 
        name.lowercase().endsWith(".jpeg") 
    }?.forEach { file ->
        val ext = if (cliFormat == "vd") "xml" else "svg"
        val outputFile = File(file.parent, "${file.name}.$ext")
        processFile(file, outputFile)
    }
}


private var cliOptions: TracingOptions = TracingOptions()
private var cliFormat: String = "svg"

private fun parseOptions(flags: List<String>): TracingOptions {
    var options = TracingOptions()
    for (flag in flags) {
        val name = flag.removePrefix("--").substringBefore("=")
        val value = flag.substringAfter("=", "")
        options = when (name) {
            "preset" -> TracingPresets.byName(value) ?: run {
                println("Unknown preset: $value (known: ${TracingPresets.names})")
                exitProcess(2)
            }
            "ltres" -> options.copy(ltres = value.toFloatOrNull() ?: options.ltres)
            "qtres" -> options.copy(qtres = value.toFloatOrNull() ?: options.qtres)
            "pathomit" -> options.copy(pathomit = value.toIntOrNull() ?: options.pathomit)
            "scale" -> options.copy(scale = value.toFloatOrNull() ?: options.scale)
            "strokewidth" -> options.copy(
                strokewidth = value.toFloatOrNull() ?: options.strokewidth
            )
            "algorithm" -> {
                val algorithm = QuantizationAlgorithm.fromName(value)
                    ?: run {
                        println("Unknown algorithm: $value")
                        exitProcess(2)
                    }
                options.copy(quantization = algorithm)
            }
            "colors" -> options.copy(numberofcolors = value.toIntOrNull() ?: options.numberofcolors)
            "seed" -> options.copy(randomSeed = value.toLongOrNull() ?: options.randomSeed)
            "refine" -> options.copy(refineWithKMeans = true)
            "dither" -> options.copy(dithering = true)
            "cubic" -> options.copy(useCubic = true)
            "gap-filling" -> options.copy(gapFilling = true)
            "despeckle" -> options.copy(despeckle = value.toIntOrNull() ?: options.despeckle)
            "corner-detection" -> options.copy(cornerDetection = true)
            "no-optimize-curves" -> options.copy(optimizeCurves = false)
            "format" -> {
                if (value != "svg" && value != "vd") {
                    println("Unknown format: $value (svg|vd)")
                    exitProcess(2)
                }
                cliFormat = value
                options
            }
            else -> {
                println("Unknown flag: $flag")
                exitProcess(2)
            }
        }
    }
    return options
}
