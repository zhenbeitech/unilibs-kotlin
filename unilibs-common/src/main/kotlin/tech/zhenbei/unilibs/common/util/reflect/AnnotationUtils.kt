package tech.zhenbei.unilibs.common.util.reflect

import org.springframework.core.annotation.AnnotatedElementUtils
import java.lang.reflect.AnnotatedElement
import java.lang.reflect.Method

/**
 * AnnotationUtils - 注解工具门面
 *
 * 以 Spring [org.springframework.core.annotation.AnnotatedElementUtils] 为底座。
 * 相比 JDK 原生注解 API，本类的方法**包含元注解与组合注解查找**，并支持组合注解的属性覆盖（merged）。
 *
 * 若需要精确的直接注解查找（不含元注解），请直接使用 JDK 的 [java.lang.reflect.AnnotatedElement.getAnnotation]。
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object AnnotationUtils {

    /**
     * 获取方法上的指定注解（含元注解/组合注解，支持属性覆盖）。
     */
    @JvmStatic
    fun <T : Annotation> getAnnotation(method: Method, annotationClass: Class<T>): T? {
        return AnnotatedElementUtils.findMergedAnnotation(method, annotationClass)
    }

    /**
     * 获取类上的指定注解（含元注解/组合注解，支持属性覆盖，会遍历父类与接口）。
     */
    @JvmStatic
    fun <T : Annotation> getAnnotation(clazz: Class<*>, annotationClass: Class<T>): T? {
        return AnnotatedElementUtils.findMergedAnnotation(clazz, annotationClass)
    }

    /**
     * 递归查找注解（含元注解/组合注解，会遍历父类与接口）。
     *
     * 与 [getAnnotation] 语义一致，提供独立命名便于表达"查找"意图。
     */
    @JvmStatic
    fun <T : Annotation> findAnnotation(clazz: Class<*>, annotationClass: Class<T>): T? {
        return AnnotatedElementUtils.findMergedAnnotation(clazz, annotationClass)
    }

    /**
     * 检查方法是否标注了指定注解（含元注解）。
     */
    @JvmStatic
    fun hasAnnotation(method: Method, annotationClass: Class<out Annotation>): Boolean {
        return AnnotatedElementUtils.hasAnnotation(method, annotationClass)
    }

    /**
     * 检查类是否标注了指定注解（含元注解，会遍历父类与接口）。
     */
    @JvmStatic
    fun hasAnnotation(clazz: Class<*>, annotationClass: Class<out Annotation>): Boolean {
        return AnnotatedElementUtils.hasAnnotation(clazz, annotationClass)
    }

    /**
     * 获取元素上所有**直接声明**的注解（不含元注解）。
     */
    @JvmStatic
    fun getAllAnnotations(element: AnnotatedElement): Array<Annotation> {
        return element.annotations
    }

    /**
     * 获取方法上所有**直接声明**的注解（不含元注解）。
     */
    @JvmStatic
    fun getAllAnnotations(method: Method): Array<Annotation> {
        return method.annotations
    }

    /**
     * 获取类上所有**直接声明**的注解（不含元注解）。
     */
    @JvmStatic
    fun getAllAnnotations(clazz: Class<*>): Array<Annotation> {
        return clazz.annotations
    }

    /**
     * 获取注解的 `value` 属性值（如注解未声明 value 属性则返回 null）。
     */
    @JvmStatic
    fun getAnnotationValue(annotation: Annotation): Any? {
        return try {
            val method = annotation.annotationClass.java.getMethod("value")
            method.invoke(annotation)
        } catch (e: Exception) {
            null
        }
    }
}
