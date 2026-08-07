package jankovicsandras.imagetracer

class WebPlatform: Platform {
    override val name: String = "Web"
}

actual fun getPlatform(): Platform = WebPlatform()
