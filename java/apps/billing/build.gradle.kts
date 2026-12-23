plugins {
    id("plutex.spring-conventions")
    id("plutex.mysql-integration-test")
}

dependencies {
    implementation(project(":libs:core:common"))
    implementation(project(":libs:core:dbc"))
    implementation(project(":libs:core:ddd"))
    implementation(project(":libs:core:message"))
    implementation(project(":libs:integration:common"))
    implementation(project(":libs:integration:rdb"))

    implementation(libs.jackson.annotations)
    implementation(libs.bundles.jpa)
    implementation(libs.jakarta.validation.api)
    implementation(libs.spring.context)
    implementation(libs.spring.web)

    testImplementation(libs.mockito.core)
    testImplementation(testFixtures(project(":libs:integration:rdb")))
    testImplementation(project(":libs:integration:message"))
    testImplementation(testFixtures(project(":libs:integration:message")))
}
