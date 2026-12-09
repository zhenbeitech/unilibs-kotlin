package tech.zhenbei.unilibs.common.validation.validator

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import tech.zhenbei.unilibs.common.validation.Mobile

/**
 * 手机号验证器
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖了Hutool的StrUtil和内部的ValidationUtils
 * 2. ❌ 缺乏对手机号格式的具体定义和更新机制
 * 3. ✅ 改进：使用Kotlin内置功能，减少外部依赖
 * 4. ✅ 改进：提供更完整的手机号验证规则
 * 5. ✅ 改进：支持最新的手机号段
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class MobileValidator : ConstraintValidator<Mobile, String> {

    companion object {
        /**
         * 中国大陆手机号正则表达式
         * 支持：13x, 14x, 15x, 16x, 17x, 18x, 19x 号段
         */
        private val MOBILE_PATTERN = Regex("^1[3-9]\\d{9}$")

        /**
         * 完整的中国大陆手机号正则表达式（更严格）
         * 包含具体的号段验证
         */
        private val STRICT_MOBILE_PATTERN = Regex(
            "^(13[0-9]|14[01456879]|15[0-35-9]|16[2567]|17[0-8]|18[0-9]|19[0-35-9])\\d{8}$"
        )
    }

    override fun initialize(constraintAnnotation: Mobile) {
        // 初始化方法，可以从注解中获取配置参数
    }

    override fun isValid(value: String?, context: ConstraintValidatorContext): Boolean {
        // 如果手机号为空，默认不校验，即校验通过
        if (value.isNullOrBlank()) {
            return true
        }

        // 使用严格的手机号验证规则
        return STRICT_MOBILE_PATTERN.matches(value)
    }

    /**
     * 检查是否为有效的手机号（宽松模式）
     * 
     * @param mobile 手机号
     * @return 是否有效
     */
    fun isValidMobile(mobile: String?): Boolean {
        return mobile != null && MOBILE_PATTERN.matches(mobile)
    }

    /**
     * 检查是否为有效的手机号（严格模式）
     * 
     * @param mobile 手机号
     * @return 是否有效
     */
    fun isValidMobileStrict(mobile: String?): Boolean {
        return mobile != null && STRICT_MOBILE_PATTERN.matches(mobile)
    }
}
