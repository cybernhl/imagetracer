package jankovicsandras.imagetracer.ui

sealed class ImageTracerUiState {
    object Idle : ImageTracerUiState()
    object Loading : ImageTracerUiState()
    data class Success(val svgString: String) : ImageTracerUiState()
    data class Error(val message: String) : ImageTracerUiState()
}