package tech.zhenbei.unilibs.common.core

/**
 * Key Value 的键值对
 * 
 * 🔍 **问题标识**:
 * 1. ⚠️  原Java代码可以考虑使用Kotlin的Pair类型替代
 * 2. ✅ 改进：使用data class提供更好的equals/hashCode/toString实现
 * 3. ✅ 改进：构造函数参数可为空，增加灵活性
 * 4. ✅ 保持与Java的良好互操作性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class KeyValue<K, V>(
    var key: K? = null,
    var value: V? = null
)