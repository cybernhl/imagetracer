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
    
    // Blur
    var blurradius: Float = 0.0f,
    var blurdelta: Float = 20.0f,

    // --- 優化參數 (Optimization Parameters) ---
    var useOctree: Boolean = false,       // 使用八叉樹色彩量化 (Octree Quantization)
    var useCIELAB: Boolean = false,       // 使用感知色彩空間 (CIELAB)
    var useCubic: Boolean = false,        // 使用三次貝塞爾曲線擬合 (Cubic Bezier)
    var cornerDetection: Boolean = false,  // 銳角偵測 (Corner Detection)
    var gapFilling: Boolean = false       // 縫隙消除 (Gap Filling)
)
