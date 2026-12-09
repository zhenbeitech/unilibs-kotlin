package tech.zhenbei.unilibs.common.validation.validator

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import tech.zhenbei.unilibs.common.validation.InEnum

/**
 * 枚举值验证器
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java注释有误，不是"新增验证分组"而是枚举值验证器
 * 2. ❌ 使用了Java Stream API，在Kotlin中有更简洁的替代方案
 * 3. ❌ 错误消息处理逻辑复杂，可以简化
 * 4. ✅ 改进：修正注释内容
 * 5. ✅ 改进：使用Kotlin集合操作，更简洁
 * 6. ✅ 改进：简化错误消息处理
 * 7. ✅ 改进：提供更好的类型安全性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class InEnumValidator : ConstraintValidator<InEnum, Int> {

    private lateinit var validValues: List<Int>

    override fun initialize(constraintAnnotation: InEnum) {
        // 获取枚举类的常量
        val enumConstants = constraintAnnotation.value.java.enumConstants

        validValues = if (enumConstants.isEmpty()) {
            emptyList()
        } else {
            // 获取第一个枚举常量的数组值（所有枚举常量共享相同的数组）
            enumConstants[0].array().toList()
        }
    }

    override fun isValid(value: Int?, context: ConstraintValidatorContext): Boolean {
        // 为空时，默认不校验，即认为通过
        if (value == null) {
            return true
        }

        // 校验通过
        if (value in validValues) {
            return true
        }

        // 校验不通过，自定义提示语句
        context.disableDefaultConstraintViolation()
        context.buildConstraintViolationWithTemplate(
            context.defaultConstraintMessageTemplate.replace("{value}", validValues.toString())
        ).addConstraintViolation()

        return false
    }
}

/**
 * 扩展验证器，支持字符串类型的枚举值验证
 */
class InEnumStringValidator : ConstraintValidator<InEnum, String> {

    private lateinit var validValues: List<Int>

    override fun initialize(constraintAnnotation: InEnum) {
        val enumConstants = constraintAnnotation.value.java.enumConstants

        validValues = if (enumConstants.isEmpty()) {
            emptyList()
        } else {
            enumConstants[0].array().toList()
        }
    }

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean {
        if (value.isNullOrBlank()) {
            return true
        }

        // 尝试将字符串转换为整数进行验证
        val intValue = value.toIntOrNull() ?: return false

        if (intValue in validValues) {
            return true
        }

        context.disableDefaultConstraintViolation()
        context.buildConstraintViolationWithTemplate(
            context.defaultConstraintMessageTemplate.replace("{value}", validValues.toString())
        ).addConstraintViolation()

        return false
    }
}
