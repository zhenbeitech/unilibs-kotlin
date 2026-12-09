plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin SMS Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))


    // 阿里云短信
    // SMS 是核心功能，应该暴露
    api(libs.aliyun.sms)

    // HTTP 客户端
    // SMS 需要 HTTP 客户端，应该暴露
    api(libs.okhttp)
    api(libs.okhttp.logging)

    // 工具类（common 已经暴露，这里不需要）
    // implementation(libs.commons.lang3)
    // implementation(libs.hutool)

    // JSON 处理（common 已经暴露，这里不需要）
    // implementation(libs.jackson.databind)
    // implementation(libs.jackson.module.kotlin)

    // 模板引擎（可选）
    compileOnly(libs.spring.boot.starter.thymeleaf)
    compileOnly(libs.spring.boot.starter.freemarker)


    // 测试依赖已在根项目中配置
}
