package jankovicsandras.imagetracer

import jankovicsandras.imagetracer.output.OutputFormat
import jankovicsandras.imagetracer.output.OutputNaming
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OutputNamingTest {

    @Test
    fun androidAndComposeResourceNames() {
        assertEquals("my_icon", OutputNaming.androidResourceName("my-icon.png"))
        assertEquals("my_icon", OutputNaming.composeResourceName("my-icon.png"))
        assertEquals("ic_123_abc", OutputNaming.androidResourceName("123 abc.jpg"))
        assertEquals("ic_123_abc", OutputNaming.composeResourceName("123 abc.jpg"))
        assertEquals("already_snake", OutputNaming.androidResourceName("already_snake.PNG"))
        assertEquals("ic_image", OutputNaming.androidResourceName("---.png"))
        assertEquals("a_b", OutputNaming.androidResourceName("a--b.png"))
        assertEquals("icon", OutputNaming.androidResourceName("dir/sub/icon.png"))
    }

    @Test
    fun imageVectorNames() {
        assertEquals("MyIcon", OutputNaming.imageVectorName("my-icon.png"))
        assertEquals("Icon123Abc", OutputNaming.imageVectorName("123 abc.jpg"))
        assertEquals("AlreadySnake", OutputNaming.imageVectorName("already_snake.png"))
        assertEquals("IconImage", OutputNaming.imageVectorName("---.png"))
    }

    @Test
    fun formatListParsing() {
        assertEquals(
            setOf(OutputFormat.SVG, OutputFormat.VECTOR_DRAWABLE, OutputFormat.IMAGE_VECTOR),
            OutputFormat.parseList("svg,vd,kt")
        )
        assertEquals(setOf(OutputFormat.SVG), OutputFormat.parseList("svg"))
        assertNull(OutputFormat.parseList("svg,pdf"))
        assertNull(OutputFormat.parseList(""))
    }
}
