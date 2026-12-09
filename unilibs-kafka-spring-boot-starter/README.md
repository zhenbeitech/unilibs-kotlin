# Unilibs Kafka Spring Boot Starter

基于 Spring Boot 官方 Kafka Starter 的增强封装，提供简化的消息发送 API 和 SASL 认证支持。

## 设计理念

- **复用官方能力**: 基于 `spring-boot-starter-kafka`，充分利用官方的自动配置
- **增强而非重复**: 只提供工具类封装和扩展配置，不重复创建基础 Bean
- **配置隔离**: 使用 `unilibs.kafka.*` 前缀管理扩展配置，避免与原生配置冲突

## 功能特性

### 1. 简化的消息发送 API

提供两个工具类简化 Kafka 消息发送：

- `KafkaSender`: 异步发送
- `KafkaSenderSync`: 同步发送

### 2. 完全基于 Spring Boot 官方 Starter

- 无额外配置项，保持简洁
- 完全复用官方的自动配置和 Bean
- 通过 `@ConditionalOnClass` 自动检测 Kafka 环境

## 快速开始

### 1. 添加依赖

```kotlin
dependencies {
    implementation("tech.zhenbei:unilibs-kafka-spring-boot-starter:${version}")
}
```

### 2. 配置文件

```yaml
# Spring Boot 原生 Kafka 配置
spring:
  kafka:
    bootstrap-servers: localhost:9092
    consumer:
      group-id: my-group
      enable-auto-commit: true
      auto-offset-reset: earliest
    producer:
      acks: all
      retries: 3
      batch-size: 16384
      linger-ms: 1
      buffer-memory: 33554432
    
    # SASL 认证配置（可选）
    properties:
      security.protocol: SASL_PLAINTEXT
      sasl.mechanism: PLAIN
      sasl.jaas.config: org.apache.kafka.common.security.plain.PlainLoginModule required username="your-username" password="your-password";
```

### 3. 使用示例

#### 异步发送

```kotlin
@Service
class MessageService(
    private val kafkaSender: KafkaSender
) {
    fun sendMessage() {
        // 发送 JSON 消息
        val data = MyData("hello", 123)
        kafkaSender.sendMsgToTopic("my-topic", data, isJson = true)
        
        // 发送到指定分区
        kafkaSender.sendMsgToTopicPartition("my-topic", 0, data, isJson = true)
    }
}
```

#### 同步发送

```kotlin
@Service
class MessageService(
    private val kafkaSenderSync: KafkaSenderSync
) {
    fun sendMessage() {
        val data = MyData("hello", 123)
        val result = kafkaSenderSync.sendMsgToTopic("my-topic", data, isJson = true)
        println("发送成功: ${result.recordMetadata}")
    }
}
```

#### 直接使用 KafkaTemplate

如果你需要更多控制，可以直接注入原生的 `KafkaTemplate`:

```kotlin
@Service
class MessageService(
    private val kafkaTemplate: KafkaTemplate<String, Any>
) {
    fun sendMessage() {
        kafkaTemplate.send("my-topic", "my-message")
    }
}
```

## 配置说明

### Spring Boot 原生配置

所有 `spring.kafka.*`
配置都支持，详见 [Spring Boot Kafka 配置文档](https://docs.spring.io/spring-boot/docs/current/reference/html/application-properties.html#appendix.application-properties.integration)

常用配置：

| 配置项                                     | 说明             | 默认值 |
|--------------------------------------------|------------------|--------|
| `spring.kafka.bootstrap-servers`           | Kafka 服务器地址 | -      |
| `spring.kafka.consumer.group-id`           | 消费者组 ID      | -      |
| `spring.kafka.consumer.enable-auto-commit` | 是否自动提交     | true   |
| `spring.kafka.producer.acks`               | 消息确认机制     | 1      |
| `spring.kafka.producer.batch-size`         | 批量发送大小     | 16384  |
| `spring.kafka.producer.linger-ms`          | 发送延迟         | 0      |

### SASL 认证配置

使用 Spring Boot 原生配置即可，无需额外配置：

```yaml
spring:
  kafka:
    properties:
      security.protocol: SASL_PLAINTEXT
      sasl.mechanism: PLAIN
      sasl.jaas.config: org.apache.kafka.common.security.plain.PlainLoginModule required username="user" password="pass";
```

支持的认证机制：PLAIN, SCRAM-SHA-256, SCRAM-SHA-512

## 架构说明

### 依赖关系

```
unilibs-kafka-spring-boot-starter
  └── spring-boot-starter-kafka (官方)
      ├── spring-kafka
      └── spring-integration-kafka
```

### 自动配置顺序

1. Spring Boot 官方 `KafkaAutoConfiguration` 先执行
    - 创建 `KafkaTemplate`
    - 创建 `ProducerFactory` / `ConsumerFactory`
    - 配置监听器容器

2. Unilibs `KafkaAutoConfiguration` 后执行
    - 注册 `KafkaSender` / `KafkaSenderSync` 工具类
    - 通过 Customizer 添加 SASL 认证配置

### Bean 说明

本 Starter 注册的 Bean:

- `KafkaSender`: 异步发送工具类
- `KafkaSenderSync`: 同步发送工具类

自动复用 Spring Boot 官方的 Bean:

- `KafkaTemplate<String, Any>`: Kafka 操作模板
- `ProducerFactory<String, Any>`: 生产者工厂
- `ConsumerFactory<String, Any>`: 消费者工厂
- `ConcurrentKafkaListenerContainerFactory`: 监听器容器工厂

## 最佳实践

1. **优先使用工具类**: 对于简单场景，使用 `KafkaSender` / `KafkaSenderSync`
2. **需要更多控制时**: 直接注入 `KafkaTemplate`
3. **监听消息**: 使用 Spring Kafka 原生的 `@KafkaListener`
4. **所有配置**: 统一使用 Spring Boot 原生配置 `spring.kafka.*`

## 许可证

[您的许可证]
