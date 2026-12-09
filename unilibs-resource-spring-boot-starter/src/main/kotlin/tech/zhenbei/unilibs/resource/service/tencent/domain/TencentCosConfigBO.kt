package tech.zhenbei.unilibs.resource.service.tencent.domain

/**
 * TencentCosConfigBO
 *
 * 与 Java 版保持一致的配置对象，用于描述腾讯云 COS 配置信息。
 */
data class TencentCosConfigBO(
    /** SecretId */
    var secretId: String? = null,

    /** SecretKey */
    var secretKey: String? = null,

    /** 地区 */
    var region: String? = null,

    /** 存储桶 */
    var bucket: String? = null,

    /** 访问域名 */
    var domain: String? = null
)