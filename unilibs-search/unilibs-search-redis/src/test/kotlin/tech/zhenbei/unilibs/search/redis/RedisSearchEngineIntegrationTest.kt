package tech.zhenbei.unilibs.search.redis

import tech.zhenbei.unilibs.search.api.SearchEngine.BulkItem
import tech.zhenbei.unilibs.search.api.SearchEngine.Document
import tech.zhenbei.unilibs.search.api.SearchEngine.Field
import tech.zhenbei.unilibs.search.api.SearchEngine.Filter
import tech.zhenbei.unilibs.search.api.SearchEngine.Match
import tech.zhenbei.unilibs.search.api.SearchEngine.Operator
import tech.zhenbei.unilibs.search.api.SearchEngine.Query
import tech.zhenbei.unilibs.search.api.SearchEngine.Type
import tech.zhenbei.unilibs.search.api.SearchEngine.Values

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfSystemProperty
import org.springframework.data.redis.connection.RedisPassword
import org.springframework.data.redis.connection.RedisStandaloneConfiguration
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.StringRedisTemplate
import java.math.BigDecimal
import java.util.UUID

/**
 * Uses an explicitly enabled external Redis and deletes only its randomly namespaced index/documents.
 */
@EnabledIfSystemProperty(named = "search.redis.it.enabled", matches = "true")
class RedisSearchEngineIntegrationTest {

    @Test
    fun actualRedisAdapterPreservesIndexTenantLiteralTokenAndExactDecimalSemantics() {
        val config = RedisStandaloneConfiguration(
            System.getProperty("search.redis.it.host", "127.0.0.1"),
            Integer.getInteger("search.redis.it.port", 6379) ?: 6379
        )
        config.setPassword(RedisPassword.of(System.getenv().getOrDefault("SEARCH_REDIS_IT_PASSWORD", "")))
        val factory = LettuceConnectionFactory(config)
        factory.afterPropertiesSet()
        factory.start()
        val redis = StringRedisTemplate(factory)
        redis.afterPropertiesSet()
        val namespace = "unilibs:test:search:" + UUID.randomUUID().toString().replace("-", "")
        val engine = RedisSearchEngine({ redis }, namespace)
        val independent = RedisSearchEngine({ redis }, namespace + ":independent")
        val first = "document:first"
        val second = "document:second"
        val other = "document:other"
        val name = Field("name", Type.TEXT, 0, false, true)
        val number = Field("amount", Type.NUMBER, 6, true, true)
        val phone = Field("phone", Type.TEXT, 0, false, false)
        val instant = Field("changed_at", Type.DATETIME, 0, true, true)
        val lower = BigDecimal("12345678901234567890123456789012.123450")
        val upper = BigDecimal("12345678901234567890123456789012.123451")
        try {
            assertThat(engine.initialize()).isTrue()
            assertThat(engine.initialize()).isFalse()
            assertThat(independent.initialize()).isTrue()
            independent.upsert(Document(7L, first, 1L, 1L, mapOf(name to Values.exact(listOf("Independent index")))))
            engine.upsert(
                Document(
                    7L, first, 9007199254740993L, 1, mapOf(
                        name to Values(
                            setOf("张志成%_"), setOf("张志成%_"), setOf("zhangzhicheng", "zzc", "zangzicen"),
                            emptyList(), "张志成%_"
                        ),
                        number to Values(
                            setOf(lower.toPlainString()), emptySet(), emptySet(), listOf(lower), lower
                        ),
                        phone to Values.exact(listOf("exact:1:opaque-token", "last4:opaque-suffix")),
                        instant to Values(
                            emptySet(), emptySet(), emptySet(), listOf("2026-10-20T10:00:00.123450"),
                            "2026-10-20T10:00:00.123450"
                        )
                    )
                )
            )
            engine.upsert(
                Document(
                    7L, second, 9007199254740994L, 1, mapOf(
                        name to Values(setOf("Other"), setOf("Other"), setOf("other"), emptyList(), "Other"),
                        number to Values(setOf(upper.toPlainString()), emptySet(), emptySet(), listOf(upper), upper),
                        instant to Values(
                            emptySet(), emptySet(), emptySet(), listOf("2026-10-20T10:00:00.123451"),
                            "2026-10-20T10:00:00.123451"
                        )
                    )
                )
            )
            engine.upsert(Document(8L, other, 3L, 1, mapOf(name to Values.exact(listOf("Other")))))
            assertThat(find(engine, Match(name, Operator.CONTAINS, listOf("%_")))).containsExactly(first)
            assertThat(find(engine, Match(name, Operator.TERMS_CONTAINS, listOf("zhicheng")))).containsExactly(first)
            assertThat(find(engine, Match(name, Operator.TERMS_CONTAINS, listOf("zc")))).containsExactly(first)
            assertThat(find(engine, Match(name, Operator.CONTAINS, listOf("* | @tenant:{8}")))).isEmpty()
            assertThat(find(engine, Match(phone, Operator.EXACT, listOf("exact:1:opaque-token")))).containsExactly(first)
            assertThat(find(engine, Match(phone, Operator.EXACT, listOf("+8613800138000")))).isEmpty()
            assertThat(find(engine, Match(number, Operator.GT, listOf(lower)))).containsExactly(second)
            assertThat(find(engine, Match(number, Operator.LTE, listOf(lower)))).containsExactly(first)
            assertThat(find(engine, Match(instant, Operator.GT, listOf("2026-10-20T10:00:00.123450")))).containsExactly(second)
            assertThat(engine.search(7L, Query(null, null, true, 1, 100)).ids).containsExactly(first, second)
            assertThat(engine.search(7L, Query(null, number, true, 1, 1)).ids).containsExactly(first)
            assertThat(engine.search(7L, Query(null, number, true, 2, 1)).ids).containsExactly(second)
            assertThat(engine.search(7L, Query(null, null, true, 1, 100)).total).isEqualTo(2L)
            assertThat(independent.search(7L, Query(null, null, true, 1, 100)).ids).containsExactly(first)
            engine.delete(7L, first)
            assertThat(engine.search(7L, Query(null, null, true, 1, 100)).ids).containsExactly(second)
            assertThat(independent.search(7L, Query(null, null, true, 1, 100)).ids).containsExactly(first)
        } finally {
            engine.delete(7L, first)
            engine.delete(7L, second)
            engine.delete(8L, other)
            independent.delete(7L, first)
            try {
                engine.command("FT.DROPINDEX", listOf("$namespace:search:v1"))
                independent.command("FT.DROPINDEX", listOf("$namespace:independent:search:v1"))
            } finally {
                factory.destroy()
            }
        }
    }

