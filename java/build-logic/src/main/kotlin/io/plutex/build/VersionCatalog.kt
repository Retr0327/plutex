package io.plutex.build

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType

private val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.catalogLibrary(alias: String): Provider<MinimalExternalModuleDependency> =
    libs.findLibrary(alias).orElseThrow {
        GradleException("Missing library alias '$alias' in version catalog 'libs' for $path.")
    }

internal fun Project.catalogVersion(alias: String): String =
    libs.findVersion(alias).orElseThrow {
        GradleException("Missing version alias '$alias' in version catalog 'libs' for $path.")
    }.requiredVersion
