package tech.zhenbei.unilibs.common.enums

/**
 * 基础字符串枚举接口
 * 
 * 🔍 **问题标识**:
 * 1. ✅ 原设计合理，String不会有空指针问题
 * 2. ✅ 改进：使用属性替代方法，更符合Kotlin习惯
 * 3. ✅ 保持与Java的良好互操作性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
interface UniBaseStrEnum {

    /**
     * 获取枚举编码
     *
     * @return 编码
     */
    val code: String  // 改进：使用属性替代方法，更符合Kotlin习惯
}
