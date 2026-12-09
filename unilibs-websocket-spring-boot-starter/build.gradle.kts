plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin WebSocket Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))


    // Spring Boot WebSocket
    implementation(libs.spring.boot.starter.websocket)

    // WebSocket 客户端
    implementation(libs.java.websocket)

    // 工具类
    implementation(libs.commons.lang3)
    implementation(libs.hutool)

    // JSON 处理
    implementation(libs.jackson.databind)
    implementation(libs.jackson.module.kotlin)

    // 安全（可选）
    compileOnly(libs.spring.boot.starter.security)


    // 测试依赖已在根项目中配置
}
