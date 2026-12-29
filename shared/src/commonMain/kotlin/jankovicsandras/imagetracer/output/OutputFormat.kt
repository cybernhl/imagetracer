package jankovicsandras.imagetracer.output

/** 輸出格式。SVG 是中繼/參照格式，VD 與 ImageVector 由 segments 直接產。 */
enum class OutputFormat(val id: String, val extension: String) {
    SVG("svg", "svg"),
    VECTOR_DRAWABLE("vd", "xml"),
    IMAGE_VECTOR("kt", "kt");

    companion object {
        fun fromId(id: String): OutputFormat? = when (id.trim().lowercase()) {
            "svg" -> SVG
            "vd", "xml", "vector-drawable", "vectordrawable" -> VECTOR_DRAWABLE
            "kt", "imagevector", "image-vector", "compose" -> IMAGE_VECTOR
            else -> null
        }

        /** 解析 `--format=svg,vd,kt` 形式；未知值回傳 null。 */
        fun parseList(value: String): Set<OutputFormat>? {
            val result = linkedSetOf<OutputFormat>()
            for (part in value.split(',')) {
                if (part.isBlank()) continue
                result.add(fromId(part) ?: return null)
            }
            return result.ifEmpty { null }
        }
    }
}
