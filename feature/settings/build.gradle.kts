import now.shouldigooutside.convention.Platforms
import now.shouldigooutside.convention.configureMultiplatform
import now.shouldigooutside.toolchain.AppVersion

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.convention.multiplatform)
    alias(libs.plugins.toolchain.version)
}

configureMultiplatform(Platforms.Compose, name = "settings", tests = true)

kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation(projects.test)
        }

        commonMain.dependencies {
            implementation(projects.core.config)
            implementation(projects.core.domain)
            implementation(projects.core.foundation)
            implementation(projects.core.model)
            implementation(projects.core.platform)
            implementation(projects.core.resources)
            implementation(projects.core.ui)
            implementation(projects.core.uiIcons)
            implementation(projects.feature.whatsnew)

            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.compose.navigation)
            implementation(libs.kotlinx.collections)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kermit)
            implementation(libs.koin.core)
            implementation(libs.kstore)
            implementation(libs.bundles.koin.compose)
            implementation(libs.bundles.kotlinx)
            implementation(libs.bundles.stateHolder)
        }
    }
}

val versionTask = tasks.named<AppVersion>("appVersion") {
    version = libs.versions.app.android.version
        .get()
    code = providers
        .gradleProperty("kit.versionCode")
        .map { it.toInt() }
        .getOrElse(1)
}

kotlin.sourceSets.commonMain.configure {
    kotlin.srcDir(versionTask)
}
