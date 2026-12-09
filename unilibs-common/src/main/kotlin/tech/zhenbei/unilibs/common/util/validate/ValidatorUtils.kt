package tech.zhenbei.unilibs.common.util.validate

import jakarta.validation.ConstraintViolation
import jakarta.validation.ConstraintViolationException
import jakarta.validation.Validator

/**
 * Jakarta Bean Validation 封装工具。
 *
 * 与 [ValidateUtils]（纯正则/格式校验）互补：本类依赖 `jakarta.validation.Validator`，
 * 用于基于注解的对象校验（`@NotNull`、`@Size`、`@Email` 等）。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ValidatorUtils {

    /**
     * 使用 Bean Validation 验证对象，校验失败时抛出 [ConstraintViolationException]。
     *
     * @param validator 验证器
     * @param obj 待验证的对象
     * @param groups 验证分组
     * @throws ConstraintViolationException 验证失败时抛出
     */
    @JvmStatic
    @Throws(ConstraintViolationException::class)
    fun validate(validator: Validator, obj: Any, vararg groups: Class<*>) {
        val violations: Set<ConstraintViolation<Any>> = validator.validate(obj, *groups)

        if (violations.isNotEmpty()) {
            throw ConstraintViolationException(violations)
        }
    }

    /**
     * 使用 Bean Validation 验证对象，返回验证结果。
     *
     * @param validator 验证器
     * @param obj 待验证的对象
     * @param groups 验证分组
     * @return 验证错误列表，空列表表示验证通过
     */
    @JvmStatic
    fun validateAndGetErrors(validator: Validator, obj: Any, vararg groups: Class<*>): List<String> {
        val violations: Set<ConstraintViolation<Any>> = validator.validate(obj, *groups)

        return violations.map { "${it.propertyPath}: ${it.message}" }
    }

    /**
     * 验证对象单个属性。
     *
     * @param validator 验证器
     * @param obj 对象
     * @param propertyName 属性名
     * @param groups 验证分组
     * @return 验证错误列表
     */
    @JvmStatic
    fun validateProperty(
        validator: Validator,
        obj: Any,
        propertyName: String,
        vararg groups: Class<*>
    ): List<String> {
        val violations: Set<ConstraintViolation<Any>> = validator.validateProperty(obj, propertyName, *groups)

        return violations.map { "${it.propertyPath}: ${it.message}" }
    }

    /**
     * 验证属性值（基于 Bean 类型，无需实例）。
     *
     * @param validator 验证器
     * @param beanType Bean 类型
     * @param propertyName 属性名
     * @param value 属性值
     * @param groups 验证分组
     * @return 验证错误列表
     */
    @JvmStatic
    fun <T> validateValue(
        validator: Validator,
        beanType: Class<T>,
        propertyName: String,
        value: Any?,
        vararg groups: Class<*>
    ): List<String> {
        val violations: Set<ConstraintViolation<T>> = validator.validateValue(
            beanType, propertyName, value, *groups
        )

        return violations.map { "${it.propertyPath}: ${it.message}" }
    }
}
