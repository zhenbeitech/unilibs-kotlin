# 迁移指南

## 从旧版本迁移到基于 Spring Boot 4.0 的新版本

### 主要变化

#### 1. 依赖变化

**之前**（直接依赖 spring-kafka）:

```kotlin
api(libs.bundles.kafka)  // spring-kafka + spring-integration-kafka
```

**现在**（依赖官方 starter）:

```kotlin
api(libs.spring.boot.starter.kafka)  // Spring Boot 官方 Kafka Starter
```

#### 2. 配置项变化

##### 基础配置

所有 Spring Boot 原生配置保持不变，使用 `spring.kafka.*` 前缀：

```yaml
spring:
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: my-group
      enable-auto-commit: true
    producer:
      acks: all
      batch-size: 16384
```

这些配置 **无需修改**，继续使用。

##### SASL 认证配置

**之前**（使用自定义配置）:

```yaml
spring:
  kafka:
    auth:
      enable: 1
      username: your-username
      password: your-password
```

或

```yaml
unilibs:
  kafka:
    auth:
      enable: 1
      username: your-username
      password: your-password
```

**现在**（使用 Spring Boot 原生配置）:

```yaml
spring:
  kafka:
    properties:
      security.protocol: SASL_PLAINTEXT
      sasl.mechanism: PLAIN
      sasl.jaas.config: org.apache.kafka.common.security.plain.PlainLoginModule required username="your-username" password="your-password";
```

#### 3. 代码变化

##### 使用工具类

**无需修改**，继续使用：

```kotlin
@Service
class MessageService(
    private val kafkaSender: KafkaSender  // ✅ 继续工作
) {
    fun sendMessage() {
        kafkaSender.sendMsgToTopic("my-topic", data, isJson = true)
    }
}
```

##### 使用 KafkaTemplate

**无需修改**，继续使用：

```kotlin
@Service
class MessageService(
    private val kafkaTemplate: KafkaTemplate<String, Any>  // ✅ 继续工作
) {
    fun sendMessage() {
        kafkaTemplate.send("my-topic", "my-message")
    }
}
```

##### 监听消息

**无需修改**，继续使用：

```kotlin
@Component
class MessageListener {
    @KafkaListener(topics = ["my-topic"])  // ✅ 继续工作
    fun listen(message: String) {
        println("Received: $message")
    }
}
```

### 迁移步骤

#### 步骤 1: 更新依赖版本

```kotlin
// build.gradle.kts
dependencies {
    implementation("tech.zhenbei:unilibs-kafka-spring-boot-starter:3.0.1")  // 新版本
}
```

#### 步骤 2: 更新配置文件

如果你使用了 SASL 认证，需要调整配置：

**application.yml**:

```yaml
spring:
  kafka:
    # 原有配置保持不变
    bootstrap-servers: localhost:9092
    consumer:
      group-id: my-group
    producer:
      acks: all
    
    # 如果之前使用了 SASL 认证，改为以下配置
    properties:
      security.protocol: SASL_PLAINTEXT
      sasl.mechanism: PLAIN
      sasl.jaas.config: org.apache.kafka.common.security.plain.PlainLoginModule required username="${KAFKA_USERNAME}" password="${KAFKA_PASSWORD}";

# 删除以下配置（不再需要）
# unilibs:
#   kafka:
#     auth:
#       enable: 1
#       username: xxx
#       password: xxx
```

#### 步骤 3: 测试

1. 启动应用
2. 验证 Kafka 连接
3. 测试消息发送和接收
4. 检查日志是否有警告或错误

### 常见问题

#### Q1: 为什么要改用 Spring Boot 官方 starter？

**A:**

- **更好的兼容性**: 自动跟随 Spring Boot 版本升级
- **更少的维护**: 享受官方的 bug 修复和优化
- **标准化配置**: 与 Spring Boot 生态保持一致
- **更好的文档**: 官方文档更完善

#### Q2: 还有自定义配置吗？

**A:** 没有。新版本完全移除了自定义配置类，所有配置统一使用 Spring Boot 原生的 `spring.kafka.*` 前缀。这样更简洁、更标准。

#### Q3: 工具类（KafkaSender）的 API 有变化吗？

**A:** 没有变化，API 保持向后兼容。

#### Q4: 性能有影响吗？

**A:** 没有负面影响。新版本只是改变了依赖方式，复用官方的 Bean，性能保持一致。

### 高级配置

#### SSL/TLS 配置

```yaml
spring:
  kafka:
    properties:
      security.protocol: SSL
      ssl.truststore.location: classpath:kafka.client.truststore.jks
      ssl.truststore.password: ${TRUSTSTORE_PASSWORD}
      ssl.keystore.location: classpath:kafka.client.keystore.jks
      ssl.keystore.password: ${KEYSTORE_PASSWORD}
```

#### SASL_SSL 配置

```yaml
spring:
  kafka:
    properties:
      security.protocol: SASL_SSL
      sasl.mechanism: PLAIN
      sasl.jaas.config: org.apache.kafka.common.security.plain.PlainLoginModule required username="${KAFKA_USERNAME}" password="${KAFKA_PASSWORD}";
      ssl.truststore.location: classpath:kafka.client.truststore.jks
      ssl.truststore.password: ${TRUSTSTORE_PASSWORD}
```

#### SCRAM-SHA-256 认证

```yaml
spring:
  kafka:
    properties:
      security.protocol: SASL_PLAINTEXT
      sasl.mechanism: SCRAM-SHA-256
      sasl.jaas.config: org.apache.kafka.common.security.scram.ScramLoginModule required username="${KAFKA_USERNAME}" password="${KAFKA_PASSWORD}";
```

### 支持

如有问题，请：

1. 查看 [README.md](README.md)
2. 查看 [application-kafka-example.yml](src/main/resources/application-kafka-example.yml) 配置示例
3. 提交 Issue

### 版本对照表

| 旧版本 | 新版本 | Spring Boot 版本 | 说明                                   |
|--------|--------|------------------|----------------------------------------|
| 2.x    | 3.0.1  | 4.0.0-RC1        | 基于官方 starter，移除自定义 SASL 配置 |
