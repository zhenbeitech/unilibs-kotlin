package tech.zhenbei.unilibs.ai.client

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import reactor.core.publisher.Flux
import java.util.concurrent.atomic.AtomicInteger

class DefaultAiBatchExecutorTest {

    private class StubClient(
        private val respond: (AiChatRequest) -> AiChatResult
    ) : AiChatClient {
        val inFlight = AtomicInteger(0)
        val peak = AtomicInteger(0)

        override fun chat(request: AiChatRequest): AiChatResult {
            val now = inFlight.incrementAndGet()
            peak.accumulateAndGet(now) { old, new -> maxOf(old, new) }
            try {
                Thread.sleep(20)
                return respond(request)
            } finally {
                inFlight.decrementAndGet()
            }
        }

        override fun stream(request: AiChatRequest): Flux<String> =
            Flux.error(UnsupportedOperationException("not used"))

        override fun <T : Any> chatStructured(request: AiChatRequest, targetClass: Class<T>): T =
            throw UnsupportedOperationException("not used")

        override fun <T : Any> chatStructured(
            request: AiChatRequest,
            targetClass: Class<T>,
            validator: AiOutputValidator<T>
        ): T = throw UnsupportedOperationException("not used")
    }

    private fun result(content: String) = AiChatResult(content, "m", "p", AiUsage(1, 1), 1)

    private fun request(op: String = "batch-test") = AiChatRequest.of(listOf(AiMessage.user("q-$op")), op)

    @Test
    fun `executes with bounded concurrency and returns ordered outcomes`() {
        val client = StubClient { result("ok-${it.operation}") }
        val executor = DefaultAiBatchExecutor(client, maxConcurrent = 2)

        val requests = (1..10).map { request("op-$it") }
        val outcomes = executor.chatAll(requests)

        assertEquals(10, outcomes.size)
        outcomes.forEachIndexed { index, outcome ->
            assertEquals(index, outcome.index)
            assertTrue(outcome.isSuccess)
            assertEquals("ok-op-${index + 1}", outcome.resultOrNull()?.content)
        }
        assertTrue(client.peak.get() <= 2, "并发峰值 ${client.peak.get()} 应 <= 2")
    }

    @Test
    fun `isolates per-item failure without breaking the batch`() {
        val client = StubClient { req ->
            if (req.messages.first().content.endsWith("q-bad")) {
                throw AiChatException(AiChatException.Code.PARSE_FAILED, "bad item")
            }
            result("ok")
        }
        val executor = DefaultAiBatchExecutor(client, maxConcurrent = 3)

        val outcomes = executor.chatAll(
            listOf(request("good"), AiChatRequest.of(listOf(AiMessage.user("q-bad")), "bad"), request("good"))
        )

        assertEquals(3, outcomes.size)
        assertTrue(outcomes[0].isSuccess)
        assertTrue(outcomes[1].failureOrNull()?.code == AiChatException.Code.PARSE_FAILED)
        assertNull(outcomes[1].resultOrNull())
        assertTrue(outcomes[2].isSuccess)
    }

    @Test
    fun `wraps unexpected exceptions as non-retryable PROVIDER_ERROR`() {
        val client = StubClient { throw IllegalStateException("bug") }
        val executor = DefaultAiBatchExecutor(client, maxConcurrent = 1)

        val outcomes = executor.chatAll(listOf(request()))

        val failure = outcomes[0].failureOrNull()!!
        assertEquals(AiChatException.Code.PROVIDER_ERROR, failure.code)
        assertEquals(false, failure.retryable)
        assertTrue(failure.cause is IllegalStateException)
    }

    @Test
    fun `empty input returns empty list without touching the client`() {
        val client = StubClient { result("never") }
        val executor = DefaultAiBatchExecutor(client, maxConcurrent = 2)

        assertTrue(executor.chatAll(emptyList()).isEmpty())
    }

    @Test
    fun `structuredAll carries typed value on success outcome`() {
        val delegate = StubClient { result("unused") }
        val client = object : AiChatClient by delegate {
            override fun <T : Any> chatStructured(request: AiChatRequest, targetClass: Class<T>): T =
                targetClass.getDeclaredConstructor().newInstance() as T
        }
        val executor = DefaultAiBatchExecutor(client, maxConcurrent = 2)

        val outcomes = executor.structuredAll(listOf(request("s1"), request("s2")), SampleReply::class.java)

        assertEquals(2, outcomes.size)
        outcomes.forEach { outcome ->
            assertTrue(outcome.isSuccess)
            assertNull(outcome.resultOrNull())
            assertEquals(SampleReply::class.java, outcome.structuredOrNull<SampleReply>()?.javaClass)
        }
    }
}
