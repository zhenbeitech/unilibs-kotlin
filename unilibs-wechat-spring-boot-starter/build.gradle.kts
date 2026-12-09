plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin WeChat Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring 框架（核心）
    // common 已经暴露，这里不需要
    // implementation(libs.spring.web)
    // implementation(libs.spring.context)
    // implementation(libs.spring.aop)
    // implementation(libs.spring.webmvc)

    // WeChat bundle
    // 微信集成是核心功能，应该暴露
    api(libs.bundles.wechat)

    // Redis（用于存储，可选）
    // compileOnly(libs.spring.boot.starter.data.redis)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.bundles.test)
    // 为 WebApplicationContextRunner 提供 Servlet API
    testImplementation(libs.jakarta.servlet.api)
}
