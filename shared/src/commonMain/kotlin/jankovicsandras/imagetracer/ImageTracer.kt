package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.core.quantize.QuantizationEngine
import jankovicsandras.imagetracer.core.SelectiveBlur
import jankovicsandras.imagetracer.core.VectorizingEngine
import jankovicsandras.imagetracer.models.*
import jankovicsandras.imagetracer.output.SVGGenerator

object ImageTracer {

    /**
     * 自動判斷參數執行向量化。
     * 可透過 options 切換 "基礎" 或 "優化" 行為。
     */
    fun process(imgd: ImageData, options: TracingOptions = TracingOptions()): String {
        val ii = imageToTracedata(imgd, options)
        return SVGGenerator.getSvgString(ii, options)
    }

    /**
     * 核心邏輯：將點陣數據轉換為帶有向量層的 IndexedImage
     */
    fun imageToTracedata(imgd: ImageData, options: TracingOptions): IndexedImage {
        // 0. Selective Gaussian Blur (Pre-processing)
        val processedImgd = if (options.blurradius > 0) {
            SelectiveBlur.blur(imgd, options.blurradius, options.blurdelta)
        } else {
            imgd
        }

        // 1. 色彩量化（策略見 QuantizationAlgorithm，預設 K-Means 相容舊版）
        val ii = QuantizationEngine.quantize(processedImgd, options)
        
        // 2. 圖層分離
        val rawLayers = VectorizingEngine.layering(ii)
        
        // 3. 路徑掃描與追蹤 (支援優化參數)
        val layersSegments = rawLayers.map { layer ->
            val paths = VectorizingEngine.pathscan(layer, options.pathomit.toFloat())
            val internodePaths = VectorizingEngine.internodes(paths)
            internodePaths.map { path ->
                VectorizingEngine.tracePath(path, options)
            }
        }
        
        ii.layers = layersSegments
        return ii
    }
}
