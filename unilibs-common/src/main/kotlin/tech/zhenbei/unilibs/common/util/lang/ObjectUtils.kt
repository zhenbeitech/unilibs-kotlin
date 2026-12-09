package tech.zhenbei.unilibs.common.util.lang

import org.springframework.http.HttpStatus
import tech.zhenbei.unilibs.common.exception.UniRuntimeException
import java.util.*
import org.springframework.util.ObjectUtils as SpringObjectUtils

/**
 * 对象工具类
 *
 * 扩展了 Spring 的 ObjectUtils 功能，提供判空、比较、类型转换等对象操作。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ObjectUtils {

    /**
     * 比较两个对象是否相等
     * 支持特殊类型的比较逻辑
     *
     * @param obj1 对象1
     * @param obj2 对象2
     *
     * @return 是否相等
     */
    @JvmStatic
    fun equals(obj1: Any?, obj2: Any?): Boolean {
        return when {
            obj1 === obj2 -> true
            obj1 == null || obj2 == null -> false
            obj1 is String && obj2 is String -> obj1 == obj2
            obj1 is Number && obj2 is Number -> obj1 == obj2
            obj1 is Date && obj2 is Date -> obj1.time == obj2.time
            obj1 is Boolean && obj2 is Boolean -> obj1 == obj2
            else -> obj1 == obj2
        }
    }

    /**
     * 判断对象是否为空
     *
     * 委托给 Spring [org.springframework.util.ObjectUtils.isEmpty]，支持
     * null、空数组、空集合、空 Map、空 CharSequence、空 Optional。
     *
     * @param obj 待判断的对象
     * @return 是否为空
     */
    @JvmStatic
    fun isEmpty(obj: Any?): Boolean {
        return SpringObjectUtils.isEmpty(obj)
    }

    /**
     * 判断对象是否不为空
     *
     * @param obj 待判断的对象
     * @return 是否不为空
     */
    @JvmStatic
    fun isNotEmpty(obj: Any?): Boolean {
        return !isEmpty(obj)
    }

    /**
     * 如果对象为 null，则返回默认值
     *
     * @param T 对象类型
     * @param obj 待检查的对象
     * @param defaultValue 默认值
     * @return 对象本身或默认值
     */
    @JvmStatic
    fun <T> defaultIfNull(obj: T?, defaultValue: T): T {
        return obj ?: defaultValue
    }

    /**
     * 检查对象是否等于数组中的任意一个值
     *
     * @param T 对象类型
     * @param obj 待检查的对象
     * @param array 值数组
     * @return 是否匹配数组中的任意值
     */
    @JvmStatic
    fun <T> equalsAny(obj: T?, vararg array: T): Boolean {
        return array.contains(obj)
    }

    /**
     * 类型转换（不安全，可能抛出异常）
     *
     * @param T 目标类型
     * @param obj 待转换的对象
     * @return 转换后的对象
     * @throws UniRuntimeException 类型转换失败时抛出
     */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    @Throws(UniRuntimeException::class)
    fun <T> cast(obj: Any?): T {
        return try {
            obj as T
        } catch (e: ClassCastException) {
            throw UniRuntimeException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "类型转换错误: ${e.message}"
            )
        }
    }

    /**
     * 安全的类型转换
     *
     * @param T 目标类型
     * @param obj 待转换的对象
     * @param clazz 目标类型的Class
     * @return 转换后的对象，失败时返回 null
     */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    fun <T> safeCast(obj: Any?, clazz: Class<T>): T? {
        return if (clazz.isInstance(obj)) {
            obj as T
        } else {
            null
        }
    }

    /**
     * 安全的类型转换，带默认值
     *
     * @param T 目标类型
     * @param obj 待转换的对象
     * @param clazz 目标类型的Class
     * @param defaultValue 默认值
     * @return 转换后的对象或默认值
     */
    @JvmStatic
    fun <T> safeCast(obj: Any?, clazz: Class<T>, defaultValue: T): T {
        return safeCast(obj, clazz) ?: defaultValue
    }

    /**
     * 检查对象是否为指定类型
     *
     * @param obj 待检查的对象
     * @param clazz 目标类型
     * @return 是否为指定类型
     */
    @JvmStatic
    fun isInstanceOf(obj: Any?, clazz: Class<*>): Boolean {
        return obj != null && clazz.isInstance(obj)
    }

    /**
     * 获取对象的字符串表示形式
     * 处理 null 值
     *
     * @param obj 对象
     * @return 字符串表示形式
     */
    @JvmStatic
    fun toString(obj: Any?): String {
        return obj?.toString() ?: "null"
    }

    /**
     * 获取对象的字符串表示形式，null 时返回默认值
     *
     * @param obj 对象
     * @param defaultValue null 时的默认值
     * @return 字符串表示形式
     */
    @JvmStatic
    fun toString(obj: Any?, defaultValue: String): String {
        return obj?.toString() ?: defaultValue
    }

    /**
     * 比较两个对象的哈希码
     *
     * @param obj1 对象1
     * @param obj2 对象2
     * @return 哈希码是否相等
     */
    @JvmStatic
    fun hashCodeEquals(obj1: Any?, obj2: Any?): Boolean {
        return Objects.hashCode(obj1) == Objects.hashCode(obj2)
    }
}
