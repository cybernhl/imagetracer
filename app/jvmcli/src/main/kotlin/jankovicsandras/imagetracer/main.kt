package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets
import jankovicsandras.imagetracer.output.ImageVectorGenerator
import jankovicsandras.imagetracer.output.OutputFormat
import jankovicsandras.imagetracer.output.OutputNaming
import jankovicsandras.imagetracer.output.SVGGenerator
import jankovicsandras.imagetracer.output.VectorDrawableGenerator
import java.io.File
import javax.imageio.ImageIO
import kotlin.system.exitProcess

private val imageExtensions = setOf("png", "jpg", "jpeg", "gif", "bmp")

fun main(args: Array<String>) {
    val positional = args.filter { !it.startsWith("--") }
    val flags = args.filter { it.startsWith("--") }
    if (positional.isEmpty()) {
        println(
            "Usage: java -jar ImageTracer.jar <input...> [output_file] " +
                "[--format=svg,vd,kt] [--out-dir=<path>] [--package=<pkg>] " +
                "[--keep-svg|--no-keep-svg] " +
                "[--algorithm=kmeans|kmeans_lab|kmeans_oklab|median_cut|octree|wu|popularity|neuquant] " +
                "[--colors=N] [--refine] [--dither] [--seed=N] " +
                "[--preset=default|small-icon|curvy|detailed|sharp|smoothed|posterized] " +
                "[--ltres=F] [--qtres=F] [--pathomit=N] [--scale=F] [--strokewidth=F] " +
                "[--despeckle=N] [--corner-detection] [--no-optimize-curves]"
        )
        exitProcess(1)
    }
    cliOptions = parseOptions(flags)

    // 舊式單檔用法：input output.svg（第二個參數是輸出檔）。
    // 多選/目錄/--out-dir 時，所有 positional 都是輸入來源。
    val explicitOutput = if (
        cliOutDir == null && positional.size == 2 &&
        positional[1].substringAfterLast('.', "").lowercase() in setOf("svg", "xml", "kt") &&
        !File(positional[1]).isDirectory
    ) {
        File(positional[1])
    } else {
        null
    }
    val inputPaths = if (explicitOutput != null) listOf(positional[0]) else positional

    val inputs = mutableListOf<File>()
    for (path in inputPaths) {
        val file = File(path)
        when {
            !file.exists() -> {
                println("Error: File $path not found.")
                exitProcess(1)
            }
            file.isDirectory -> inputs.addAll(
                file.listFiles { f ->
                    f.isFile && f.extension.lowercase() in imageExtensions
                }?.sortedBy { it.name }.orEmpty()
            )
            else -> inputs.add(file)
        }
    }
    if (inputs.isEmpty()) {
        println("Error: no input images found.")
        exitProcess(1)
    }

    var failures = 0
    for (input in inputs) {
        try {
            processFile(input, explicitOutput)
        } catch (e: Exception) {
            failures++
            println("Error processing ${input.path}: ${e.message}")
            e.printStackTrace()
        }
    }
    if (failures > 0) exitProcess(1)
}

fun processFile(inputFile: File, explicitOutput: File? = null) {
    println("Processing ${inputFile.absolutePath} ...")
    val bufferedImage = ImageIO.read(inputFile) ?: throw Exception("Failed to read image")
    val imageData = bufferedImage.toImageData()
    val traced = ImageTracer.imageToTracedata(imageData, cliOptions)

    // 保留中繼 SVG：選 vd/kt 時預設同時輸出 .svg 供參照。
    // 舊式明確輸出檔用法只寫指定檔案，不額外產出。
    val formats = cliFormats.toMutableSet()
    if (explicitOutput == null && cliKeepSvg) {
        formats.add(OutputFormat.SVG)
    }

    val outDir = cliOutDir ?: inputFile.absoluteFile.parentFile
    outDir.mkdirs()

    for (format in formats.sortedBy { it.ordinal }) {
        val content = when (format) {
            OutputFormat.SVG -> SVGGenerator.getSvgString(traced, cliOptions)
            OutputFormat.VECTOR_DRAWABLE ->
                VectorDrawableGenerator.getVectorDrawableString(traced, cliOptions)
            OutputFormat.IMAGE_VECTOR -> ImageVectorGenerator.getImageVectorString(
                traced, cliOptions, inputFile.name, cliPackage
            )
        }
        val outputFile = explicitOutput ?: File(
            outDir,
            when (format) {
                OutputFormat.IMAGE_VECTOR ->
                    OutputNaming.imageVectorName(inputFile.name) + ".kt"
                else ->
                    OutputNaming.androidResourceName(inputFile.name) +
                        "." + format.extension
            }
        )
        outputFile.parentFile?.mkdirs()
        outputFile.writeText(content)
        println("Saved to ${outputFile.absolutePath} (${content.length} bytes, format=${format.id})")
    }
    val deltaE = ImageTracer.fidelity(imageData, traced)
    println("  mean OKLab dE=${"%.4f".format(deltaE)}")
}

private var cliOptions: TracingOptions = TracingOptions()
private var cliFormats: Set<OutputFormat> = setOf(OutputFormat.SVG)
private var cliOutDir: File? = null
private var cliPackage: String = "jankovicsandras.imagetracer.generated"
private var cliKeepSvg: Boolean = true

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
                cliFormats = OutputFormat.parseList(value) ?: run {
                    println("Unknown format: $value (svg,vd,kt comma-separated)")
                    exitProcess(2)
                }
                options
            }
            "out-dir" -> {
                if (value.isBlank()) {
                    println("--out-dir requires a path")
                    exitProcess(2)
                }
                cliOutDir = File(value)
                options
            }
            "package" -> {
                cliPackage = value
                options
            }
            "keep-svg" -> {
                cliKeepSvg = true
                options
            }
            "no-keep-svg" -> {
                cliKeepSvg = false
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
