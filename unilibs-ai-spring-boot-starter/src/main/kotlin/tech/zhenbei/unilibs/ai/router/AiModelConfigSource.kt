package tech.zhenbei.unilibs.ai.router

/**
 * 模型配置源端口（设计 §13.1）——"模型配置从哪来"的唯一抽象。
 *
 * <p>每次 [load] 返回**全量快照**（不做增量），加载频率由 [AiProviderRegistry] 的刷新策略
 * （TTL 后台 + 手动 refresh）控制——即"数据库为准、缓存承载"的缓存层。
 *
 * <p>内置实现：[PropertiesAiModelConfigSource]（yml 静态快照，默认兜底）。业务侧实现本接口
 * 并注册为 Spring Bean 即接管（依赖反转）——表结构/ORM/配置中心完全是业务侧自由，框架不
 * 依赖任何存储栈。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
fun interface AiModelConfigSource {

    /** @return 全量配置快照；加载失败抛异常（首次=启动失败，刷新=保留旧快照） */
    fun load(): AiModelConfigs
}
