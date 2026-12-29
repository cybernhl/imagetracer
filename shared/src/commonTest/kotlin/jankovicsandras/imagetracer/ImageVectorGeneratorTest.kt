package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.models.IndexedImage
import jankovicsandras.imagetracer.models.Point
import jankovicsandras.imagetracer.models.Segment
import jankovicsandras.imagetracer.models.SegmentType
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.output.ImageVectorGenerator
import kotlin.test.Test
import kotlin.test.assertTrue

class ImageVectorGeneratorTest {

    private fun indexedWithSegments(segmentCount: Int): IndexedImage {
        val segments = (0 until segmentCount).map { i ->
            Segment(
                SegmentType.QUADRATIC,
                Point(i.toDouble(), 0.0),
                Point(i + 1.0, 1.0),
                Point(i + 0.5, 2.0)
            )
        }
        return IndexedImage(
            width = 24,
            height = 24,
            array = Array(26) { IntArray(26) },
            palette = arrayOf(byteArrayOf(127, -128, -128, 127)),
            layers = listOf(listOf(segments))
        )
    }

    @Test
    fun generatesBuilderCodeWithEvenOddAndColor() {
        val code = ImageVectorGenerator.getImageVectorString(
            indexedWithSegments(3),
            TracingOptions(strokewidth = 0f),
            name = "my-icon.png",
            packageName = "com.example.icons"
        )
        assertTrue(code.contains("package com.example.icons"))
        assertTrue(code.contains("public val MyIcon: ImageVector"))
        assertTrue(code.contains("ImageVector.Builder("))
        assertTrue(code.contains("defaultWidth = 24.dp"))
        assertTrue(code.contains("viewportWidth = 24f"))
        assertTrue(code.contains("fill = SolidColor(Color(0xFFFF0000))"))
        assertTrue(code.contains("pathFillType = PathFillType.EvenOdd"))
        assertTrue(code.contains("moveTo("))
        assertTrue(code.contains("quadraticBezierTo("))
        assertTrue(code.contains("close()"))
    }

    @Test
    fun chunksPathCommandsForMethodSizeLimit() {
        val code = ImageVectorGenerator.getImageVectorString(
            indexedWithSegments(900),
            TracingOptions(strokewidth = 0f),
            name = "big",
            packageName = ""
        )
        // 900 segments + moveTo + close = 902 commands -> 3 chunks of <=400
        assertTrue(code.contains("private fun PathBuilder.bigPath0Chunk0()"))
        assertTrue(code.contains("private fun PathBuilder.bigPath0Chunk1()"))
        assertTrue(code.contains("private fun PathBuilder.bigPath0Chunk2()"))
        val chunk0 = code.substringAfter("bigPath0Chunk0() {")
            .substringBefore("private fun PathBuilder.bigPath0Chunk1")
        val commandLines = chunk0.lines().count { it.contains("quadraticBezierTo") }
        assertTrue(
            commandLines <= ImageVectorGenerator.COMMANDS_PER_CHUNK,
            "chunk has $commandLines quadratic commands"
        )
    }
}
