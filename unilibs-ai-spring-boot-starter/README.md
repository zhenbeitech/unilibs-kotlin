# unilibs-ai-spring-boot-starter

企业级 AI 调用框架（Spring AI 2.0 门面）：多 provider、operation 路由、Mock 回放、结构化输出

+ 词表校验反馈重试、分类重试、per-provider 限流、批量并发执行、调用记录观测、上下文预算裁剪、
  护栏挂点、Embedding 门面、向量库/会话记忆/RAG 积木。

## 定位

- **消费方只依赖 `AiChatClient` 门面**——不暴露 Spring AI / OpenAI SDK 类型，上游 API 变动被挡在框架内部。
- 所有 provider 走 **OpenAI 兼容协议**；换模型/换网关（智谱、Ollama、new-api……）只改配置。
- **业务语义不进框架**：prompt 业务内容、策略、审计表由产品侧维护。

## 快速开始

```kotlin
implementation("tech.zhenbei:unilibs-ai-spring-boot-starter:<unilibs 版本>")
```

```yaml
unilibs:
  ai:
    default-provider: zhipu
    providers:
      zhipu:
        base-url: https://open.bigmodel.cn/api/paas
        api-key: ${ZHIPU_API_KEY}
        chat-path: /v4/chat/completions   # 必须以 /chat/completions 结尾，其余前缀并入 base-url
        model: glm-4-flash
        temperature: 0.2
        timeout-ms: 30000
        retry: { max-attempts: 2, backoff-initial-ms: 500 }
        rate-limit: { requests-per-minute: 200 }   # 进程内令牌桶；多实例部署按实例数折算
        embedding-model: embedding-3               # 可选：该 provider 的 embedding 模型
      local-ollama:
        base-url: http://127.0.0.1:11434/v1   # Ollama 的 OpenAI 兼容端点
        api-key: ollama                       # Ollama 不校验，非空即可
        chat-path: /chat/completions
        model: qwen3:8b
    routing:                                    # operation → provider（客服用强模型、打标用便宜模型）
      kefu-brain-reply: zhipu
      session-analysis: local-ollama
    concurrency: { max-concurrent: 4 }          # 批量执行并发封顶
    vectorstore:
      enabled: false                            # true + type=memory → SimpleVectorStore（pgvector 消费方自给 Bean）
    memory:
      enabled: false                            # true → ChatMemory 窗口（ChatService.chatWithMemory）
      max-messages: 20
```

```kotlin
// Kotlin
val result: AiChatResult = aiChatClient.chat(
    AiChatRequest.of(listOf(AiMessage.system("你是客服"), AiMessage.user("你好")), operation = "kefu-brain-reply")
)

// 结构化输出（解析失败抛 AiChatException[PARSE_FAILED]——"宁转勿编"兜底信号）
val brain: BrainReply = aiChatClient.chatStructured(request, BrainReply::class.java)

// 结构化输出 + 语义校验（P1）：违规自动带反馈重试一次，仍违规抛 INVALID_OUTPUT
val analysis: SessionAnalysis = aiChatClient.chatStructured(
    request, SessionAnalysis::class.java,
    AiOutputValidator { v -> if (VOCABULARY.containsAll(v.tags)) null else "tags 必须是词表子集" }
)

// 批量执行（会话分析调度）：并发封顶 + 逐项隔离失败，永不抛出
val outcomes: List<AiBatchOutcome> = aiBatchExecutor.structuredAll(requests, SessionAnalysis::class.java)

// 多轮历史按预算裁剪（存储在消费方，框架只管裁剪）
val window = AiHistoryTrimmer.trim(history, maxMessages = 20, tokenBudget = 3000)

// Embedding（operation 路由/限流/记录同 chat）
val vectors: List<FloatArray> = aiEmbeddingClient.embedAll(texts, "knowledge-embed")

// 会话记忆便捷入口（memory.enabled 时；消费方自管历史则直接用 AiChatClient）
val reply = chatService.chatWithMemory("conv-1", "客户消息", operation = "kefu-reply")

// 业务归因上下文：框架不解释、不进 prompt，原样透传进 AiCallRecord——
// 消费方 listener 拿它落审计表 / 按企业归因 token 成本
val result2: AiChatResult = aiChatClient.chat(
    AiChatRequest.of(messages, "kefu-reply", mapOf("enterpriseId" to "9527", "userId" to "u-1"))
)

// 检索增强（vectorstore.enabled 时；未配置抛 CONFIG_ERROR，不假 RAG）
val answer = chatService.ragChat("退货政策是什么", operation = "kefu-reply")
// chatWithMemory 每轮自动附 conversationId 进归因上下文
val reply2 = chatService.chatWithMemory("conv-1", "客户消息", operation = "kefu-reply")
```

## 模型路由与动态配置（`router/`）

路由三级优先：请求显式 `provider` > `routing[operation]` > `default-provider`；统一入口 `AiModelRouter`
（默认实现 `AiProviderRegistry`），chat / embedding / 限流 / 重试参数同源解析。

**配置源是依赖反转端口**：框架只声明 `AiModelConfigSource`（`load(): AiModelConfigs` 返回全量快照），
不依赖任何存储栈（无 JDBC/ORM/表结构）。默认兜底源读 `unilibs.ai.*`（yml + 环境变量注入 key）；
业务侧实现该接口并注册为 Bean 即接管——从自家库表/配置中心加载， **改模型、改限流无需重启**：

