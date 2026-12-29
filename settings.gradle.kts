pluginManagement {
    repositories {
        gradlePluginPortal()
        maven(url = "https://plugins.gradle.org/m2/")
        mavenCentral {
        }
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven {
            url = uri("https://oss.sonatype.org/content/repositories/snapshots")
            name = "SonatypeSnapshots"
            mavenContent {
                snapshotsOnly()
            }
        }
        maven(url = "https://maven.aliyun.com/repository/gradle-plugin/")
        maven(url = "https://maven.aliyun.com/repository/spring-plugin/")
        maven(url = "https://jitpack.io")
        maven(url = "https://s3.amazonaws.com/repo.commonsware.com")
        maven(url = "https://maven.pkg.jetbrains.space/public/p/compose/dev")
        maven(url = "https://api.xposed.info/")
        maven(url = "https://jogamp.org/deployment/maven")
        maven(url = "https://developer.huawei.com/repo/")
        maven(url = "https://raw.githubusercontent.com/cybernhl/maven-repository/master/")
        maven(url = "https://maven.aliyun.com/repository/jcenter")
        maven(url = "https://maven.aliyun.com/repository/public/")
        maven(url = "https://maven.aliyun.com/repository/spring/")
        maven(url = "https://maven.aliyun.com/repository/google/")
        maven(url = "https://maven.aliyun.com/repository/grails-core/")
        maven(url = "https://maven.aliyun.com/repository/apache-snapshots/")
    }
    plugins {

    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

val fullVersion = System.getProperty("java.version", "8.0.0")
val versionComponents = fullVersion
    .split(".")
    .take(2)
    .filter { it.isNotBlank() }
    .map { Integer.parseInt(it) }

val currentJdk = if (versionComponents[0] == 1) versionComponents[1] else versionComponents[0]

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositories {
        mavenCentral {

        }
        google()
        maven {
            url = uri("https://oss.sonatype.org/content/repositories/snapshots")
            name = "SonatypeSnapshots"
            mavenContent {
                snapshotsOnly()
            }
        }
        maven(url = "https://jitpack.io")
        maven(url = "https://s3.amazonaws.com/repo.commonsware.com")
        maven(url = "https://maven.pkg.jetbrains.space/public/p/compose/dev")
        maven(url = "https://api.xposed.info/")
        maven(url = "https://jogamp.org/deployment/maven")
        maven(url = "https://raw.githubusercontent.com/cybernhl/maven-repository/master/")
        maven(url = "https://maven.aliyun.com/repository/jcenter")
        maven(url = "https://maven.aliyun.com/repository/public/")
        maven(url = "https://maven.aliyun.com/repository/spring/")
        maven(url = "https://maven.aliyun.com/repository/google/")
    }
}

rootProject.name = "Imagetracer"
// 三個 submodule 是 fork 參考模組（見 docs/PROVENANCE.md），app 不依賴它們。
// 未初始化 submodule 時（例如 CI 只拉主 repo）不 include，避免設定階段失敗。
fun includeSubmoduleIfPresent(name: String, dir: String) {
    if (File(dir).exists()) {
        include(name)
        project(name).projectDir = File(dir)
    }
}
includeSubmoduleIfPresent(":ImagetracerAndroid", "./imagetracerandroid/app")
includeSubmoduleIfPresent(":imagetracerjava", "./imagetracerjava/imagetracerjava")
includeSubmoduleIfPresent(":imagetracerjava_miguelemosreverte", "./imagetracerjava_miguelemosreverte/imagetracerjava")
include(":shared")

include(":jvmcli")
project(":jvmcli").projectDir = File("./app/jvmcli")
include(":common")
include(":androidApp")
project(":androidApp").projectDir = File("./app/androidApp")
include(":desktopApp")
project(":desktopApp").projectDir = File("./app/desktopApp")
include(":webApp")
project(":webApp").projectDir = File("./app/webApp")
include(":ideaPlugin")
project(":ideaPlugin").projectDir = File("./plugin/idea")
