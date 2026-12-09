plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Kafka Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Boot 4.0 官方 Kafka Starter
    // 使用官方 starter 作为基础，提供标准的 Kafka 配置和自动装配
    // 你的 starter 在此之上提供增强功能（如 KafkaSender 等工具类）
    api(libs.spring.boot.starter.kafka)

    // 如果需要 Spring Integration Kafka 的额外功能，可以单独引入
    // implementation(libs.spring.integration.kafka)


    // Spring Boot 4.0 测试模块：Kafka Test
    // testImplementation(libs.spring.boot.starter.kafka.test)


    testImplementation(libs.bundles.test)
}
