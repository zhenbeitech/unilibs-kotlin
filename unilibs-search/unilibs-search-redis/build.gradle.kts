plugins {
    `java-library`
    kotlin("jvm")
    `maven-publish`
}

description = "Unilibs Search Redis — Redis Search/JSON adapter with host-provided connections"

dependencies {
    api(platform(project(":unilibs-dependencies")))
    api(project(":unilibs-search:unilibs-search-api"))
    // StringRedisTemplate 出现在适配器构造参数中；连接由宿主提供，不引入 Redis starter。
    api(libs.spring.data.redis)
    implementation("io.lettuce:lettuce-core")
    // 本次逐字搬迁保留 Jackson 2 编码；不向 API 暴露 Jackson 类型。
    implementation(libs.jackson.databind)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test>().configureEach {
    // Gradle daemon 的 -D 参数不会自动传给测试进程，只转发此测试命名空间。
    System.getProperties().stringPropertyNames()
        .filter { it.startsWith("search.redis.it.") }
        .forEach { systemProperty(it, System.getProperty(it)) }
}
