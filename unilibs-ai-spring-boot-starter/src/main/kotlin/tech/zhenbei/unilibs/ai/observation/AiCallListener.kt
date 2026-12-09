package tech.zhenbei.unilibs.ai.observation

/**
 * 调用记录监听器——消费方审计链路的统一取数口（设计 §12.1）。
 *
 * <p>实现为 Spring Bean 时由自动配置收集注入 client；`unilibs.ai.observation.enabled=false`
 * 时不注入、不发布。无 Spring 上下文的单测可直接构造 client 时传入。
 *
 * <p>实现约定：onCall 内部不得抛出（框架侧吞掉监听器异常但不留任何观测死角的做法不存在——
 * 抛出会被框架记录为 slf4j warn 后吞掉，避免观测故障反噬业务调用）。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
fun interface AiCallListener {

    /** 每次 chat/chatStructured 调用（成功或失败）恰好回调一次 */
    fun onCall(record: AiCallRecord)
}
