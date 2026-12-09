plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Cloud Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring Cloud 核心
    implementation(libs.spring.cloud.starter)
    implementation(libs.spring.cloud.starter.loadbalancer)
    implementation(libs.spring.cloud.starter.circuitbreaker.resilience4j)

    // 熔断限流
    implementation(libs.resilience4j.spring.boot3)
    implementation(libs.resilience4j.ratelimiter)

    // HTTP 客户端
    implementation(libs.spring.cloud.starter.openfeign)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // 服务发现（可选）
    compileOnly(libs.spring.cloud.starter.consul.discovery)
    compileOnly(libs.spring.cloud.starter.netflix.eureka.client)

    // 配置中心（可选）
    compileOnly(libs.spring.cloud.starter.config)
    compileOnly(libs.spring.cloud.starter.consul.config)

    // 监控（可选）
    compileOnly(libs.spring.boot.starter.actuator)
    compileOnly(libs.micrometer.registry.prometheus)


    // 测试依赖已在根项目中配置
}
