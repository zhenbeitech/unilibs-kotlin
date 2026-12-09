package tech.zhenbei.unilibs.common.enums

/**
 * HTTP 方法枚举
 * 
 * 🔍 **问题标识**:
 * 1. ✅ 原设计合理，使用标准HTTP方法
 * 2. ✅ 改进：使用更Kotlin化的解析方式
 * 3. ⚠️  建议使用Spring的HttpMethod枚举代替自定义实现
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
enum class HttpMethodEnum {
    GET,
    HEAD,
    POST,
    PUT,
    PATCH,
    DELETE,
    OPTIONS,
    TRACE;

    companion object {

        private val mappings: Map<String, HttpMethodEnum> = entries.associateBy { it.name }

        /**
         * 根据方法名解析HTTP方法枚举
         * 
         * @param method HTTP方法名
         * @return 对应的枚举值，如果不存在则返回null
         */
        @JvmStatic
        fun resolve(method: String?): HttpMethodEnum? {
            return method?.let { mappings[it.uppercase()] }
        }
    }

    /**
     * 检查是否匹配指定的HTTP方法
     * 
     * @param method HTTP方法名
     * @return 是否匹配
     */
    fun matches(method: String?): Boolean {
        return this == resolve(method)
    }
}
