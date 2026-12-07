package now.shouldigooutside.convention

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal val Project.jvmTargetVersion: Int
    get() = libs
        .findVersion("app-jvm-target")
        .get()
        .toString()
        .toInt()
