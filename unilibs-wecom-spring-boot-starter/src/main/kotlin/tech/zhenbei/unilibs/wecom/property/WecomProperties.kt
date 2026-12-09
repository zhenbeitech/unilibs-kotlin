package tech.zhenbei.unilibs.wecom.property

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 企业微信配置属性
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
@ConfigurationProperties(prefix = "unilibs.wecom")
data class WecomProperties(
    /**
     * 企业ID
     */
    var corpId: String = "",

    /**
     * 应用的Secret
     */
    var corpSecret: String = "",

    /**
     * 应用ID
     */
    var agentId: Int = 0,

    /**
     * Token
     */
    var token: String = "",

    /**
     * EncodingAESKey
     */
    var aesKey: String = "",

    /**
     * OAuth2重定向地址
     */
    var oauth2redirectUri: String = "",

    /**
     * HTTP代理配置
     */
    var httpProxy: HttpProxyConfig = HttpProxyConfig()
) {

    /**
     * HTTP代理配置
     */
    data class HttpProxyConfig(
        /**
         * 代理主机
         */
        var host: String = "",

        /**
         * 代理端口
         */
        var port: Int = 0,

        /**
         * 代理用户名
         */
        var username: String = "",

        /**
         * 代理密码
         */
        var password: String = ""
    )
}
