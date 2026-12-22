plugins {
    id("plutex.boot-conventions")
}

dependencies {
    implementation(project(":libs:integration:common"))

    implementation(libs.spring.boot.starter.webmvc)

    runtimeOnly(project(":apps:audit"))
    runtimeOnly(project(":apps:billing"))
    runtimeOnly(project(":libs:integration:message"))
    runtimeOnly(project(":libs:integration:redis"))

    runtimeOnly(libs.spring.boot.starter.actuator)
    runtimeOnly(libs.spring.boot.starter.rabbitmq)
    runtimeOnly(libs.spring.boot.starter.data.jpa)
    runtimeOnly(libs.spring.boot.starter.data.redis) {
        because("RedisConfig needs the Lettuce connection factory provided by Spring Boot")
    }
    runtimeOnly(libs.spring.boot.starter.validation)
    runtimeOnly(libs.spring.boot.starter.flyway)
    runtimeOnly(libs.flyway.mysql)
    runtimeOnly(libs.mysql.connector.java)

    developmentOnly(libs.spring.boot.devtools)
}
