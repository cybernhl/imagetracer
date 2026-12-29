package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions

/**
 * 單一色彩量化策略。實作只負責「選 palette + 把像素指派到 palette」，
 * 前處理（blur）與後處理（dithering、精修、中值濾波）由
 * [QuantizationEngine] 統一處理，策略之間不互相依賴。
 */
interface ColorQuantizer {
    fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage
}
