plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.spring")
    `maven-publish`
}

description = "Unilibs Kotlin AI Spring Boot Starter（Spring AI 2.0 门面：多 provider / mock / 结构化输出）"

dependencies {
    // 核心依赖
    api(project(":unilibs-common"))

    // Spring AI 核心抽象（ChatModel/ChatOptions/消息/转换器）——门面契约的公共类型，暴露
    api(libs.spring.ai.model)
    // ChatClient 便利层（ChatService 基于 ChatClient 的场景）——暴露
    api(libs.spring.ai.client.chat)

    // OpenAI 兼容实现（官方 openai-java SDK 底座）。多 provider 由本框架按配置手工构建
    // ChatModel，不再依赖官方 model starter 的单例 autoconfig，故降为 implementation：
    // 消费方只应依赖本框架门面类型，Spring AI/OpenAI SDK 的类型变动被挡在框架内部。
    implementation(libs.spring.ai.openai)
    // Spring AI 重试异常体系（TransientAiException 等）——异常分类用
    implementation(libs.spring.ai.retry)

    // VectorStore 抽象与 Document 模型（DocumentService 用）——暴露
    api(libs.spring.ai.vector.store)

    // Micrometer 指标桥（MicrometerAiCallListener）——compileOnly 守门：
    // 消费方带 actuator（MeterRegistry 在场）才激活，不把监控栈强加给所有消费方
    compileOnly(libs.micrometer.core)

    // 说明：pdf/tika document reader 从依赖中移除（无代码引用，避免把重型解析器传给所有
    // 消费方）。需要文档读取的消费方自行添加对应 artifact。
    // 说明：okhttp 不在本模块显式声明，靠 spring-ai-openai 的传递依赖（4.12.0）+ 家族平台
    // 同版对齐（unilibs-dependencies）。切勿把家族 okhttp 约束升到 5.x：okhttp 5 是 KMP 发布，
    // 根 artifact 是零类空壳、真身在 okhttp-jvm 且根 pom 无该依赖边——凡不读 Gradle
    // module metadata 的解析（Maven 布局本地仓、Maven 消费方）只会拿到空壳 jar，
    // OpenAiSetup 构建客户端即 NoClassDefFoundError（本仓 4.5.1 之前的测试失败根因）。

    // Test dependencies
    testImplementation(libs.micrometer.core)
    testImplementation(libs.spring.boot.starter.webmvc)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.bundles.test)
}
