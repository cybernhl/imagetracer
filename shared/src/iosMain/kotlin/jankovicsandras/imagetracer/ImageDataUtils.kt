package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.ImageData
import kotlinx.cinterop.*
import platform.UIKit.UIImage
import platform.CoreGraphics.*

@OptIn(ExperimentalForeignApi::class)
fun UIImage.toImageData(): ImageData {
    val imageRef = this.CGImage ?: throw Exception("Failed to get CGImage")
    val width = CGImageGetWidth(imageRef).toInt()
    val height = CGImageGetHeight(imageRef).toInt()
    val colorSpace = CGColorSpaceCreateDeviceRGB()
    val bytesPerPixel = 4
    val bytesPerRow = bytesPerPixel * width
    val bitsPerComponent = 8
    
    val rawData = nativeHeap.allocArray<ByteVar>(height * bytesPerRow)
    val context = CGBitmapContextCreate(
        rawData,
        width.toULong(),
        height.toULong(),
        bitsPerComponent.toULong(),
        bytesPerRow.toULong(),
        colorSpace,
        CGImageGetBitmapInfo(imageRef)
    )
    
    CGContextDrawImage(context, CGRectMake(0.0, 0.0, width.toDouble(), height.toDouble()), imageRef)
    CGContextRelease(context)
    
    val data = ByteArray(width * height * 4)
    for (i in 0 until (width * height)) {
        val offset = i * 4
        data[offset] = byteTrans(rawData[offset])
        data[offset + 1] = byteTrans(rawData[offset + 1])
        data[offset + 2] = byteTrans(rawData[offset + 2])
        data[offset + 3] = byteTrans(rawData[offset + 3])
    }
    
    nativeHeap.free(rawData)
    return ImageData(width, height, data)
}
