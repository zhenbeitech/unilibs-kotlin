plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Common Library"

dependencies {
    // Kotlin 标准库已在根项目中配置

    // Spring 框架（核心）
    // common 模块被所有 starter 使用，这些依赖应该暴露
    // api(libs.spring.context)
    // api(libs.spring.aop)
    // api(libs.spring.web)
    api(libs.spring.webmvc)

    // Spring Boot 的基础框架，提供自动配置、约定优于配置等核心功能
    api(libs.spring.boot)

    // AspectJ（SpringExpressionUtils 依赖 JoinPoint / MethodSignature）
    api(libs.aspectjweaver)

    // 日志
    api(libs.slf4j.api)

    // 姓名拼音检索（NamePinyin：中文→全拼/简拼，写入物化与内存匹配共用）
    implementation(libs.pinyin4j)

    // Bean Validation
    compileOnly(libs.jakarta.validation.api)
    // Servlet API
    compileOnly(libs.jakarta.servlet.api)


    // 常用工具库
    // 这些是基础工具，应该暴露给使用者
    api(libs.guava)
    api(libs.commons.lang3)
    api(libs.commons.collections4)
    api(libs.commons.io)
    api(libs.hutool)

    // JSON 处理
    api(libs.jackson.databind)
    api(libs.jackson.module.kotlin)

    // 加密相关
    api(libs.bouncycastle)

    // 测试依赖已在根项目中配置
}
