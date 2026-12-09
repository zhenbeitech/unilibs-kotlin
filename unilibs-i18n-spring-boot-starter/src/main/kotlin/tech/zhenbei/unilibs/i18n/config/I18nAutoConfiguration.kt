package tech.zhenbei.unilibs.i18n.config

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.context.MessageSource
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.springframework.context.support.ReloadableResourceBundleMessageSource
import org.springframework.web.servlet.LocaleResolver
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor
import tech.zhenbei.unilibs.i18n.resolver.UniLocaleResolver
import tech.zhenbei.unilibs.i18n.util.MessageUtils
import java.util.*

/**
 * I18nAutoConfiguration
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@AutoConfiguration
class I18nAutoConfiguration {

    private val logger = LoggerFactory.getLogger(I18nAutoConfiguration::class.java)

    /**
     * 国际化默认解析器，默认设置为汉语
     */
    @Bean
    fun localeResolver(): LocaleResolver {
        val resolver = UniLocaleResolver()
        resolver.supportedLocales.addAll(listOf(Locale.CHINA, Locale.US))
        resolver.setDefaultLocale(Locale.US)

        return resolver
    }

    /**
     * 拦截器会拦截请求中 key 为 lang 的参数（不配置的话是 locale）
     */
    @Bean
    fun localeChangeInterceptor(): LocaleChangeInterceptor {
        val lci = LocaleChangeInterceptor()
        lci.paramName = "lang"
        return lci
    }

    @Primary
    @Bean
    fun testMessageSource(): MessageSource {
        val messageSource = ReloadableResourceBundleMessageSource()
        messageSource.setDefaultEncoding("UTF-8")
        messageSource.setBasename("classpath:/i18n/i18n")
        return messageSource
    }

    @Bean
    fun testMessageUtils(testMessageSource: MessageSource): MessageUtils {
        return MessageUtils(testMessageSource)
    }
}
