package tech.zhenbei.unilibs.ip.domain

import tech.zhenbei.unilibs.ip.enums.AreaTypeEnum

/**
 * 区域节点，包括国家、省份、城市、地区等信息
 * 
 * 数据可见 resources/area.csv 文件
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
data class Area(
    /**
     * 编号
     */
    var id: Int? = null,

    /**
     * 名字
     */
    var name: String? = null,

    /**
     * 类型
     * 
     * 枚举 [AreaTypeEnum]
     */
    var type: Int? = null,

    /**
     * 父节点
     */
    var parent: Area? = null,

    /**
     * 子节点
     */
    var children: MutableList<Area> = mutableListOf()
) {
    companion object {
        /**
         * 编号 - 全球，即根目录
         */
        const val ID_GLOBAL = 0

        /**
         * 编号 - 中国
         */
        const val ID_CHINA = 1
    }
}
