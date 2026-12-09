package tech.zhenbei.unilibs.common.spring

import org.springframework.aop.framework.AdvisedSupport
import org.springframework.aop.framework.AopProxy
import org.springframework.aop.support.AopUtils
import java.lang.reflect.Field

/**
 * Spring AOP 工具类
 * 参考 https://www.cnblogs.com/mwss/p/12540330.html 实现
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖Hutool的FieldUtil，增加外部依赖
 * 2. ❌ 使用了泛型擦除，可能的类型安全问题
 * 3. ✅ 改进：使用Kotlin内置反射功能，减少外部依赖
 * 4. ✅ 改进：提供更安全的泛型支持
 * 5. ✅ 改进：使用扩展函数，提升API易用性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object SpringAopUtils {

    /**
     * 获取代理的目标对象
     * 
     * @param proxy 代理对象
     * @return 目标对象
     * @throws Exception 反射操作异常
     */
    @JvmStatic
    @Throws(Exception::class)
    fun getTarget(proxy: Any): Any {
        // 不是代理对象
        if (!AopUtils.isAopProxy(proxy)) {
            return proxy
        }

        // JDK 代理
        return if (AopUtils.isJdkDynamicProxy(proxy)) {
            getJdkDynamicProxyTargetObject(proxy)
        } else {
            // CGLIB 代理
            getCglibProxyTargetObject(proxy)
        }
    }

    /**
     * 获取代理的目标对象（带类型安全）
     * 
     * @param T 目标对象类型
     * @param proxy 代理对象
     * @return 目标对象
     * @throws Exception 反射操作异常
     */
    @JvmStatic
    @Suppress("UNCHECKED_CAST")
    @Throws(Exception::class)
    fun <T> getTargetAs(proxy: Any): T {
        return getTarget(proxy) as T
    }

    /**
     * 获取CGLIB代理的目标对象
     * 
     * @param proxy CGLIB代理对象
     * @return 目标对象
     * @throws Exception 反射操作异常
     */
    @Throws(Exception::class)
    private fun getCglibProxyTargetObject(proxy: Any): Any {
        val dynamicAdvisedInterceptor = getFieldValue(proxy, "CGLIB\$CALLBACK_0")
        val advisedSupport = getFieldValue(dynamicAdvisedInterceptor, "advised") as AdvisedSupport
        return advisedSupport.targetSource.target!!
    }

    /**
     * 获取JDK动态代理的目标对象
     * 
     * @param proxy JDK动态代理对象
     * @return 目标对象
     * @throws Exception 反射操作异常
     */
    @Throws(Exception::class)
    private fun getJdkDynamicProxyTargetObject(proxy: Any): Any {
        val aopProxy = getFieldValue(proxy, "h") as AopProxy
        val advisedSupport = getFieldValue(aopProxy, "advised") as AdvisedSupport
        return advisedSupport.targetSource.target!!
    }

    /**
     * 获取字段值（替代Hutool的FieldUtil）
     * 
     * @param obj 目标对象
     * @param fieldName 字段名
     * @return 字段值
     * @throws Exception 反射操作异常
     */
    @Throws(Exception::class)
    private fun getFieldValue(obj: Any, fieldName: String): Any {
        var clazz: Class<*>? = obj.javaClass

        while (clazz != null) {
            try {
                val field: Field = clazz.getDeclaredField(fieldName)
                field.isAccessible = true
                return field[obj]!!
            } catch (e: NoSuchFieldException) {
                clazz = clazz.superclass
            }
        }

        throw NoSuchFieldException("Field '$fieldName' not found in class hierarchy")
    }
}

/**
 * 扩展函数：为Any对象提供获取AOP目标对象的便捷方法
 */
@Throws(Exception::class)
fun Any.getAopTarget(): Any = SpringAopUtils.getTarget(this)

/**
 * 扩展函数：为Any对象提供获取AOP目标对象的类型安全方法
 */
@Throws(Exception::class)
inline fun <reified T> Any.getAopTargetAs(): T = SpringAopUtils.getTargetAs<T>(this)
