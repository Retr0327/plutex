plugins {
    id("plutex.spring-conventions")
}

dependencies {
    implementation(libs.jackson.databind)
    implementation(libs.spring.boot.autoconfigure)
    implementation(libs.spring.context)
    implementation(libs.spring.data.redis)
}
