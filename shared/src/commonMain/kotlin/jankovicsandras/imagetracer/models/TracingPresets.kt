package jankovicsandras.imagetracer.models

/**
 * 參數預設組。預設值（ltres/qtres=1、pathomit=8、stroke-width=1）
 * 是為一般尺寸圖片設計的；用在 12x12 這種小圖上，誤差門檻與
 * 描邊寬度相對圖面巨大，輸出會又鈍又糊——README 的 smiley
 * 平滑結果需要 [smallIcon] 這組參數（原 JS 範例即用
 * ltres 0.1、scale 10）。
 */
object TracingPresets {

    /** 小圖示（≤64px）：低誤差門檻、不丟小路徑、放大輸出、無描邊。 */
    fun smallIcon(): TracingOptions = TracingOptions(
        ltres = 0.1f,
        qtres = 0.1f,
        pathomit = 0,
        numberofcolors = 16,
        scale = 10.0f,
        strokewidth = 0.0f,
        quantization = QuantizationAlgorithm.MEDIAN_CUT,
        cornerDetection = true
    )

    /** 曲線優先：更低門檻，路徑更貼合邊緣。 */
    fun curvy(): TracingOptions = TracingOptions(
        ltres = 0.01f,
        qtres = 0.01f,
        pathomit = 4,
        quantization = QuantizationAlgorithm.MEDIAN_CUT
    )

    /** 細節優先：多色、不丟路徑、座標保留兩位小數。 */
    fun detailed(): TracingOptions = TracingOptions(
        ltres = 0.5f,
        qtres = 0.5f,
        pathomit = 0,
        numberofcolors = 64,
        roundcoords = 2,
        quantization = QuantizationAlgorithm.WU,
        refineWithKMeans = true
    )

    /** 銳利邊緣：直線門檻低、曲線門檻更低，適合 Logo。 */
    fun sharp(): TracingOptions = TracingOptions(
        ltres = 0.1f,
        qtres = 0.01f,
        pathomit = 4,
        quantization = QuantizationAlgorithm.MEDIAN_CUT,
        cornerDetection = true,
        despeckle = 2
    )

    /** 平滑：先 selective blur 再描邊，適合照片海報化。 */
    fun smoothed(): TracingOptions = TracingOptions(
        blurradius = 5.0f,
        blurdelta = 64.0f,
        roundcoords = 0,
        quantization = QuantizationAlgorithm.WU,
        despeckle = 8
    )

    /** 海報化：少色 + Wu 量化 + OKLab 精修 + 區域清理。 */
    fun posterized(): TracingOptions = TracingOptions(
        numberofcolors = 8,
        quantization = QuantizationAlgorithm.WU,
        refineWithKMeans = true,
        despeckle = 4
    )

    fun byName(name: String): TracingOptions? =
        when (name.trim().lowercase().replace('_', '-')) {
            "small-icon", "smallicon", "icon" -> smallIcon()
            "curvy" -> curvy()
            "detailed" -> detailed()
            "sharp" -> sharp()
            "smoothed" -> smoothed()
            "posterized" -> posterized()
            "default" -> TracingOptions()
            else -> null
        }

    val names: List<String> = listOf(
        "default", "small-icon", "curvy", "detailed",
        "sharp", "smoothed", "posterized"
    )
}
