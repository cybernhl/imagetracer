import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

group = "jankovicsandras.imagetracer"
version = "1.0-SNAPSHOT"

kotlin {
    jvm() {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilations.all {
            compileTaskProvider.configure{
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_17)
                    moduleName.set("shared")
                }
            }
        }
    }
    androidTarget {
        publishLibraryVariants("release", "debug")
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_11)
                    moduleName.set("shared")
                }
            }
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    js(IR) {
        browser()
        nodejs()
        binaries.library()
        generateTypeScriptDefinitions()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        // Bug 說明 (Kotlin 2.3.x):
        // 當編譯 WasmJs 時，可能會遇到 "enum constant WASM does not exist" 的崩潰。
        // 這是因為 Kotlin 2.3.x Daemon 的通訊協議移除了舊的 WASM 常量，
        // 而某些插件或緩存狀態可能仍在使用它。
        // 解決方案：執行 `./gradlew --stop` 或升級到 Kotlin 2.4.x。
        browser()
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(libs.kotlin.stdlib)
            }
        }
        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }
        val jvmMain by getting
        val androidMain by getting
        val jsMain by getting
        val wasmJsMain by getting
    }
}

android {
    namespace = "jankovicsandras.imagetracer.shared"
    compileSdk = 37
    defaultConfig {
        minSdk = 21
    }
}
