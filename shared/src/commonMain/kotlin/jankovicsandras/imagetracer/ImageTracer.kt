package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.core.ColorUtils
import jankovicsandras.imagetracer.core.quantize.QuantizationEngine
import jankovicsandras.imagetracer.core.SelectiveBlur
import jankovicsandras.imagetracer.core.VectorizingEngine
import jankovicsandras.imagetracer.models.*
import jankovicsandras.imagetracer.output.ImageVectorGenerator
import jankovicsandras.imagetracer.output.OutputFormat
import jankovicsandras.imagetracer.output.SVGGenerator
import jankovicsandras.imagetracer.output.VectorDrawableGenerator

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
     * 直接輸出 Android VectorDrawable XML（aapt2-safe，
     * fillType evenOdd 需 API 24+）。見 docs/VECTOR-DRAWABLE.md。
     */
    fun processVectorDrawable(
        imgd: ImageData,
        options: TracingOptions = TracingOptions()
    ): String {
        val ii = imageToTracedata(imgd, options)
        return VectorDrawableGenerator.getVectorDrawableString(ii, options)
    }

    /**
     * 直接輸出 Compose ImageVector Kotlin 原始碼（不經 SVG 解析）。
     * [name] 會正規化為 PascalCase 屬性名；[packageName] 為空則不寫 package。
     * 見 docs/OUTPUT-FORMATS.md。
     */
    fun processImageVector(
        imgd: ImageData,
        options: TracingOptions = TracingOptions(),
        name: String = "Icon",
        packageName: String = ""
    ): String {
        val ii = imageToTracedata(imgd, options)
        return ImageVectorGenerator.getImageVectorString(ii, options, name, packageName)
    }

    /**
     * 一次描邊、多格式輸出：只跑一次量化/追蹤，
     * 同一份 segments 產 SVG / VectorDrawable / ImageVector。
     * [keepIntermediateSvg] 為 true 且選了非 SVG 格式時，
     * 額外保留中繼 SVG 方便參照比較轉換好壞。
     */
    fun processFormats(
        imgd: ImageData,
        options: TracingOptions = TracingOptions(),
        formats: Set<OutputFormat> = setOf(OutputFormat.SVG),
        keepIntermediateSvg: Boolean = true,
        name: String = "Icon",
        packageName: String = ""
    ): Map<OutputFormat, String> {
        val effective = if (keepIntermediateSvg && formats.any { it != OutputFormat.SVG })
            formats + OutputFormat.SVG else formats
        val ii = imageToTracedata(imgd, options)
        val result = linkedMapOf<OutputFormat, String>()
        for (format in OutputFormat.entries) {
            if (format !in effective) continue
            result[format] = when (format) {
                OutputFormat.SVG -> SVGGenerator.getSvgString(ii, options)
                OutputFormat.VECTOR_DRAWABLE ->
                    VectorDrawableGenerator.getVectorDrawableString(ii, options)
                OutputFormat.IMAGE_VECTOR ->
                    ImageVectorGenerator.getImageVectorString(ii, options, name, packageName)
            }
        }
        return result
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

    /**
     * 保真度：原圖與量化結果的平均 OKLab ΔE（越小越好，0 = 無損）。
     * 用來客觀比較量化策略/參數，而非憑肉眼。
     */
    fun fidelity(imgd: ImageData, indexed: IndexedImage): Double {
        val paletteOklab = Array(indexed.palette.size) { k ->
            val c = indexed.palette[k]
            ColorUtils.rgbToOklab(c[0].toInt() + 128, c[1].toInt() + 128, c[2].toInt() + 128)
        }
        var total = 0.0
        var count = 0L
        for (y in 0 until imgd.height) {
            for (x in 0 until imgd.width) {
                val idx = indexed.array[y + 1][x + 1]
                if (idx !in paletteOklab.indices) continue
                val i = (y * imgd.width + x) * 4
                val orig = ColorUtils.rgbToOklab(
                    imgd.data[i].toInt() + 128,
                    imgd.data[i + 1].toInt() + 128,
                    imgd.data[i + 2].toInt() + 128
                )
                total += ColorUtils.colorDistanceOklab(orig, paletteOklab[idx])
                count++
            }
        }
        return if (count == 0L) 0.0 else total / count
    }
}
