enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "sigo"

pluginManagement {
    // kit's Gradle plugins ship inside the npm package: run `kit init` (or `bun install` in .kit) first.
    val kit = settingsDir
        .resolve(".kit/node_modules/@jordond/kit")
        .takeIf { it.resolve("package.json").isFile }
        ?: error("kit not installed: run `bun install` in .kit")
    val kitVersion =
        (groovy.json.JsonSlurper().parse(kit.resolve("package.json")) as Map<*, *>)["version"] as String

    repositories {
        exclusiveContent {
            forRepository { maven(kit.resolve("gradle/maven")) }
            filter { includeGroupAndSubgroups("dev.jordond.kit") }
        }
        google {
            @Suppress("UnstableApiUsage")
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }

    resolutionStrategy.eachPlugin {
        if (requested.id.id.startsWith("dev.jordond.kit")) useVersion(kitVersion)
    }

    includeBuild("buildLogic")
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        maven("https://jogamp.org/deployment/maven")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":apps:android")
include(":apps:android:baseline-profile")
include(":apps:android:auto")
include(":apps:api:server")
include(":apps:api:worker")
include(":apps:cli")
include(":apps:desktop")
include(":apps:ios")

include(":core:api:client")
include(":core:api:model")
include(":core:api:server")
include(":core:app")
include(":core:config")
include(":core:domain")
include(":core:foundation")
include(":core:model")
include(":core:platform")
include(":core:resources")
include(":core:ui")
include(":core:ui-icons")
include(":core:widget")
include(":feature:forecast")
include(":feature:forecast:ui")
include(":feature:location")
include(":feature:onboarding")
include(":feature:settings")
include(":feature:webview")
include(":feature:whatsnew")

include(":test")
