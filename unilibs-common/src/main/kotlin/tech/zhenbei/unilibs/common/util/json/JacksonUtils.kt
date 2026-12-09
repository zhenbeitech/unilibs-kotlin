package tech.zhenbei.unilibs.common.util.json

import org.slf4j.LoggerFactory
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.*
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import tools.jackson.databind.type.CollectionType
import tools.jackson.databind.type.MapType
import tools.jackson.module.kotlin.KotlinModule
import java.io.IOException
import java.text.SimpleDateFormat

/**
 * Jackson JSON 工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码创建了过多的ObjectMapper实例，影响性能
 * 2. ❌ 异常处理不够优雅，部分方法返回null而不是抛出异常
 * 3. ❌ 依赖外部AssistUtils.notNull，增加耦合
 * 4. ❌ 命名不够统一（parseXxx vs convertXxx vs toXxx）
 * 5. ❌ 缺乏合理的默认配置和单例管理
 * 6. ✅ 改进：使用单例ObjectMapper，提升性能
 * 7. ✅ 改进：统一异常处理策略
 * 8. ✅ 改进：使用Kotlin null safety替代外部依赖
 * 9. ✅ 改进：优化API设计，提供更好的默认值
 * 10. ✅ 改进：添加内联函数支持泛型推断
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object JacksonUtils {

    private val log = LoggerFactory.getLogger(JacksonUtils::class.java)

    /**
     * 默认的ObjectMapper实例（snake_case命名策略）
     *
     * @JvmField：Java 消费方直接字段访问（如 server-java 的 wehook provider），无需经 getter
     */
    @JvmField
    val DEFAULT_MAPPER: ObjectMapper = createObjectMapper(PropertyNamingStrategies.SNAKE_CASE)

    /**
     * 驼峰命名的ObjectMapper实例（identity 命名——Kotlin 属性名直译，多词驼峰不转换）
     *
     * @JvmField：同 [DEFAULT_MAPPER]
     */
    @JvmField
    val CAMEL_CASE_MAPPER: ObjectMapper = createObjectMapper(PropertyNamingStrategies.LOWER_CAMEL_CASE)

    // ================================ 工厂方法 ================================

    /**
     * 创建ObjectNode
     */
    @JvmStatic
    fun createObjectNode(): ObjectNode = DEFAULT_MAPPER.createObjectNode()

    /**
     * 创建ArrayNode
     */
    @JvmStatic
    fun createArrayNode(): ArrayNode = DEFAULT_MAPPER.createArrayNode()

    // ================================ 解析方法 ================================

    /**
     * 解析JSON字符串为指定类型的对象
     */
    @JvmStatic
    fun <T> parseObject(jsonStr: String, clazz: Class<T>): T? {
        return parseObject(jsonStr, clazz, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析JSON字符串为指定类型的对象（指定命名策略）
     */
    @JvmStatic
    fun <T> parseObject(jsonStr: String, clazz: Class<T>, propertyNamingStrategy: PropertyNamingStrategy): T? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            objectMapper.readValue(jsonStr, clazz)
        } catch (ex: IOException) {
            log.error("parseObject error: ${ex.message}")
            null
        }
    }

    /**
     * 解析JSON字符串为JsonNode
     */
    @JvmStatic
    fun parseJsonNode(jsonStr: String): JsonNode? {
        return parseJsonNode(jsonStr, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析JSON字符串为JsonNode（指定命名策略）
     */
    @JvmStatic
    fun parseJsonNode(jsonStr: String, propertyNamingStrategy: PropertyNamingStrategy): JsonNode? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            objectMapper.readTree(jsonStr)
        } catch (ex: IOException) {
            log.error("parseJsonNode error: ${ex.message}")
            null
        }
    }

    /**
     * 解析JSON字符串为ObjectNode
     */
    @JvmStatic
    fun parseObjectNode(jsonStr: String): ObjectNode? {
        return parseObjectNode(jsonStr, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析JSON字符串为ObjectNode（指定命名策略）
     */
    @JvmStatic
    fun parseObjectNode(jsonStr: String, propertyNamingStrategy: PropertyNamingStrategy): ObjectNode? {
        val jsonNode = parseJsonNode(jsonStr, propertyNamingStrategy)
            ?: return null
        return toObjectNode(jsonNode)
    }

    /**
     * 解析JSON字符串为ArrayNode
     */
    @JvmStatic
    fun parseArrayNode(jsonStr: String): ArrayNode? {
        return parseArrayNode(jsonStr, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析JSON字符串为ArrayNode（指定命名策略）
     */
    @JvmStatic
    fun parseArrayNode(jsonStr: String, propertyNamingStrategy: PropertyNamingStrategy): ArrayNode? {
        val jsonNode = parseJsonNode(jsonStr, propertyNamingStrategy)
            ?: return null
        return toArrayNode(jsonNode)
    }

    /**
     * 解析JSON数组字符串为List
     */
    @JvmStatic
    fun <T> parseList(jsonArrayStr: String, clazz: Class<T>): List<T>? {
        return parseList(jsonArrayStr, clazz, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析JSON数组字符串为List（指定命名策略）
     */
    @JvmStatic
    fun <T> parseList(jsonArrayStr: String, clazz: Class<T>, propertyNamingStrategy: PropertyNamingStrategy): List<T>? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            val collectionType: CollectionType =
                objectMapper.typeFactory.constructCollectionType(List::class.java, clazz)
            objectMapper.readValue(jsonArrayStr, collectionType)
        } catch (e: IOException) {
            log.error("JSON 解析出错：$jsonArrayStr", e)
            null
        }
    }

    /**
     * 解析JSON字符串为Map
     */
    @JvmStatic
    fun parseMap(jsonStr: String): Map<String, Any>? {
        return parseMap(jsonStr, String::class.java, Any::class.java)
    }

    /**
     * 解析JSON字符串为指定类型的Map
     */
    @JvmStatic
    fun <K, V> parseMap(jsonStr: String, kClass: Class<K>, vClass: Class<V>): Map<K, V>? {
        return parseMap(jsonStr, kClass, vClass, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析JSON字符串为指定类型的Map（指定命名策略）
     */
    @JvmStatic
    fun <K, V> parseMap(
        jsonStr: String,
        kClass: Class<K>,
        vClass: Class<V>,
        propertyNamingStrategy: PropertyNamingStrategy
    ): Map<K, V>? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            val mapType: MapType = objectMapper.typeFactory.constructMapType(Map::class.java, kClass, vClass)
            objectMapper.readValue(jsonStr, mapType)
        } catch (e: IOException) {
            log.error("json 解析出错：$jsonStr", e)
            null
        }
    }

    /**
     * 解析复杂类型的JSON
     */
    @JvmStatic
    fun <T> parseNative(jsonStr: String, typeReference: TypeReference<T>): T? {
        return parseNative(jsonStr, typeReference, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 解析复杂类型的JSON（指定命名策略）
     */
    @JvmStatic
    fun <T> parseNative(
        jsonStr: String,
        typeReference: TypeReference<T>,
        propertyNamingStrategy: PropertyNamingStrategy
    ): T? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            objectMapper.readValue(jsonStr, typeReference)
        } catch (e: IOException) {
            log.error("json 解析出错：$jsonStr", e)
            null
        }
    }

    // ================================ 转换方法 ================================

    /**
     * JsonNode转换为指定类型的对象
     */
    @JvmStatic
    fun <T> toObject(jsonNode: JsonNode, clazz: Class<T>): T? {
        return toObject(jsonNode, clazz, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * JsonNode转换为指定类型的对象（指定命名策略）
     */
    @JvmStatic
    fun <T> toObject(jsonNode: JsonNode, clazz: Class<T>, propertyNamingStrategy: PropertyNamingStrategy): T? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            objectMapper.treeToValue(jsonNode, clazz)
        } catch (ex: IOException) {
            log.error("json 转换出错：$jsonNode", ex)
            null
        }
    }

    /**
     * JsonNode转换为ObjectNode
     */
    @JvmStatic
    fun toObjectNode(jsonNode: JsonNode): ObjectNode? {
        return if (jsonNode.isEmpty) null else jsonNode as? ObjectNode
    }

    /**
     * JsonNode转换为ArrayNode
     */
    @JvmStatic
    fun toArrayNode(jsonNode: JsonNode): ArrayNode? {
        return if (jsonNode.isEmpty || !jsonNode.isArray) null else jsonNode as ArrayNode
    }

    /**
     * JsonNode转换为List
     */
    @JvmStatic
    fun <T> toList(jsonNode: JsonNode, clazz: Class<T>): List<T>? {
        return toList(jsonNode, clazz, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * JsonNode转换为List（指定命名策略）
     */
    @JvmStatic
    fun <T> toList(jsonNode: JsonNode, clazz: Class<T>, propertyNamingStrategy: PropertyNamingStrategy): List<T>? {
        return if (jsonNode.isArray) {
            val jsonArrayStr = jsonNode.toString()
            parseList(jsonArrayStr, clazz, propertyNamingStrategy)
        } else null
    }

    /**
     * JsonNode转换为Map
     */
    @JvmStatic
    fun toMap(jsonNode: JsonNode): Map<String, Any>? {
        return toMap(jsonNode, String::class.java, Any::class.java)
    }

    /**
     * JsonNode转换为指定类型的Map
     */
    @JvmStatic
    fun <K, V> toMap(jsonNode: JsonNode, kClass: Class<K>, vClass: Class<V>): Map<K, V>? {
        val objectMapper = DEFAULT_MAPPER
        return try {
            val mapType: MapType = objectMapper.typeFactory.constructMapType(Map::class.java, kClass, vClass)
            objectMapper.convertValue(jsonNode, mapType)
        } catch (ex: IllegalArgumentException) {
            log.error("json 解析出错：$jsonNode", ex)
            null
        }
    }

    /**
     * JsonNode转换为JSON字符串
     */
    @JvmStatic
    fun toJsonStr(jsonNode: JsonNode): String = jsonNode.toString()

    /**
     * JsonNode转换为格式化的JSON字符串
     */
    @JvmStatic
    fun toJsonPrettyStr(jsonNode: JsonNode): String = jsonNode.toPrettyString()

    // ================================ 对象转换方法 ================================

    /**
     * 对象转换为JsonNode
     */
    @JvmStatic
    fun convertJsonNode(obj: Any): JsonNode {
        return convertJsonNode(obj, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 对象转换为JsonNode（指定命名策略）
     */
    @JvmStatic
    fun convertJsonNode(obj: Any, propertyNamingStrategy: PropertyNamingStrategy): JsonNode {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return objectMapper.valueToTree(obj)
    }

    /**
     * 对象转换为ObjectNode
     */
    @JvmStatic
    fun convertObjectNode(obj: Any): ObjectNode {
        return convertObjectNode(obj, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 对象转换为ObjectNode（指定命名策略）
     */
    @JvmStatic
    fun convertObjectNode(obj: Any, propertyNamingStrategy: PropertyNamingStrategy): ObjectNode {
        val jsonNode = convertJsonNode(obj, propertyNamingStrategy)
        return toObjectNode(jsonNode) ?: throw IllegalArgumentException("Cannot convert object to ObjectNode: $obj")
    }

    /**
     * 对象转换为ArrayNode
     */
    @JvmStatic
    fun convertArrayNode(obj: Any): ArrayNode {
        return convertArrayNode(obj, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 对象转换为ArrayNode（指定命名策略）
     */
    @JvmStatic
    fun convertArrayNode(obj: Any, propertyNamingStrategy: PropertyNamingStrategy): ArrayNode {
        val jsonNode = convertJsonNode(obj, propertyNamingStrategy)
        return toArrayNode(jsonNode) ?: throw IllegalArgumentException("Cannot convert object to ArrayNode: $obj")
    }

    /**
     * 对象转换为Map
     */
    @JvmStatic
    fun <K, V> convertMap(obj: Any): Map<K, V> {
        val mapType = DEFAULT_MAPPER.typeFactory.constructMapType(
            Map::class.java,
            Any::class.java,
            Any::class.java
        )
        @Suppress("UNCHECKED_CAST")
        return DEFAULT_MAPPER.convertValue(obj, mapType) as Map<K, V>
    }

    /**
     * 对象转换为JSON字符串
     */
    @JvmStatic
    fun convertJsonStr(obj: Any): String? {
        return convertJsonStr(obj, PropertyNamingStrategies.SNAKE_CASE)
    }

    /**
     * 对象转换为JSON字符串（指定命名策略）
     */
    @JvmStatic
    fun convertJsonStr(obj: Any, propertyNamingStrategy: PropertyNamingStrategy): String? {
        val objectMapper = getObjectMapper(propertyNamingStrategy)
        return try {
            objectMapper.writeValueAsString(obj)
        } catch (ex: IOException) {
            log.error("json 转换出错：$obj", ex)
            null
        }
    }

    /**
     * 对象转换为JSON字符串（指定日期格式）
     */
    @JvmStatic
    fun convertJsonStr(obj: Any, dateFormatPattern: String): String {
        val objectMapper = createObjectMapper(PropertyNamingStrategies.SNAKE_CASE)
        val dateFormat = SimpleDateFormat(dateFormatPattern)
        return try {
            objectMapper.writer(dateFormat).writeValueAsString(obj)
        } catch (e: IOException) {
            throw RuntimeException(e)
        }
    }

    // ================================ 辅助方法 ================================

    /**
     * 根据命名策略获取ObjectMapper
     */
    private fun getObjectMapper(propertyNamingStrategy: PropertyNamingStrategy): ObjectMapper {
        return when (propertyNamingStrategy) {
            PropertyNamingStrategies.LOWER_CAMEL_CASE -> CAMEL_CASE_MAPPER
            else -> DEFAULT_MAPPER
        }
    }

    /**
     * 创建ObjectMapper实例
     *
     * <p>注册 `KotlinModule`（2026-09-23）：`jackson-module-kotlin` 依赖早已 api 引入却从未注册，
     * 导致家族级 JSON 工具接不住任何 Kotlin data class（无参构造缺失即反序列化失败）。
     * 模块只对 Kotlin 类生效，对既有 Java 消费方零影响。
     */
    private fun createObjectMapper(propertyNamingStrategy: PropertyNamingStrategy): ObjectMapper {
        // Jackson 3.0 使用 JsonMapper.builder() 构建不可变的 ObjectMapper
        return JsonMapper.builder()
            .propertyNamingStrategy(propertyNamingStrategy)
            .addModule(KotlinModule.Builder().build())
            .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build()
    }

    // ================================ Kotlin 扩展方法 ================================

    /**
     * 内联函数，支持泛型推断的parseObject
     */
    inline fun <reified T> parseObject(jsonStr: String): T? {
        return parseObject(jsonStr, T::class.java)
    }

    /**
     * 内联函数，支持泛型推断的parseList
     */
    inline fun <reified T> parseList(jsonArrayStr: String): List<T>? {
        return parseList(jsonArrayStr, T::class.java)
    }

    /**
     * 内联函数，支持泛型推断的toObject
     */
    inline fun <reified T> toObject(jsonNode: JsonNode): T? {
        return toObject(jsonNode, T::class.java)
    }

    /**
     * 内联函数，支持泛型推断的toList
     */
    inline fun <reified T> toList(jsonNode: JsonNode): List<T>? {
        return toList(jsonNode, T::class.java)
    }
}
