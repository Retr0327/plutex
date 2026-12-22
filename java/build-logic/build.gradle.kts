plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.spring.dependency.management.plugin)
    implementation(libs.spring.boot.plugin)
    implementation(libs.spotless.plugin)
    implementation(libs.pitest.plugin)

    implementation(platform(libs.spring.boot.bom))
    implementation(libs.testcontainers.mysql)
    implementation(libs.flyway.core)
    runtimeOnly(libs.flyway.mysql)
    runtimeOnly(libs.mysql.connector.java)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
