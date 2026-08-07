package jankovicsandras.imagetracer.ui

import androidx.compose.runtime.Composable

@Composable
expect fun SvgDisplay(svgString: String)

@Composable
expect fun ImageDisplay(imageData: jankovicsandras.imagetracer.models.ImageData, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier)

@Composable
expect fun CommonBackHandler(enabled: Boolean = true, onBack: () -> Unit)

expect fun getDefaultOutputPath(): String

expect fun saveSvgToFile(svgString: String, folderPath: String, fileName: String): Result<String>

expect fun decodeImageData(bytes: ByteArray): jankovicsandras.imagetracer.models.ImageData
