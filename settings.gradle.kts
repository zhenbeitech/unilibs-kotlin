rootProject.name = "unilibs-parent"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

// 包含所有子模块
// 部分模块族（unilibs-dsl、unilibs-iam 等）拆出为独立仓库，Maven 坐标与发布流程
// 不变——本仓的 unilibs-dependencies BOM 仍保留这些坐标的版本约束（供 Maven 消费方
// 引用）；本仓对拆出族保持零依赖。
include("unilibs-dependencies")
include("unilibs-common")
// unilibs-query 并入 unilibs-rest：查询/分页协议件出自 unilibs-rest 的 query/pagination 包
include("unilibs-rest")
include("unilibs-search:unilibs-search-api")
include("unilibs-search:unilibs-search-redis")
include("unilibs-i18n-spring-boot-starter")
include("unilibs-logger-spring-boot-starter")
include("unilibs-ip-spring-boot-starter")
include("unilibs-mybatis-spring-boot-starter")
include("unilibs-redis-spring-boot-starter")
include("unilibs-elasticsearch-spring-boot-starter")
include("unilibs-kafka-spring-boot-starter")
include("unilibs-mqtt-spring-boot-starter")
include("unilibs-cloud-spring-boot-starter")
include("unilibs-resource-spring-boot-starter")
include("unilibs-web-spring-boot-starter")
include("unilibs-websocket-spring-boot-starter")
include("unilibs-security-spring-boot-starter")
include("unilibs-job-core")
include("unilibs-job-spring-boot-starter")
include("unilibs-openapi-spring-boot-starter")
include("unilibs-sms-spring-boot-starter")
include("unilibs-wecom-spring-boot-starter")
include("unilibs-wechat-spring-boot-starter")
include("unilibs-ai-spring-boot-starter")
include("unilibs-jooq-spring-boot-starter")
