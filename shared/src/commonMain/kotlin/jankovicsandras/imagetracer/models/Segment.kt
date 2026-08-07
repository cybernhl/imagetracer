package jankovicsandras.imagetracer.models

/**
 * 帶有特徵屬性的路徑段
 */
data class Segment(
    val type: SegmentType,
    val p1: Point,
    val p2: Point,
    val p3: Point = Point(0.0, 0.0), // 控制點 1 (二次/三次)
    val p4: Point = Point(0.0, 0.0), // 控制點 2 (三次)
    val isCorner: Boolean = false    // 銳角偵測標記
)