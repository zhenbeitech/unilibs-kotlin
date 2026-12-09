package tech.zhenbei.unilibs.rest.pagination

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

/**
 * cursor 模式信封（REST 标准 §四.5，可选件、默认不启用）的 wire 形状锁：
 * `{data,next_cursor}`；next_cursor 不透明（禁解析）、null = 显式到底；
 * limit 钳制与 offset 模式 size 同口径（缺省 20、上限 100、越界钳制不报错）。
 *
 * 裸 mapper 不套宿主的全局 SNAKE_CASE 策略，测试内注册
 * `PropertyNamingStrategies.SNAKE_CASE` 对齐宿主 `application.yml` 配置——宿主全局策略下同形。
 */
class CursorPageTest {

    private val mapper = JsonMapper.builder()
        .findAndAddModules()
        .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
        .build()

    @Test
    fun `empty page serializes explicit null next_cursor`() {
        assertThat(mapper.writeValueAsString(CursorPage.of(emptyList<String>(), null)))
            .isEqualTo("""{"data":[],"next_cursor":null}""")
    }

    @Test
    fun `page with data serializes opaque next_cursor`() {
        assertThat(mapper.writeValueAsString(CursorPage.of(listOf("a", "b"), "b64opaque")))
            .isEqualTo("""{"data":["a","b"],"next_cursor":"b64opaque"}""")
    }

    @Test
    fun `parseLimit clamps with size conventions`() {
        assertThat(CursorPage.parseLimit(null)).isEqualTo(20)
        assertThat(CursorPage.parseLimit(0)).isEqualTo(20)
        assertThat(CursorPage.parseLimit(-1)).isEqualTo(20)
        assertThat(CursorPage.parseLimit(1)).isEqualTo(1)
        assertThat(CursorPage.parseLimit(100)).isEqualTo(100)
        assertThat(CursorPage.parseLimit(101)).isEqualTo(100)
        assertThat(CursorPage.parseLimit(50)).isEqualTo(50)
    }
}
