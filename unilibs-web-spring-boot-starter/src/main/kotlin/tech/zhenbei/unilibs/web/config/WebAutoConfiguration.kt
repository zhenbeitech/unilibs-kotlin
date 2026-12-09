package tech.zhenbei.unilibs.web.config

import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.http.client.ClientHttpRequestFactory
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestTemplate
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor
import tech.zhenbei.unilibs.web.enums.WebFilterOrderEnum
import tech.zhenbei.unilibs.web.filter.CacheRequestBodyFilter
import tech.zhenbei.unilibs.web.property.AsyncThreadPoolProperties
import tech.zhenbei.unilibs.web.property.WebProperties
import tech.zhenbei.unilibs.web.util.WebFilterUtils

/**
 * UniWebAutoConfigure
 *
 * Web 自动配置类
 * 启用 WebProperties 和 AsyncThreadPoolProperties 配置
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
@ConditionalOnWebApplication
@EnableConfigurationProperties(WebProperties::class, AsyncThreadPoolProperties::class)
class WebAutoConfiguration {

    /**
     * 提供 ResourceMapping Bean 供 WebMvcBaseConfigurer 使用
     */
    @Bean
    @ConditionalOnMissingBean
    fun resourceMapping(webProperties: WebProperties): WebProperties.ResourceMapping {
        return webProperties.resourceMapping
    }

    /**
     * 提供 LocaleChangeInterceptor Bean
     * 用于多语言切换支持，默认参数名为 "lang"
     */
    @Bean
    @ConditionalOnMissingBean
    fun localeChangeInterceptor(): LocaleChangeInterceptor {
        val interceptor = LocaleChangeInterceptor()
        interceptor.paramName = "lang"
        return interceptor
    }

    /**
     * 创建 RequestBodyCacheFilter Bean，可重复读取请求内容
     */
    @Bean
    fun requestBodyCacheFilter(): FilterRegistrationBean<CacheRequestBodyFilter> {
        return WebFilterUtils.createFilterBean(CacheRequestBodyFilter(), WebFilterOrderEnum.REQUEST_BODY_CACHE_FILTER)
    }

    // ========== restTemplate 相关 ==========

    /**
     * RestTemplate Bean
     * Spring Boot 4.0 默认已使用 UTF-8 编码，无需手动配置
     */
    @Bean
    @ConditionalOnMissingBean
    fun restTemplate(factory: ClientHttpRequestFactory): RestTemplate {
        return RestTemplate(factory)
    }

    @Bean
    @ConditionalOnMissingBean
    fun simpleClientHttpRequestFactory(): ClientHttpRequestFactory {
        val factory = SimpleClientHttpRequestFactory()
        factory.setReadTimeout(5000)
        factory.setConnectTimeout(5000)
        return factory
    }
}
