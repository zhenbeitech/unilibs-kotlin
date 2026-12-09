plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Security Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // 受众前缀守卫（tier 包）已于 2026-10-13 移交 iam kit（../unilibs-iam 的
    // iam-starter `tech.zhenbei.unilibs.iam.web.tier` 包）——tier 守卫只消费 iam 契约
    // （AuthWhitelist/BackendTier/LoginUserContext），随契约归位 iam 仓；security 回归
    // 零 iam 依赖的通用 Web 安全基建定位。

    // Security 本质上是为 Web 应用设计的，深度依赖 Servlet Filter 链和 Spring MVC
    // 使用完整的 starter 确保所有必要的自动配置都被正确加载
    // 注意：使用 implementation 而非 api，避免强制传递 Web 依赖给使用者
    implementation(libs.spring.boot.starter.webmvc)

    // AspectJ 运行时支持
    // Security 需要 AOP 用于：1) 自定义切面 @PreAuthenticatedAspect 2) 方法级安全 @EnableMethodSecurity
    // 只需要 aspectjweaver 运行时，不需要完整的 starter
    // 使用 implementation 而非 api，避免强制暴露 AOP 实现细节
    implementation(libs.aspectjweaver)

    // Bean Validation
    compileOnly(libs.jakarta.validation.api)

    // Spring Security（使用 bundle）
    // security 是核心功能，应该暴露
    api(libs.bundles.security)

    // JWT 处理（使用 bundle）
    // JWT 是核心功能，应该暴露
    api(libs.bundles.jwt)

    // 加密（common 已经暴露，这里不需要）
    // implementation(libs.bouncycastle)

    // ThreadLocal 传递（与 TransmittableThreadLocal 策略配套）
    api(libs.transmittable.thread.local)


    // Redis（用于会话管理）
    // compileOnly(libs.spring.boot.starter.data.redis)
    // compileOnly(libs.redisson.spring.boot.starter)


    // Spring Boot 4.0 测试模块：Security Test
    testImplementation(libs.bundles.test)
    testImplementation(libs.spring.boot.starter.security.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
}
