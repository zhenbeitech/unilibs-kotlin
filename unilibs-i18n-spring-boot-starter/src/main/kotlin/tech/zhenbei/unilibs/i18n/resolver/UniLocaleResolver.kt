package tech.zhenbei.unilibs.i18n.resolver

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.web.servlet.i18n.AbstractLocaleResolver
import tech.zhenbei.unilibs.common.util.string.StringUtils
import java.util.*

/**
 * 自定义 LocaleResolver 类
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
class UniLocaleResolver : AbstractLocaleResolver() {

    private val logger = LoggerFactory.getLogger(UniLocaleResolver::class.java)

    var supportedLocales: MutableList<Locale> = mutableListOf()

    override fun resolveLocale(request: HttpServletRequest): Locale {
        val defaultLocale = this.defaultLocale

        // 从 URL 获取的 locale 值
        val localeFlag = request.getParameter("lang")
        val acceptLang = request.getHeader("Accept-Language")

        // url 链接有传 locale 参数的情况，eg: zh-CN
        if (StringUtils.isNotEmpty(localeFlag)) {
            val split = localeFlag.split("-")
            val requestLocale = Locale.of(split[0], split[1])
            return requestLocale
        }

        if (defaultLocale != null && acceptLang == null) {
            return defaultLocale
        } else {
            val requestLocale = request.locale
            val supportedLocales = this.supportedLocales

            if (supportedLocales.isNotEmpty() && !supportedLocales.contains(requestLocale)) {
                val supportedLocale = findSupportedLocale(request, supportedLocales)

                return supportedLocale ?: (defaultLocale ?: requestLocale)
            } else {
                return requestLocale
            }
        }
    }

    private fun findSupportedLocale(request: HttpServletRequest, supportedLocales: List<Locale>): Locale? {
        val requestLocales = request.locales
        var languageMatch: Locale? = null

        while (requestLocales.hasMoreElements()) {
            val locale = requestLocales.nextElement()

            if (supportedLocales.contains(locale)) {
                if (languageMatch == null || languageMatch.language == locale.language) {
                    // Full match: language + country, possibly narrowed from earlier language-only match
                    return locale
                }
            } else if (languageMatch == null) {
                // Let's try to find a language-only match as a fallback
                for (supportedLocale in supportedLocales) {
                    if (supportedLocale.language == locale.language) {
                        languageMatch = supportedLocale
                        break
                    }
                }
            }
        }

        return languageMatch
    }

    override fun setLocale(request: HttpServletRequest, response: HttpServletResponse?, locale: Locale?) {
        throw UnsupportedOperationException(
            "Cannot change HTTP Accept-Language header - use a different locale resolution strategy"
        )
    }
}
