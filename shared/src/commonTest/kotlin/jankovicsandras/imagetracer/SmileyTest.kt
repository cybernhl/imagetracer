package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * README 的 12x12 smiley（黑底黃臉，僅兩色）。
 * 預設參數在小圖上輸出差的原因與 smallIcon preset 的效果，
 * 用測試固定下來，避免退化。
 */
class SmileyTest {

    private fun smiley(): ImageData {
        val rows = listOf(
            "............",
            "....####....",
            "...######...",
            "..########..",
            ".##..##..##.",
            ".##..##..##.",
            ".##########.",
            ".##.####.##.",
            "..##....##..",
            "...######...",
            "....####....",
            "............"
        )
        val w = 12
        val h = 12
        val data = ByteArray(w * h * 4)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val yellow = rows[y][x] == '#'
                val i = (y * w + x) * 4
                data[i] = ((if (yellow) 255 else 0) - 128).toByte()
                data[i + 1] = ((if (yellow) 255 else 0) - 128).toByte()
                data[i + 2] = (0 - 128).toByte()
                data[i + 3] = 127
            }
        }
        return ImageData(w, h, data)
    }

    @Test
    fun smallIconPresetProducesSmoothCurves() {
        val svg = ImageTracer.process(smiley(), TracingPresets.smallIcon())
        val quadratic = svg.count { it == 'Q' }
        assertTrue(svg.contains("<path"), "missing path")
        assertTrue(quadratic >= 8, "expected smooth quadratic segments, got $quadratic")
        assertTrue(
            svg.contains("stroke-width=\"0.0\""),
            "small icon must not have fat stroke: $svg"
        )
        // scale 10 -> 120x120 canvas
        assertTrue(svg.contains("width=\"120\""), "expected scaled canvas: $svg")
    }

    @Test
    fun defaultOptionsHaveFatStrokeOnSmallImage() {
        // 記錄問題本質：預設 stroke-width=1 在 12px 圖上佔 1/12 寬
        val svg = ImageTracer.process(smiley(), TracingOptions())
        assertTrue(svg.contains("stroke-width=\"1.0\""))
    }
}
