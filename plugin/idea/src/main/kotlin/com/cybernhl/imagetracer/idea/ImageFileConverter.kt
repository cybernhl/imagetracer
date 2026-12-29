package com.cybernhl.imagetracer.idea

import jankovicsandras.imagetracer.ImageTracer
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.output.ImageVectorGenerator
import jankovicsandras.imagetracer.output.OutputFormat
import jankovicsandras.imagetracer.output.OutputNaming
import jankovicsandras.imagetracer.output.SVGGenerator
import jankovicsandras.imagetracer.output.VectorDrawableGenerator
import jankovicsandras.imagetracer.toImageData
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * 純轉換邏輯（不依賴 IntelliJ API，可獨立單元測試）。
 * 演算法本體在 :shared 核心，與 Android/Desktop/Web/CLI 共用。
 * 一次描邊、多格式輸出；SVG 為中繼/參照格式，預設保留。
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

    /**
     * 讀檔轉換並寫出所有選取格式，回傳輸出檔清單。
     * [outDir] 為 null 時寫到圖片同目錄；[keepSvg] 為 true 時
     * 即使沒選 SVG 也同時輸出中繼 .svg。
     * 檔名依 OutputNaming：svg/vd 用 resource name、kt 用 PascalCase。
     */
    fun convertFile(
        input: File,
        options: TracingOptions,
        formats: Set<OutputFormat>,
        outDir: File? = null,
        keepSvg: Boolean = true,
        packageName: String = "jankovicsandras.imagetracer.generated"
    ): List<File> {
        val image = ImageIO.read(input)
            ?: throw IllegalArgumentException("Cannot decode image: ${input.name}")
        val traced = ImageTracer.imageToTracedata(image.toImageData(), options)
        val effective = formats.toMutableSet()
        if (keepSvg) effective.add(OutputFormat.SVG)
        val targetDir = outDir ?: input.absoluteFile.parentFile
        targetDir.mkdirs()

        return effective.sortedBy { it.ordinal }.map { format ->
            val content = when (format) {
                OutputFormat.SVG -> SVGGenerator.getSvgString(traced, options)
                OutputFormat.VECTOR_DRAWABLE ->
                    VectorDrawableGenerator.getVectorDrawableString(traced, options)
                OutputFormat.IMAGE_VECTOR -> ImageVectorGenerator.getImageVectorString(
                    traced, options, input.name, packageName
                )
            }
            val fileName = when (format) {
                OutputFormat.IMAGE_VECTOR ->
                    OutputNaming.imageVectorName(input.name) + ".kt"
                else ->
                    OutputNaming.androidResourceName(input.name) +
                        "." + format.extension
            }
            File(targetDir, fileName).also { it.writeText(content) }
        }
    }
}
