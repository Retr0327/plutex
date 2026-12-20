plugins {
    id("plutex.spring-conventions")
    `java-test-fixtures`
}

dependencies {
    implementation(libs.spring.context)
    implementation(libs.spring.tx)

    testFixturesImplementation(libs.spring.context)
    testFixturesImplementation(libs.spring.test)

    testImplementation(libs.spring.test)
    testRuntimeOnly(libs.spring.jdbc)
}
