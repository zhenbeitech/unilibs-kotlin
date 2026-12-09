package tech.zhenbei.unilibs.common.util.collection

import org.slf4j.LoggerFactory
import tools.jackson.databind.ObjectMapper

/**
 * Map工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖多个内部工具类（RequestUtils, JacksonUtils, StringUtils）
 * 2. ❌ toMap方法实现不完整，返回空Map
 * 3. ❌ 使用了过时的Iterator遍历方式
 * 4. ❌ 缺乏泛型支持，类型不安全
 * 5. ✅ 改进：减少外部依赖，使用Kotlin内置功能
 * 6. ✅ 改进：提供完整的对象转Map实现
 * 7. ✅ 改进：使用现代化的遍历方式
 * 8. ✅ 改进：增强类型安全性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object MapUtils {

    private val log = LoggerFactory.getLogger(MapUtils::class.java)
    private val objectMapper = ObjectMapper()

    // 预定义的转换器
    val HUMP: ITranslate = TranslateHump()
    val LINE: ITranslate = TranslateLine()

    /**
     * 将对象转换为Map
     * 
     * @param bean 待转换的对象
     * @return 转换后的Map
     */
    @JvmStatic
    fun toMap(bean: Any?): Map<String, Any> {
        if (bean == null) return emptyMap()

        return try {
            val mapType = objectMapper.typeFactory.constructMapType(
                Map::class.java,
                String::class.java,
                Any::class.java
            )
            objectMapper.convertValue(bean, mapType)
        } catch (e: Exception) {
            log.error("Failed to convert object to map: ${bean.javaClass.simpleName}", e)
            emptyMap()
        }
    }

    /**
     * 使用指定的转换器转换Map的键
     * 
     * @param map 原始Map
     * @param translate 键转换器
     * @return 转换后的Map
     */
    @JvmStatic
    fun <V> translate(map: Map<String, V>?, translate: ITranslate): Map<String, V> {
        if (map.isNullOrEmpty()) return emptyMap()

        return map.mapKeys { (key, _) -> translate.translate(key) }
    }

    /**
     * 将Map的键转换为驼峰命名
     * 
     * @param map 原始Map
     * @return 转换后的Map
     */
    @JvmStatic
    fun <V> translateHump(map: Map<String, V>?): Map<String, V> {
        return translate(map, HUMP)
    }

    /**
     * 将Map的键转换为下划线命名
     * 
     * @param map 原始Map
     * @return 转换后的Map
     */
    @JvmStatic
    fun <V> translateLine(map: Map<String, V>?): Map<String, V> {
        return translate(map, LINE)
    }

    /**
     * 合并多个Map
     * 
     * @param maps 要合并的Map列表
     * @return 合并后的Map
     */
    @JvmStatic
    fun <K, V> merge(vararg maps: Map<K, V>?): Map<K, V> {
        val result = mutableMapOf<K, V>()
        maps.filterNotNull().forEach { map ->
            result.putAll(map)
        }
        return result
    }

    /**
     * 深度合并Map（递归合并嵌套Map）
     * 
     * @param target 目标Map
     * @param source 源Map
     * @return 合并后的Map
     */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun deepMerge(target: MutableMap<String, Any>, source: Map<String, Any>): Map<String, Any> {
        source.forEach { (key, value) ->
            when {
                value is Map<*, *> && target[key] is Map<*, *> -> {
                    target[key] = deepMerge(
                        target[key] as MutableMap<String, Any>,
                        value as Map<String, Any>
                    )
                }

                else -> target[key] = value
            }
        }
        return target
    }

    /**
     * 过滤Map中的null值
     * 
     * @param map 原始Map
     * @return 过滤后的Map
     */
    @JvmStatic
    fun <K, V> filterNotNull(map: Map<K, V?>?): Map<K, V> {
        if (map.isNullOrEmpty()) return emptyMap()

        return map.filterValues { it != null }.mapValues { it.value!! }
    }

    /**
     * 过滤Map中的空值（null和空字符串）
     * 
     * @param map 原始Map
     * @return 过滤后的Map
     */
    @JvmStatic
    fun <K> filterNotEmpty(map: Map<K, Any?>?): Map<K, Any> {
        if (map.isNullOrEmpty()) return emptyMap()

        return map.filterValues { value ->
            when (value) {
                null -> false
                is String -> value.isNotEmpty()
                is Collection<*> -> value.isNotEmpty()
                is Array<*> -> value.isNotEmpty()
                else -> true
            }
        }.mapValues { it.value!! }
    }

    /**
     * 根据键的前缀过滤Map
     * 
     * @param map 原始Map
     * @param prefix 键前缀
     * @return 过滤后的Map
     */
    @JvmStatic
    fun <V> filterByKeyPrefix(map: Map<String, V>?, prefix: String): Map<String, V> {
        if (map.isNullOrEmpty()) return emptyMap()

        return map.filterKeys { it.startsWith(prefix) }
    }

    /**
     * 反转Map（键值对调）
     * 注意：如果有重复的值，后面的会覆盖前面的
     * 
     * @param map 原始Map
     * @return 反转后的Map
     */
    @JvmStatic
    fun <K, V> invert(map: Map<K, V>?): Map<V, K> {
        if (map.isNullOrEmpty()) return emptyMap()

        return map.entries.associate { (key, value) -> value to key }
    }

    /**
     * 将Map转换为查询字符串
     * 
     * @param map 参数Map
     * @param urlEncode 是否进行URL编码
     * @return 查询字符串
     */
    @JvmStatic
    @JvmOverloads
    fun toQueryString(map: Map<String, Any?>?, urlEncode: Boolean = false): String {
        if (map.isNullOrEmpty()) return ""

        return map.filterValues { it != null }
            .map { (key, value) ->
                val valueStr = value.toString()
                if (urlEncode) {
                    "${java.net.URLEncoder.encode(key, "UTF-8")}=${java.net.URLEncoder.encode(valueStr, "UTF-8")}"
                } else {
                    "$key=$valueStr"
                }
            }
            .joinToString("&")
    }

    /**
     * 键转换接口
     */
    interface ITranslate {
        fun translate(key: String): String
    }

    /**
     * 下划线转驼峰命名转换器
     */
    class TranslateHump : ITranslate {
        override fun translate(key: String): String {
            return lineToHump(key)
        }
    }

    /**
     * 驼峰转下划线命名转换器
     */
    class TranslateLine : ITranslate {
        override fun translate(key: String): String {
            return humpToLine(key)
        }
    }

    /**
     * 下划线转驼峰命名
     * 例如：user_name -> userName
     */
    private fun lineToHump(str: String): String {
        if (str.isEmpty()) return str

        val parts = str.split("_")
        if (parts.size <= 1) return str

        return parts.first() + parts.drop(1).joinToString("") {
            it.replaceFirstChar { char -> char.uppercaseChar() }
        }
    }

    /**
     * 驼峰转下划线命名
     * 例如：userName -> user_name
     */
    private fun humpToLine(str: String): String {
        if (str.isEmpty()) return str

        return str.replace(Regex("([a-z])([A-Z])")) { matchResult ->
            "${matchResult.groupValues[1]}_${matchResult.groupValues[2].lowercase()}"
        }
    }
}
