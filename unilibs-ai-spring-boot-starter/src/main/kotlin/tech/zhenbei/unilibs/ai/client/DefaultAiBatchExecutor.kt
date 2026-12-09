package tech.zhenbei.unilibs.ai.client

import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.Semaphore

/**
 * 批量执行默认实现（设计 §12.2）：每批一个虚拟线程 executor（目标 JVM 21，虚拟线程便宜，
 * 批结束即关、无常驻线程池）+ [Semaphore] 封顶并发。限流/重试在单调用点（[DefaultAiChatClient]）
 * 已做，这里不重复——所有消费方（单发/批量）共享同一只令牌桶。
 *
 * @author zhenbei.tech
 * @since 2026-09-02
 */
class DefaultAiBatchExecutor(
    private val client: AiChatClient,
    private val maxConcurrent: Int
) : AiBatchExecutor {

    init {
        require(maxConcurrent >= 1) { "maxConcurrent must be >= 1 (got $maxConcurrent)" }
    }

    override fun chatAll(requests: List<AiChatRequest>): List<AiBatchOutcome> =
        executeAll(requests) { AiBatchOutcome.success(it.first, client.chat(it.second)) }

    override fun <T : Any> structuredAll(requests: List<AiChatRequest>, targetClass: Class<T>): List<AiBatchOutcome> =
        executeAll(requests) {
            AiBatchOutcome.structuredSuccess(
                it.first,
                client.chatStructured(it.second, targetClass)
            )
        }

    /** 逐项隔离：任务内消化一切异常，方法本身永不抛出 */
    private fun executeAll(
        requests: List<AiChatRequest>,
        single: (Pair<Int, AiChatRequest>) -> AiBatchOutcome
    ): List<AiBatchOutcome> {
        if (requests.isEmpty()) return emptyList()
        val semaphore = Semaphore(maxConcurrent)
        val outcomes = arrayOfNulls<AiBatchOutcome>(requests.size)
        Executors.newVirtualThreadPerTaskExecutor().use { executor ->
            val futures: List<Future<*>> = requests.mapIndexed { index, request ->
                executor.submit {
                    semaphore.acquire()
                    try {
                        outcomes[index] = single(index to request)
                    } catch (ex: AiChatException) {
                        outcomes[index] = AiBatchOutcome.failure(index, ex)
                    } catch (ex: Exception) {
                        // 意外异常（非门面契约）：包成不可重试的 PROVIDER_ERROR，不掩盖原始 cause
                        outcomes[index] = AiBatchOutcome.failure(
                            index,
                            AiChatException(
                                AiChatException.Code.PROVIDER_ERROR,
                                "unexpected batch failure: ${ex.message ?: ex.javaClass.simpleName}",
                                cause = ex,
                                retryableOverride = false
                            )
                        )
                    } finally {
                        semaphore.release()
                    }
                }
            }
            // Future.get 仅为聚集；异常已在任务内消化，get 不会抛
            futures.forEach { it.get() }
        }
        @Suppress("UNCHECKED_CAST")
        return outcomes.toList() as List<AiBatchOutcome>
    }
}
