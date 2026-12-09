package tech.zhenbei.unilibs.ai.observation

import org.slf4j.LoggerFactory

/**
 * 监听器列表的统一发射口（内部件）：监听器异常记 warn 后吞掉——观测故障不反噬业务调用。
 * 供 Default/Mock chat client 与 embedding client 共用同一语义。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
internal class AiCallEmitter(private val listeners: List<AiCallListener>) {

    fun emit(record: AiCallRecord) {
        for (listener in listeners) {
            try {
                listener.onCall(record)
            } catch (ex: Exception) {
                logger.warn("AI call listener threw (ignored): {}", ex.message, ex)
            }
        }
    }

    private companion object {
        private val logger = LoggerFactory.getLogger(AiCallEmitter::class.java)
    }
}
