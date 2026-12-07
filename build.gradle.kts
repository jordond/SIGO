plugins {
    alias(libs.plugins.jvm).apply(false)
    alias(libs.plugins.multiplatform).apply(false)
    alias(libs.plugins.compose.compiler).apply(false)
    alias(libs.plugins.compose).apply(false)
    alias(libs.plugins.android.application).apply(false)
    alias(libs.plugins.android.library).apply(false)
    alias(libs.plugins.google.services).apply(false)
    alias(libs.plugins.hotReload).apply(false)
    alias(libs.plugins.kotlinx.serialization).apply(false)
    alias(libs.plugins.room).apply(false)
    alias(libs.plugins.ksp).apply(false)
    alias(libs.plugins.lumo).apply(false)
    alias(libs.plugins.buildKonfig).apply(false)
    alias(libs.plugins.crashlytics).apply(false)
    alias(libs.plugins.poko).apply(false)
    alias(libs.plugins.spotless)
}

val ktlintVersion = libs.versions.ktlint.get()

// Root build scripts and buildLogic, which is an included build and so not a subproject.
spotless {
    kotlin {
        ktlint(ktlintVersion).setEditorConfigPath("$rootDir/.editorconfig")
        target("buildLogic/**/*.kt")
        targetExclude("**/build/**")
        toggleOffOn()
        endWithNewline()
    }
    kotlinGradle {
        ktlint(ktlintVersion).setEditorConfigPath("$rootDir/.editorconfig")
        target("*.gradle.kts", "buildLogic/**/*.gradle.kts")
        targetExclude("**/build/**")
    }
}

subprojects {
    apply {
        plugin(
            rootProject.libs.plugins.spotless
                .get()
                .pluginId,
        )
    }

    configure<com.diffplug.gradle.spotless.SpotlessExtension> {
        kotlin {
            ktlint(ktlintVersion).setEditorConfigPath("$rootDir/.editorconfig")
            target("src/**/*.kt")
            targetExclude("**/build/**", "**/generated/**")
            toggleOffOn()
            endWithNewline()
        }
        kotlinGradle {
            ktlint(ktlintVersion).setEditorConfigPath("$rootDir/.editorconfig")
            target("*.gradle.kts")
        }
    }
}
