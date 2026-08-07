package jankovicsandras.imagetracer.ui

import androidx.compose.ui.window.ComposeUIViewController
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.ui.App

fun MainViewController(onSelectImage: () -> Unit, lastSelectedImage: ImageData?) = ComposeUIViewController {
    App(onSelectImage = onSelectImage, lastSelectedImage = lastSelectedImage)
}
