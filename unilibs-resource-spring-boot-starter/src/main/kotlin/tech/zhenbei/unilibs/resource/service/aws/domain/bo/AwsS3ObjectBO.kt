package tech.zhenbei.unilibs.resource.service.aws.domain.bo

/**
 * AWS S3 上传结果
 *
 * @author zhenbei.tech
 * @since 2026-08-29
 */
data class AwsS3ObjectBO(
    /** S3 对象 key（含 prefix），delete 用 */
    val key: String,
    /** 公共访问绝对 URL（domain + key），可直接存库、给浏览器 <img> 直读 */
    val url: String,
    val originalName: String? = null,
    val contentType: String? = null,
    val size: Long = 0
)
