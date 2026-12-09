package tech.zhenbei.unilibs.ip.enums

import tech.zhenbei.unilibs.common.core.IntArrayValuable

/**
 * 区域类型枚举
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
enum class AreaTypeEnum(
    /**
     * 类型
     */
    val type: Int,

    /**
     * 名字
     */
    val displayName: String
) : IntArrayValuable {

    COUNTRY(1, "国家"),
    PROVINCE(2, "省份"),
    CITY(3, "城市"),
    DISTRICT(4, "地区"); // 县、镇、区等

    companion object {
        val ARRAYS = values().map { it.type }.toIntArray()
    }

    override fun array(): IntArray {
        return ARRAYS
    }
}
