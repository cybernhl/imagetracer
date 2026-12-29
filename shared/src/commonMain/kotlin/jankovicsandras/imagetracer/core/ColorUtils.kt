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

    /** CIELAB (D65) 轉回 sRGB，channel 範圍 0..255（已 clamp）。 */
    fun labToRgb(l: Double, a: Double, b: Double): IntArray {
        val fy = (l + 16.0) / 116.0
        val fx = fy + a / 500.0
        val fz = fy - b / 200.0

        fun inverseF(t: Double): Double {
            val cubed = t * t * t
            return if (cubed > 0.008856) cubed else (t - 16.0 / 116.0) / 7.787
        }

        val x = inverseF(fx) * 95.047 / 100.0
        val y = if (l > 903.3 * 0.008856) fy * fy * fy else l / 903.3
        val z = inverseF(fz) * 108.883 / 100.0

        var r = x * 3.2406 + y * -1.5372 + z * -0.4986
        var g = x * -0.9689 + y * 1.8758 + z * 0.0415
        var bl = x * 0.0557 + y * -0.2040 + z * 1.0570

        fun gamma(c: Double): Int {
            val v = if (c > 0.0031308) 1.055 * c.pow(1.0 / 2.4) - 0.055 else 12.92 * c
            return (v * 255.0).roundToInt().coerceIn(0, 255)
        }
        r = gamma(r).toDouble()
        g = gamma(g).toDouble()
        bl = gamma(bl).toDouble()
        return intArrayOf(r.toInt(), g.toInt(), bl.toInt())
    }

    fun colorDistanceLab(lab1: DoubleArray, lab2: DoubleArray): Double {
        return sqrt((lab1[0] - lab2[0]).pow(2) + (lab1[1] - lab2[1]).pow(2) + (lab1[2] - lab2[2]).pow(2))
    }
}
