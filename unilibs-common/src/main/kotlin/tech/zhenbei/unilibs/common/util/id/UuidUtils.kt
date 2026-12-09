package tech.zhenbei.unilibs.common.util.id

import java.util.*
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * UUID工具类
 *
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖Hutool的UUID类，增加外部依赖
 * 2. ❌ 方法命名不够清晰（fastUUID和randomUUID的区别）
 * 3. ✅ 改进：使用Java标准库的UUID，减少外部依赖
 * 4. ✅ 改进：提供更清晰的方法命名和文档
 * 5. ✅ 改进：增加更多实用的UUID生成方法
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object UuidUtils {

    /**
     * 获取随机UUID
     * 使用标准的java.util.UUID.randomUUID()
     *
     * @return 随机UUID字符串，格式：xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
     */
    @JvmStatic
    fun randomUUID(): String {
        return UUID.randomUUID().toString()
    }

    /**
     * 获取简化的UUID，去掉了横线
     *
     * @return 简化的UUID字符串，格式：xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
     */
    @JvmStatic
    fun simpleUUID(): String {
        return UUID.randomUUID().toString().replace("-", "")
    }

    /**
     * 获取随机UUID（与randomUUID相同，保持向后兼容）
     *
     * @return 随机UUID字符串
     */
    @JvmStatic
    fun fastUUID(): String {
        return randomUUID()
    }

    /**
     * 获取简化的UUID，去掉了横线（与simpleUUID相同，保持向后兼容）
     *
     * @return 简化的UUID字符串
     */
    @JvmStatic
    fun fastSimpleUUID(): String {
        return simpleUUID()
    }

    /**
     * 获取大写的UUID
     *
     * @return 大写的UUID字符串
     */
    @JvmStatic
    fun upperCaseUUID(): String {
        return randomUUID().uppercase()
    }

    /**
     * 获取大写的简化UUID
     *
     * @return 大写的简化UUID字符串
     */
    @JvmStatic
    fun upperCaseSimpleUUID(): String {
        return simpleUUID().uppercase()
    }

    /**
     * 获取小写的UUID（默认行为）
     *
     * @return 小写的UUID字符串
     */
    @JvmStatic
    fun lowerCaseUUID(): String {
        return randomUUID().lowercase()
    }

    /**
     * 获取小写的简化UUID（默认行为）
     *
     * @return 小写的简化UUID字符串
     */
    @JvmStatic
    fun lowerCaseSimpleUUID(): String {
        return simpleUUID().lowercase()
    }

    /**
     * 生成指定长度的随机字符串（基于UUID）
     *
     * @param length 期望的字符串长度（最大32）
     * @return 指定长度的随机字符串
     */
    @JvmStatic
    fun randomString(length: Int): String {
        require(length > 0 && length <= 32) {
            "长度必须在1到32之间，当前：$length"
        }

        return simpleUUID().substring(0, length)
    }

    /**
     * 验证字符串是否为有效的UUID格式
     *
     * @param uuid 待验证的字符串
     * @return 是否为有效的UUID格式
     */
    @JvmStatic
    fun isValidUUID(uuid: String?): Boolean {
        if (uuid.isNullOrBlank()) {
            return false
        }

        return try {
            UUID.fromString(uuid)
            true
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /**
     * 生成 UUIDv7（时间有序），返回规范格式字符串。
     *
     * 基于 Kotlin 标准库 [kotlin.uuid.Uuid.generateV7]，适用于需要时序单调性的主键场景。
     */
    @OptIn(ExperimentalUuidApi::class)
    @JvmStatic
    fun generateV7(): String = Uuid.generateV7().toString()
}
