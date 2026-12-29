@file:OptIn(ExperimentalJsExport::class)

package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.QuantizationAlgorithm
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

/**
 * JavaScript / TypeScript / Deno 出口（ESM）。
 *
 * 與 marmooo 版的差異：這裡是 Kotlin Multiplatform 核心的 JS target，
 * 同一份演算法同時跑 Android/JVM/iOS/Web；量化策略名稱與其他平台一致。
 *
 * ```js
 * import { traceRgbaToSvg, quantizationAlgorithms } from "./imagetracer.mjs";
 * const svg = traceRgbaToSvg(width, height, rgbaInt32Array, 16, "median_cut", false);
 * ```
 */
@JsExport
fun traceRgbaToSvg(
    width: Int,
    height: Int,
    rgba: IntArray,
    numberOfColors: Int,
    algorithm: String,
    refineWithKMeans: Boolean
): String {
    require(width > 0 && height > 0) { "width/height must be positive" }
    require(rgba.size >= width * height * 4) { "rgba must hold width*height*4 values" }
    val data = ByteArray(width * height * 4)
    for (i in data.indices) {
        data[i] = (rgba[i].coerceIn(0, 255) - 128).toByte()
    }
    val options = TracingOptions(
        quantization = QuantizationAlgorithm.fromName(algorithm)
            ?: QuantizationAlgorithm.MEDIAN_CUT,
        numberofcolors = numberOfColors.coerceAtLeast(1),
        refineWithKMeans = refineWithKMeans
    )
    return ImageTracer.process(ImageData(width, height, data), options)
}

/** 可用演算法名稱（逗號分隔，與 CLI --algorithm 相同）。 */
@JsExport
fun quantizationAlgorithms(): String =
    QuantizationAlgorithm.entries.joinToString(",") { it.name.lowercase() }
