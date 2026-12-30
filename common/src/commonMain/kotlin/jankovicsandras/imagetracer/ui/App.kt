package jankovicsandras.imagetracer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.output.OutputFormat
import org.jetbrains.compose.resources.ExperimentalResourceApi

@OptIn(ExperimentalMaterial3Api::class, ExperimentalResourceApi::class)
@Composable
fun App(onSelectImage: () -> Unit, lastSelectedImage: ImageData?) {
    val viewModel: ImageTracerViewModel = viewModel { ImageTracerViewModel() }
    val uiState by viewModel.uiState.collectAsState()
    val options by viewModel.options.collectAsState()
    val outputFolder by viewModel.outputFolder.collectAsState()
    val outputFormats by viewModel.outputFormats.collectAsState()
    val keepIntermediateSvg by viewModel.keepIntermediateSvg.collectAsState()
    val outputBaseName by viewModel.outputBaseName.collectAsState()
    val saveStatus by viewModel.saveStatus.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    
    var currentImage by remember { mutableStateOf<ImageData?>(lastSelectedImage) }

    LaunchedEffect(lastSelectedImage) {
        if (lastSelectedImage != null) {
            currentImage = lastSelectedImage
        } else if (currentImage == null) {
            try {
                // Load default image from resources
                println("Attempting to load default image...")
                val bytes = Res.readBytes("drawable/6305045620581929525.jpg")
                println("Loaded bytes: ${bytes.size}")
                currentImage = decodeImageData(bytes)
                println("Decoded image: ${currentImage?.width}x${currentImage?.height}")
            } catch (e: Exception) {
                println("Failed to load default image: ${e.message}")
                e.printStackTrace()
            }
        }
    }

    CommonBackHandler(enabled = showSettings) {
        showSettings = false
    }

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("ImageTracer KMP") },
                    actions = {
                        IconButton(onClick = { showSettings = !showSettings }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showSettings) {
                    OptionsPanel(options, viewModel::updateOptions)
                } else {
                    OutlinedTextField(
                        value = outputFolder,
                        onValueChange = { viewModel.updateOutputFolder(it) },
                        label = { Text("Output Folder") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Output:", style = MaterialTheme.typography.labelMedium)
                        for ((format, label) in listOf(
                            OutputFormat.SVG to "SVG",
                            OutputFormat.VECTOR_DRAWABLE to "VectorDrawable XML",
                            OutputFormat.IMAGE_VECTOR to "ImageVector Kotlin"
                        )) {
                            Checkbox(
                                checked = format in outputFormats,
                                onCheckedChange = { viewModel.toggleOutputFormat(format, it) }
                            )
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Checkbox(
                            checked = keepIntermediateSvg,
                            onCheckedChange = { viewModel.updateKeepIntermediateSvg(it) }
                        )
                        Text(
                            "Keep intermediate SVG",
                            style = MaterialTheme.typography.labelMedium
                        )
                        OutlinedTextField(
                            value = outputBaseName,
                            onValueChange = { viewModel.updateOutputBaseName(it) },
                            label = { Text("Base name (empty = traced_<time>)") },
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall
                        )
                    }

                    saveStatus?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (it.startsWith("Save failed")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Button(onClick = onSelectImage) {
                            Text("Pick Image")
                        }

                        if (currentImage != null) {
                            Button(onClick = { viewModel.processImage(currentImage!!) }) {
                                Text("Trace Image")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(modifier = Modifier.fillMaxSize().weight(1f)) {
                        // Original Image
                        Box(modifier = Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                            if (currentImage != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Original", style = MaterialTheme.typography.labelSmall)
                                    ImageDisplay(
                                        imageData = currentImage!!,
                                        modifier = Modifier.fillMaxSize().padding(4.dp)
                                    )
                                }
                            } else {
                                Text("No image selected")
                            }
                        }

                        VerticalDivider(
                            modifier = Modifier.fillMaxHeight().padding(horizontal = 8.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Traced SVG
                        Box(modifier = Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                            when (val state = uiState) {
                                is ImageTracerUiState.Loading -> CircularProgressIndicator()
                                is ImageTracerUiState.Success -> {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Traced (SVG)", style = MaterialTheme.typography.labelSmall)
                                        SvgDisplay(state.svgString)
                                    }
                                }
                                is ImageTracerUiState.Error -> Text(
                                    "Error: ${state.message}",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                else -> Text("Ready to trace")
                            }
                        }
                    }
                }
            }
        }
    }
}