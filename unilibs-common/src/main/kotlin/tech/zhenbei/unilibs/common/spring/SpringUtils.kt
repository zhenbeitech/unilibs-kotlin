package tech.zhenbei.unilibs.common.spring

import org.slf4j.LoggerFactory
import org.springframework.beans.BeansException
import org.springframework.beans.factory.support.BeanDefinitionBuilder
import org.springframework.beans.factory.support.DefaultListableBeanFactory
import org.springframework.beans.factory.support.GenericBeanDefinition
import org.springframework.context.ApplicationContext
import org.springframework.context.ApplicationContextAware
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.stereotype.Component
import org.springframework.util.ClassUtils
import org.springframework.util.ReflectionUtils
import org.springframework.web.servlet.mvc.method.RequestMappingInfo
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import java.beans.Introspector
import java.lang.reflect.Method

/**
 * Spring 工具类
 * 
 * 🔍 **问题标识**:
 * 1. ❌ 原Java代码依赖AssistUtils.notNull，增加内部耦合
 * 2. ❌ 异常处理不够优雅，直接抛出RuntimeException
 * 3. ❌ 方法命名不一致（getApplicationContent vs applicationContext）
 * 4. ❌ 缺乏线程安全考虑
 * 5. ✅ 改进：使用Kotlin的require()函数替代外部依赖
 * 6. ✅ 改进：更好的异常处理和错误信息
 * 7. ✅ 改进：统一方法命名
 * 8. ✅ 改进：添加空安全支持
 * 9. ✅ 改进：使用Kotlin扩展函数提升API易用性
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@Component
class SpringUtils : ApplicationContextAware {

    companion object {
        private val log = LoggerFactory.getLogger(SpringUtils::class.java)

        @Volatile
        private var applicationContext: ApplicationContext? = null

        /**
         * 获取指定名称的Bean
         * 
         * @param T Bean类型
         * @param beanName Bean名称
         * @return Bean实例
         * @throws IllegalStateException ApplicationContext未注入
         * @throws BeansException Bean不存在或创建失败
         */
        @JvmStatic
        @Suppress("UNCHECKED_CAST")
        fun <T> getBean(beanName: String): T {
            ensureInjected()
            return applicationContext!!.getBean(beanName) as T
        }

        /**
         * 获取指定名称和类型的Bean
         * 
         * @param T Bean类型
         * @param beanName Bean名称
         * @param requiredType Bean类型
         * @return Bean实例
         */
        @JvmStatic
        fun <T : Any> getBean(beanName: String, requiredType: Class<T>): T {
            ensureInjected()
            return applicationContext!!.getBean(beanName, requiredType)
        }

        /**
         * 获取指定类型的Bean
         * 
         * @param T Bean类型
         * @param requiredType Bean类型
         * @return Bean实例
         */
        @JvmStatic
        fun <T : Any> getBean(requiredType: Class<T>): T {
            ensureInjected()
            return applicationContext!!.getBeanProvider(requiredType).getObject()
        }

        /**
         * 获取指定类型的所有Bean
         * 
         * @param T Bean类型
         * @param requiredType Bean类型
         * @return Bean名称到实例的映射
         */
        @JvmStatic
        fun <T : Any> getBeanMap(requiredType: Class<T>): Map<String, T> {
            ensureInjected()
            return applicationContext!!.getBeansOfType<T>(requiredType)
        }

        /**
         * 获取ApplicationContext
         * 
         * @return ApplicationContext实例
         */
        @JvmStatic
        fun getApplicationContext(): ApplicationContext {
            ensureInjected()
            return applicationContext!!
        }

        /**
         * 动态添加Bean实例
         * 
         * @param beanName Bean名称  
         * @param beanInstance Bean实例
         * @return 是否添加成功
         */
        @JvmStatic
        fun addBean(beanName: String, beanInstance: Any): Boolean {
            ensureInjected()

            val configurableContext = applicationContext as? ConfigurableApplicationContext
                ?: throw IllegalStateException("ApplicationContext is not configurable")

            val beanFactory = configurableContext.beanFactory as? DefaultListableBeanFactory
                ?: throw IllegalStateException("BeanFactory is not DefaultListableBeanFactory")

            return if (beanFactory.containsBeanDefinition(beanName)) {
                false
            } else {
                beanFactory.registerSingleton(beanName, beanInstance)
                true
            }
        }

        /**
         * 动态添加Bean定义
         * 
         * @param beanName Bean名称
         * @param definition Bean定义
         * @return 是否添加成功
         */
        @JvmStatic
        fun addBean(beanName: String, definition: GenericBeanDefinition): Boolean {
            ensureInjected()

            val configurableContext = applicationContext as? ConfigurableApplicationContext
                ?: throw IllegalStateException("ApplicationContext is not configurable")

            val beanFactory = configurableContext.beanFactory as? DefaultListableBeanFactory
                ?: throw IllegalStateException("BeanFactory is not DefaultListableBeanFactory")

            return if (beanFactory.containsBeanDefinition(beanName)) {
                false
            } else {
                beanFactory.registerBeanDefinition(beanName, definition)
                true
            }
        }

        /**
         * 移除Bean
         * 
         * @param beanName Bean名称
         * @return 是否移除成功
         */
        @JvmStatic
        fun removeBean(beanName: String): Boolean {
            ensureInjected()

            val configurableContext = applicationContext as? ConfigurableApplicationContext
                ?: throw IllegalStateException("ApplicationContext is not configurable")

            val beanFactory = configurableContext.beanFactory as? DefaultListableBeanFactory
                ?: throw IllegalStateException("BeanFactory is not DefaultListableBeanFactory")

            return if (!beanFactory.containsBeanDefinition(beanName)) {
                false
            } else {
                beanFactory.removeBeanDefinition(beanName)
                true
            }
        }

        /**
         * 动态注册Controller
         * 
         * @param controller Controller类
         * @throws Exception 注册失败
         */
        @JvmStatic
        @Throws(Exception::class)
        fun registerController(controller: Class<*>) {
            registerController(controller, Introspector.decapitalize(controller.simpleName))
        }

        /**
         * 动态注册Controller
         * 
         * @param controller Controller类
         * @param beanName Bean名称
         * @throws Exception 注册失败
         */
        @JvmStatic
        @Throws(Exception::class)
        fun registerController(controller: Class<*>, beanName: String) {
            ensureInjected()

            val requestMappingHandlerMapping =
                applicationContext!!.getBean("requestMappingHandlerMapping") as RequestMappingHandlerMapping
            val beanFactory = applicationContext!!.autowireCapableBeanFactory as DefaultListableBeanFactory

            val beanDefinitionBuilder = BeanDefinitionBuilder.genericBeanDefinition(controller)
            beanFactory.registerBeanDefinition(beanName, beanDefinitionBuilder.beanDefinition)

            val method = requestMappingHandlerMapping.javaClass.superclass.superclass
                .getDeclaredMethod("detectHandlerMethods", Any::class.java)
            method.isAccessible = true
            method.invoke(requestMappingHandlerMapping, beanName)
        }

        /**
         * 移除Controller
         * 
         * @param beanName Bean名称
         */
        @JvmStatic
        fun removeController(beanName: String) {
            ensureInjected()
            val controller = applicationContext!!.getBean(beanName)
            removeController(controller.javaClass)
        }

        /**
         * 移除Controller
         * 
         * @param controller Controller类
         */
        @JvmStatic
        private fun removeController(controller: Class<*>) {
            ensureInjected()

            val requestMappingHandlerMapping =
                applicationContext!!.getBean("requestMappingHandlerMapping") as RequestMappingHandlerMapping

            ReflectionUtils.doWithMethods(controller, { method ->
                val specificMethod = ClassUtils.getMostSpecificMethod(method, controller)

                try {
                    val createMappingMethod = RequestMappingHandlerMapping::class.java
                        .getDeclaredMethod("getMappingForMethod", Method::class.java, Class::class.java)
                    createMappingMethod.isAccessible = true

                    val requestMappingInfo = createMappingMethod
                        .invoke(requestMappingHandlerMapping, specificMethod, controller) as? RequestMappingInfo

                    requestMappingInfo?.let {
                        requestMappingHandlerMapping.unregisterMapping(it)
                    }
                } catch (ex: Exception) {
                    log.error("remove controller error: {}", ex.message, ex)
                }
            }, ReflectionUtils.USER_DECLARED_METHODS)
        }

        /**
         * 检查ApplicationContext是否已注入
         * 
         * @throws IllegalStateException ApplicationContext未注入
         */
        @JvmStatic
        private fun ensureInjected() {
            checkNotNull(applicationContext) { "SpringUtils ApplicationContext is not injected!" }
        }

        /**
         * 清理ApplicationContext（用于测试）
         */
        @JvmStatic
        internal fun destroy() {
            applicationContext = null
        }
    }

    @Throws(BeansException::class)
    override fun setApplicationContext(applicationContext: ApplicationContext) {
        SpringUtils.applicationContext = applicationContext
    }
}

/**
 * 扩展函数：为Class<T>提供获取Bean的便捷方法
 */
inline fun <reified T : Any> Class<T>.getBean(): T = SpringUtils.getBean(this)

/**
 * 扩展函数：为String提供获取Bean的便捷方法
 */
inline fun <reified T : Any> String.getBean(): T = SpringUtils.getBean<T>(this)
