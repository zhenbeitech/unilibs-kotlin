plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Resource Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot 4.0 专用模块：Web MVC
    implementation(libs.spring.boot.starter.webmvc)

    // Bean Validation
    compileOnly(libs.jakarta.validation.api)

    // Resource bundle
    // 资源管理是核心功能，应该暴露
    api(libs.bundles.resource)

    // 额外的文档处理依赖
    // 文档处理是核心功能，应该暴露
    api(libs.bundles.document)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.bundles.test)
}
