plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
    kotlin("plugin.jpa")
}

description = "Unilibs Kotlin MyBatis Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))
    // 分页信封与 REST 协议件 5.2.0 起归 unilibs-rest
    api(project(":unilibs-rest"))

    // 只需要 Spring MVC 注解和基础类，不需要完整的 Web 栈
    // 使用 compileOnly，让使用者自己决定是否引入 Web 环境
    compileOnly(libs.spring.webmvc)

    // MyBatis bundle
    api(libs.bundles.mybatis)

    // 可选数据库驱动
    compileOnly(libs.mysql.connector)
    compileOnly(libs.postgresql)
    compileOnly(libs.h2.database)

    // 分页插件（可选）
    // compileOnly(libs.pagehelper)


    // Bean Validation
    compileOnly(libs.jakarta.validation.api)


    // Spring Boot 4.0 测试模块：Web MVC Test
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.boot.starter.jdbc.test)
    testImplementation(libs.h2.database)
}
