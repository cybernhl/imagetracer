package jankovicsandras.imagetracer

fun byteTrans(b: Byte): Byte {
    return if (b < 0) (b + 128).toByte() else (b - 128).toByte()
}
