package jankovicsandras.imagetracer.output

/**
 * 輸出命名規則。
 *
 * - Android res/drawable 與 CMP composeResources/drawable 的檔名
 *   都是 snake_case（小寫 a-z、0-9、底線）；`-` 只出現在
 *   qualifier 資料夾名（如 drawable-night、values-zh-rTW），
 *   不可出現在資源檔名本身。
 * - Compose ImageVector 屬性名用 PascalCase。
 */
object OutputNaming {

    /** Android res 資源名：`my-icon.png` -> `my_icon`，數字開頭加 `ic_`。 */
    fun androidResourceName(fileName: String): String {
        val base = stripExtension(fileName).lowercase()
        val cleaned = buildString {
            for (c in base) {
                append(if (c in 'a'..'z' || c in '0'..'9' || c == '_') c else '_')
            }
        }.replace(Regex("_+"), "_").trim('_')
        return when {
            cleaned.isEmpty() -> "ic_image"
            cleaned[0] in '0'..'9' -> "ic_$cleaned"
            else -> cleaned
        }
    }

    /**
     * CMP composeResources 資源名：規則與 Android res 相同
     * （snake_case；`-` 只用於 qualifier 資料夾）。
     */
    fun composeResourceName(fileName: String): String = androidResourceName(fileName)

    /** ImageVector 屬性名：`my-icon.png` -> `MyIcon`，數字開頭加 `Icon`。 */
    fun imageVectorName(fileName: String): String {
        val parts = stripExtension(fileName)
            .split(Regex("[^A-Za-z0-9]+"))
            .filter { it.isNotEmpty() }
        val name = parts.joinToString("") { part ->
            part[0].uppercaseChar() + part.substring(1)
        }
        return when {
            name.isEmpty() -> "IconImage"
            name[0] in '0'..'9' -> "Icon$name"
            else -> name
        }
    }

    private fun stripExtension(fileName: String): String {
        val name = fileName.substringAfterLast('/').substringAfterLast('\\')
        val dot = name.lastIndexOf('.')
        return if (dot > 0) name.substring(0, dot) else name
    }
}
