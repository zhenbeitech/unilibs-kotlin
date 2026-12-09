package tech.zhenbei.unilibs.openapi.property

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * OpenAPI 配置属性
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
@ConfigurationProperties(prefix = "unilibs.openapi")
data class OpenapiProperties(
    /**
     * API 文档标题
     */
    var title: String = "API Documentation",

    /**
     * API 文档描述
     */
    var description: String = "RESTful API 接口文档",

    /**
     * API 文档版本
     */
    var version: String = "1.0.0",

    /**
     * 作者信息
     */
    var author: String = "Unilibs Team",

    /**
     * 联系邮箱
     */
    var email: String = "support@zhenbei.tech",

    /**
     * 服务条款URL
     */
    var termsOfServiceUrl: String = "",

    /**
     * 许可证名称
     */
    var license: String = "Apache 2.0",

    /**
     * 许可证URL
     */
    var licenseUrl: String = "https://www.apache.org/licenses/LICENSE-2.0"
)
