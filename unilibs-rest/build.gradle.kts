plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description =
    "Unilibs Rest — REST 协议件全家桶（对齐 unilibs-go/rest 六包形态，2026-10-28 自 unilibs-query 并入归位）：" +
        "problem = RFC 9457 problem+json 单一错误契约（信封/码表/注册/语言协商）；" +
        "pagination = 分页协议（offset/cursor 信封 + Link 头 + cursor 编解码 + 唯一列守卫）；" +
        "query = RSQL filter/sort 解析骨架 + keyset 谓词编译；web = problem+json 统一出口（advice）"

dependencies {
    // 信封序列化注解（Problem/PageResult/CursorPage 的 @JsonProperty；J2/J3 两代共用注解构件）
    api(libs.jackson2.annotations)
    // RSQL/FIQL 标准解析器（AST）；query 包在其上叠值转换/护栏/归约骨架
    api(libs.rsql.parser)
    // web 包统一出口（advice）绑 Spring MVC 异常体系——家族 HTTP 传输层即 Spring MVC
    //（对标 go edge 只依赖 net/http 的定位：Kotlin 侧的「传输层标准库」是 spring-webmvc）
    api(libs.spring.webmvc)
    // 遗留 int 码异常族的出口适配（advice 把 UniAbstractException 按状态桶转 problem+json；
    // Kotlin 渐进迁移策略——遗留族留 common 原地，Go 侧适配层已全删见其第四批）
    // ——全模块唯一一处 common 依赖，仅为 advice 转换
    api(project(":unilibs-common"))
    // cursor 编解码（JSON + URL-safe base64）的 JSON 序列化；仅内部使用不外泄
    implementation(libs.jackson.databind)
    // 字段级校验异常（ConstraintViolationException）编译期需要，运行时由宿主 validation starter 提供
    compileOnly(libs.jakarta.validation.api)
    // Servlet API（advice handler 取 requestURI/lang 参数/回写头）由宿主 web 容器提供
    compileOnly(libs.jakarta.servlet.api)

    testImplementation(libs.jackson.databind)
    testImplementation(libs.jakarta.servlet.api) // compileOnly 的 servlet API 在测试侧显式给出
    testImplementation(libs.assertj.core)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
