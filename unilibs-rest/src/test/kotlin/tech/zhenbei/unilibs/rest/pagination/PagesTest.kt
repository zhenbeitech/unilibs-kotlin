package tech.zhenbei.unilibs.rest.pagination

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.PropertyNamingStrategies
import tools.jackson.databind.json.JsonMapper

/**
 * 分页信封守卫：对外统一使用 unilibs [PageResult]
 * （{data, pagination{total,size,page,pages}}，见 docs/API_CONVENTIONS.md §四）。
 * 应用层配置了全局 SNAKE_CASE 命名策略，信封形状不得受其影响。
 */
class PagesTest {

    @Test
    fun serializesToStandardEnvelopeEvenUnderSnakeCaseStrategy() {
        val mapper: ObjectMapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build()

        val json = mapper.writeValueAsString(Pages.of(listOf("a", "b"), 137, 2, 20))

        assertThat(json).isEqualTo(
            "{\"data\":[\"a\",\"b\"],\"pagination\":{\"total\":137,\"size\":20,\"page\":2,\"pages\":7}}"
        )
    }

    @Test
    fun pagesIsCeilOfTotalDividedBySize() {
        assertThat(Pages.of(emptyList<String>(), 0, 1, 20).pagination.pages).isZero()
        assertThat(Pages.of(listOf("a"), 41, 1, 20).pagination.pages).isEqualTo(3L)
    }

    @Test
    fun allWrapsFixedCollectionAsSinglePage() {
        val mapper = ObjectMapper()

        val json = mapper.writeValueAsString(Pages.all(listOf("x", "y")))

        assertThat(json).contains("\"data\":[\"x\",\"y\"]")
        assertThat(json).contains("\"total\":2")
        assertThat(json).contains("\"page\":1")
        assertThat(json).contains("\"pages\":1")
    }

    @Test
    fun clampPageAndSizeFollowConventionDefaults() {
        assertThat(Pages.clampPage(null)).isEqualTo(1)
        assertThat(Pages.clampPage(0)).isEqualTo(1)
        assertThat(Pages.clampPage(5)).isEqualTo(5)
        assertThat(Pages.clampSize(null)).isEqualTo(20)
        assertThat(Pages.clampSize(0)).isEqualTo(20)
        assertThat(Pages.clampSize(100)).isEqualTo(100)
        assertThat(Pages.clampSize(500)).isEqualTo(100)
    }

    /**
     * 请求参数钳制与信封门面同口径（§四.4：上限 100；2026-10-28 修正——原
     * PageQuery 钳 200 与 Pages.MAX_SIZE=100 同仓漂移）。
     */
    @Test
    fun pageQueryClampsToSameBoundsAsPages() {
        assertThat(PageQuery(1, 500).size).isEqualTo(100)
        assertThat(PageQuery(0, 0).page).isEqualTo(1)
        assertThat(PageQuery(0, 0).size).isEqualTo(20)
        assertThat(PageQuery(0, 0).offset()).isZero()
        assertThat(PageQuery(3, 20).offset()).isEqualTo(40L)
    }

    @Test
    fun slicePagesInMemoryWithClampedParams() {
        val data = listOf(1, 2, 3, 4, 5)

        val second = Pages.slice(data, 2, 2)
        assertThat(second.data).containsExactly(3, 4)
        assertThat(second.pagination.total).isEqualTo(5L)
        assertThat(second.pagination.page).isEqualTo(2L)
        assertThat(second.pagination.size).isEqualTo(2L)

        val beyond = Pages.slice(data, 99, 2)
        assertThat(beyond.data).isEmpty()
    }
}
