package tech.zhenbei.unilibs.common.validation

import jakarta.validation.Constraint
import jakarta.validation.Payload
import tech.zhenbei.unilibs.common.core.IntArrayValuable
import tech.zhenbei.unilibs.common.validation.validator.InEnumValidator
import kotlin.reflect.KClass

/**
 * 枚举值验证注解
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java注释有误，不是"新增验证分组"而是枚举值验证
 * 2. ✅ 改进：修正注释内容
 * 3. ✅ 改进：使用Kotlin的注解语法
 * 4. ✅ 改进：提供更清晰的参数文档
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.FIELD,
    AnnotationTarget.ANNOTATION_CLASS,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.TYPE
)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
@Constraint(validatedBy = [InEnumValidator::class])
annotation class InEnum(

    /**
     * 实现 IntArrayValuable 接口的枚举类
     */
    val value: KClass<out IntArrayValuable>,

    /**
     * 验证失败时的错误消息
     */
    val message: String = "必须在指定范围 {value}",

    /**
     * 验证分组
     */
    val groups: Array<KClass<*>> = [],

    /**
     * 载荷
     */
    val payload: Array<KClass<out Payload>> = []
)