```java
// 消费方示例：读自家表，MyBatis/jOOQ/配置中心随意，DDL 自己管
@Component
@RequiredArgsConstructor
public class DbAiModelConfigSource implements AiModelConfigSource {
    private final AiProviderConfigRepository repository;

    @Override
    public AiModelConfigs load() {
        return new AiModelConfigs(providersFromDb(), defaultFromDb(), routingFromDb());
    }
}

// 管理端点保存配置后立即生效：
aiProviderRegistry.refresh();          // 校验失败抛 IllegalStateException，旧快照保持生效
aiProviderRegistry.currentConfigs();   // 当前生效快照（管理界面/排障）
```

动态语义：registry 持 volatile 快照原子替换； **仅重建配置有变化的 provider**（data class 等值比较，
未变者复用 ChatModel 与令牌桶实例，不重建连接）；每次 load 都做完整校验（default/routing 目标存在
且启用、api-key 非空），校验失败保留旧快照；首次加载失败启动 fail fast。
`unilibs.ai.config.refresh-interval-ms`（默认 30000，≤0 关闭后台只留手动）控制 TTL 后台重载——
业务层改库后最长一个 TTL 生效。API key 归属：properties 源仍走环境变量注入（禁止明文落配置文件）；
业务源自给源对密钥管理全权负责（列加密/托管/轮换是业务侧课题）。

**多平台同模型（多对多摊平）**：框架不建模"平台 × 模型"多对多，快照里每行 = 接入点+凭证+模型
三元组，同一模型在两个平台就是两行（命名 `平台-模型`，如 `aliyun-deepseek-v4` /
`tencent-deepseek-v4`）。真正的多对多建模在你的业务库（平台表 × 供应表，凭证只写一次），
`load()` 时摊平成框架快照——routing 按 `平台-模型` 名指路，选哪家是业务决策。

## 护栏挂点（P2）

实现 `AiGuardrail` Bean 自动挂到全部 chat 入口：`checkInput` 在模型调用前短路（零调用零 token），
`checkOutput` 在结果返回前拦截；违规抛 `AiChatException[CONTENT_FILTER]` 并发布失败记录。
无关闭开关——下线即移除 Bean。与 `AiOutputValidator` 的分工：validator 管"输出不合法可反馈重试"
（INVALID_OUTPUT），护栏管"内容不允许直接拦截"（CONTENT_FILTER）。行为道（工具白名单）等
tool calling 引入后再挂；`stream` 不设防。

```java
// Java 消费方
AiChatResult result = aiChatClient.chat(
        AiChatRequest.of(List.of(AiMessage.user("你好")), "kefu-brain-reply"));
```

> `operation` 必填：观测/计量/审计的业务维度。结构化输出的 target 需 Jackson 友好
> （Java record / 无参构造 + 可变字段）。

## Mock（CI/本地无 key 全链路）

```yaml
unilibs:
  ai:
    mock:
      enabled: true
      mode: script                          # fixed | script
      script-file: classpath:ai/mock-responses.json
```

脚本条目：`{"operation": "...", "contains": "...", "response": "..."}`——带条件的条目优先匹配
（两者同时存在需都命中），无条件条目按序轮转兜底。本模块测试即此形态，`./gradlew :unilibs-ai-spring-boot-starter:test` 无 key
全绿。

## 装配规则

| 场景                                             | 结果                                                                    |
|--------------------------------------------------|-------------------------------------------------------------------------|
| `unilibs.ai.enabled=false`                       | starter 整体退出                                                        |
| `mock.enabled=true`                              | 注册 MockAiChatClient（跳过真实 provider 构建）                         |
| 配置了 `providers.*` + `default-provider`        | 注册 DefaultAiChatClient                                                |
| 消费方注册 `AiModelConfigSource` Bean            | 接管 properties 兜底源（动态路由/刷新生效）                             |
| 两者皆无                                         | **不注册门面**（`ObjectProvider<AiChatClient>` 可空注入，应用照常启动） |
| `default-provider` 引用不存在的 key / api-key 空 | 启动失败（fail fast）                                                   |
| 无 web 上下文（job-server 类）                   | 正常（无 `@ConditionalOnWebApplication`）                               |

所有 Bean 可被消费方覆盖（`@ConditionalOnMissingBean`）。

## 异常与重试

`AiChatException.code`：`RATE_LIMITED / TIMEOUT / PROVIDER_ERROR`（框架已按 provider 配置完成指数退避重试，抛出即额度耗尽；NonTransient
4xx 归 PROVIDER_ERROR 但不重试）；`CONTENT_FILTER / PARSE_FAILED / INVALID_OUTPUT / CONFIG_ERROR`（首次即抛）。

## 观测（P1）

每次 `chat/chatStructured`（成功/失败，重试聚合）发布一条 `AiCallRecord` 给全部 `AiCallListener` Bean：
operation/provider/model/success/errorCode/tokens/latency/attempts/promptDigest/timestamp + **context**（调用点注入的业务归因键值，如
enterpriseId/userId——审计与按租户成本归因的取数口；
Micrometer 桥不将其作为 tag）。消费方实现
listener 落审计表（框架不落库）；带 actuator（MeterRegistry 在场）时自动加 Micrometer 桥
（Timer `unilibs.ai.call` + Counter `unilibs.ai.tokens.*`）。`operation` 是 Micrometer tag——请约定为有限集合。
`stream` 不发布记录；`observation.enabled=false` 关闭全部发布。

## 能力边界

- tool calling 传输暴露：待社区 M2M 协议形态定案后再评估（agent 编排归上层应用，本框架不做）
- agent 定义/编排循环/评测设施/长期记忆存储：本框架明确不做（概念地图 §3 归属映射）

## 兼容矩阵

与 unilibs 同版本线发布；Spring Boot 4.1.x / Spring AI 2.0.x，消费方经 `unilibs-dependencies` BOM 继承，无需自管版本。Java
21+ / Kotlin 2.x 均可消费（公共 API 对 Java 友好：无默认参数、静态工厂）。
