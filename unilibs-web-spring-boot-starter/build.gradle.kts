plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Web Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot Web（使用 bundle，已包含 webmvc + validation）
    api(libs.bundles.web)

    // Jackson 处理（common 已经暴露，这里不需要）
    // implementation(libs.jackson.databind)
    // implementation(libs.jackson.module.kotlin)

    // 工具类（common 已经暴露，这里不需要）
    // implementation(libs.commons.lang3)
    // implementation(libs.commons.collections4)
    // implementation(libs.commons.io)

    // 可选依赖
    // compileOnly(libs.spring.boot.starter.security)

    // 常用工具库（common 已经暴露，这里不需要）
    // implementation(libs.hutool)


    // Spring Boot 4.0 测试模块：Web MVC Test
    // 使用专用的 webmvc-test starter，更精准的测试依赖
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.test)
}
