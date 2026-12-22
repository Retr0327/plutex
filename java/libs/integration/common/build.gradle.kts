plugins {
    id("plutex.spring-conventions")
}

dependencies {
    api(project(":libs:core:ddd"))
    api(libs.jackson.annotations)
    api(libs.jakarta.validation.api)

    implementation(libs.spring.boot.core)
    implementation(libs.spring.context)

    testRuntimeOnly(libs.spring.boot.starter.validation)
}
