package tech.zhenbei.unilibs.ip

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.Test
import tech.zhenbei.unilibs.ip.domain.Area
import tech.zhenbei.unilibs.ip.enums.AreaTypeEnum
import tech.zhenbei.unilibs.ip.util.AreaUtils
import tech.zhenbei.unilibs.ip.util.IPAreaUtils

/**
 * IP 模块测试
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
class IPModuleTest {

    @Test
    fun `should create area with correct properties`() {
        val area = Area(
            id = 1,
            name = "中国",
            type = AreaTypeEnum.COUNTRY.type,
            parent = null,
            children = mutableListOf()
        )

        assertThat(area.id).isEqualTo(1)
        assertThat(area.name).isEqualTo("中国")
        assertThat(area.type).isEqualTo(1)
        assertThat(area.parent).isNull()
        assertThat(area.children).isEmpty()
    }

    @Test
    fun `should have correct area type enum values`() {
        assertThat(AreaTypeEnum.COUNTRY.type).isEqualTo(1)
        assertThat(AreaTypeEnum.PROVINCE.type).isEqualTo(2)
        assertThat(AreaTypeEnum.CITY.type).isEqualTo(3)
        assertThat(AreaTypeEnum.DISTRICT.type).isEqualTo(4)

        assertThat(AreaTypeEnum.COUNTRY.displayName).isEqualTo("国家")
        assertThat(AreaTypeEnum.PROVINCE.displayName).isEqualTo("省份")

        val arrays = AreaTypeEnum.ARRAYS
        assertThat(arrays).containsExactly(1, 2, 3, 4)
    }

    @Test
    fun `should get global area`() {
        val globalArea = AreaUtils.getArea(Area.ID_GLOBAL)
        assertThat(globalArea).isNotNull
        assertThat(globalArea?.id).isEqualTo(Area.ID_GLOBAL)
        assertThat(globalArea?.name).isEqualTo("全球")
    }

    @Test
    fun `should handle null area id in format`() {
        val result = AreaUtils.format(null)
        assertThat(result).isNull()
    }

    @Test
    fun `should handle invalid ip in IPAreaUtils`() {
        val areaId = IPAreaUtils.getAreaId("invalid_ip")
        assertThat(areaId).isNull()

        val area = IPAreaUtils.getArea("invalid_ip")
        assertThat(area).isNull()
    }

    @Test
    fun `should handle localhost ip formats`() {
        // 这些测试可能在没有实际IP数据文件时返回null，这是预期的
        // 确保方法能够正常执行而不抛出异常
        // 结果可能为null（没有数据文件）或有效的整数
        assertThatCode { IPAreaUtils.getAreaId("127.0.0.1") }.doesNotThrowAnyException()
        assertThatCode { IPAreaUtils.getAreaId("192.168.1.1") }.doesNotThrowAnyException()
    }
}
