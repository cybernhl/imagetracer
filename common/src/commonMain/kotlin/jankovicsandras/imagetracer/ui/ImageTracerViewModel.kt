package jankovicsandras.imagetracer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import jankovicsandras.imagetracer.ImageTracer
import jankovicsandras.imagetracer.models.ImageData
import jankovicsandras.imagetracer.models.TracingOptions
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

    private val _saveStatus = MutableStateFlow<String?>(null)
    val saveStatus: StateFlow<String?> = _saveStatus

    fun updateOptions(newOptions: TracingOptions) {
        _options.value = newOptions
    }

    fun updateOutputFolder(path: String) {
        _outputFolder.value = path
    }

    fun processImage(imageData: ImageData) {
        viewModelScope.launch {
            _uiState.value = ImageTracerUiState.Loading
            _saveStatus.value = null
            try {
                val svgString = ImageTracer.process(imageData, _options.value)
                _uiState.value = ImageTracerUiState.Success(svgString)
                
                // Automatically save
                val timestamp = Clock.System.now().toEpochMilliseconds()
                val fileName = "traced_$timestamp.svg"
                saveSvgToFile(svgString, _outputFolder.value, fileName).onSuccess { path ->
                    _saveStatus.value = "Saved to: $path"
                }.onFailure { e ->
                    _saveStatus.value = "Save failed: ${e.message}"
                }
            } catch (e: Exception) {
                _uiState.value = ImageTracerUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
