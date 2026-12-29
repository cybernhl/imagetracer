package jankovicsandras.imagetracer.models

/**
 * 色彩量化策略。每種策略在 `core/quantize/` 有獨立實作，
 * 由 [jankovicsandras.imagetracer.core.quantize.QuantizationEngine] 分派。
 *
 * 選型建議：
 * - 一般用途／Logo／插畫：[MEDIAN_CUT]（快速、決定性、飽和度保留較好）
 * - 照片、品質優先：[WU] 或 [KMEANS_OKLAB]，可再開 `refineWithKMeans`（OKLab 精修）
 * - 與舊版輸出一致：[KMEANS]（原 imagetracerjava 的做法）
 * - 大圖／串流、記憶體受限：[OCTREE]
 * - 平坦色塊、要原色：[POPULARITY]
 * - 照片漸層、少色數：[NEUQUANT]（較慢）
 */
enum class QuantizationAlgorithm(val displayName: String) {
    KMEANS("K-Means (RGB)"),
    KMEANS_LAB("K-Means (CIELAB)"),
    KMEANS_OKLAB("K-Means (OKLab)"),
    MEDIAN_CUT("Median-Cut"),
    OCTREE("Octree"),
    WU("Wu Variance"),
    POPULARITY("Popularity"),
    NEUQUANT("NeuQuant (SOM)");

    companion object {
        /** 以名稱（不分大小寫，`-`／`_` 皆可）解析，找不到回傳 null。 */
        fun fromName(name: String): QuantizationAlgorithm? {
            val normalized = name.trim().uppercase().replace('-', '_').replace(' ', '_')
            return entries.firstOrNull { it.name == normalized }
                ?: when (normalized) {
                    "K_MEANS" -> KMEANS
                    "LAB", "CIELAB", "KMEANS_CIELAB" -> KMEANS_LAB
                    "OKLAB", "KMEANS_OK_LAB" -> KMEANS_OKLAB
                    "MEDIANCUT", "MMCQ" -> MEDIAN_CUT
                    "WU_VARIANCE", "XIAOLIN_WU" -> WU
                    "POPULAR", "HISTOGRAM" -> POPULARITY
                    "NEURAL", "SOM" -> NEUQUANT
                    else -> null
                }
        }
    }
}
