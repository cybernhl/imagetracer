package jankovicsandras.imagetracer.ui

import org.khronos.webgl.Uint8ClampedArray

internal actual fun fillBuffer(rawData: ByteArray, buffer: Uint8ClampedArray) {
    val size = rawData.size
    for (i in 0 until size) {
        val b = rawData[i]
        // 修正：將 -128..127 正確還原為 0..255
        val unsigned = b.toInt() + 128
        buffer.asDynamic()[i] = unsigned and 0xFF
    }
}
