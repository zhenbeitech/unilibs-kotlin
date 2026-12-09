package tech.zhenbei.unilibs.ai.observation

import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer

/**
 * [AiCallRecord] → Micrometer 指标桥（设计 §12.1）。
 *
 * <p>指标面：
 * <ul>
 *   <li>Timer `unilibs.ai.call`（tag: operation/provider/outcome=succeeded|failed）——latency 分布；</li>
 *   <li>Counter `unilibs.ai.tokens.prompt` / `unilibs.ai.tokens.completion`（tag: operation/provider）——token 累计。</li>
 * </ul>
 *
 * <p>`operation` 直接成为 tag：消费方须将其约定为有限集合（它是本框架的路由/观测主维度，
 * 天然应当是枚举语义）。registry 在场（消费方带 actuator）才由自动配置装配本类。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class MicrometerAiCallListener(private val registry: MeterRegistry) : AiCallListener {

    override fun onCall(record: AiCallRecord) {
        val outcome = if (record.success) OUTCOME_SUCCEEDED else OUTCOME_FAILED
        Timer.builder(METRIC_CALL)
            .description("unilibs-ai chat call latency (incl. retries)")
            .tag(TAG_OPERATION, record.operation)
            .tag(TAG_PROVIDER, record.provider)
            .tag(TAG_OUTCOME, outcome)
            .register(registry)
            .record(java.time.Duration.ofMillis(record.latencyMs))
        tokenCounter(METRIC_TOKENS_PROMPT, record).increment(record.promptTokens.toDouble())
        tokenCounter(METRIC_TOKENS_COMPLETION, record).increment(record.completionTokens.toDouble())
    }

    private fun tokenCounter(name: String, record: AiCallRecord): Counter =
        Counter.builder(name)
            .description("unilibs-ai token usage")
            .tag(TAG_OPERATION, record.operation)
            .tag(TAG_PROVIDER, record.provider)
            .register(registry)

    private companion object {
        const val METRIC_CALL = "unilibs.ai.call"
        const val METRIC_TOKENS_PROMPT = "unilibs.ai.tokens.prompt"
        const val METRIC_TOKENS_COMPLETION = "unilibs.ai.tokens.completion"
        const val TAG_OPERATION = "operation"
        const val TAG_PROVIDER = "provider"
        const val TAG_OUTCOME = "outcome"
        const val OUTCOME_SUCCEEDED = "succeeded"
        const val OUTCOME_FAILED = "failed"
    }
}
