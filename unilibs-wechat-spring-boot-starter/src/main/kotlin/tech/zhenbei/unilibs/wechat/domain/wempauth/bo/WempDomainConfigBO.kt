package tech.zhenbei.unilibs.wechat.domain.wempauth.bo

/**
 * 公众号域名配置
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class WempDomainConfigBO(
    var ip: String? = null,
    var domain: String? = null,
    var h5Domain: String? = null,
    /** 管理后台api域名 */
    var apiDomain: String? = null,
    /** h5api域名 */
    var h5ApiDomain: String? = null,
    var appId: String? = null,
    var appSecret: String? = null,
    var qiniuDomain: String? = null,
)
