package tech.zhenbei.unilibs.rest.pagination

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

/**
 * 计数信封（REST 标准 §六.3）的 wire 形状锁：`{"count":N}` 对象信封。
 *
 * 裸 mapper 不套宿主的全局 SNAKE_CASE 策略，测试内注册
 * `PropertyNamingStrategies.SNAKE_CASE` 对齐宿主 `application.yml` 配置——宿主全局策略下同形。
 */
class CountResultTest {

    private val mapper = JsonMapper.builder()
        .findAndAddModules()
        .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
        .build()

    @Test
    fun `serializes as count envelope`() {
        assertThat(mapper.writeValueAsString(CountResult(137))).isEqualTo("""{"count":137}""")
    }
}
