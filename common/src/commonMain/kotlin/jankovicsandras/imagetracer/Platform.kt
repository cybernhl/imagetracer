package jankovicsandras.imagetracer

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform