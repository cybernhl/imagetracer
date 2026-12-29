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

    /**
     * sRGB (0..255) -> OKLab (Bjorn Ottosson, 2020)。
     * L 約 0..1，a/b 約 -0.4..0.4；歐氏距離即感知色差 ΔE，
     * 藍色/紫色區域比 CIELAB 均勻，是 2026 的預設感知空間。
     */
    fun rgbToOklab(r: Int, g: Int, b: Int): DoubleArray {
        fun linear(c: Int): Double {
            val v = c / 255.0
            return if (v > 0.04045) ((v + 0.055) / 1.055).pow(2.4) else v / 12.92
        }
        val lr = linear(r); val lg = linear(g); val lb = linear(b)
        val l = 0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb
        val m = 0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb
        val s = 0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb
        val l_ = cbrt(l); val m_ = cbrt(m); val s_ = cbrt(s)
        return doubleArrayOf(
            0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
            1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
            0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_
        )
    }

    /** OKLab -> sRGB (0..255, clamp)。 */
    fun oklabToRgb(l: Double, a: Double, b: Double): IntArray {
        val l_ = l + 0.3963377774 * a + 0.2158037573 * b
        val m_ = l - 0.1055613458 * a - 0.0638541728 * b
        val s_ = l - 0.0894841775 * a - 1.2914855480 * b
        val lc = l_ * l_ * l_; val mc = m_ * m_ * m_; val sc = s_ * s_ * s_
        val lr = +4.0767416621 * lc - 3.3077115913 * mc + 0.2309699292 * sc
        val lg = -1.2684380046 * lc + 2.6097574011 * mc - 0.3413193965 * sc
        val lb = -0.0041960863 * lc - 0.7034186147 * mc + 1.7076147010 * sc
        fun gamma(c: Double): Int {
            val v = if (c > 0.0031308) 1.055 * c.pow(1.0 / 2.4) - 0.055 else 12.92 * c
            return (v * 255.0).roundToInt().coerceIn(0, 255)
        }
        return intArrayOf(gamma(lr), gamma(lg), gamma(lb))
    }

    /** OKLab ΔE（歐氏距離）。 */
    fun colorDistanceOklab(c1: DoubleArray, c2: DoubleArray): Double {
        val dl = c1[0] - c2[0]; val da = c1[1] - c2[1]; val db = c1[2] - c2[2]
        return sqrt(dl * dl + da * da + db * db)
    }

    private fun cbrt(v: Double): Double =
        if (v >= 0) v.pow(1.0 / 3.0) else -((-v).pow(1.0 / 3.0))
}
