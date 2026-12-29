plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.intellij.platform)
}

group = "com.cybernhl.imagetracer"
version = "1.0.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // 以最低支援版本編譯（2024.3 / build 243），向前相容新版
        // IntelliJ IDEA（含 2025.3 統一版）與 Android Studio。
        intellijIdeaCommunity("2024.3")
        pluginVerifier()
    }
    implementation(project(":shared")) {
        // IDE 自帶 Kotlin runtime，不打包 stdlib 避免版本衝突
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    }
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

intellijPlatform {
    pluginConfiguration {
        id = "com.cybernhl.imagetracer"
        name = "ImageTracer"
        version = project.version.toString()
        ideaVersion {
            sinceBuild = "243"
            untilBuild = provider { null }
        }
    }
    pluginVerification {
        ides {
            recommended()
        }
    }
}
