plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin I18n Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot 4.0 专用模块：Web MVC
    implementation(libs.spring.boot.starter.webmvc)

    // 工具类（common 已经暴露，这里不需要）
    // implementation(libs.commons.lang3)

    // JSON 处理（common 已经暴露，这里不需要）
    // implementation(libs.jackson.databind)
    // implementation(libs.jackson.module.kotlin)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.bundles.test)
}
