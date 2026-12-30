package jankovicsandras.imagetracer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jankovicsandras.imagetracer.ImageTracer
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.TracingOptions
import jankovicsandras.imagetracer.output.OutputFormat
import jankovicsandras.imagetracer.output.OutputNaming
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

class ImageTracerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<ImageTracerUiState>(ImageTracerUiState.Idle)
    val uiState: StateFlow<ImageTracerUiState> = _uiState

    private val _options = MutableStateFlow(TracingOptions())
    val options: StateFlow<TracingOptions> = _options

    private val _outputFolder = MutableStateFlow(getDefaultOutputPath())
    val outputFolder: StateFlow<String> = _outputFolder

    /** 輸出格式勾選（預設只 SVG）。 */
    private val _outputFormats =
        MutableStateFlow<Set<OutputFormat>>(setOf(OutputFormat.SVG))
    val outputFormats: StateFlow<Set<OutputFormat>> = _outputFormats

    /** 選了 VD/ImageVector 時額外保留中繼 SVG 參照比較。 */
    private val _keepIntermediateSvg = MutableStateFlow(true)
    val keepIntermediateSvg: StateFlow<Boolean> = _keepIntermediateSvg

    /** 輸出檔名基底（空 = traced_<timestamp>）；實際檔名依 OutputNaming 正規化。 */
    private val _outputBaseName = MutableStateFlow("")
    val outputBaseName: StateFlow<String> = _outputBaseName

    private val _saveStatus = MutableStateFlow<String?>(null)
    val saveStatus: StateFlow<String?> = _saveStatus

    fun updateOptions(newOptions: TracingOptions) {
        _options.value = newOptions
    }

    fun updateOutputFolder(path: String) {
        _outputFolder.value = path
    }

    fun toggleOutputFormat(format: OutputFormat, enabled: Boolean) {
        _outputFormats.value =
            if (enabled) _outputFormats.value + format
            else _outputFormats.value - format
    }

    fun updateKeepIntermediateSvg(keep: Boolean) {
        _keepIntermediateSvg.value = keep
    }

    fun updateOutputBaseName(name: String) {
        _outputBaseName.value = name
    }

    fun processImage(imageData: ImageData) {
        viewModelScope.launch {
            _uiState.value = ImageTracerUiState.Loading
            _saveStatus.value = null
            try {
                val formats = _outputFormats.value.ifEmpty { setOf(OutputFormat.SVG) }
                val base = _outputBaseName.value.ifBlank {
                    "traced_${Clock.System.now().toEpochMilliseconds()}"
                }
                // 一次描邊、多格式輸出
                val outputs = ImageTracer.processFormats(
                    imageData, _options.value, formats,
                    keepIntermediateSvg = _keepIntermediateSvg.value,
                    name = OutputNaming.imageVectorName(base)
                )
                _uiState.value = ImageTracerUiState.Success(
                    outputs[OutputFormat.SVG]
                        ?: ImageTracer.process(imageData, _options.value)
                )
                val saved = mutableListOf<String>()
                val failed = mutableListOf<String>()
                for ((format, content) in outputs) {
                    val fileName = when (format) {
                        OutputFormat.IMAGE_VECTOR ->
                            "${OutputNaming.imageVectorName(base)}.kt"
                        else ->
                            "${OutputNaming.androidResourceName(base)}.${format.extension}"
                    }
                    saveTextFile(content, _outputFolder.value, fileName)
                        .onSuccess { saved.add(it) }
                        .onFailure { failed.add("$fileName: ${it.message}") }
                }
                _saveStatus.value = when {
                    failed.isEmpty() -> "Saved to: ${saved.joinToString(", ")}"
                    saved.isEmpty() -> "Save failed: ${failed.joinToString(", ")}"
                    else -> "Saved to: ${saved.joinToString(", ")}; " +
                        "Save failed: ${failed.joinToString(", ")}"
                }
            } catch (e: Exception) {
                _uiState.value = ImageTracerUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
