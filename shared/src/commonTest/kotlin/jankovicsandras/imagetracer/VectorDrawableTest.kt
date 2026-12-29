package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.models.TracingPresets
import kotlin.test.Test
import kotlin.test.assertTrue

/** VectorDrawable 輸出必須 aapt2-safe（AS 預覽寬容、aapt2 嚴格）。 */
class VectorDrawableTest {

    private fun smileyLike(): ImageData {
        val w = 24
        val h = 24
        val data = ByteArray(w * h * 4)
        for (y in 0 until h) for (x in 0 until w) {
            val inside = (x - 12) * (x - 12) + (y - 12) * (y - 12) < 100
            val i = (y * w + x) * 4
            data[i] = ((if (inside) 255 else 0) - 128).toByte()
            data[i + 1] = ((if (inside) 220 else 0) - 128).toByte()
            data[i + 2] = (0 - 128).toByte()
            data[i + 3] = 127
        }
        return ImageData(w, h, data)
    }

    @Test
    fun vectorDrawableIsAapt2Safe() {
        val vd = ImageTracer.processVectorDrawable(
            smileyLike(), TracingPresets.smallIcon()
        )
        assertTrue(vd.contains("<vector"), vd)
        assertTrue(vd.contains("xmlns:android="), vd)
        assertTrue(vd.contains("android:viewportWidth=\"240\""), vd) // scale 10
        assertTrue(vd.contains("android:fillType=\"evenOdd\""), vd)
        assertTrue(vd.contains("android:pathData=\"M"), vd)
        // 顏色只能 hex，不能 rgb()
        assertTrue(!vd.contains("rgb("), vd)
        assertTrue(Regex("#[0-9A-F]{8}").containsMatchIn(vd), vd)
        // 無 SVG 專屬東西
        assertTrue(!vd.contains("desc="), vd)
        assertTrue(!vd.contains("fill-rule"), vd)
        assertTrue(!vd.contains("<svg"), vd)
        // 每個 path 內屬性不重複（aapt2 直接拒重複屬性）
        for (pathTag in vd.split("<path").drop(1)) {
            val attrs = Regex("android:(\\w+)=").findAll(pathTag.substringBefore("/>"))
                .map { it.groupValues[1] }.toList()
            assertTrue(attrs.size == attrs.toSet().size, "duplicate attrs: $attrs in $vd")
        }
    }

    @Test
    fun strokeOptionsMapToVectorDrawable() {
        val vd = ImageTracer.processVectorDrawable(
            smileyLike(),
            TracingOptions(strokewidth = 1.0f, gapFilling = true, numberofcolors = 4)
        )
        assertTrue(vd.contains("android:strokeColor=\"#"), vd)
        assertTrue(vd.contains("android:strokeWidth=\"1\""), vd)
        assertTrue(vd.contains("android:strokeLineJoin=\"round\""), vd)
        assertTrue(vd.contains("android:strokeLineCap=\"round\""), vd)
    }
}
