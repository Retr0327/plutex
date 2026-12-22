plugins {
    id("plutex.library-conventions")
}

dependencies {
    api(libs.jackson.core)

    implementation(libs.assertj.core)
    implementation(libs.jackson.annotations)
    implementation(libs.jackson.databind)
    compileOnly(libs.junit.jupiter.api)
}
