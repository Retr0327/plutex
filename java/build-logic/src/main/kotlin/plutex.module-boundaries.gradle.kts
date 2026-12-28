import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.tasks.compile.JavaCompile

val from = project.path

fun violationOf(to: String): String? = when {
    from == to -> null
    to == ":bootstrap" -> "apps/ and libs/ must not depend on bootstrap/"
    to == ":worker" -> "nothing may depend on worker/"
    from == ":worker" && to.startsWith(":apps:") -> "worker/ composes libs/ only; it must not depend on apps/"
    from.startsWith(":libs:") && to.startsWith(":apps:") -> "libs/ must not depend on apps/"
    from.startsWith(":apps:") && to.startsWith(":apps:") -> "apps/ modules must not depend on each other"
    from.startsWith(":libs:core:") && to.startsWith(":libs:integration:") ->
        "libs/core must not depend on libs/integration"
    from == ":libs:core:common" || from == ":libs:core:dbc" ->
        "$from must not depend on other projects"
    from == ":libs:core:ddd" && to == ":libs:core:message" ->
        "libs/core/ddd must not depend on libs/core/message"
    else -> null
}

configurations.configureEach {
    val configurationName = name

    dependencies.withType<ProjectDependency>().configureEach {
        val to = this.path
        violationOf(to)?.let { reason ->
            throw GradleException(
                "Forbidden module dependency: $from -> $to ($configurationName): $reason."
            )
        }
    }
}

if (from.startsWith(":libs:core:")) {
    val forbiddenGroups = setOf(
        "org.springframework",
    )

    fun violationsIn(cp: String) = configurations[cp].incoming.artifactView {
        componentFilter { id ->
            id is ModuleComponentIdentifier &&
                forbiddenGroups.any { id.group == it || id.group.startsWith("$it.") }
        }
    }.artifacts.resolvedArtifacts.map { artifacts ->
        artifacts.map { "$cp -> ${it.id.componentIdentifier.displayName}" }
    }

    val checkCoreDependencies = tasks.register("checkCoreDependencies") {
        group = "verification"

        val violations = objects.setProperty<String>()
        violations.addAll(violationsIn("compileClasspath"))
        violations.addAll(violationsIn("runtimeClasspath"))

        inputs.property("violations", violations)

        doLast {
            val errors = violations.get().sorted().joinToString("\n")
            if (errors.isNotEmpty()) {
                throw GradleException("Forbidden dependencies in $path:\n$errors")
            }
        }
    }

    tasks.named("check") { dependsOn(checkCoreDependencies) }
}

if (from.startsWith(":libs:integration:")) {
    val forbiddenApiGroups = setOf(
        "org.springframework",
    )
    val componentPath = "io/plutex/integration/${project.name}"

    val checkIntegrationApi = tasks.register<JavaCompile>("checkIntegrationApi") {
        group = "verification"
        description = "Compiles the public API without internal classes or forbidden dependencies."

        source(fileTree("src/main/java") {
            include("$componentPath/api/**/*.java")
        })
        classpath = configurations["compileClasspath"].incoming.artifactView {
            componentFilter { id ->
                id !is ModuleComponentIdentifier ||
                    forbiddenApiGroups.none { id.group == it || id.group.startsWith("$it.") }
            }
        }.files
        destinationDirectory.set(layout.buildDirectory.dir("checks/integration-api"))
    }

    tasks.named("check") { dependsOn(checkIntegrationApi) }
}
