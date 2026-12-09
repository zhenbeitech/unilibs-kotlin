plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin IP Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot 4.0 专用模块：Web MVC
    implementation(libs.spring.boot.starter.webmvc)

    // IP bundle
    // IP 查询是核心功能，应该暴露
    api(libs.bundles.ip)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.bundles.test)
}
