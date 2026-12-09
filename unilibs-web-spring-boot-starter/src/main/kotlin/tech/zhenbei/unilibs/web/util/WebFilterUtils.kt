package tech.zhenbei.unilibs.web.util

import jakarta.servlet.Filter
import org.springframework.boot.web.servlet.FilterRegistrationBean

/**
 * WebFilterUtils
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
object WebFilterUtils {

    /**
     * FilterRegistrationBean
     *
     * @param filter filter
     * @param order  order
     * @param T    type
     * @return FilterRegistrationBean
     */
    @JvmStatic
    fun <T : Filter> createFilterBean(filter: T, order: Int): FilterRegistrationBean<T> {
        val bean = FilterRegistrationBean(filter)
        bean.order = order
        return bean
    }

    /**
     * Binary-compatibility overload for Java callers using Integer.
     */
    @JvmStatic
    fun <T : Filter> createFilterBean(filter: T, order: Int?): FilterRegistrationBean<T> {
        val bean = FilterRegistrationBean(filter)
        bean.order = order ?: 0
        return bean
    }
}
