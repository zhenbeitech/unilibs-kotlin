package tech.zhenbei.unilibs.resource.property

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.NestedConfigurationProperty

import java.time.Duration

/**
 * 资源配置属性
 *
 * @author zhenbei.tech
 * @since 2025-09-30
 */
@ConfigurationProperties(prefix = "unilibs.resource")
data class ResourceProperties(
    /**
     * 七牛云配置
     */
    @NestedConfigurationProperty
    var qiniu: Qiniu = Qiniu(),

    /**
     * 阿里云VOD配置
     */
    @NestedConfigurationProperty
    var aliyunVod: AliyunVod = AliyunVod(),

    /**
     * 阿里云STS配置
     */
    @NestedConfigurationProperty
    var aliyunSts: AliyunSts = AliyunSts(),

    /**
     * 阿里云OSS配置
     */
    @NestedConfigurationProperty
    var aliyunOss: AliyunOss = AliyunOss(),

    /**
     * 腾讯云COS配置
     */
    @NestedConfigurationProperty
    var tencentCos: TencentCos = TencentCos(),

    /**
     * AWS S3 / S3 兼容对象存储配置（RustFS、MinIO 等自建 S3 同用此配置）
     */
    @NestedConfigurationProperty
    var awsS3: AwsS3 = AwsS3()
) {

    /**
     * 阿里云STS配置
     */
    @ConfigurationProperties(prefix = "unilibs.resource.aliyun.sts")
    data class AliyunSts(
        var accessKey: String = "",
        var accessSecret: String = "",
        var endpoint: String = "",
        var roleArn: String = "",
        var roleSessionName: String = "",
        var durationSeconds: Long = 3600L,
        var policy: Map<String, Any> = emptyMap()
    )

    /**
     * 阿里云OSS配置
     */
    @ConfigurationProperties(prefix = "unilibs.resource.aliyun.oss")
    data class AliyunOss(
        var region: String = "",
        var bucket: String = "",
        var domain: String = ""
    )

    /**
     * 阿里云VOD配置
     */
    @ConfigurationProperties(prefix = "unilibs.resource.aliyun.vod")
    data class AliyunVod(
        var regionId: String = "",
        var userId: String = "",
        var accessKey: String = "",
        var accessSecret: String = "",
        var domainUrl: String = "",
        var authInfoTimeout: Long = 3600L
    )

    /**
     * 七牛云配置
     */
    @ConfigurationProperties(prefix = "unilibs.resource.qiniu")
    data class Qiniu(
        var accessKey: String = "",
        var secretKey: String = "",
        var bucket: String = "",
        var domain: String = "",
        var key: String = "",
        var expires: Long = 3600L,
        var urlList: List<String> = emptyList(),
        var returnBody: Map<String, Any> = emptyMap()
    )

    /**
     * 腾讯云COS配置
     */
    @ConfigurationProperties(prefix = "unilibs.resource.tencent.cos")
    data class TencentCos(
        var accessKey: String = "",
        var accessSecret: String = "",
        var region: String = "",
        var bucket: String = "",
        var domain: String = ""
    )

    /**
     * AWS S3 / S3 兼容对象存储配置（RustFS、MinIO 等自建 S3 同用此配置）
     */
    @ConfigurationProperties(prefix = "unilibs.resource.aws-s3")
    data class AwsS3(
        /** S3 API 地址（自建存储必填，如 http://127.0.0.1:9000）；云上 AWS S3 留空走默认 */
        var endpoint: String = "",
        var region: String = "us-east-1",
        var accessKey: String = "",
        var accessSecret: String = "",
        var bucket: String = "",
        /** 公共访问域名基址（拼绝对 URL），默认 endpoint/bucket */
        var domain: String = "",
        /** 对象 key 前缀（多应用共用一个桶时做隔离） */
        var prefix: String = "",
        /** 桶匿名只读策略（允许 <img> 免签名直读；私有素材场景关闭） */
        var publicRead: Boolean = true,
        /** 预签名直传凭据有效期（presignUpload 未显式给 expiry 时用） */
        var presignExpiry: Duration = Duration.ofMinutes(10)
    )
}
