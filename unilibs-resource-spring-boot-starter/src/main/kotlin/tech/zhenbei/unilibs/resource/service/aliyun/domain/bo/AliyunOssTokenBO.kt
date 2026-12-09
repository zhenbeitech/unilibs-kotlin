package tech.zhenbei.unilibs.resource.service.aliyun.domain.bo

/**
 * 阿里云OSS Token业务对象
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
data class AliyunOssTokenBO<T>(
    /**
     * 地区
     */
    var region: String? = null,

    /**
     * 存储桶
     */
    var bucket: String? = null,

    /**
     * 域名
     */
    var domain: String? = null,

    /**
     * Token响应
     */
    var token: T? = null
)
