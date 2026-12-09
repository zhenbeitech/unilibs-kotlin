plugins {
    `java-library`
    kotlin("jvm")
    `maven-publish`
}

description = "Unilibs Kotlin Job Core"

dependencies {
    // 日志门面：Slf4jJobLogFrameworkService 兜底实现直接落 slf4j
    api(libs.slf4j.api)

    // Bean Validation（JobLogFrameworkService 接口签名上的注解，编译期即可，不向下游传递）
    compileOnly(libs.jakarta.validation.api)

    // 测试依赖已在根项目中配置
}
