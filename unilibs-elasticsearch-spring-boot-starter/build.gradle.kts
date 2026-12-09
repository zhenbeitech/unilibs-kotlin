plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin Elasticsearch Spring Boot Starter"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // 直接依赖 Spring Boot 官方 Elasticsearch Starter，最大化复用
    // 这会自动引入：
    // - spring-data-elasticsearch (Spring Data Elasticsearch 核心)
    // - elasticsearch-java (Elasticsearch Java Client)
    // - elasticsearch-rest-client (REST 客户端)
    api(libs.spring.boot.starter.data.elasticsearch) {
        // 排除 Sniffer（节点嗅探器）
        // 如果是单节点或不需要自动发现集群节点，可以排除此依赖
        exclude(group = "co.elastic.clients", module = "elasticsearch-rest-client-sniffer")
    }


    // Spring Boot 4.0 测试模块：Elasticsearch Test


    testImplementation(libs.spring.boot.starter.data.elasticsearch.test)
    testImplementation(libs.testcontainers.elasticsearch)
    testImplementation(libs.testcontainers.junit.jupiter)
}
