import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

group = "jankovicsandras.imagetracer.ui"
version = "1.0-SNAPSHOT"

kotlin {
    jvm() {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        compilations.all {
            compileTaskProvider.configure{
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_17)
                    moduleName.set("common")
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
                    moduleName.set("common")
                }
            }
        }
    }

    val xcfName = "Common"
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = xcfName
            isStatic = true
            export(project(":shared"))
        }
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        iosTarget.compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    freeCompilerArgs.add("-Xdisable-phases=DevirtualizationAnalysis")
                }
            }
        }
    }

    js(IR) {
        browser()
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
        all {
            languageSettings {
                optIn("androidx.compose.material3.ExperimentalMaterial3Api")
                optIn("org.jetbrains.compose.resources.ExperimentalResourceApi")
                optIn("kotlinx.cinterop.ExperimentalForeignApi")
            }
        }

        val commonMain by getting {
            dependencies {
                api(project(":shared"))
                implementation(libs.kotlin.stdlib)
                api(libs.kotlinx.serialization.core)
                api(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.datetime)

                implementation(libs.jetbrains.compose.runtime)
                implementation(libs.jetbrains.compose.foundation)
                implementation(libs.jetbrains.compose.material)
                implementation(libs.jetbrains.compose.material3)
                implementation(libs.jetbrains.compose.material.icons.core)
                implementation(libs.jetbrains.compose.material.icons.extended)
                implementation(libs.jetbrains.compose.ui)
                implementation(libs.jetbrains.compose.components.resources)
                implementation(libs.jetbrains.compose.ui.tooling.preview )

                implementation(libs.jetbrains.androidx.lifecycle.viewmodel)
                implementation(libs.jetbrains.androidx.lifecycle.viewmodel.compose)
                implementation(libs.jetbrains.androidx.lifecycle.runtime.compose)
                implementation(libs.jetbrains.androidx.navigation.compose)
                implementation(libs.coil.compose)
                implementation(libs.coil.svg)
            }
        }

        val webMain by creating {
            dependsOn(commonMain)
        }

        val jsMain by getting {
            dependsOn(webMain)
        }
        
        val wasmJsMain by getting {
            dependsOn(webMain)
        }

        val iosMain by creating {
            dependsOn(commonMain)
        }
        val iosArm64Main by getting {
            dependsOn(iosMain)
        }
        val iosSimulatorArm64Main by getting {
            dependsOn(iosMain)
        }
    }
}

android {
    namespace = "jankovicsandras.imagetracer.ui"
    compileSdk = 37
    buildFeatures { compose = true }
    defaultConfig { minSdk = 24 }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "jankovicsandras.imagetracer.ui"
    generateResClass = always
}
