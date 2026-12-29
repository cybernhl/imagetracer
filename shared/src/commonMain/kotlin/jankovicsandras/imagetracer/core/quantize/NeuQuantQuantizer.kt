package jankovicsandras.imagetracer.core.quantize

import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.TracingOptions
import kotlin.math.abs
import kotlin.math.exp
import kotlin.random.Random

/**
 * NeuQuant 系的 Kohonen self-organizing map 量化（Dekker 1994 的方法，
 * 本實作為簡化自寫版，未複製原程式碼）。
 *
 * 神經元以 Median-Cut palette 為初始值，用決定性取樣（固定 stride +
 * [TracingOptions.randomSeed]）訓練；學習率與鄰域半徑隨時間衰減，
 * 並以 frequency/bias 機制避免神經元長期不被選中。照片漸層、
 * 少色數時品質好，但比其他策略慢。
 */
object NeuQuantQuantizer : ColorQuantizer {

    override fun quantize(imgd: ImageData, options: TracingOptions): IndexedImage {
        val k = options.numberofcolors.coerceAtLeast(1)
        val seedPalette = MedianCutQuantizer.palette(imgd, k)
        val neurons = Array(seedPalette.size) { i ->
            val c = PaletteAssigner.decode(seedPalette[i])
            doubleArrayOf(c[0].toDouble(), c[1].toDouble(), c[2].toDouble(), c[3].toDouble())
        }
        if (neurons.size <= 1) {
            return PaletteAssigner.assignNearestRgb(imgd, seedPalette)
        }

        val random = Random(options.randomSeed)
        val pixels = imgd.width * imgd.height
        // 訓練樣本上限，避免大圖拖慢；stride 取樣保留空間分布
        val maxSamples = 60_000
        val stride = (pixels / maxSamples).coerceAtLeast(1)
        val sampleIndices = (0 until pixels step stride).toList()
        val epochs = 12
        val totalSteps = (sampleIndices.size * epochs).coerceAtLeast(1)

        val freq = DoubleArray(neurons.size) { 1.0 / neurons.size }
        val bias = DoubleArray(neurons.size)
        var step = 0
        for (epoch in 0 until epochs) {
            // 每輪以種子隨機打散順序（決定性）
            val order = sampleIndices.shuffled(random)
            for (pixelIndex in order) {
                val progress = step.toDouble() / totalSteps
                val learnRate = 0.30 * exp(-3.0 * progress) + 0.01
                val radius = (neurons.size / 4.0) * exp(-3.0 * progress)

                val r = PaletteAssigner.channel(imgd, pixelIndex, 0).toDouble()
                val g = PaletteAssigner.channel(imgd, pixelIndex, 1).toDouble()
                val b = PaletteAssigner.channel(imgd, pixelIndex, 2).toDouble()
                val a = PaletteAssigner.channel(imgd, pixelIndex, 3).toDouble()

                // 找 winner：距離 - bias（bias 鼓勵少被選中的神經元）
                var winner = 0
                var bestScore = Double.MAX_VALUE
                for (n in neurons.indices) {
                    val dr = r - neurons[n][0]
                    val dg = g - neurons[n][1]
                    val db = b - neurons[n][2]
                    val dist = dr * dr + dg * dg + db * db
                    val score = dist - bias[n]
                    if (score < bestScore) {
                        bestScore = score
                        winner = n
                    }
                }
                for (n in neurons.indices) {
                    freq[n] *= 0.999
                    bias[n] += 0.001 * (1.0 / neurons.size - freq[n]) * 255.0 * 255.0
                }
                freq[winner] += 0.001
                bias[winner] -= 0.001 * 255.0 * 255.0

                // 更新 winner 與鄰域（以索引距離近似拓撲）
                val radiusInt = radius.toInt().coerceAtLeast(0)
                for (n in maxOf(0, winner - radiusInt)..minOf(neurons.size - 1, winner + radiusInt)) {
                    val indexDist = abs(n - winner).toDouble()
                    val influence = if (radius <= 0.5) {
                        if (n == winner) 1.0 else 0.0
                    } else {
                        exp(-(indexDist * indexDist) / (2.0 * radius * radius))
                    }
                    val rate = learnRate * influence
                    neurons[n][0] += rate * (r - neurons[n][0])
                    neurons[n][1] += rate * (g - neurons[n][1])
                    neurons[n][2] += rate * (b - neurons[n][2])
                    neurons[n][3] += rate * (a - neurons[n][3])
                }
                step++
            }
        }

        val palette = neurons
            .map {
                PaletteAssigner.encode(
                    it[0].toInt().coerceIn(0, 255),
                    it[1].toInt().coerceIn(0, 255),
                    it[2].toInt().coerceIn(0, 255),
                    it[3].toInt().coerceIn(0, 255)
                )
            }
            .distinctBy { it.toList() }
            .toTypedArray()
        return PaletteAssigner.assignNearestRgb(imgd, palette)
    }
}
