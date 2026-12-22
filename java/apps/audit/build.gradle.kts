plugins {
    id("plutex.spring-conventions")
    id("plutex.mysql-integration-test")
}

dependencies {
    implementation(project(":libs:core:dbc"))
    implementation(project(":libs:core:ddd"))
    implementation(project(":libs:core:message"))
    implementation(project(":libs:integration:contract"))
    implementation(project(":libs:integration:rdb"))

    implementation(libs.jackson.annotations)
    implementation(libs.jakarta.persistence.api)
    implementation(libs.spring.boot.persistence)
    implementation(libs.spring.context)
    implementation(libs.spring.data.jpa)
    implementation(libs.spring.tx)
    implementation(libs.spring.web)

    testImplementation(libs.spring.boot.autoconfigure)
    testImplementation(libs.spring.boot.starter.data.jpa)
    testImplementation(testFixtures(project(":libs:integration:rdb")))
    testRuntimeOnly(libs.mysql.connector.java)
}
