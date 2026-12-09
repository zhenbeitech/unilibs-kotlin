plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin jOOQ Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))
    // 分页信封与 REST 协议件 5.2.0 起归 unilibs-rest
    api(project(":unilibs-rest"))

    // RSQL/FIQL 查询语言解析（查询标准骨架 rsql 包使用；不暴露给下游 API）
    implementation(libs.rsql.parser)

    // jOOQ：使用 Spring Boot 官方 starter 作为入口（版本由 Spring Boot 4.1.0 BOM 管理）。
    // 必须 spring-boot-starter-jooq 而非裸 org.jooq:jooq —— 前者才包含 spring-boot-jooq 模块，
    // 其中含 DefaultConfigurationCustomizer 与 Spring 官方 JooqAutoConfiguration。
    api(libs.spring.boot.starter.jooq)

    // 可选数据库驱动（由应用按 profile 决定引入 MySQL/PostgreSQL/H2）
    compileOnly(libs.mysql.connector)
    compileOnly(libs.postgresql)
    compileOnly(libs.h2.database)

    // 测试依赖
    testImplementation(libs.spring.boot.starter.jdbc.test)
    testImplementation(libs.h2.database)
    testImplementation(libs.bundles.test)
}
