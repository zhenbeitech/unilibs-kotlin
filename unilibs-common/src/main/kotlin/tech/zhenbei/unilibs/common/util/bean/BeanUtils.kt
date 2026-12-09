package tech.zhenbei.unilibs.common.util.bean

import java.util.function.Supplier
import org.springframework.beans.BeanUtils as SpringBeanUtils

/**
 * BeanUtils - Bean 属性复制门面
 *
 * 以 Spring [org.springframework.beans.BeanUtils] 为底座，提供属性复制、
 * 按目标类型实例化、列表批量复制等便捷方法。
 *
 * **错误处理**：复制失败（实例化失败、属性复制异常）一律抛出，不吞异常、不返回 null、
 * 不静默跳过元素。调用方需处理 [org.springframework.beans.BeansException]。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object BeanUtils {

    /**
     * 复制对象属性（Spring [SpringBeanUtils.copyProperties] 委托）。
     *
     * source 或 target 为 null 时静默跳过（不复制）。
     *
     * @param source 源对象
     * @param target 目标对象
     * @throws org.springframework.beans.BeansException 属性复制失败时抛出
     */
    @JvmStatic
    fun copyProperties(source: Any?, target: Any?) {
        if (source != null && target != null) {
            SpringBeanUtils.copyProperties(source, target)
        }
    }

    /**
     * 复制对象属性，忽略指定属性名。
     *
     * source 或 target 为 null 时静默跳过（不复制）。
     *
     * @param source 源对象
     * @param target 目标对象
     * @param ignoreProperties 忽略的属性名
     * @throws org.springframework.beans.BeansException 属性复制失败时抛出
     */
    @JvmStatic
    fun copyProperties(source: Any?, target: Any?, vararg ignoreProperties: String) {
        if (source != null && target != null) {
            SpringBeanUtils.copyProperties(source, target, *ignoreProperties)
        }
    }

    /**
     * 复制属性到 [targetClass] 的新实例（最常用形态：源 → 目标类新实例）。
     *
     * @param source 源对象，null 则返回 null
     * @param targetClass 目标类型（需有无参构造函数）
     * @return 目标类新实例并已复制属性；source 为 null 时返回 null
     * @throws org.springframework.beans.BeansException 属性复制失败时抛出
     * @throws IllegalStateException 目标类型实例化失败时抛出
     */
    @JvmStatic
    fun <T> copyProperties(source: Any?, targetClass: Class<T>): T? {
        if (source == null) {
            return null
        }
        val target = instantiate(targetClass)
        SpringBeanUtils.copyProperties(source, target as Any)
        return target
    }

    /**
     * 批量复制列表属性，使用 [targetClass] 的无参构造函数创建每个目标实例。
     *
     * @param sources 源列表，null 或空则返回空列表
     * @param targetClass 目标类型（需有无参构造函数）
     * @return 目标实例列表（顺序与源一致）
     * @throws org.springframework.beans.BeansException 属性复制失败时抛出
     * @throws IllegalStateException 目标类型实例化失败时抛出
     */
    @JvmStatic
    fun <T> copyListProperties(sources: List<*>?, targetClass: Class<T>): List<T> {
        if (sources.isNullOrEmpty()) {
            return emptyList()
        }
        return sources.map { source ->
            val target = instantiate(targetClass)
            copyProperties(source, target)
            target
        }
    }

    /**
     * 批量复制列表属性，使用 [targetSupplier] 创建每个目标实例。
     *
     * 适用于目标类型无无参构造函数（如 Kotlin 数据类需要必填参数），或需要特殊构建的场景。
     *
     * @param sources 源列表
     * @param targetSupplier 目标实例工厂
     * @return 目标实例列表（顺序与源一致）
     * @throws org.springframework.beans.BeansException 属性复制失败时抛出
     */
    @JvmStatic
    fun <T> copyListProperties(sources: List<*>?, targetSupplier: Supplier<T>): List<T> {
        if (sources.isNullOrEmpty()) {
            return emptyList()
        }
        return sources.map { source ->
            val target = targetSupplier.get()
            copyProperties(source, target)
            target
        }
    }

    /**
     * 通过无参构造函数实例化目标类。
     */
    private fun <T> instantiate(clazz: Class<T>): T {
        return try {
            clazz.getDeclaredConstructor().newInstance()
        } catch (e: Exception) {
            throw IllegalStateException("实例化 ${clazz.name} 失败：${clazz.simpleName} 需要可访问的无参构造函数", e)
        }
    }
}
