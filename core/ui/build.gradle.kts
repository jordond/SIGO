import now.shouldigooutside.convention.Platforms
import now.shouldigooutside.convention.configureMultiplatform

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.lumo)
    alias(libs.plugins.convention.multiplatform)
}

configureMultiplatform(Platforms.Compose, name = "core.ui", tests = true)

kotlin {
    compilerOptions {
        optIn.add("androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.core.model)
            implementation(projects.core.platform)
            implementation(projects.core.resources)
            api(projects.core.uiIcons)

            implementation(libs.compose.navigation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.ripple)
            implementation(libs.bundles.compose.unstyled)
            api(libs.compass.geolocation)
            api(libs.compose.windowSizeClass)
            api(libs.composables)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.collections)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kermit)
            implementation(libs.coil)
            implementation(libs.materialKolor)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }

        val skikoMain by creating {
            dependsOn(commonMain.get())
            nativeMain.get().dependsOn(this)
            jvmMain.get().dependsOn(this)

            dependencies {
                implementation(libs.kotlinx.atomicfu)
            }
        }
    }
}
