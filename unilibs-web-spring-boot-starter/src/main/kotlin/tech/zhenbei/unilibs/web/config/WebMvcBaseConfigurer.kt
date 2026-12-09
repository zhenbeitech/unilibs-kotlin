package tech.zhenbei.unilibs.web.config

import org.slf4j.LoggerFactory
import org.springframework.format.FormatterRegistry
import org.springframework.http.MediaType
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor
import tech.zhenbei.unilibs.common.util.string.StringUtils
import tech.zhenbei.unilibs.web.converter.IntegerToEnumConverterFactory
import tech.zhenbei.unilibs.web.converter.StringToEnumConverterFactory
import tech.zhenbei.unilibs.web.interceptor.RequestLoggerInterceptor
import tech.zhenbei.unilibs.web.property.WebProperties

/**
 * UniWebMvcConfig
 * 
 * Web MVC 基础配置类
 * 
 * 最佳实践：
 * - 使用构造函数注入（显式依赖声明）
 * - 不可变字段（val）提高线程安全性
 * - 支持 Kotlin 和 Java 子类
 * 
 * Java 子类示例：
 * ```java
 * @Configuration
 * public class WebMvcConfig extends WebMvcBaseConfigurer {
 *     public WebMvcConfig(
 *         WebProperties.ResourceMapping resourceMapping,
 *         LocaleChangeInterceptor localeChangeInterceptor
 *     ) {
 *         super(resourceMapping, localeChangeInterceptor);
 *     }
 * }
 * ```
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
open class WebMvcBaseConfigurer(
    protected val resourceMapping: WebProperties.ResourceMapping,
    protected val localeChangeInterceptor: LocaleChangeInterceptor
) : WebMvcConfigurer {

    private val log = LoggerFactory.getLogger(WebMvcBaseConfigurer::class.java)


    override fun configureContentNegotiation(configurer: ContentNegotiationConfigurer) {
        configurer.defaultContentType(MediaType.APPLICATION_JSON)
    }

    /**
     * 添加类型转换器和格式化器
     */
    override fun addFormatters(registry: FormatterRegistry) {
        // 添加枚举转换的 Converter
        registry.addConverterFactory(IntegerToEnumConverterFactory())
        registry.addConverterFactory(StringToEnumConverterFactory())
    }

    override fun addInterceptors(registry: InterceptorRegistry) {
        // 添加多语言支持
        registry.addInterceptor(localeChangeInterceptor)

        // 添加日志
        registry.addInterceptor(RequestLoggerInterceptor()).addPathPatterns("/**")
    }

    /**
     * 添加静态资源
     */
    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        // 将 HandlerList 和 CustomHandlerList 都加入列表
        val handlerList = resourceMapping.handlerList.toMutableList()
        handlerList.addAll(resourceMapping.customHandlerList)

        // 遍历后，将 handler 加入到 ResourceHandlerRegistry.addResourceHandler
        for (resourceHandler in handlerList) {
            val handler = resourceHandler["handler"]?.toString()
            val location = resourceHandler["location"]?.toString()

            if (StringUtils.isNotEmpty(handler) && StringUtils.isNotEmpty(location)) {
                registry.addResourceHandler(handler!!).addResourceLocations(location!!)

                log.info("register resourceHandler: [{}] -> [{}]", handler, location)
            }
        }
    }
}
