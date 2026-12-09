package tech.zhenbei.unilibs.wechat.domain.wempauth.bo

import tech.zhenbei.unilibs.wechat.enums.WempAccountTypeEnum

/**
 * 公众号授权记录表
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class WempAuthBO(
    var id: Int? = null,
    var avatarUrl: String? = null,
    var name: String? = null,
    /**
     * 服务号/订阅号判别（wemp 统称下必设，原始码映射见 WempAccountTypeEnum）
     */
    var type: WempAccountTypeEnum? = null,
    var verifyType: Int? = null,
)
