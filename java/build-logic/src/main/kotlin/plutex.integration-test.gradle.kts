plugins {
    java
}

val integrationTag = "integration"

tasks.test {
    useJUnitPlatform { excludeTags(integrationTag) }
}

testing.suites.named<JvmTestSuite>("test") {
    targets.register("integrationTest") {
        testTask.configure {
            description = "Runs tests tagged with '$integrationTag'."
            useJUnitPlatform { includeTags(integrationTag) }
            shouldRunAfter(tasks.test)
        }
    }
}
