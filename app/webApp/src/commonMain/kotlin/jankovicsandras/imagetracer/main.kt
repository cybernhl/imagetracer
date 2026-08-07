package jankovicsandras.imagetracer

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.ui.App
import org.w3c.dom.HTMLImageElement
import kotlinx.browser.document
import org.w3c.dom.HTMLInputElement
import org.w3c.files.FileReader

@OptIn(ExperimentalComposeUiApi::class)
@kotlin.js.ExperimentalWasmJsInterop
fun main() {
    val body = document.body ?: return
    ComposeViewport(body) {
        var selectedImageData by remember { mutableStateOf<ImageData?>(null) }
        
        App(
            onSelectImage = {
                val input = document.createElement("input") as HTMLInputElement
                input.type = "file"
                input.accept = "image/*"
                input.onchange = { _ ->
                    val files = input.files
                    if (files != null && files.length > 0) {
                        val file = files.item(0)
                        if (file != null) {
                            val reader = FileReader()
                            reader.onload = { _ ->
                                val result = reader.result
                                if (result != null) {
                                    val img = document.createElement("img") as HTMLImageElement
                                    img.onload = { _ ->
                                        selectedImageData = extractImageData(img)
                                    }
                                    img.src = result.toString()
                                }
                            }
                            reader.readAsDataURL(file)
                        }
                    }
                }
                input.click()
            },
            lastSelectedImage = selectedImageData
        )
    }
}

// Move the entire implementation to platform-specific code to avoid Wasm compiler metadata bugs
expect fun extractImageData(img: HTMLImageElement): ImageData
