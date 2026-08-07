plugins {
    alias(libs.plugins.kotlin.jvm)
    id("java-library")
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(project(":shared"))
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)
}

tasks.named<Jar>("shadowJar") {
    archiveFileName.set("ImageTracer.jar")
    manifest {
        attributes["Main-Class"] = "jankovicsandras.imagetracer.MainKt"
    }
}

