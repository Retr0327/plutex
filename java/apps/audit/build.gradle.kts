plugins {
    id("plutex.spring-conventions")
    id("plutex.mysql-integration-test")
}

dependencies {
    implementation(project(":libs:core:dbc"))
    implementation(project(":libs:core:ddd"))
    implementation(project(":libs:core:message"))
    implementation(project(":libs:integration:common"))

    implementation(libs.jackson.annotations)
    implementation(libs.bundles.jpa)
    implementation(libs.spring.context)
    implementation(libs.spring.web)

    testImplementation(testFixtures(project(":libs:integration:rdb")))
    testImplementation(testFixtures(project(":libs:integration:message")))
}
