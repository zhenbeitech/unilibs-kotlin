package tech.zhenbei.unilibs.i18n.util

import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder

/**
 * MessageUtils
 * 
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class MessageUtils(private val messageSource: MessageSource) {

    fun getMessageSource(): MessageSource {
        return messageSource
    }

    @JvmOverloads
    fun getMessage(key: String, args: Array<Any>? = null): String {
        return try {
            val locale = LocaleContextHolder.getLocale()
            messageSource.getMessage(key, args, locale)
        } catch (ex: Exception) {
            key
        }
    }
}
