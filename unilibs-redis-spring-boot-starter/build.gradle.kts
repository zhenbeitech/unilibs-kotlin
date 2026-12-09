plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Redis Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // 直接依赖 Spring Boot 官方 Redis Starter，最大化复用
    // 这会自动引入：
    // - spring-boot-starter-data-redis (包含 spring-data-redis)
    // - spring-boot-starter-cache (缓存抽象)
    // - lettuce-core (默认客户端，可以选择排除)
    api(libs.spring.boot.starter.data.redis) {
        // 如果不需要 Lettuce，可以排除
        // exclude(group = "io.lettuce", module = "lettuce-core")
    }

    // 缓存支持
    api(libs.spring.boot.starter.cache)

    // Redisson 扩展：提供 Spring Boot 没有的分布式特性
    // - 分布式锁
    // - 分布式对象
    // - 分布式集合
    api(libs.redisson.spring.data)

    // 可选：Jedis 客户端（如果需要使用 Jedis 替代 Lettuce）
    // compileOnly(libs.jedis)

    // 分布式锁（可选依赖，由应用决定是否使用）
    compileOnly(libs.lock4j)


    // 测试依赖


    testImplementation(libs.spring.boot.starter.data.redis.test)
    testImplementation(libs.embedded.redis)
    testImplementation(libs.bundles.test)
}
