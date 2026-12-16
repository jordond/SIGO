plugins {
    id("com.android.library")
}

android {
    namespace = "now.shouldigooutside.auto"
    compileSdk {
        version = release(
            libs.versions.app.android.sdk.compile
                .get()
                .toInt(),
        ) {
            minorApiLevel = libs.versions.app.android.sdk.compileMinor
                .get()
                .toInt()
        }
    }

    defaultConfig {
        minSdk = libs.versions.app.android.sdk.min
            .get()
            .toInt()
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.model)
    implementation(libs.stateHolder)
    implementation(projects.core.foundation)
    implementation(projects.core.platform)
    implementation(projects.core.resources)
    implementation(projects.core.widget)
    implementation(projects.feature.forecast)

    implementation(libs.androidx.car.app)
    implementation(libs.androidx.core)
    implementation(libs.compose.resources)
    implementation(libs.kermit)
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.collections)
    implementation(libs.kotlinx.datetime)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
