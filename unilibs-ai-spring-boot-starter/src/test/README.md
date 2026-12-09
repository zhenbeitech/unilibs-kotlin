# UniLibs AI Spring Boot Starter 使用示例

这个目录包含了如何使用UniLibs AI Spring Boot Starter的完整示例。

## 项目结构

```
src/test/
├── kotlin/
│   └── tech/zhenbei/unilibs/ai/example/
│       ├── AiExampleApplication.kt     # 示例应用主类
│       ├── ChatController.kt           # 聊天功能控制器
│       └── DocumentController.kt       # 文档处理控制器
└── resources/
    ├── application.yml                 # 示例配置文件
    └── sample.txt                      # 示例文档
```

## 功能演示

### 1. 聊天功能

提供了多种聊天接口：

- `/api/ai/chat/simple` - 简单聊天
- `/api/ai/chat/stream` - 流式聊天
- `/api/ai/chat/structured` - 结构化输出
- `/api/ai/chat/rag` - RAG聊天
- `/api/ai/chat/advisor` - 自定义Advisor聊天

### 2. 文档处理功能

提供了文档处理接口：

- `/api/ai/document/upload` - 上传并处理文档
- `/api/ai/document/load` - 从classpath加载文档
- `/api/ai/document/search` - 搜索相似文档

## 配置说明

示例应用使用以下配置：

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY:your-api-key-here}
      chat:
        options:
          model: gpt-3.5-turbo
      embedding:
        options:
          model: text-embedding-ada-002

unilibs:
  ai:
    enabled: true
    chat:
      enabled: true
      provider: openai
      model: gpt-3.5-turbo
    embedding:
      enabled: true
      provider: openai
      model: text-embedding-ada-002
    vectorstore:
      enabled: true
      type: memory
      similarity-threshold: 0.0
      top-k: 4
    advisor:
      logger:
        enabled: true
      rag:
        enabled: true
      memory:
        enabled: true
        type: in-memory
```

## 运行示例

1. 设置OpenAI API密钥：
   ```bash
   export OPENAI_API_KEY=your-openai-api-key
   ```

2. 运行应用：
   ```bash
   ./gradlew :unilibs-ai-spring-boot-starter:bootRun
   ```

3. 测试API：
   ```bash
   # 简单聊天
   curl -X POST http://localhost:8080/api/ai/chat/simple \
        -H "Content-Type: text/plain" \
        -d "你好，介绍一下Spring AI"

   # 上传文档
   curl -X POST http://localhost:8080/api/ai/document/upload \
        -F "file=@sample.txt"
   ```

## 核心组件使用

### ChatService

```kotlin
@Service
class MyService(private val chatService: ChatService) {
    fun chatWithAI(message: String): String {
        return chatService.chat(message)
    }
}
```

### DocumentService

```kotlin
@Service
class MyDocumentService(private val documentService: DocumentService) {
    fun searchDocuments(query: String): List<Document> {
        return documentService.searchSimilarDocuments(query)
    }
}
```

### 配置属性

通过`UniAiProperties`类访问配置属性：

```kotlin
@Service
class MyConfigService(private val aiProperties: UniAiProperties) {
    fun isChatEnabled(): Boolean {
        return aiProperties.chat.enabled
    }
}
```