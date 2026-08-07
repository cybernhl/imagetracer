package jankovicsandras.imagetracer.core

import kotlin.math.*

object ColorUtils {

    fun rgbToLab(r: Int, g: Int, b: Int): DoubleArray {
        var dr = r / 255.0
        var dg = g / 255.0
        var db = b / 255.0

        dr = if (dr > 0.04045) ((dr + 0.055) / 1.055).pow(2.4) else dr / 12.92
        dg = if (dg > 0.04045) ((dg + 0.055) / 1.055).pow(2.4) else dg / 12.92
        db = if (db > 0.04045) ((db + 0.055) / 1.055).pow(2.4) else db / 12.92

        dr *= 100.0
        dg *= 100.0
        db *= 100.0

        val x = dr * 0.4124 + dg * 0.3576 + db * 0.1805
        val y = dr * 0.2126 + dg * 0.7152 + db * 0.0722
        val z = dr * 0.0193 + dg * 0.1192 + db * 0.9505

        return xyzToLab(x, y, z)
    }

    private fun xyzToLab(x: Double, y: Double, z: Double): DoubleArray {
        var fx = x / 95.047
        var fy = y / 100.000
        var fz = z / 108.883

        fx = if (fx > 0.008856) fx.pow(1.0 / 3.0) else (7.787 * fx) + (16.0 / 116.0)
        fy = if (fy > 0.008856) fy.pow(1.0 / 3.0) else (7.787 * fy) + (16.0 / 116.0)
        fz = if (fz > 0.008856) fz.pow(1.0 / 3.0) else (7.787 * fz) + (16.0 / 116.0)

        val l = (116.0 * fy) - 16.0
        val a = 500.0 * (fx - fy)
        val b = 200.0 * (fy - fz)

        return doubleArrayOf(l, a, b)
    }

    fun colorDistanceLab(lab1: DoubleArray, lab2: DoubleArray): Double {
        return sqrt((lab1[0] - lab2[0]).pow(2) + (lab1[1] - lab2[1]).pow(2) + (lab1[2] - lab2[2]).pow(2))
    }
}
