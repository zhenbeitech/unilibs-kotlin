package tech.zhenbei.unilibs.common.enums

import tech.zhenbei.unilibs.common.core.IntArrayValuable

/**
 * 通用状态枚举
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码使用Integer包装类型，增加空指针风险
 * 2. ✅ 改进：使用Int基本类型，更安全高效
 * 3. ✅ 改进：使用companion object处理静态成员
 * 4. ✅ 实现了IntArrayValuable接口，保持一致性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class CommonStatusEnum(
    val status: Int,  // 改进：使用Int替代Integer
    val statusName: String  // 改进：重命名避免与Enum.name()冲突
) : IntArrayValuable {

    ENABLE(0, "开启"),
    DISABLE(1, "关闭");

    companion object {
        /**
         * 所有状态值的数组
         */
        @JvmStatic
        val ARRAYS: IntArray = entries.map { it.status }.toIntArray()
    }

    override fun array(): IntArray = ARRAYS
}
