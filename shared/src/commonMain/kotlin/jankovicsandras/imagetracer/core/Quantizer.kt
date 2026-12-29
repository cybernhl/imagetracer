package jankovicsandras.imagetracer.core

import jankovicsandras.imagetracer.core.quantize.KMeansQuantizer
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * 舊 API 相容層。實作已拆到 `core/quantize/` 各策略，
 * 新程式碼請用 [jankovicsandras.imagetracer.core.quantize.QuantizationEngine]
 * 與 [jankovicsandras.imagetracer.models.QuantizationAlgorithm]。
 */
object Quantizer {

    fun colorQuantization(
        imgd: ImageData,
        paletteIn: Array<ByteArray>?,
        options: TracingOptions
    ): IndexedImage = KMeansQuantizer.colorQuantization(imgd, paletteIn, options)
}
