plugins {
    id("plutex.spring-conventions")
    id("plutex.mysql-integration-test")
    `java-test-fixtures`
}

dependencies {
    implementation(project(":libs:core:ddd"))
    implementation(project(":libs:core:message"))
    implementation(project(":libs:integration:common"))

    implementation(libs.amqp.client)
    implementation(libs.bundles.jpa)
    implementation(libs.spring.amqp)
    implementation(libs.spring.context)
    implementation(libs.spring.rabbit)

    testFixturesApi(project(":libs:core:ddd"))
    testFixturesApi(project(":libs:core:message"))
    testFixturesImplementation(libs.spring.context)
    testFixturesImplementation(libs.spring.test)
    testFixturesImplementation(libs.spring.jdbc)

    testCompileOnly(project(path = ":libs:integration:common", configuration = "testConfigElements"))
    testImplementation(testFixtures(project(":libs:integration:rdb")))
}
