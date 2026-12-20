pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "plutex"

fun includeModules(path: String) {
    val dir = rootDir.resolve(path)

    if (dir.resolve("build.gradle.kts").isFile) {
        include(":" + path.replace('/', ':'))
        return
    }

    dir.listFiles().orEmpty()
        .filter { !it.name.startsWith(".") && it.name != "build" && it.isDirectory }
        .sortedBy { it.name }
        .forEach { includeModules("$path/${it.name}") }
}

include(":bootstrap", ":worker")
includeModules("apps")
includeModules("libs")
