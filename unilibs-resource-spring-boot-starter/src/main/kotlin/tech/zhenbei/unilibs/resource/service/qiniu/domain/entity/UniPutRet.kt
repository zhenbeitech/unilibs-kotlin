package tech.zhenbei.unilibs.resource.service.qiniu.domain.entity

/**
 * 七牛上传返回结果
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
data class UniPutRet(
    /**
     * 文件的唯一标识
     */
    var key: String? = null,

    /**
     * 文件的 etag
     */
    var hash: String? = null,

    /**
     * 文件大小
     */
    var fsize: Long? = null,

    /**
     * 存储桶名称
     */
    var bucket: String? = null,

    /**
     * 文件名
     */
    var name: String? = null
)
