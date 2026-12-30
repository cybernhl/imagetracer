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

// 沒有設定頁，searchableOptions 無用；其 jar 進 lib/ 曾被懷疑干擾
// descriptor 載入（2026-12-30 build 262 實機 "Fail to load plugin
// descriptor"），停用產生。
tasks.named("buildSearchableOptions") { enabled = false }

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

intellijPlatform {
    // buildPlugin zip 的頂層資料夾/archiveBaseName 由 projectName 決定；
    // 未設定時 zip 內部可能只有 lib/*.jar 在根目錄，IDE 讀不到
    // descriptor（2026-12-30 實機回報）。CI 另有重新打包+嚴格驗證。
    projectName.set("ideaPlugin")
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
