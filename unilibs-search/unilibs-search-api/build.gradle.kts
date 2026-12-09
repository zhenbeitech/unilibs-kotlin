plugins {
    `java-library`
    kotlin("jvm")
    `maven-publish`
}

description = "Unilibs Search API — vendor-neutral documents, filters and search operations"

// 生产契约只使用 JDK；不依赖 Spring、Redis、metadata 或宿主业务。
