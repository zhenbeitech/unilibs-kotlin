package tech.zhenbei.unilibs.common.validation

import jakarta.validation.Constraint
import jakarta.validation.Payload
import tech.zhenbei.unilibs.common.validation.validator.IsJsonValidator
import kotlin.reflect.KClass

/**
 * JSON格式验证注解
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码参数过多，复杂度高
 * 2. ❌ 使用了Java的ElementType枚举，不够Kotlin化
 * 3. ✅ 改进：简化参数设计，提供更清晰的API
 * 4. ✅ 改进：使用Kotlin的注解语法
 * 5. ✅ 改进：提供更好的默认值处理
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.ANNOTATION_CLASS,
    AnnotationTarget.FIELD
)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [IsJsonValidator::class])
annotation class IsJson(

    /**
     * 验证失败时的错误消息
     */
    val message: String = "JSON格式不正确",

    /**
     * 验证分组
     */
    val groups: Array<KClass<*>> = [],

    /**
     * 载荷
     */
    val payload: Array<KClass<out Payload>> = [],

    /**
     * 需要验证的字段名称（当注解在类上时使用）
     */
    val jsonFieldName: String = "",

    /**
     * 需要联动验证的字段名称
     * 当指定此字段时，只有当关联字段的值等于relationFieldValueEqual时才进行JSON验证
     */
    val relationFieldName: String = "",

    /**
     * 当关联字段的值等于此值时验证器生效
     */
    val relationFieldValueEqual: String = "",

    /**
     * 验证元素类型
     */
    val elementType: ElementType = ElementType.TYPE
) {

    /**
     * 元素类型枚举（简化版）
     */
    enum class ElementType {
        /** 类型级别 */
        TYPE,

        /** 字段级别 */
        FIELD
    }
}
