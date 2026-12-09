plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Job Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Job 契约层（JobHandler / JobLogFrameworkService / JobDataKeyEnum，包名不变）
    // api 重导出：既有下游经 starter 引用同包类的 import 零改动
    api(project(":unilibs-job-core"))

    // Spring Boot Quartz
    // Quartz 是核心功能，应该暴露
    api(libs.spring.boot.starter.quartz)

    // Jakarta EE
    compileOnly(libs.jakarta.validation.api)

    // Thread 
    // ThreadLocal 传递是核心功能，应该暴露
    api(libs.transmittable.thread.local) // 解决 ThreadLocal 父子线程的传值问题

    // 常用工具库（common 已经暴露，这里不需要）
    // implementation(libs.hutool)


    // Test dependencies
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.bundles.test)
}
