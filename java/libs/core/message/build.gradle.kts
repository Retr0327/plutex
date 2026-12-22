plugins {
    id("plutex.library-conventions")
    id("plutex.integration-test")
}

dependencies {
    api(project(":libs:core:ddd"))
    api(libs.amqp.client)

    implementation(project(":libs:core:common"))

    testImplementation(libs.awaitility)
    testImplementation(libs.mockito.core)
    testImplementation(libs.testcontainers.rabbitmq)
}
