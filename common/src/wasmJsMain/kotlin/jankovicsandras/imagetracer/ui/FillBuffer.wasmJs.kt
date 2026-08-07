package jankovicsandras.imagetracer.ui

import org.khronos.webgl.Uint8ClampedArray
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
internal actual fun fillBuffer(rawData: ByteArray, buffer: Uint8ClampedArray) {
    val size = rawData.size
    var i = 0
    while (i < size) {
        val b = rawData[i]
        val v = b.toInt() + 128
        // Using a tiny JS function for each pixel is slow but 100% safe from Opaque/Reference bugs
        setUint8(buffer, i, v)
        i++
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(arr, i, v) => arr[i] = v")
private external fun setUint8(arr: Uint8ClampedArray, i: Int, v: Int)
