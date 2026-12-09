package tech.zhenbei.unilibs.search.redis

import tech.zhenbei.unilibs.search.api.SearchEngine.Field
import tech.zhenbei.unilibs.search.api.SearchEngine.Match
import tech.zhenbei.unilibs.search.api.SearchEngine.Operator
import tech.zhenbei.unilibs.search.api.SearchEngine.Query
import tech.zhenbei.unilibs.search.api.SearchEngine.Type

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class RedisSearchEngineTest {

    @Test
    fun numericAndDatetimeOrderingPreservePrecisionBeyondRedisDoubles() {
        val number = Field("amount", Type.NUMBER, 6, true, true)
        val lower = BigDecimal("12345678901234567890123456789012.123450")
        val upper = lower.add(BigDecimal("0.000001"))
        assertThat(RedisSearchEngine.orderKey(lower, number))
            .isLessThan(RedisSearchEngine.orderKey(upper, number))
        assertThat(RedisSearchEngine.orderKey(BigDecimal("-0.000001"), number))
            .isLessThan(RedisSearchEngine.orderKey(BigDecimal.ZERO, number))
        val time = Field("changed_at", Type.DATETIME, 0, true, true)
        assertThat(RedisSearchEngine.orderKey("2026-10-20T10:00:00.123450", time))
            .isLessThan(RedisSearchEngine.orderKey("2026-10-20T10:00:00.123451", time))
        assertThatThrownBy { RedisSearchEngine.orderKey(BigDecimal("0.0000001"), number) }
            .isInstanceOf(ArithmeticException::class.java)
    }

    @Test
    fun userFragmentsCannotBecomeRedisQuerySyntaxOrOverrideTenant() {
        val engine = RecordingEngine()
        val field = Field("name", Type.TEXT, 0, false, false)
        engine.search(7L, Query(Match(field, Operator.CONTAINS, listOf("* | @tenant:{8}")), null, true, 1, 10))
        val query = engine.searchArguments[1]
        assertThat(query).startsWith("@tenant:{7}").doesNotContain("@tenant:{8}", " | ")
        assertThat(engine.searchArguments).contains("NOCONTENT", "LIMIT", "0", "10")
        assertThatThrownBy { engine.search(null, Query(null, null, true, 1, 10)) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun resultAddressMustBelongToTheRequestedTenantAndIndex() {
        val engine = RecordingEngine()
        engine.response = listOf(1L, "test:document:v1:8:other")
        assertThatThrownBy { engine.search(7L, Query(null, null, true, 1, 10)) }
            .isInstanceOf(IllegalStateException::class.java)
        engine.response = listOf(1L, "another:document:v1:7:other")
        assertThatThrownBy { engine.search(7L, Query(null, null, true, 1, 10)) }
            .isInstanceOf(IllegalStateException::class.java)
        engine.response = listOf(1L, "test:document:v1:7:plain-document-id")
        assertThat(engine.search(7L, Query(null, null, true, 1, 10)).ids)
            .containsExactly("plain-document-id")
    }

    private class RecordingEngine : RedisSearchEngine({ null }, "test") {
        var searchArguments: List<String> = emptyList()
        var response: Any = listOf(0L)

        override fun command(name: String, args: List<String>): Any? {
            if (name == "FT.SEARCH") {
                searchArguments = args.toList()
                return response
            }
            return "OK"
        }
    }
}
