plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin MQTT Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot 4.0 专用模块：Web MVC（MQTT 需要 Web 支持）
    implementation(libs.spring.boot.starter.webmvc)

    api(libs.spring.boot.starter.integration)


    // MQTT bundle
    // MQTT 是核心功能，应该暴露
    api(libs.bundles.mqtt)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.integration.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.test)
    testImplementation(libs.testcontainers.junit.jupiter)
}
