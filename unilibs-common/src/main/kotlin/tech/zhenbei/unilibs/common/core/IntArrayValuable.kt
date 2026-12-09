package tech.zhenbei.unilibs.common.core

/**
 * 可生成 Int 数组的接口
 * 
 * 🔍 **问题标识**:
 * 1. ⚠️  接口设计过于简单，考虑是否需要泛型支持其他数组类型
 * 2. ✅ 接口设计合理，适合Java互操作
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface IntArrayValuable {

    /**
     * @return int 数组
     */
    fun array(): IntArray
}
