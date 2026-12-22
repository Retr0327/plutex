import io.plutex.build.catalogLibrary

plugins {
    id("plutex.java-conventions")
    `java-library`
}

if (project.path.startsWith(":libs:core:")) {
    // Both core and integration have a message module. Keep coordinates and JAR names distinct.
    group = "io.plutex.core"
    base {
        archivesName.set("core-${project.name}")
    }

    dependencies {
        implementation(platform(catalogLibrary("spring-boot-bom")))
    }
}

if (project.path.startsWith(":libs:integration:")) {
    val componentPath = "io/plutex/integration/${project.name}"
    val mainClasses = sourceSets.main.get().output.classesDirs

    fun componentJar(
        taskName: String,
        classifier: String,
        classes: FileCollection = mainClasses,
        configureJar: Jar.() -> Unit,
    ) = tasks.register<Jar>(taskName) {
        group = BasePlugin.BUILD_GROUP
        archiveClassifier.set(classifier)
        from(classes)
        configureJar()
    }

    fun exposeApiJar(elements: String, jar: TaskProvider<Jar>) {
        configurations.named(elements) {
            outgoing {
                artifacts.clear()
                artifact(jar)
                // Project dependencies can otherwise select the unfiltered classes directory.
                variants.removeIf { it.name == "classes" }
            }
        }
    }

    val apiJar = componentJar("apiJar", "api") {
        description = "Assembles the public component API for compilation."
        include("$componentPath/api/**/*.class")
    }
    exposeApiJar("apiElements", apiJar)

    val testConfigJar = componentJar("testConfigJar", "test-config") {
        description = "Assembles component configurations for test compilation."
        include("$componentPath/internal/**/*Config.class")
    }
    configurations.create("testConfigElements") {
        isCanBeConsumed = true
        isCanBeResolved = false
        // Tests need this artifact alongside the main API and any test fixtures.
        outgoing.capability("${project.group}:${project.name}-test-config:${project.version}")
        outgoing.artifact(testConfigJar)
    }

    pluginManager.withPlugin("java-test-fixtures") {
        val fixtures = sourceSets["testFixtures"]
        val fixtureClasses = fixtures.output.classesDirs
        val testFixturesApiJar = componentJar("testFixturesApiJar", "test-fixtures-api", fixtureClasses) {
            description = "Assembles the test fixture API and its configurations."
            include("$componentPath/testing/api/**/*.class")
            include("$componentPath/testing/internal/**/*Config.class")
        }
        exposeApiJar("testFixturesApiElements", testFixturesApiJar)

        // The fixtures plugin makes our own tests consume our published variants, too.
        fixtures.compileClasspath += mainClasses
        sourceSets.test {
            compileClasspath += mainClasses + fixtureClasses
        }
    }
}
