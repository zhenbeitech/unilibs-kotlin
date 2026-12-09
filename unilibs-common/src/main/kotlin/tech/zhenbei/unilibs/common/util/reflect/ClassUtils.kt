package tech.zhenbei.unilibs.common.util.reflect

import org.springframework.beans.factory.support.BeanDefinitionRegistry
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.beans.factory.support.SimpleBeanDefinitionRegistry
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner
import org.springframework.core.BridgeMethodResolver
import org.springframework.core.DefaultParameterNameDiscoverer
import org.springframework.core.MethodParameter
import org.springframework.core.ParameterNameDiscoverer
import org.springframework.core.annotation.AnnotatedElementUtils
import org.springframework.core.annotation.SynthesizingMethodParameter
import org.springframework.core.type.filter.AssignableTypeFilter
import org.springframework.core.type.filter.TypeFilter
import org.springframework.web.method.HandlerMethod
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/**
 * ClassUtils - 类工具扩展
 * 
 * 继承自Spring的ClassUtils并添加额外功能
 * 
 * 迁移标识的问题：
 * 1. 原代码直接继承org.springframework.util.ClassUtils，在Kotlin中建议使用组合而非继承
 * 2. PARAMETERNAMEDISCOVERER作为私有常量，在多线程环境下可能存在问题
 * 3. getImplementationsOfBeanType方法中的异常处理不够完善
 * 4. 可以考虑使用Kotlin的扩展函数优化API设计
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object ClassUtils {

    private val PARAMETER_NAME_DISCOVERER: ParameterNameDiscoverer = DefaultParameterNameDiscoverer()

    /**
     * 获取指定类型的所有实现Bean
     * 
     * 问题：原方法缺少异常处理，可能在某些情况下导致程序崩溃
     */
    @JvmStatic
    fun <T> getImplementationsOfBeanType(clazz: Class<T>, clazzPackage: String): List<T> {
        return try {
            val registry: BeanDefinitionRegistry = SimpleBeanDefinitionRegistry()
            val filter: TypeFilter = AssignableTypeFilter(clazz)

            val scanner = ClassPathBeanDefinitionScanner(registry, false)
            scanner.setIncludeAnnotationConfig(false)
            scanner.resetFilters(false)
            scanner.addIncludeFilter(filter)
            scanner.scan(clazzPackage)

            val beanNames = registry.beanDefinitionNames
            val list = ArrayList<T>(beanNames.size)

            val factory = DefaultListableBeanFactory()

            for (beanName in beanNames) {
                factory.registerBeanDefinition(beanName, registry.getBeanDefinition(beanName))
                @Suppress("UNCHECKED_CAST")
                val bean = factory.getBean(beanName, clazz) as T
                list.add(bean)
            }

            list
        } catch (e: Exception) {
            // 原代码缺少异常处理，这里添加日志并返回空列表
            println("Error getting implementations of bean type ${clazz.simpleName}: ${e.message}")
            emptyList()
        }
    }

    /**
     * 获取构造器的方法参数信息
     *
     * @param constructor    构造器
     * @param parameterIndex 参数序号
     * @return MethodParameter
     */
    @JvmStatic
    fun getMethodParameter(constructor: Constructor<*>, parameterIndex: Int): MethodParameter {
        val methodParameter = SynthesizingMethodParameter(constructor, parameterIndex)
        methodParameter.initParameterNameDiscovery(PARAMETER_NAME_DISCOVERER)
        return methodParameter
    }

    /**
     * 获取方法的参数信息
     *
     * @param method         方法
     * @param parameterIndex 参数序号
     * @return MethodParameter
     */
    @JvmStatic
    fun getMethodParameter(method: Method, parameterIndex: Int): MethodParameter {
        val methodParameter = SynthesizingMethodParameter(method, parameterIndex)
        methodParameter.initParameterNameDiscovery(PARAMETER_NAME_DISCOVERER)
        return methodParameter
    }

    /**
     * 获取方法上的注解
     *
     * @param method         Method
     * @param annotationType 注解类
     * @return 注解实例
     */
    @JvmStatic
    fun <A : Annotation> getAnnotation(method: Method, annotationType: Class<A>): A? {
        val targetClass = method.declaringClass
        // The method may be on an interface, but we need attributes from the target class.
        // If the target class is null, the method will be unchanged.
        val specificMethod = org.springframework.util.ClassUtils.getMostSpecificMethod(method, targetClass)
        // If we are dealing with method with generic parameters, find the original method.
        val bridgedMethod = BridgeMethodResolver.findBridgedMethod(specificMethod)

        // 先找方法，再找方法上的类
        val annotation = AnnotatedElementUtils.findMergedAnnotation(bridgedMethod, annotationType)
        if (annotation != null) {
            return annotation
        }

        // 获取类上面的Annotation，可能包含组合注解，故采用spring的工具类
        return AnnotatedElementUtils.findMergedAnnotation(bridgedMethod.declaringClass, annotationType)
    }

    /**
     * 获取HandlerMethod上的注解
     *
     * @param handlerMethod  HandlerMethod
     * @param annotationType 注解类
     * @return 注解实例
     */
    @JvmStatic
    fun <A : Annotation> getAnnotation(handlerMethod: HandlerMethod, annotationType: Class<A>): A? {
        // 先找方法，再找方法上的类
        val annotation = handlerMethod.getMethodAnnotation(annotationType)
        if (annotation != null) {
            return annotation
        }

        // 获取类上面的Annotation，可能包含组合注解，故采用spring的工具类
        val beanType = handlerMethod.beanType
        return AnnotatedElementUtils.findMergedAnnotation(beanType, annotationType)
    }

    // 提供Spring ClassUtils的常用方法作为委托

    /**
     * 获取最具体的方法（委托给Spring ClassUtils）
     */
    @JvmStatic
    fun getMostSpecificMethod(method: Method, targetClass: Class<*>?): Method {
        return org.springframework.util.ClassUtils.getMostSpecificMethod(method, targetClass)
    }

    /**
     * 检查类是否存在（委托给Spring ClassUtils）
     */
    @JvmStatic
    fun isPresent(className: String, classLoader: ClassLoader?): Boolean {
        return org.springframework.util.ClassUtils.isPresent(className, classLoader)
    }

    /**
     * 获取默认类加载器（委托给Spring ClassUtils）
     */
    @JvmStatic
    fun getDefaultClassLoader(): ClassLoader? {
        return org.springframework.util.ClassUtils.getDefaultClassLoader()
    }

    /**
     * 解析类名（委托给Spring ClassUtils）
     */
    @JvmStatic
    @Throws(ClassNotFoundException::class)
    fun forName(name: String, classLoader: ClassLoader?): Class<*> {
        return org.springframework.util.ClassUtils.forName(name, classLoader)
    }

    /**
     * 获取简短类名（委托给Spring ClassUtils）
     */
    @JvmStatic
    fun getShortName(className: String): String {
        return org.springframework.util.ClassUtils.getShortName(className)
    }

    /**
     * 获取简短类名（委托给Spring ClassUtils）
     */
    @JvmStatic
    fun getShortName(clazz: Class<*>): String {
        return org.springframework.util.ClassUtils.getShortName(clazz)
    }
}
