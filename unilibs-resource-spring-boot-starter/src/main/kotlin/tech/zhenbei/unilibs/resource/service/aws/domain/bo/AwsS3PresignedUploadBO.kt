package tech.zhenbei.unilibs.resource.service.aws.domain.bo

import java.time.Instant

/**
 * AWS S3 预签名直传凭据（presigned PUT）
 *
 * @author zhenbei.tech
 * @since 2026-08-29
 */
data class AwsS3PresignedUploadBO(
    /** 对象 key（后端规则生成，`[prefix/]yyyy/MM/<uuid><安全后缀>`），入库存 key */
    val key: String,
    /** 最终公共访问 URL（= objectUrl(key)，入库用） */
    val url: String,
    /** 限时 PUT 地址；浏览器直传时以 PUT + 原 Content-Type 提交，不带其他凭据 */
    val uploadUrl: String,
    /** 凭据过期时刻 */
    val expireAt: Instant
)
