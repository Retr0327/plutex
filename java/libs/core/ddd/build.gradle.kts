plugins {
    id("plutex.library-conventions")
}

dependencies {
    implementation(project(":libs:core:common"))
    implementation(libs.org.json)
}
