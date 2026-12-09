package tech.zhenbei.unilibs.common.enums

/**
 * 基础整型枚举接口
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码使用Integer包装类型，增加空指针风险
 * 2. ✅ 改进：使用Int基本类型，更安全高效
 * 3. ✅ 保持与Java的良好互操作性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface UniBaseIntEnum {

    /**
     * 获取枚举编码（兼容 Java Integer）
     *
     * 说明：部分 Java 枚举的 `code` 字段类型为 `Integer`，
     * 为了避免原生类型覆盖冲突，这里使用可空 `Int?`，
     * 在 Kotlin 侧以空安全方式处理。
     */
    val code: Int?
}
