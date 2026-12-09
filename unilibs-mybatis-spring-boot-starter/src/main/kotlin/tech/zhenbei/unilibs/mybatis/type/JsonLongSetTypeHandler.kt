package tech.zhenbei.unilibs.mybatis.type

import com.baomidou.mybatisplus.extension.handlers.AbstractJsonTypeHandler
import tech.zhenbei.unilibs.common.util.json.JacksonUtils
import tools.jackson.core.type.TypeReference
import java.lang.reflect.Field

/**
 * 参考 AbstractJsonTypeHandler 实现
 * 在我们将字符串反序列化为 Set 并且泛型为 Long 时，如果每个元素的数值太小，会被处理成 Integer 类型，导致可能存在隐性的 BUG。
 * 
 * 例如说，SysUserDO 的 postIds 属性
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class JsonLongSetTypeHandler : AbstractJsonTypeHandler<Any> {

    companion object {
        private val TYPE_REFERENCE = object : TypeReference<Set<Long>>() {}

        // Set<Long> 元素无命名/无 Kotlin 类，家族共享 mapper 即可（2026-09-23 收编，
        // 不再私有 new ObjectMapper）
        private val objectMapper = JacksonUtils.DEFAULT_MAPPER
    }

    constructor(type: Class<*>) : super(type)

    constructor(type: Class<*>, field: Field) : super(type, field)

    override fun parse(json: String): Any? {
        return try {
            objectMapper.readValue(json, TYPE_REFERENCE)
        } catch (e: Exception) {
            null
        }
    }

    override fun toJson(obj: Any): String {
        return try {
            objectMapper.writeValueAsString(obj)
        } catch (e: Exception) {
            ""
        }
    }
}