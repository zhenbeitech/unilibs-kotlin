# Elasticsearch Starter 重构说明

## 重构目标

**最大化复用 Spring Boot 官方的 `spring-boot-starter-data-elasticsearch`**，同时保留 Unilibs 提供的工具服务。

## 重构内容

### 1. 依赖重构

#### 之前（自定义依赖）

```kotlin
api(libs.spring.data.elasticsearch)
api(libs.elasticsearch.java)
api(libs.elasticsearch.rest.client)
```

#### 现在（官方 Starter）

```kotlin
api(libs.spring.boot.starter.data.elasticsearch)
```

**优势**：

- ✅ 自动管理所有必要的依赖版本
- ✅ 包含 Spring Boot 的自动配置
- ✅ 开箱即用，配置更简单

---

### 2. 客户端配置重构

#### 之前（自定义实现，约 50 行代码）

```kotlin
@Configuration
class ElasticsearchClientConfiguration(
    private val elasticsearchProperties: ElasticsearchSpringProperties
) {
    @Bean
    fun elasticsearchClient(): ElasticsearchClient {
        // 手动解析 URI
        // 手动创建 RestClient
        // 手动创建 Transport
        // ...
    }
}
```

#### 现在（复用官方配置，0 行业务代码）

```kotlin
@Configuration
class ElasticsearchClientConfiguration {
    // 不需要任何自定义代码
    // Spring Boot 官方自动配置会处理一切
}
```

**优势**：

- ✅ 代码量减少 ~50 行
- ✅ 支持所有官方配置选项（超时、SSL、认证等）
- ✅ 自动处理连接池、重试、故障转移等高级特性

---

### 3. 配置属性重构

#### 之前（自定义 Properties）

```kotlin
@ConfigurationProperties(prefix = "spring.elasticsearch")
class ElasticsearchSpringProperties {
    var uris: Array<String> = emptyArray()
    var username: String? = null
    var password: String? = null
    // 只支持部分配置
}
```

#### 现在（使用官方配置）

```yaml
spring:
  elasticsearch:
    uris: http://localhost:9200,http://localhost:9201  # 支持多节点
    username: elastic                                  # 可选
    password: changeme                                 # 可选
    connection-timeout: 10s                            # 连接超时
    socket-timeout: 30s                                # Socket 超时
    # 更多官方支持的配置...
```

**优势**：

- ✅ 删除了自定义 `ElasticsearchSpringProperties` 类
- ✅ 使用 Spring Boot 标准配置，兼容性更好
- ✅ 支持更多配置选项（SSL、线程池、压缩等）
- ✅ 配置文档更完善（Spring 官方文档）

---

### 4. 自动配置顺序优化

```kotlin
@AutoConfiguration(
    afterName = [
        "org.springframework.boot.autoconfigure.data.elasticsearch.ElasticsearchDataAutoConfiguration",
        "tech.zhenbei.unilibs.elasticsearch.config.ElasticsearchClientConfiguration"
    ]
)
class ElasticsearchAutoConfiguration {
    // 确保在官方自动配置之后执行
}
```

**优势**：

- ✅ 确保 `ElasticsearchClient` 已经由官方配置创建
- ✅ 我们的工具服务基于官方客户端构建
- ✅ 避免配置冲突

---

## 使用方式

### 基础配置

```yaml
spring:
  elasticsearch:
    uris: http://localhost:9200
```

### 完整配置示例

```yaml
spring:
  elasticsearch:
    # 集群节点地址（支持多个）
    uris: 
      - http://es-node1:9200
      - http://es-node2:9200
      - http://es-node3:9200
    
    # 认证（可选）
    username: elastic
    password: changeme
    
    # 超时配置
    connection-timeout: 10s
    socket-timeout: 30s
    
    # 路径前缀（如果 ES 不在根路径）
    path-prefix: /elasticsearch
```

### Kotlin 代码使用

```kotlin
@Service
class MyService(
    // 1. 注入官方的 ElasticsearchClient
    private val elasticsearchClient: ElasticsearchClient,
    
    // 2. 注入 Unilibs 提供的工具服务
    @Qualifier("elasticsearchIndexUtils")
    private val indexService: IElasticsearchIndexService,
    
    @Qualifier("elasticsearchQueryUtils")
    private val queryService: ElasticsearchQueryService,
    
    @Qualifier("elasticsearchNodeUtils")
    private val nodeService: ElasticsearchNodeService
) {
    fun createIndex() {
        // 使用官方客户端
        elasticsearchClient.indices().create { ... }
        
        // 或使用 Unilibs 工具
        indexService.createIndex("my-index", mapping)
    }
}
```

---

## 重构收益

### 代码量

- **删除代码**：约 50 行（自定义客户端创建逻辑 + Properties 类）
- **新增代码**：约 10 行（注释和文档）
- **净减少**：约 40 行

### 功能增强

- ✅ 支持更多配置选项（SSL、压缩、线程池等）
- ✅ 自动处理连接池和故障转移
- ✅ 更好的错误处理和日志
- ✅ 与 Spring Boot 生态完全兼容

### 维护性

- ✅ 不再需要维护客户端创建逻辑
- ✅ 自动跟随 Spring Boot 版本升级
- ✅ 配置更加标准化

---

## 架构对比

### 之前的架构

```
Application
    ↓
ElasticsearchSpringProperties (自定义)
    ↓
ElasticsearchClientConfiguration (手动创建客户端)
    ↓
ElasticsearchClient
    ↓
Unilibs 工具服务
```

### 现在的架构

```
Application
    ↓
spring.elasticsearch.* (官方配置)
    ↓
Spring Boot ElasticsearchDataAutoConfiguration (官方)
    ↓
ElasticsearchClient (官方自动创建)
    ↓
Unilibs 工具服务 (基于官方客户端)
```

---

## 迁移指南

### 对于已有项目

配置文件 **无需修改**！我们仍然使用 `spring.elasticsearch.*` 前缀：

```yaml
# 之前和现在都是这样配置
spring:
  elasticsearch:
    uris: http://localhost:9200
    username: elastic
    password: changeme
```

### 代码层面

如果您直接注入了 `ElasticsearchClient`，代码 **无需修改**：

```kotlin
@Service
class MyService(
    private val elasticsearchClient: ElasticsearchClient  // 仍然可用
) {
    // 代码无需改动
}
```

---

## 总结

这次重构完全遵循了 **最大化复用 Spring Boot 官方能力**的原则：

1. **依赖管理**：使用官方 Starter 而不是单独引入依赖
2. **客户端创建**：删除自定义实现，完全依赖官方自动配置
3. **配置管理**：删除自定义 Properties，使用官方配置
4. **工具服务**：保留 Unilibs 特有的工具服务（基于官方客户端）

**核心理念**：我们专注于提供 **业务价值**（工具服务），而不是重复造轮子（客户端创建）。
