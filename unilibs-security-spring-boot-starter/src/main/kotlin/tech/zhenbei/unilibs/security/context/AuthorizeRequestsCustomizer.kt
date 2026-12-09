package tech.zhenbei.unilibs.security.context

import org.springframework.core.Ordered
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer

/**
 * 自定义的 URL 的安全配置
 * 目的：每个 Maven Module 可以自定义规则！
 * 
 * @author zhenbei.tech
 * @version 2020-11-04
 */
abstract class AuthorizeRequestsCustomizer :
    Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry>,
    Ordered {

    protected fun buildAdminApi(url: String): String {
        // return webProperties.getAdminApi().getPrefix() + url;
        return ""
    }

    protected fun buildAppApi(url: String): String {
        // return webProperties.getAppApi().getPrefix() + url;
        return ""
    }

    override fun getOrder(): Int {
        return 0
    }
}
