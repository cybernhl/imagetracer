package jankovicsandras.imagetracer.core

import jankovicsandras.imagetracer.core.quantize.QuantizationEngine
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * 舊 API 相容層。量化策略已拆到 `core/quantize/`，
 * 由 [QuantizationEngine] 依 [TracingOptions.quantization]
 * （與舊開關 useOctree/useCIELAB）分派。
 */
object AdvancedQuantizer {

    fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage =
        QuantizationEngine.quantize(imgd, options)
}
