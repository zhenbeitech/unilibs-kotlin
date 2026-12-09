package tech.zhenbei.unilibs.web.property

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * WebProperties
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConfigurationProperties(prefix = "unilibs.web")
data class WebProperties(
    var cors: CorsProperties = CorsProperties(),
    var xss: XssProperties = XssProperties(),
    var paramFilter: ParamFilterProperties = ParamFilterProperties(),
    var resourceMapping: ResourceMapping = ResourceMapping()
) {

    data class CorsProperties(
        var enable: Boolean = false,
        var mapping: String? = null,
        var allowedHeaders: String? = null,
        var allowedMethods: String? = null,
        var allowedOrigins: String? = null
    )

    data class ParamFilterProperties(
        var enable: Boolean = false,
        var urlPattern: String? = null
    )

    data class ResourceMapping(
        var handlerList: MutableList<Map<String, Any>> = mutableListOf(),
        var customHandlerList: MutableList<Map<String, Any>> = mutableListOf()
    )

    data class XssProperties(
        var enable: Boolean? = null,
        var excludes: String? = null,
        var urlPatterns: String? = null
    )
}