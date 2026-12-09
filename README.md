# unilibs-kotlin

> Part of the [unilibs](https://github.com/zhenbeitech) family.

A family of Kotlin Spring Boot starters — shared technical infrastructure with zero business
logic. Every module is technology-only: mechanisms live here, product code stays in your
application. Nothing in this repository depends on any specific business domain.

All modules publish under the `tech.zhenbei` group and are versioned together
via the `unilibs-dependencies` BOM.

## Requirements

- Java 21+
- Gradle 8.12+ (wrapper included)
- Kotlin 2.1.20+

## Modules

| Module | Description |
|---|---|
| `unilibs-dependencies` | Bill of Materials (`java-platform`): aligns Spring Boot / Spring Cloud / Spring AI BOMs and pins versions for the whole family. |
| `unilibs-common` | Common utilities: credential cryptography (AES-256-GCM cipher, HMAC blind index), JSON merge-patch helpers, PII masking. |
| `unilibs-rest` | REST protocol toolkit: pagination and query (RSQL) protocol types, RFC 7807 problem details, web plumbing. |
| `unilibs-search-api` | Vendor-neutral search contracts: typed condition trees, sorting/pagination, batch per-item results. |
| `unilibs-search-redis` | Redis Search/JSON adapter implementing the search contracts on Spring Data Redis + Lettuce. |
| `unilibs-i18n-spring-boot-starter` | Internationalization: locale resolution and message utilities. |
| `unilibs-logger-spring-boot-starter` | Declarative operation logging via annotations and AOP, with monitoring hooks. |
| `unilibs-ip-spring-boot-starter` | IP-to-geolocation resolution based on ip2region. |
| `unilibs-mybatis-spring-boot-starter` | MyBatis conventions and base types, including a transparent credential-cipher `TypeHandler` (encrypt on write, decrypt on read). |
| `unilibs-redis-spring-boot-starter` | Redis usage helpers and configuration on top of Spring Data Redis. |
| `unilibs-elasticsearch-spring-boot-starter` | Elasticsearch document, index, query and node services built on the official Java client. |
| `unilibs-kafka-spring-boot-starter` | Kafka messaging enhancements over the official Spring Boot starter: simplified send API and SASL authentication. |
| `unilibs-mqtt-spring-boot-starter` | MQTT publishing/subscription with channel and handler abstractions. |
| `unilibs-cloud-spring-boot-starter` | Spring Cloud baseline: OpenFeign, load balancing, Resilience4j circuit breaking and rate limiting; optional service discovery and config center. |
| `unilibs-resource-spring-boot-starter` | Cloud storage resource access: unified upload/download APIs for Qiniu, Alibaba Cloud OSS, Tencent Cloud COS and AWS S3 (including self-hosted S3-compatible storage such as MinIO). |
| `unilibs-web-spring-boot-starter` | Spring MVC conveniences: filters, interceptors and converters. |
| `unilibs-websocket-spring-boot-starter` | Spring Boot WebSocket baseline wiring. |
| `unilibs-security-spring-boot-starter` | Generic web security infrastructure: annotations, AOP guards, request context; no dependency on any identity product. |
| `unilibs-job-core` | Job model core shared by the job starter. |
| `unilibs-job-spring-boot-starter` | Scheduled and asynchronous task processing built on Quartz and Spring Async. |
| `unilibs-openapi-spring-boot-starter` | OpenAPI documentation auto-configuration based on SpringDoc. |
| `unilibs-sms-spring-boot-starter` | SMS sending abstraction with pluggable providers (Alibaba Cloud SMS included). |
| `unilibs-wecom-spring-boot-starter` | WeCom (WeChat Work) integration: users, departments, messaging, OAuth2. |
| `unilibs-wechat-spring-boot-starter` | WeChat ecosystem integration: Official Account, Mini Program and Pay service facades. |
| `unilibs-ai-spring-boot-starter` | AI invocation facade on Spring AI: multi-provider routing, operation-based routing, structured output with validation retry, rate limiting, batch execution, call-record observation, guardrails, embeddings, vector store / chat memory / RAG building blocks. |
| `unilibs-jooq-spring-boot-starter` | jOOQ conventions: pagination clamping, RSQL-to-Condition compilation, LIKE escaping helpers. |

## Quick start

Gradle Kotlin DSL — import the BOM, then add starters without versions:

```kotlin
dependencies {
    implementation(platform("tech.zhenbei:unilibs-dependencies:5.4.0"))

    // pick the starters you need, e.g.:
    implementation("tech.zhenbei:unilibs-common")
    implementation("tech.zhenbei:unilibs-rest")
    implementation("tech.zhenbei:unilibs-mybatis-spring-boot-starter")
    implementation("tech.zhenbei:unilibs-redis-spring-boot-starter")
}
```

Starter auto-configuration activates through the standard
`META-INF/spring/...AutoConfiguration.imports` mechanism; every bean is overridable via
`@ConditionalOnMissingBean`, and each starter switches off with its own
`unilibs.*.enabled=false` property. See each module's `README.md` for
configuration details.

## Building from source

```bash
./gradlew build          # build + test everything
./gradlew test           # tests only
./gradlew publishAllToMavenLocal   # install all artifacts into the local Maven repository
```

## License

Licensed under the [Apache License, Version 2.0](LICENSE).
Copyright 2026 zhenbeitech.
