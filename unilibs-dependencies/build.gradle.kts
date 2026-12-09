plugins {
    `java-platform`
    `maven-publish`
}

description = "Unilibs Kotlin Dependencies - Bill of Materials"

// 配置 Java Platform，用于依赖版本管理
javaPlatform {
    allowDependencies()
}

dependencies {
    // 继承官方 BOM，获得它们的版本约定
    api(platform(libs.spring.boot.dependencies))
    api(platform(libs.spring.cloud.dependencies))
    api(platform(libs.spring.ai.bom))

    // Spring Boot BOM 已管理配置处理器、JUnit、AspectJ 等坐标。
    // 不要在 constraints 中重复添加未带版本的别名，否则 Maven POM 无法表达这些约束。

    // Kotlin BOM
    api(platform(libs.kotlin.bom))

    // MyBatis Plus BOM
    api(platform(libs.mybatis.plus.bom))


    // 在官方 BOM 基础上，补充或覆盖特定版本
    constraints {
        // OpenAPI / Swagger：原由 knife4j-dependencies BOM 提供，移除 knife4j 后改由本 BOM 统一管理，
        // 并与 springdoc-openapi 3.0.3 父 BOM 的 swagger-api.version (2.2.47) 对齐。
        api(libs.swagger.annotations)
        api(libs.swagger.annotations.jakarta)

        // 数据库相关
        api(libs.mybatis.plus.join)
        api(libs.dynamic.datasource)
        api(libs.druid)
        api(libs.redisson)
        api(libs.redisson.spring.data)

        // MQTT
        api(libs.paho.mqtt.v3)
        api(libs.paho.mqtt.v5)

        // HTTP/WebSocket
        api(libs.okhttp)
        api(libs.okhttp.sse)
        api(libs.okhttp.logging)
        api(libs.java.websocket)

        // Token
        api(libs.jjwt.api)
        api(libs.jjwt.impl)
        api(libs.jjwt.jackson)

        // 工具类
        api(libs.transmittable.thread.local)
        api(libs.hutool)
        api(libs.guava)
        api(libs.commons.collections4)
        api(libs.commons.beanutils)
        api(libs.commons.text)
        api(libs.commons.io)
        api(libs.commons.validator)
        api(libs.commons.fileupload)

        // IP
        api(libs.ip2region)

        // 加密：BouncyCastle 自持 1.87 高于 Spring Cloud BOM 的 1.86，是有意覆盖，保留约束
        api(libs.bouncycastle)

        // 文档处理
        api(libs.easypoi.base)
        api(libs.easypoi.web)
        api(libs.easypoi.annotation)
        api(libs.tika.core)
        api(libs.jsoup)

        // 云服务
        api(libs.qiniu.sdk)
        api(libs.aliyun.core)
        api(libs.aliyun.oss)
        api(libs.aliyun.vod)
        api(libs.tencent.cos)
        api(libs.aliyun.sms)

        // 微信相关
        api(libs.wechat.cp)
        api(libs.wechat.mp)
        api(libs.wechat.miniapp)
        api(libs.wechat.open)
        api(libs.wechat.pay)

        // 分布式锁
        api(libs.lock4j)

        // Spring Boot Admin
        api(libs.spring.boot.admin)

        // 自研模块版本约束（供 Maven 项目直接引用这些坐标而无需写版本号）
        api(libs.unilibs.common)
        api(libs.unilibs.i18n.spring.boot.starter)
        api(libs.unilibs.logger.spring.boot.starter)
        api(libs.unilibs.ip.spring.boot.starter)
        api(libs.unilibs.mybatis.spring.boot.starter)
        api(libs.unilibs.redis.spring.boot.starter)
        api(libs.unilibs.elasticsearch.spring.boot.starter)
        api(libs.unilibs.kafka.spring.boot.starter)
        api(libs.unilibs.mqtt.spring.boot.starter)
        api(libs.unilibs.cloud.spring.boot.starter)
        api(libs.unilibs.resource.spring.boot.starter)
        api(libs.unilibs.web.spring.boot.starter)
        api(libs.unilibs.websocket.spring.boot.starter)
        api(libs.unilibs.security.spring.boot.starter)
        api(libs.unilibs.job.core)
        api(libs.unilibs.job.spring.boot.starter)
        api(libs.unilibs.openapi.spring.boot.starter)
        api(libs.unilibs.sms.spring.boot.starter)
        api(libs.unilibs.wecom.spring.boot.starter)
        api(libs.unilibs.wehook.core)
        api(libs.unilibs.wehook.client)
        api(libs.unilibs.wehook.relay)
        api(libs.unilibs.wehook.spring.boot.starter)
        api(libs.unilibs.wechat.spring.boot.starter)
        api(libs.unilibs.ai.spring.boot.starter)
        api(libs.unilibs.jooq.spring.boot.starter)
        api(libs.unilibs.iam.api)
        api(libs.unilibs.iam.local.biz)
        api(libs.unilibs.iam.local.spring.boot.starter)
        api(libs.unilibs.metadata.api)
        api(libs.unilibs.metadata.core)
        api(libs.unilibs.metadata.spring.boot.starter)
        api(libs.unilibs.rest)
        api(libs.unilibs.search.api)
        api(libs.unilibs.search.redis)
        api(libs.unilibs.dsl.api)
        api(libs.unilibs.dsl.core)
        api(libs.unilibs.dsl.spring.boot.starter)
    }
}
