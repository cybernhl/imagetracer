package jankovicsandras.imagetracer.models

data class IndexedImage(
    val width: Int,
    val height: Int,
    val array: Array<IntArray>,
    val palette: Array<ByteArray>,
    var layers: List<List<List<Segment>>> = emptyList()
)