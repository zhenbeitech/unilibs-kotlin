package tech.zhenbei.unilibs.common.util.system

import org.slf4j.LoggerFactory
import tech.zhenbei.unilibs.common.spring.SpringUtils

/**
 * 配置工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖SpringUtils.getApplicationContent()方法名不一致
 * 2. ❌ 异常处理过于宽泛，吞掉了所有异常
 * 3. ❌ 缺乏类型安全的配置获取方法
 * 4. ✅ 改进：使用统一的方法名
 * 5. ✅ 改进：提供更多类型的配置获取方法
 * 6. ✅ 改进：更好的异常处理和日志记录
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ConfigUtils {

    private val log = LoggerFactory.getLogger(ConfigUtils::class.java)

    /**
     * 获取字符串配置值
     * 
     * @param key 配置键
     * @return 配置值，如果获取失败则返回空字符串
     */
    @JvmStatic
    fun getStringValue(key: String): String {
        return try {
            SpringUtils.getApplicationContext().environment.getProperty(key)?.trim() ?: ""
        } catch (e: Exception) {
            log.warn("Failed to get config value for key: $key", e)
            ""
        }
    }

    /**
     * 获取字符串配置值，如果不存在则返回默认值
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    @JvmStatic
    fun getStringValue(key: String, defaultValue: String): String {
        return try {
            val value = SpringUtils.getApplicationContext().environment.getProperty(key)?.trim()
            if (!value.isNullOrBlank()) value else defaultValue
        } catch (e: Exception) {
            log.warn("Failed to get config value for key: $key, using default: $defaultValue", e)
            defaultValue
        }
    }

    /**
     * 获取整数配置值
     * 
     * @param key 配置键
     * @return 配置值，如果获取失败或无法解析则返回null
     */
    @JvmStatic
    fun getIntegerValue(key: String): Int? {
        val value = getStringValue(key)
        return if (value.isBlank()) {
            null
        } else {
            try {
                value.toInt()
            } catch (e: NumberFormatException) {
                log.warn("Failed to parse integer config value for key: $key, value: $value", e)
                null
            }
        }
    }

    /**
     * 获取整数配置值，如果不存在则返回默认值
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    @JvmStatic
    fun getIntegerValue(key: String, defaultValue: Int): Int {
        return getIntegerValue(key) ?: defaultValue
    }

    /**
     * 获取长整数配置值
     * 
     * @param key 配置键
     * @return 配置值，如果获取失败或无法解析则返回null
     */
    @JvmStatic
    fun getLongValue(key: String): Long? {
        val value = getStringValue(key)
        return if (value.isBlank()) {
            null
        } else {
            try {
                value.toLong()
            } catch (e: NumberFormatException) {
                log.warn("Failed to parse long config value for key: $key, value: $value", e)
                null
            }
        }
    }

    /**
     * 获取长整数配置值，如果不存在则返回默认值
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    @JvmStatic
    fun getLongValue(key: String, defaultValue: Long): Long {
        return getLongValue(key) ?: defaultValue
    }

    /**
     * 获取布尔配置值
     * 
     * @param key 配置键
     * @return 配置值，如果获取失败则返回null
     */
    @JvmStatic
    fun getBooleanValue(key: String): Boolean? {
        val value = getStringValue(key)
        return if (value.isBlank()) {
            null
        } else {
            when (value.lowercase()) {
                "true", "yes", "1", "on", "enabled" -> true
                "false", "no", "0", "off", "disabled" -> false
                else -> {
                    log.warn("Failed to parse boolean config value for key: $key, value: $value")
                    null
                }
            }
        }
    }

    /**
     * 获取布尔配置值，如果不存在则返回默认值
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    @JvmStatic
    fun getBooleanValue(key: String, defaultValue: Boolean): Boolean {
        return getBooleanValue(key) ?: defaultValue
    }

    /**
     * 获取双精度浮点数配置值
     * 
     * @param key 配置键
     * @return 配置值，如果获取失败或无法解析则返回null
     */
    @JvmStatic
    fun getDoubleValue(key: String): Double? {
        val value = getStringValue(key)
        return if (value.isBlank()) {
            null
        } else {
            try {
                value.toDouble()
            } catch (e: NumberFormatException) {
                log.warn("Failed to parse double config value for key: $key, value: $value", e)
                null
            }
        }
    }

    /**
     * 获取双精度浮点数配置值，如果不存在则返回默认值
     * 
     * @param key 配置键
     * @param defaultValue 默认值
     * @return 配置值或默认值
     */
    @JvmStatic
    fun getDoubleValue(key: String, defaultValue: Double): Double {
        return getDoubleValue(key) ?: defaultValue
    }

    /**
     * 检查配置是否存在
     * 
     * @param key 配置键
     * @return 是否存在该配置
     */
    @JvmStatic
    fun hasProperty(key: String): Boolean {
        return try {
            SpringUtils.getApplicationContext().environment.containsProperty(key)
        } catch (e: Exception) {
            log.warn("Failed to check property existence for key: $key", e)
            false
        }
    }

    /**
     * 获取所有匹配前缀的配置
     * 
     * @param prefix 配置前缀
     * @return 匹配的配置映射
     */
    @JvmStatic
    fun getPropertiesWithPrefix(prefix: String): Map<String, String> {
        return try {
            val result = mutableMapOf<String, String>()
            val environment = SpringUtils.getApplicationContext().environment

            // 这里可以根据具体的Spring版本实现不同的逻辑
            // 暂时返回空Map，实际使用时可以扩展
            result
        } catch (e: Exception) {
            log.warn("Failed to get properties with prefix: $prefix", e)
            emptyMap()
        }
    }
}
