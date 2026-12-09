package tech.zhenbei.unilibs.common.enums

import tech.zhenbei.unilibs.common.core.IntArrayValuable

/**
 * 时间间隔的枚举
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码使用Integer包装类型，增加空指针风险
 * 2. ❌ 依赖了Hutool的ArrayUtil.firstMatch方法，增加外部依赖
 * 3. ✅ 改进：使用Int基本类型，更安全高效
 * 4. ✅ 改进：使用Kotlin内置的find方法替代Hutool依赖
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class DateIntervalEnum(
    val interval: Int,  // 改进：使用Int替代Integer
    val intervalName: String  // 改进：重命名避免与Enum.name()冲突
) : IntArrayValuable {

    DAY(1, "天"),
    WEEK(2, "周"),
    MONTH(3, "月"),
    QUARTER(4, "季度"),
    YEAR(5, "年");

    companion object {

        /**
         * 所有间隔值的数组
         */
        @JvmStatic
        val ARRAYS: IntArray = entries.map { it.interval }.toIntArray()

        /**
         * 根据间隔值获取对应的枚举
         * 
         * @param interval 间隔值
         * @return 对应的枚举值，如果不存在则返回null
         */
        @JvmStatic
        fun valueOf(interval: Int?): DateIntervalEnum? {
            return interval?.let { entries.find { enum -> enum.interval == it } }
        }
    }

    override fun array(): IntArray = ARRAYS
}
