package com.cybernhl.imagetracer.idea

import jankovicsandras.imagetracer.ImageTracer
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.toImageData
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * 純轉換邏輯（不依賴 IntelliJ API，可獨立單元測試）。
 * 演算法本體在 :shared 核心，與 Android/Desktop/Web/CLI 共用。
 */
object ImageFileConverter {

    val supportedExtensions = setOf("png", "jpg", "jpeg", "gif", "bmp")

    fun isSupported(fileName: String): Boolean =
        fileName.substringAfterLast('.', "").lowercase() in supportedExtensions

    fun convert(
        image: BufferedImage,
        options: TracingOptions,
        vectorDrawable: Boolean = false
    ): String = if (vectorDrawable) {
        ImageTracer.processVectorDrawable(image.toImageData(), options)
    } else {
        ImageTracer.process(image.toImageData(), options)
    }

    /** 讀檔轉換並寫到同目錄（.svg 或 VectorDrawable .xml），回傳輸出檔。 */
    fun convertFile(
        input: File,
        options: TracingOptions,
        vectorDrawable: Boolean = false
    ): File {
        val image = ImageIO.read(input)
            ?: throw IllegalArgumentException("Cannot decode image: ${input.name}")
        val ext = if (vectorDrawable) ".xml" else ".svg"
        val output = File(input.parentFile, input.nameWithoutExtension + ext)
        output.writeText(convert(image, options, vectorDrawable))
        return output
    }
}
