package tech.zhenbei.unilibs.wechat.domain.wempauth.dto

import tech.zhenbei.unilibs.wechat.enums.WempAccountTypeEnum
import java.time.LocalDateTime

/**
 * 公众号授权记录表
 *
 * @author zhenbei.tech
 * @since 2020-11-04
 */
data class WempAuth2DTO(
    var id: Int? = null,
    /**
     * 状态
     */
    var status: Int? = null,
    /**
     * 企业id
     */
    var enterpriseId: Long? = null,
    /**
     * 创建者id
     */
    var operatorId: Long? = null,
    /**
     * 公众号头像
     */
    var avatarUrl: String? = null,
    /**
     * 商品名称
     */
    var name: String? = null,
    /**
     * 服务号/订阅号判别（wemp 统称下必设，原始码映射见 WempAccountTypeEnum）
     */
    var type: WempAccountTypeEnum? = null,
    /**
     * 创建时间
     */
    var createdAt: LocalDateTime? = null,
    /**
     * 更新时间
     */
    var updatedAt: LocalDateTime? = null
)
