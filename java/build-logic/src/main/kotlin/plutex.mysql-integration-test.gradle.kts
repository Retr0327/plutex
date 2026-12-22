import info.solidsoft.gradle.pitest.PitestTask
import io.plutex.build.catalogLibrary
import io.plutex.build.testing.MySqlBuildService

plugins {
    id("plutex.integration-test")
}

dependencies {
    testImplementation(catalogLibrary("spring-boot-starter-test")) {
        // android-json's JSONObject lacks the similar() method used by DomainEventData.
        exclude(group = "com.vaadin.external.google", module = "android-json")
    }
    testImplementation(catalogLibrary("spring-boot-autoconfigure"))
    testImplementation(catalogLibrary("spring-jdbc"))
    testRuntimeOnly(catalogLibrary("spring-boot-starter-data-jpa"))
    testRuntimeOnly(catalogLibrary("mysql-connector-java"))
}

val migrations = rootProject.layout.projectDirectory.dir("bootstrap/src/main/resources/db/migration")
val mysql = gradle.sharedServices.registerIfAbsent("plutexTestMySql", MySqlBuildService::class) {
    parameters.migrations.set(migrations)
    maxParallelUsages.set(1)
}
val testProperties = mapOf(
    "junit.jupiter.execution.parallel.enabled" to "false",
    "spring.flyway.enabled" to "false",
    "spring.jpa.hibernate.ddl-auto" to "validate",
    "spring.jpa.open-in-view" to "false",
)

tasks.named<Test>("integrationTest") {
    description = "Runs integration tests using the build's isolated MySQL database."

    // Reset clears the entire schema, so serialize tasks, JVMs and Jupiter methods.
    usesService(mysql)
    maxParallelForks = 1
    systemProperties(testProperties)
    inputs.dir(migrations).withPathSensitivity(PathSensitivity.RELATIVE)
    doFirst {
        val test = this as Test
        if (!test.dryRun.get()) {
            test.systemProperties(mysql.get().connectionProperties())
        }
    }
}

tasks.withType<PitestTask>().configureEach {
    usesService(mysql)
    inputs.dir(migrations).withPathSensitivity(PathSensitivity.RELATIVE)
    threads.set(1)
    // PIT runs the same database-resetting tests in its own child JVMs.
    childProcessJvmArgs.set(mysql.map { database ->
        val properties = testProperties + database.connectionProperties()
        (properties - "spring.datasource.password").map { (key, value) -> "-D$key=$value" }
    })
    doFirst {
        // Keep the container password out of PIT's command line and reports.
        val password = mysql.get().connectionProperties().getValue("spring.datasource.password")
        (this as PitestTask).environment("SPRING_DATASOURCE_PASSWORD", password)
    }
}
