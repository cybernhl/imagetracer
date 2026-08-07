package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.test.Test
import kotlin.test.assertTrue

class ImageTracerTest {

    @Test
    fun testFullPipeline() {
        // 1. 建立一個簡單的 4x4 點陣圖數據 (RGBA 格式)
        // 這裡建立一個簡單的黑色正方形背景，中間有一個白色小方塊
        val width = 4
        val height = 4
        val data = ByteArray(width * height * 4)
        
        for (i in 0 until data.size step 4) {
            // 初始化為黑色 (-128 表示 0, 127 表示 255)
            data[i] = -128     // R
            data[i+1] = -128   // G
            data[i+2] = -128   // B
            data[i+3] = 127    // A
        }
        
        // 在中間設定 2x2 的白色區域
        for (y in 1..2) {
            for (x in 1..2) {
                val idx = (y * width + x) * 4
                data[idx] = 127
                data[idx+1] = 127
                data[idx+2] = 127
            }
        }

        val imgd = ImageData(width, height, data)
        val options = TracingOptions(
            numberofcolors = 2,
            pathomit = 1,
            useCubic = true,
            gapFilling = true
        )

        // 2. 執行向量化流水線
        val svgString = ImageTracer.process(imgd, options)

        // 3. 驗證結果
        println("Generated SVG:\n$svgString")
        
        assertTrue(svgString.contains("<svg"), "SVG 應該包含 <svg> 標籤")
        assertTrue(svgString.contains("<path"), "SVG 應該包含 <path> 標籤")
        assertTrue(svgString.contains("fill=\"rgb(255,255,255)\""), "應該識別出白色區域")
    }
}
