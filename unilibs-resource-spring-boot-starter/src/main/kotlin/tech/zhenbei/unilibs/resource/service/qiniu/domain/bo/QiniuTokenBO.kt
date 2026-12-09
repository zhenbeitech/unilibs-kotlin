package tech.zhenbei.unilibs.resource.service.qiniu.domain.bo

import tech.zhenbei.unilibs.resource.service.qiniu.domain.entity.QiniuZone

/**
 * 七牛Token业务对象
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
data class QiniuTokenBO(
    /**
     * 上传Token
     */
    var token: String? = null,

    /**
     * 域名URL
     */
    var domainUrl: String? = null,

    /**
     * 七牛地区
     */
    var qiniuZone: QiniuZone? = null
)
