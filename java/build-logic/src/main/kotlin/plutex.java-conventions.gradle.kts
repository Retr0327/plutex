import io.plutex.build.FieldAnnotationFormatter
import io.plutex.build.catalogLibrary
import io.plutex.build.catalogVersion
import org.gradle.api.Action
import org.gradle.api.artifacts.ProjectDependency as GradleProjectDependency
import org.gradle.plugins.ide.eclipse.model.Classpath
import org.gradle.plugins.ide.eclipse.model.EclipseModel
import org.gradle.plugins.ide.eclipse.model.ProjectDependency as EclipseProjectDependency

plugins {
    java
    id("com.diffplug.spotless")
    id("plutex.module-boundaries")
}

group = "io.plutex"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
        vendor.set(JvmVendorSpec.ADOPTIUM)
    }
}

dependencies {
    testImplementation(catalogLibrary("junit-jupiter"))
    testImplementation(catalogLibrary("assertj-core"))
    testRuntimeOnly(catalogLibrary("junit-platform-launcher"))
}

if (project.path.startsWith(":apps:") || project.path == ":worker") {
    val testConfigs = configurations.testImplementation.map { tests ->
        tests.allDependencies.withType<GradleProjectDependency>()
            .map { it.path }
            .filter { it.startsWith(":libs:integration:") }
            .distinct()
            .map { dependencies.project(mapOf("path" to it, "configuration" to "testConfigElements")) }
    }
    configurations.testCompileOnly {
        dependencies.addAllLater(testConfigs)
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

spotless {
    java {
        target("src/**/*.java")
        googleJavaFormat(catalogVersion("google-java-format"))
            .reflowLongStrings()
        // Keep Google's formatting, then put each field annotation on its own line.
        addStep(FieldAnnotationFormatter.createStep())
    }
}

// Buildship can mark a main dependency as test-only when we also consume its test fixtures.
pluginManager.withPlugin("eclipse") {
    val mainClasspath = configurations.compileClasspath
    val eclipse = extensions.getByType<EclipseModel>()

    eclipse.classpath.file.whenMerged(Action<Classpath> {
        val mainPaths = mainClasspath.get().allDependencies
            .mapNotNullTo(mutableSetOf()) {
                if (it is GradleProjectDependency) "/${it.name}" else null
            }

        for (entry in entries) {
            if (entry is EclipseProjectDependency && entry.path in mainPaths) {
                entry.entryAttributes.remove("test")
            }
        }
    })
}
