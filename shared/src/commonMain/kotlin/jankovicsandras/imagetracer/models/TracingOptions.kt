package jankovicsandras.imagetracer.models

data class TracingOptions(
    // --- 基礎參數 (Basic Parameters) ---
    var ltres: Float = 1.0f,
    var qtres: Float = 1.0f,
    var pathomit: Int = 8,
    
    // Color quantization
    var colorsampling: Int = 1,
    var numberofcolors: Int = 16,
    var mincolorratio: Float = 0.02f,
    var colorquantcycles: Int = 3,
    
    // SVG rendering
    var scale: Float = 1.0f,
    var roundcoords: Int = 1,
    var lcpr: Float = 0.0f,
    var qcpr: Float = 0.0f,
    var desc: Boolean = true,
    var viewbox: Boolean = false,
    var strokewidth: Float = 1.0f,        // SVG 描邊寬度（輸出單位；小圖請設 0）
    
    // Blur
    var blurradius: Float = 0.0f,
    var blurdelta: Float = 20.0f,

    // --- 量化策略 (Quantization Strategy) ---
    // 明確指定非 KMEANS 時以此為準；KMEANS 時再看舊開關 useOctree。
    var quantization: QuantizationAlgorithm = QuantizationAlgorithm.KMEANS,
    var randomSeed: Long = 42L,           // 隨機來源種子（決定性輸出）
    var refineWithKMeans: Boolean = false, // 量化後再以 OKLab Lloyd relaxation 精修 palette
    var dithering: Boolean = false,       // Floyd-Steinberg 誤差擴散指派（照片用，會碎路徑）
    var despeckle: Int = 0,               // 區域清理：小於此像素數的孤立區域改派周圍多數色（0=關）
    var optimizeCurves: Boolean = true,   // opticurve：合併相鄰 quadratic segment（誤差仍在 qtres 內）

    // --- 優化參數 (Optimization Parameters) ---
    @Deprecated("改用 quantization = QuantizationAlgorithm.OCTREE")
    var useOctree: Boolean = false,       // 舊開關：八叉樹色彩量化
    var useCIELAB: Boolean = false,       // 量化後以 CIELAB 距離重新指派
    var useCubic: Boolean = false,        // 使用三次貝塞爾曲線擬合 (Cubic Bezier)
    var cornerDetection: Boolean = false,  // 銳角偵測 (Corner Detection)
    var gapFilling: Boolean = false       // 縫隙消除 (Gap Filling)
)
