plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin OpenAPI Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot 4.0 专用模块：Web MVC
    implementation(libs.spring.boot.starter.webmvc)

    // OpenAPI bundle
    // SpringDoc OpenAPI (支持 Spring Boot 4.x)
    // 使用 api 暴露给消费者，以便下游项目可以使用 OpenAPI 模型类（如 GroupedOpenApi、OpenAPI 等）
    api(libs.springdoc.openapi.starter.webmvc.ui)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.bundles.test)
}
