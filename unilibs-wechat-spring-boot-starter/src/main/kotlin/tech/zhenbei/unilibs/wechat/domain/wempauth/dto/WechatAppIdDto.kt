package tech.zhenbei.unilibs.wechat.domain.wempauth.dto

/**
 * 公众号授权记录表
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class WechatAppIdDto(
    var shareUuid: String? = null,
    /**
     * 1微信公众号 2微信开放平台 3红包
     */
    var type: Int? = null
)