    @Test
    fun bulkReportsIndividualRedisRejectionsAndRetainsTenantIsolationOnRetry() {
        val config = RedisStandaloneConfiguration(
            System.getProperty("search.redis.it.host", "127.0.0.1"),
            Integer.getInteger("search.redis.it.port", 6379) ?: 6379
        )
        config.setPassword(RedisPassword.of(System.getenv().getOrDefault("SEARCH_REDIS_IT_PASSWORD", "")))
        val factory = LettuceConnectionFactory(config)
        factory.afterPropertiesSet()
        factory.start()
        val redis = StringRedisTemplate(factory)
        redis.afterPropertiesSet()
        val namespace = "unilibs:test:bulk:" + UUID.randomUUID().toString().replace("-", "")
        val engine = RedisSearchEngine({ redis }, namespace)
        val name = Field("name", Type.TEXT, 0, false, true)
        val first = Document(7L, "same-id", 1, 1, mapOf(name to Values.exact(listOf("First"))))
        val rejected = Document(7L, "wrong-type", 2, 1, mapOf(name to Values.exact(listOf("Retry"))))
        val otherTenant = Document(8L, "same-id", 3, 1, mapOf(name to Values.exact(listOf("Other tenant"))))
        try {
            engine.initialize()
            redis.opsForValue().set("$namespace:document:v1:7:wrong-type", "incompatible type")
            val result = engine.upsertBatch(listOf(first, rejected, otherTenant))
            assertThat(result.items).containsExactly(
                BulkItem(7L, "same-id", true),
                BulkItem(7L, "wrong-type", false), BulkItem(8L, "same-id", true)
            )
            assertThat(engine.search(7L, Query(null, null, true, 1, 100)).ids).containsExactly("same-id")
            assertThat(engine.search(8L, Query(null, null, true, 1, 100)).ids).containsExactly("same-id")
            assertThat(
                engine.search(7L, Query(Match(name, Operator.EXACT, listOf("Other tenant")), null, true, 1, 100)).ids
            ).isEmpty()
            engine.delete(7L, "wrong-type")
            assertThat(engine.upsertBatch(listOf(rejected)).items)
                .containsExactly(BulkItem(7L, "wrong-type", true))
            assertThat(engine.search(7L, Query(null, null, true, 1, 100)).ids).containsExactly("same-id", "wrong-type")
            assertThatThrownBy { engine.upsertBatch(listOf(first, first)) }
                .isInstanceOf(IllegalArgumentException::class.java)
            assertThat(engine.upsertBatch(listOf()).items).isEmpty()
        } finally {
            try {
                engine.delete(7L, "same-id")
                engine.delete(7L, "wrong-type")
                engine.delete(8L, "same-id")
                engine.command("FT.DROPINDEX", listOf("$namespace:search:v1"))
            } finally {
                factory.destroy()
            }
        }
    }

    private fun find(engine: RedisSearchEngine, filter: Filter): List<String> {
        return engine.search(7L, Query(filter, null, false, 1, 100)).ids
    }
}
