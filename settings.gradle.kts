pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // JitPack se usa UNICAMENTE para com.termux:termux-shared (0.118.0),
        // que no se publica en Maven Central ni en Google Maven. Ninguna otra
        // dependencia debe resolverse desde JitPack.
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "rgb-vibe-cli"
include(":app")
