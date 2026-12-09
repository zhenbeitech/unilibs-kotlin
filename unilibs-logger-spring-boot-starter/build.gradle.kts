plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Logger Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring 框架（核心）
    api(libs.spring.web)

    // Spring Boot 4.0 核心模块 + AOP
    api(libs.spring.boot.starter.aspectj)

    // Spring Boot 日志 bundle
    api(libs.bundles.logger)

    // Jakarta API
    compileOnly(libs.jakarta.servlet.api)

    // 可选的存储支持
    compileOnly(libs.spring.boot.starter.data.jpa)
    compileOnly(libs.spring.boot.starter.data.mongodb)
    compileOnly(libs.spring.boot.starter.data.elasticsearch)


    // 常用工具库（common 已经暴露，这里不需要）
    // implementation(libs.hutool)


    // Spring Boot 4.0 测试模块


    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.test)
}
