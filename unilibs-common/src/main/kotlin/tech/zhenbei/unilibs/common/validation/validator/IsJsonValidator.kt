package tech.zhenbei.unilibs.common.validation.validator

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import tech.zhenbei.unilibs.common.validation.IsJson
import tools.jackson.databind.ObjectMapper
import java.io.IOException
import java.lang.reflect.Field

/**
 * JSON格式验证器
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖了多个内部工具类（ObjectUtils, JacksonUtils, StringUtils）
 * 2. ❌ 使用了Hutool的BeanUtil，增加外部依赖
 * 3. ❌ 错误消息处理逻辑有误（先添加再禁用默认消息）
 * 4. ❌ 验证逻辑复杂，可读性不佳
 * 5. ✅ 改进：使用Kotlin反射，减少外部依赖
 * 6. ✅ 改进：使用Jackson ObjectMapper直接验证JSON
 * 7. ✅ 改进：简化验证逻辑，提高可读性
 * 8. ✅ 改进：修复错误消息处理逻辑
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class IsJsonValidator : ConstraintValidator<IsJson, Any> {

    private lateinit var jsonFieldName: String
    private lateinit var relationFieldName: String
    private lateinit var relationFieldValueEqual: String
    private lateinit var message: String
    private lateinit var elementType: IsJson.ElementType

    private val objectMapper = ObjectMapper()

    override fun initialize(constraintAnnotation: IsJson) {
        jsonFieldName = constraintAnnotation.jsonFieldName
        relationFieldName = constraintAnnotation.relationFieldName
        relationFieldValueEqual = constraintAnnotation.relationFieldValueEqual
        message = constraintAnnotation.message
        elementType = constraintAnnotation.elementType
    }

    override fun isValid(value: Any?, context: ConstraintValidatorContext): Boolean {
        if (value == null) {
            return true
        }

        val jsonContent = getJsonContent(value) ?: return true

        val shouldValidate = when {
            relationFieldName.isBlank() -> true
            else -> checkRelationField(value)
        }

        if (!shouldValidate) {
            return true
        }

        val isValid = isValidJson(jsonContent)

        if (!isValid) {
            context.disableDefaultConstraintViolation()
            context.buildConstraintViolationWithTemplate(message)
                .addConstraintViolation()
        }

        return isValid
    }

    /**
     * 获取需要验证的JSON内容
     */
    private fun getJsonContent(value: Any): String? {
        return when {
            jsonFieldName.isBlank() -> null
            elementType == IsJson.ElementType.FIELD && value is String -> value
            else -> getFieldValue(value, jsonFieldName) as? String
        }
    }

    /**
     * 检查关联字段是否满足条件
     */
    private fun checkRelationField(value: Any): Boolean {
        if (relationFieldName.isBlank()) {
            return true
        }

        val relationValue = getFieldValue(value, relationFieldName)
        return relationFieldValueEqual == relationValue?.toString()
    }

    /**
     * 获取对象字段值（使用Kotlin反射）
     */
    private fun getFieldValue(obj: Any, fieldName: String): Any? {
        return try {
            val field = findField(obj.javaClass, fieldName)
            field?.let {
                it.isAccessible = true
                it.get(obj)
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 查找字段（包括父类）
     */
    private fun findField(clazz: Class<*>, fieldName: String): Field? {
        var currentClass: Class<*>? = clazz

        while (currentClass != null) {
            try {
                return currentClass.getDeclaredField(fieldName)
            } catch (e: NoSuchFieldException) {
                currentClass = currentClass.superclass
            }
        }

        return null
    }

    /**
     * 验证是否为有效的JSON格式
     */
    private fun isValidJson(jsonString: String): Boolean {
        if (jsonString.isBlank()) {
            return true
        }

        return try {
            // 尝试解析为JSON对象或数组
            objectMapper.readTree(jsonString)
            true
        } catch (e: IOException) {
            false
        } catch (e: Exception) {
            false
        }
    }
}
