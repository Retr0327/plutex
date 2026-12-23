plugins {
    id("plutex.boot-conventions")
}

dependencies {
    implementation(project(":libs:integration:common"))
    implementation(project(":libs:integration:message"))
    implementation(libs.spring.boot.starter.core)

    runtimeOnly(libs.spring.boot.starter.rabbitmq)
    runtimeOnly(libs.spring.boot.starter.data.jpa)
    runtimeOnly(libs.mysql.connector.java)
}
