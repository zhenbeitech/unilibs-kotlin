plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

tasks.test {
    useJUnitPlatform()
    failOnNoDiscoveredTests = false
}

description = "Unilibs Kotlin WeCom Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))


    // WeCom bundle
    // 企业微信集成是核心功能，应该暴露
    api(libs.bundles.wecom)

    // Redisson：UniWecomServiceBuilder 构造 WxCp(Tp)RedissonConfigImpl 需要 RedissonClient。
    // 编译期可见即可；运行时由消费方的 unilibs-redis-spring-boot-starter 提供。
    compileOnly(libs.redisson)

    // 常用工具库（common 已经暴露，这里不需要）
    // implementation(libs.hutool)


    // Spring Boot 4.0 测试模块
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.bundles.test)
}
