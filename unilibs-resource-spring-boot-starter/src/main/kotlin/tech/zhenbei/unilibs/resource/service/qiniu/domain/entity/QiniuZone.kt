package tech.zhenbei.unilibs.resource.service.qiniu.domain.entity

/**
 * 七牛地区配置
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
data class QiniuZone(
    /**
     * 上传地址列表
     */
    var urlList: List<String> = emptyList()
)
