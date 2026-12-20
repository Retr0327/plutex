plugins {
    id("plutex.library-conventions")
}

dependencies {
    api(libs.jackson.core)
    api(libs.jackson.databind)

    implementation(libs.jackson.annotations)
}
